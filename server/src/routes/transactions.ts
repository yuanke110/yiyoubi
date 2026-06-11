import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import { evaluateSmartRules } from '../utils/smartRuleEngine'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  amount: z.number().positive('金额必须大于0'),
  type: z.enum(['expense', 'income']),
  categoryId: z.number(),
  accountId: z.number(),
  date: z.string(),
  note: z.string().optional(),
  merchant: z.string().optional(),
  tags: z.array(z.string()).optional(),
})

/** GET /api/transactions — list all transactions for user */
router.get('/', (req: AuthRequest, res: Response) => {
  const { startDate, endDate, type, categoryId, accountId, page = '1', pageSize = '50' } = req.query as Record<string, string>
  const conditions: string[] = ['t.user_id = ?']
  const params: any[] = [req.userId!]

  if (startDate) { conditions.push('t.date >= ?'); params.push(startDate) }
  if (endDate) { conditions.push('t.date <= ?'); params.push(endDate) }
  if (type) { conditions.push('t.type = ?'); params.push(type) }
  if (categoryId) { conditions.push('t.category_id = ?'); params.push(Number(categoryId)) }
  if (accountId) { conditions.push('t.account_id = ?'); params.push(Number(accountId)) }

  const offset = (Math.max(1, Number(page)) - 1) * Number(pageSize)
  const where = conditions.join(' AND ')

  const total = queryOne(`SELECT COUNT(*) as count FROM transactions t WHERE ${where}`, params)?.count || 0
  const transactions = queryAll(
    `SELECT t.*, c.name as category_name, c.color as category_color, c.icon as category_icon,
            a.name as account_name, a.color as account_color
     FROM transactions t
     LEFT JOIN categories c ON t.category_id = c.id
     LEFT JOIN accounts a ON t.account_id = a.id
     WHERE ${where}
     ORDER BY t.date DESC, t.id DESC
     LIMIT ? OFFSET ?`,
    [...params, Number(pageSize), offset],
  )

  res.json({ transactions, total, page: Number(page), pageSize: Number(pageSize) })
})

/** GET /api/transactions/:id */
router.get('/:id', (req: AuthRequest, res: Response) => {
  const tx = queryOne(
    `SELECT t.*, c.name as category_name, c.color as category_color,
            a.name as account_name
     FROM transactions t
     LEFT JOIN categories c ON t.category_id = c.id
     LEFT JOIN accounts a ON t.account_id = a.id
     WHERE t.id = ? AND t.user_id = ?`,
    [req.params.id, req.userId],
  )
  if (!tx) { res.status(404).json({ error: '账单不存在' }); return }
  if (tx.tags) tx.tags = JSON.parse(tx.tags)
  res.json({ transaction: tx })
})

/** Update account balance after a transaction */
function updateAccountBalance(accountId: number, amount: number, type: 'expense' | 'income', operation: 'add' | 'subtract'): void {
  const sign = type === 'expense' ? -1 : 1
  const multiplier = operation === 'add' ? 1 : -1
  execute(
    'UPDATE accounts SET current_balance = current_balance + (? * ?), updated_at = datetime(\'now\') WHERE id = ?',
    [amount, sign * multiplier, accountId],
  )
}

/** POST /api/transactions */
router.post('/', (req: AuthRequest, res: Response) => {
  try {
    const data = createSchema.parse(req.body)
    execute(
      `INSERT INTO transactions (user_id, amount, type, category_id, account_id, date, note, merchant, tags, created_at, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, datetime('now'), datetime('now'))`,
      [
        req.userId, data.amount, data.type, data.categoryId, data.accountId,
        data.date, data.note || null, data.merchant || null,
        data.tags ? JSON.stringify(data.tags) : null,
      ],
    )
    const txId = lastInsertId()

    // Update account balance
    updateAccountBalance(data.accountId, data.amount, data.type, 'add')

    // ── Smart Rule Evaluation ──
    const rules = queryAll(
      'SELECT * FROM smart_rules WHERE user_id = ? AND enabled = 1 ORDER BY priority ASC',
      [req.userId],
    ).map((r: any) => ({
      ...r,
      enabled: true,
      conditions: JSON.parse(r.conditions),
      actions: JSON.parse(r.actions),
    }))

    // Get category name for context
    const cat = queryOne('SELECT id, name FROM categories WHERE id = ?', [data.categoryId])

    let ruleMatches: any[] = []
    if (rules.length > 0) {
      const allCats = queryAll('SELECT id, name FROM categories WHERE user_id = ?', [req.userId])
        .map((c: any) => ({ id: String(c.id), name: c.name }))

      const { matches, combinedChanges } = evaluateSmartRules(
        {
          amount: data.amount,
          note: data.note,
          merchant: data.merchant,
          categoryId: data.categoryId,
          categoryName: cat?.name || '',
          date: data.date,
        },
        rules,
        allCats,
      )

      if (Object.keys(combinedChanges).length > 0) {
        // Build UPDATE SET clause from changes
        const setFields: string[] = []
        const setParams: any[] = []
        if (combinedChanges.category_id !== undefined) {
          setFields.push('category_id = ?')
          setParams.push(Number(combinedChanges.category_id))
        }
        if (combinedChanges.account_id !== undefined) {
          setFields.push('account_id = ?')
          setParams.push(Number(combinedChanges.account_id))
        }
        if (combinedChanges.tags !== undefined) {
          setFields.push('tags = ?')
          setParams.push(JSON.stringify(combinedChanges.tags))
        }
        if (combinedChanges.note !== undefined) {
          setFields.push('note = ?')
          setParams.push(combinedChanges.note)
        }
        if (setFields.length > 0) {
          setFields.push("updated_at = datetime('now')")
          setParams.push(txId)
          execute(`UPDATE transactions SET ${setFields.join(', ')} WHERE id = ?`, setParams)
        }

        // Update rule hit counts
        for (const match of matches) {
          execute(
            "UPDATE smart_rules SET hit_count = hit_count + 1, last_hit_at = datetime('now') WHERE id = ?",
            [match.rule.id],
          )
        }

        const matchedIds = matches.map((m: any) => ({ id: m.rule.id, name: m.rule.name }))
        ruleMatches = matches.map((m: any) => ({
          rule: { id: m.rule.id, name: m.rule.name },
          appliedChanges: m.appliedChanges,
        }))
      }
    }

    // Fetch the final transaction (with optional rule modifications)
    const tx = queryOne('SELECT * FROM transactions WHERE id = ?', [txId])
    if (tx?.tags) tx.tags = typeof tx.tags === 'string' ? JSON.parse(tx.tags) : tx.tags
    res.status(201).json({ transaction: tx, ruleMatches })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '创建账单失败' })
  }
})

/** PUT /api/transactions/:id */
router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id, amount, type, account_id FROM transactions WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '账单不存在' }); return }

  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []
    const params: any[] = []

    // Update account balance: reverse old, apply new
    const oldAmount = existing.amount
    const oldType = existing.type
    const oldAccountId = existing.account_id
    const newAmount = data.amount !== undefined ? data.amount : oldAmount
    const newType = data.type !== undefined ? data.type : oldType
    const newAccountId = data.accountId !== undefined ? data.accountId : oldAccountId

    // Reverse old balance effect
    updateAccountBalance(oldAccountId, oldAmount, oldType, 'subtract')
    // Apply new balance effect (possibly different account)
    updateAccountBalance(newAccountId, newAmount, newType, 'add')

    if (data.amount !== undefined) { fields.push('amount = ?'); params.push(data.amount) }
    if (data.type !== undefined) { fields.push('type = ?'); params.push(data.type) }
    if (data.categoryId !== undefined) { fields.push('category_id = ?'); params.push(data.categoryId) }
    if (data.accountId !== undefined) { fields.push('account_id = ?'); params.push(data.accountId) }
    if (data.date !== undefined) { fields.push('date = ?'); params.push(data.date) }
    if (data.note !== undefined) { fields.push('note = ?'); params.push(data.note) }
    if (data.merchant !== undefined) { fields.push('merchant = ?'); params.push(data.merchant) }
    if (data.tags !== undefined) { fields.push('tags = ?'); params.push(JSON.stringify(data.tags)) }

    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }

    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)

    execute(
      `UPDATE transactions SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`,
      params,
    )

    const tx = queryOne('SELECT * FROM transactions WHERE id = ?', [req.params.id])
    if (tx?.tags) tx.tags = JSON.parse(tx.tags)
    res.json({ transaction: tx })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新账单失败' })
  }
})

/** DELETE /api/transactions/:id */
router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id, amount, type, account_id FROM transactions WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '账单不存在' }); return }

  // Reverse account balance
  updateAccountBalance(existing.account_id, existing.amount, existing.type, 'subtract')

  execute('DELETE FROM transactions WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
