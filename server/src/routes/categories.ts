import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  name: z.string().min(1, '分类名称不能为空'),
  type: z.enum(['expense', 'income']),
  icon: z.string().optional(),
  color: z.string().optional(),
  parentId: z.number().optional(),
  isActive: z.boolean().optional(),
})

router.get('/', (req: AuthRequest, res: Response) => {
  const { type } = req.query as Record<string, string>
  const conditions: string[] = ['user_id = ?']
  const params: any[] = [req.userId!]
  if (type) { conditions.push('type = ?'); params.push(type) }
  const categories = queryAll(
    `SELECT * FROM categories WHERE ${conditions.join(' AND ')} ORDER BY sort_order ASC, id ASC`,
    params,
  )
  res.json({ categories })
})

router.post('/', (req: AuthRequest, res: Response) => {
  try {
    const data = createSchema.parse(req.body)
    const maxOrder = queryOne('SELECT MAX(sort_order) as m FROM categories WHERE user_id = ?', [req.userId])?.m ?? 0
    execute(
      `INSERT INTO categories (user_id, name, type, icon, color, parent_id, sort_order, is_preset)
       VALUES (?, ?, ?, ?, ?, ?, ?, 0)`,
      [req.userId, data.name, data.type, data.icon || 'ellipsis', data.color || '#6b7280', data.parentId || null, maxOrder + 1],
    )
    const id = lastInsertId()
    const cat = queryOne('SELECT * FROM categories WHERE id = ?', [id])
    res.status(201).json({ category: cat })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '创建分类失败' })
  }
})

router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM categories WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '分类不存在' }); return }
  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []; const params: any[] = []
    if (data.name !== undefined) { fields.push('name = ?'); params.push(data.name) }
    if (data.icon !== undefined) { fields.push('icon = ?'); params.push(data.icon) }
    if (data.color !== undefined) { fields.push('color = ?'); params.push(data.color) }
    if (data.type !== undefined) { fields.push('type = ?'); params.push(data.type) }
    if (data.parentId !== undefined) { fields.push('parent_id = ?'); params.push(data.parentId) }
    if (data.isActive !== undefined) { fields.push('is_active = ?'); params.push(data.isActive ? 1 : 0) }
    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }
    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)
    execute(`UPDATE categories SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`, params)
    const cat = queryOne('SELECT * FROM categories WHERE id = ?', [req.params.id])
    res.json({ category: cat })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新分类失败' })
  }
})

router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM categories WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '分类不存在' }); return }
  execute('DELETE FROM categories WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
