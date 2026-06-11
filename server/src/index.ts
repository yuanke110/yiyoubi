import express from 'express'
import cors from 'cors'
import { initDatabase } from './db/database'
import { createSchema } from './db/schema'
import authRoutes from './routes/auth'
import transactionRoutes from './routes/transactions'
import categoryRoutes from './routes/categories'
import accountRoutes from './routes/accounts'
import budgetRoutes from './routes/budgets'
import smartRuleRoutes from './routes/smartRules'
import savingsGoalRoutes from './routes/savingsGoals'
import reportRoutes from './routes/reports'

const PORT = process.env.PORT || 3001

async function main() {
  // Initialize database
  await initDatabase()
  createSchema()

  const app = express()

  // Middleware
  app.use(cors())
  app.use(express.json())

  // Health check
  app.get('/api/health', (_req, res) => {
    res.json({ status: 'ok', time: new Date().toISOString() })
  })

  // Routes
  app.use('/api/auth', authRoutes)
  app.use('/api/transactions', transactionRoutes)
  app.use('/api/categories', categoryRoutes)
  app.use('/api/accounts', accountRoutes)
  app.use('/api/budgets', budgetRoutes)
  app.use('/api/smart-rules', smartRuleRoutes)
  app.use('/api/savings-goals', savingsGoalRoutes)
  app.use('/api/reports', reportRoutes)

  // Error handler
  app.use((err: Error, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
    console.error('Unhandled error:', err)
    res.status(500).json({ error: '服务器内部错误' })
  })

  app.listen(PORT, () => {
    console.log(`🚀 又一笔记账 API 已启动: http://localhost:${PORT}`)
    console.log(`📚 API 文档: http://localhost:${PORT}/api/health`)
  })
}

main().catch(console.error)
