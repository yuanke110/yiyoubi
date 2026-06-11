import { useEffect } from 'react'
import { Routes, Route } from 'react-router-dom'
import AppLayout from './components/layout/AppLayout'
import Dashboard from './components/dashboard/Dashboard'
import RecordPage from './components/record/RecordPage'
import ReportsPage from './components/reports/ReportsPage'
import AIPage from './components/ai/AIPage'
import ProfilePage from './components/profile/ProfilePage'
import SmartRulesPage from './components/smartRules/SmartRulesPage'
import BudgetPage from './components/budget/BudgetPage'
import ImportPage from './components/import/ImportPage'
import TransactionDetail from './components/transactions/TransactionDetail'
import TransactionList from './components/transactions/TransactionList'
import LoginPage from './components/auth/LoginPage'
import { useAuthStore } from './stores/useAuthStore'
import { useCategoryStore } from './stores/useCategoryStore'
import { useAccountStore } from './stores/useAccountStore'
import { useTransactionStore } from './stores/useTransactionStore'
import { useBudgetStore } from './stores/useBudgetStore'
import { useSmartRuleStore } from './stores/useSmartRuleStore'
import { useSavingsStore } from './stores/useSavingsStore'

/** Load all initial data from the backend after login */
function useInitData() {
  const isLoggedIn = useAuthStore((s) => s.isLoggedIn)
  const fetchCategories = useCategoryStore((s) => s.fetchCategories)
  const fetchAccounts = useAccountStore((s) => s.fetchAccounts)
  const fetchTransactions = useTransactionStore((s) => s.fetchTransactions)
  const fetchBudgets = useBudgetStore((s) => s.fetchBudgets)
  const fetchRules = useSmartRuleStore((s) => s.fetchRules)
  const fetchGoals = useSavingsStore((s) => s.fetchGoals)

  useEffect(() => {
    if (isLoggedIn) {
      fetchCategories()
      fetchAccounts()
      fetchTransactions()
      fetchBudgets()
      fetchRules()
      fetchGoals()
    }
  }, [isLoggedIn])
}

function App() {
  const isLoggedIn = useAuthStore((s) => s.isLoggedIn)
  const checkAuth = useAuthStore((s) => s.checkAuth)

  useEffect(() => {
    checkAuth()
  }, [checkAuth])

  // Load data when logged in
  useInitData()

  if (!isLoggedIn) {
    return (
      <Routes>
        <Route path="*" element={<LoginPage />} />
      </Routes>
    )
  }

  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path="/" element={<Dashboard />} />
        <Route path="/record" element={<RecordPage />} />
        <Route path="/record/:id" element={<RecordPage />} />
        <Route path="/reports" element={<ReportsPage />} />
        <Route path="/ai" element={<AIPage />} />
        <Route path="/profile" element={<ProfilePage />} />
        <Route path="/smart-rules" element={<SmartRulesPage />} />
        <Route path="/budget" element={<BudgetPage />} />
        <Route path="/import" element={<ImportPage />} />
        <Route path="/transactions" element={<TransactionList />} />
        <Route path="/transactions/:id" element={<TransactionDetail />} />
      </Route>
    </Routes>
  )
}

export default App
