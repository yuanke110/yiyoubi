import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  type: z.enum(['total', 'category']),
  categoryId: z.number().optional(),
  amount: z.number().positive(),
  period: z.enum(['monthly', 'weekly', 'yearly']),
  startDate: z.string(),
  alerts: z.boolean().default(true),
})

router.get('/', (req: AuthRequest, res: Response) => {
  const { period } = req.query as Record<string, string>
  const conditions: string[] = ['b.user_id = ?']
  const params: any[] = [req.userId!]
  if (period) { conditions.push('period = ?'); params.push(period) }
  const budgets = queryAll(
    `SELECT b.*, c.name as category_name, c.color as category_color
     FROM budgets b LEFT JOIN categories c ON b.category_id = c.id
     WHERE ${conditions.join(' AND ')} ORDER BY b.id ASC`,
    params,
  )
  res.json({ budgets })
})

router.post('/', (req: AuthRequest, res: Response) => {
  try {
    const data = createSchema.parse(req.body)
    execute(
      `INSERT INTO budgets (user_id, type, category_id, amount, period, start_date, alerts)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
      [req.userId, data.type, data.categoryId || null, data.amount, data.period, data.startDate, data.alerts ? 1 : 0],
    )
    const id = lastInsertId()
    const budget = queryOne('SELECT * FROM budgets WHERE id = ?', [id])
    res.status(201).json({ budget })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '创建预算失败' })
  }
})

router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM budgets WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '预算不存在' }); return }
  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []; const params: any[] = []
    if (data.type !== undefined) { fields.push('type = ?'); params.push(data.type) }
    if (data.categoryId !== undefined) { fields.push('category_id = ?'); params.push(data.categoryId) }
    if (data.amount !== undefined) { fields.push('amount = ?'); params.push(data.amount) }
    if (data.period !== undefined) { fields.push('period = ?'); params.push(data.period) }
    if (data.startDate !== undefined) { fields.push('start_date = ?'); params.push(data.startDate) }
    if (data.alerts !== undefined) { fields.push('alerts = ?'); params.push(data.alerts ? 1 : 0) }
    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }
    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)
    execute(`UPDATE budgets SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`, params)
    const budget = queryOne('SELECT * FROM budgets WHERE id = ?', [req.params.id])
    res.json({ budget })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新预算失败' })
  }
})

router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM budgets WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '预算不存在' }); return }
  execute('DELETE FROM budgets WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
