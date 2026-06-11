import { Router, Response } from 'express'
import { z } from 'zod'
import { queryAll, queryOne, execute, lastInsertId } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

const createSchema = z.object({
  name: z.string().min(1),
  enabled: z.boolean().default(true),
  priority: z.number().default(0),
  conditions: z.array(z.any()),
  actions: z.array(z.any()),
})

router.get('/', (req: AuthRequest, res: Response) => {
  const rules = queryAll(
    'SELECT * FROM smart_rules WHERE user_id = ? ORDER BY priority ASC, id ASC',
    [req.userId],
  ).map((r: any) => ({
    ...r,
    enabled: !!r.enabled,
    conditions: JSON.parse(r.conditions),
    actions: JSON.parse(r.actions),
  }))
  res.json({ rules })
})

router.post('/', (req: AuthRequest, res: Response) => {
  console.log('=== SMART RULES POST START ===')
  try {
    console.log('req.body:', JSON.stringify(req.body))
    const data = createSchema.parse(req.body)
    console.log('parsed:', JSON.stringify(data))
    execute(
      `INSERT INTO smart_rules (user_id, name, enabled, priority, conditions, actions)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [
        req.userId, data.name, data.enabled ? 1 : 0, data.priority,
        JSON.stringify(data.conditions), JSON.stringify(data.actions),
      ],
    )
    const id = lastInsertId()
    const rule = queryOne('SELECT * FROM smart_rules WHERE id = ?', [id])
    rule.enabled = !!rule.enabled
    rule.conditions = JSON.parse(rule.conditions)
    rule.actions = JSON.parse(rule.actions)
    res.status(201).json({ rule })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    console.error('创建规则失败:', err)
    res.status(500).json({ error: '创建规则失败' })
  }
})

router.put('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM smart_rules WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '规则不存在' }); return }
  try {
    const data = createSchema.partial().parse(req.body)
    const fields: string[] = []; const params: any[] = []
    if (data.name !== undefined) { fields.push('name = ?'); params.push(data.name) }
    if (data.enabled !== undefined) { fields.push('enabled = ?'); params.push(data.enabled ? 1 : 0) }
    if (data.priority !== undefined) { fields.push('priority = ?'); params.push(data.priority) }
    if (data.conditions !== undefined) { fields.push('conditions = ?'); params.push(JSON.stringify(data.conditions)) }
    if (data.actions !== undefined) { fields.push('actions = ?'); params.push(JSON.stringify(data.actions)) }
    if (fields.length === 0) { res.status(400).json({ error: '没有需要更新的字段' }); return }
    fields.push("updated_at = datetime('now')")
    params.push(req.params.id, req.userId)
    execute(`UPDATE smart_rules SET ${fields.join(', ')} WHERE id = ? AND user_id = ?`, params)
    const rule = queryOne('SELECT * FROM smart_rules WHERE id = ?', [req.params.id])
    rule.enabled = !!rule.enabled
    rule.conditions = JSON.parse(rule.conditions)
    rule.actions = JSON.parse(rule.actions)
    res.json({ rule })
  } catch (err) {
    if (err instanceof z.ZodError) { res.status(400).json({ error: err.issues[0].message }); return }
    res.status(500).json({ error: '更新规则失败' })
  }
})

router.delete('/:id', (req: AuthRequest, res: Response) => {
  const existing = queryOne('SELECT id FROM smart_rules WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  if (!existing) { res.status(404).json({ error: '规则不存在' }); return }
  execute('DELETE FROM smart_rules WHERE id = ? AND user_id = ?', [req.params.id, req.userId])
  res.json({ message: '已删除' })
})

export default router
