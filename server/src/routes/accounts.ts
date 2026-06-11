import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  name: z.string().min(1),
  type: z.enum(['cash', 'debit', 'credit', 'ewallet', 'virtual', 'investment']),
  institution: z.string().optional(),
  lastFour: z.string().optional(),
  initialBalance: z.number().default(0),
  currency: z.string().default('CNY'),
  isLiability: z.boolean().default(false),
  includeInTotal: z.boolean().default(true),
  icon: z.string().optional(),
  color: z.string().optional(),
})

router.get('/', (req: AuthRequest, res: Response) => {
  const accounts = queryAll('SELECT * FROM accounts WHERE user_id = ? ORDER BY sort_order ASC', [req.userId])
  res.json({ accounts })
})

router.post('/', (req: AuthRequest, res: Response) => {
  try {
    const data = createSchema.parse(req.body)
    const maxOrder = queryOne('SELECT MAX(sort_order) as m FROM accounts WHERE user_id = ?', [req.userId])?.m ?? 0
    execute(
      `INSERT INTO accounts (user_id, name, type, institution, last_four, initial_balance, current_balance, currency, is_liability, include_in_total, icon, color, sort_order)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.userId, data.name, data.type, data.institution || null, data.lastFour || null,
       data.initialBalance, data.initialBalance, data.currency,
       data.isLiability ? 1 : 0, data.includeInTotal ? 1 : 0,
       data.icon || 'Wallet', data.color || '#3b82f6', maxOrder + 1],
    )
    const id = lastInsertId()
    const account = queryOne('SELECT * FROM accounts WHERE id = ?', [id])
    res.status(201).json({ account })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '创建账户失败' })
  }
})

router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM accounts WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '账户不存在' }); return }
  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []; const params: any[] = []
    if (data.name !== undefined) { fields.push('name = ?'); params.push(data.name) }
    if (data.type !== undefined) { fields.push('type = ?'); params.push(data.type) }
    if (data.institution !== undefined) { fields.push('institution = ?'); params.push(data.institution) }
    if (data.lastFour !== undefined) { fields.push('last_four = ?'); params.push(data.lastFour) }
    if (data.initialBalance !== undefined) { fields.push('initial_balance = ?'); params.push(data.initialBalance) }
    if (data.isLiability !== undefined) { fields.push('is_liability = ?'); params.push(data.isLiability ? 1 : 0) }
    if (data.currency !== undefined) { fields.push('currency = ?'); params.push(data.currency) }
    if (data.icon !== undefined) { fields.push('icon = ?'); params.push(data.icon) }
    if (data.color !== undefined) { fields.push('color = ?'); params.push(data.color) }
    if (data.includeInTotal !== undefined) { fields.push('include_in_total = ?'); params.push(data.includeInTotal ? 1 : 0) }
    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }
    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)
    execute(`UPDATE accounts SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`, params)
    const account = queryOne('SELECT * FROM accounts WHERE id = ?', [req.params.id])
    res.json({ account })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新账户失败' })
  }
})

router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM accounts WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '账户不存在' }); return }
  execute('DELETE FROM accounts WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
