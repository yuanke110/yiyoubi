import { Router, Response } from 'express'
import bcrypt from 'bcryptjs'
import { z } from 'zod'
import { queryOne, execute, lastInsertId } from '../db/database'
import { seedDefaultCategories } from '../db/seed'
import { generateToken, requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()

const registerSchema = z.object({
  email: z.string().email('邮箱格式不正确'),
  password: z.string().min(6, '密码至少6位'),
  nickname: z.string().optional(),
})

const loginSchema = z.object({
  email: z.string().email('邮箱格式不正确'),
  password: z.string().min(1, '请输入密码'),
})

/** POST /api/auth/register */
router.post('/register', async (req: AuthRequest, res: Response) => {
  try {
    const data = registerSchema.parse(req.body)

    // Check duplicate email
    const existing = queryOne('SELECT id FROM users WHERE email = ?', [data.email])
    if (existing) {
      res.status(409).json({ error: '该邮箱已注册' })
      return
    }

    const hash = await bcrypt.hash(data.password, 10)
    execute(
      'INSERT INTO users (email, password_hash, nickname) VALUES (?, ?, ?)',
      [data.email, hash, data.nickname || data.email.split('@')[0]],
    )
    const userId = lastInsertId()

    // Create default preset categories
    seedDefaultCategories(userId)

    // Create a default cash account
    execute(
      `INSERT INTO accounts (user_id, name, type, currency, initial_balance, current_balance,
        icon, color, sort_order, include_in_total)
       VALUES (?, '现金', 'cash', 'CNY', 0, 0, 'Wallet', '#3b82f6', 0, 1)`,
      [userId],
    )

    const token = generateToken(userId)

    res.status(201).json({
      token,
      user: { id: userId, email: data.email, nickname: data.nickname || data.email.split('@')[0] },
    })
  } catch (err) {
    if (err instanceof z.ZodError) {
      res.status(400).json({ error: err.issues[0].message })
      return
    }
    res.status(500).json({ error: '注册失败' })
  }
})

/** POST /api/auth/login */
router.post('/login', async (req: AuthRequest, res: Response) => {
  try {
    const data = loginSchema.parse(req.body)
    const user = queryOne('SELECT id, email, password_hash, nickname, avatar FROM users WHERE email = ?', [data.email])
    if (!user) {
      res.status(401).json({ error: '邮箱或密码错误' })
      return
    }

    const valid = await bcrypt.compare(data.password, user.password_hash)
    if (!valid) {
      res.status(401).json({ error: '邮箱或密码错误' })
      return
    }

    const token = generateToken(user.id)
    res.json({
      token,
      user: { id: user.id, email: user.email, nickname: user.nickname, avatar: user.avatar },
    })
  } catch (err) {
    if (err instanceof z.ZodError) {
      res.status(400).json({ error: err.issues[0].message })
      return
    }
    res.status(500).json({ error: '登录失败' })
  }
})

/** GET /api/auth/profile */
router.get('/profile', requireAuth, (req: AuthRequest, res: Response) => {
  const user = queryOne('SELECT id, email, nickname, avatar, created_at FROM users WHERE id = ?', [req.userId])
  if (!user) {
    res.status(404).json({ error: '用户不存在' })
    return
  }
  res.json({ user })
})

export default router
