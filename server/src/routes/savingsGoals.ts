import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  name: z.string().min(1),
  targetAmount: z.number().positive(),
  currentAmount: z.number().default(0),
  icon: z.string().optional(),
  color: z.string().optional(),
  deadline: z.string().optional(),
  linkedAccountId: z.number().optional(),
})

router.get('/', (req: AuthRequest, res: Response) => {
  const goals = queryAll('SELECT * FROM savings_goals WHERE user_id = ? ORDER BY id ASC', [req.userId])
    .map((g: any) => ({
      ...g,
      autoSaveRule: g.auto_save_rule ? JSON.parse(g.auto_save_rule) : null,
    }))
  res.json({ goals })
})

router.post('/', (req: AuthRequest, res: Response) => {
  try {
    const data = createSchema.parse(req.body)
    execute(
      `INSERT INTO savings_goals (user_id, name, target_amount, current_amount, icon, color, deadline, linked_account_id, status)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'active')`,
      [req.userId, data.name, data.targetAmount, data.currentAmount,
       data.icon || 'piggy-bank', data.color || '#06b6d4',
       data.deadline || null, data.linkedAccountId || null],
    )
    const id = lastInsertId()
    const goal = queryOne('SELECT * FROM savings_goals WHERE id = ?', [id])
    res.status(201).json({ goal })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '创建储蓄目标失败' })
  }
})

router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM savings_goals WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '储蓄目标不存在' }); return }
  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []; const params: any[] = []
    if (data.name !== undefined) { fields.push('name = ?'); params.push(data.name) }
    if (data.targetAmount !== undefined) { fields.push('target_amount = ?'); params.push(data.targetAmount) }
    if (data.currentAmount !== undefined) { fields.push('current_amount = ?'); params.push(data.currentAmount) }
    if (data.icon !== undefined) { fields.push('icon = ?'); params.push(data.icon) }
    if (data.color !== undefined) { fields.push('color = ?'); params.push(data.color) }
    if (data.deadline !== undefined) { fields.push('deadline = ?'); params.push(data.deadline) }
    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }
    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)
    execute(`UPDATE savings_goals SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`, params)
    const goal = queryOne('SELECT * FROM savings_goals WHERE id = ?', [req.params.id])
    res.json({ goal })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新储蓄目标失败' })
  }
})

router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM savings_goals WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '储蓄目标不存在' }); return }
  execute('DELETE FROM savings_goals WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
