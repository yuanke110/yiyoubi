import { Router, Response } from 'express'
import { queryAll, queryOne } from '../db/database'
import { requireAuth } from '../middleware/auth'
import type { AuthRequest } from '../middleware/auth'

const router = Router()
router.use(requireAuth)

/** GET /api/reports/summary — dashboard summary data */
router.get('/summary', (req: AuthRequest, res: Response) => {
  const today = new Date().toISOString().slice(0, 10)
  const month = today.slice(0, 7)

  const todayExpense = queryOne(
    "SELECT COALESCE(SUM(amount), 0) as total FROM transactions WHERE user_id = ? AND type = 'expense' AND date = ?",
    [req.userId, today],
  )?.total || 0

  const todayIncome = queryOne(
    "SELECT COALESCE(SUM(amount), 0) as total FROM transactions WHERE user_id = ? AND type = 'income' AND date = ?",
    [req.userId, today],
  )?.total || 0

  const monthExpense = queryOne(
    "SELECT COALESCE(SUM(amount), 0) as total FROM transactions WHERE user_id = ? AND type = 'expense' AND date LIKE ?",
    [req.userId, `${month}%`],
  )?.total || 0

  const monthIncome = queryOne(
    "SELECT COALESCE(SUM(amount), 0) as total FROM transactions WHERE user_id = ? AND type = 'income' AND date LIKE ?",
    [req.userId, `${month}%`],
  )?.total || 0

  const totalAssets = queryOne(
    "SELECT COALESCE(SUM(current_balance), 0) as total FROM accounts WHERE user_id = ? AND include_in_total = 1 AND is_liability = 0",
    [req.userId],
  )?.total || 0

  const totalLiabilities = queryOne(
    "SELECT COALESCE(SUM(current_balance), 0) as total FROM accounts WHERE user_id = ? AND include_in_total = 1 AND is_liability = 1",
    [req.userId],
  )?.total || 0

  res.json({
    summary: {
      todayExpense, todayIncome,
      monthExpense, monthIncome,
      netAssets: totalAssets - totalLiabilities,
      totalAssets, totalLiabilities,
    },
  })
})

/** GET /api/reports/monthly-breakdown?year=2026 */
router.get('/monthly-breakdown', (req: AuthRequest, res: Response) => {
  const year = (req.query.year as string) || new Date().getFullYear().toString()
  const rows = queryAll(
    `SELECT substr(date, 6, 2) as month,
            SUM(CASE WHEN type='expense' THEN amount ELSE 0 END) as expense,
            SUM(CASE WHEN type='income' THEN amount ELSE 0 END) as income
     FROM transactions
     WHERE user_id = ? AND date LIKE ?
     GROUP BY substr(date, 6, 2)
     ORDER BY month`,
    [req.userId, `${year}%`],
  )
  res.json({ breakdown: rows })
})

/** GET /api/reports/category-breakdown?month=2026-05&type=expense */
router.get('/category-breakdown', (req: AuthRequest, res: Response) => {
  const month = (req.query.month as string) || new Date().toISOString().slice(0, 7)
  const type = (req.query.type as string) || 'expense'
  const rows = queryAll(
    `SELECT c.id, c.name, c.color, c.icon, SUM(t.amount) as total, COUNT(*) as count
     FROM transactions t
     JOIN categories c ON t.category_id = c.id
     WHERE t.user_id = ? AND t.date LIKE ? AND t.type = ?
     GROUP BY t.category_id
     ORDER BY total DESC`,
    [req.userId, `${month}%`, type],
  )
  res.json({ breakdown: rows })
})

export default router
