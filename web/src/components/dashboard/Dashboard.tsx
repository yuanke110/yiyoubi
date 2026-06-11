import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Plus, TrendingUp, TrendingDown, Wallet, Eye, EyeOff } from 'lucide-react'
import { useAccountStore } from '../../stores/useAccountStore'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useSavingsStore } from '../../stores/useSavingsStore'
import { formatAmount } from '../../utils/format'

export default function Dashboard() {
  const navigate = useNavigate()
  const [showBalance, setShowBalance] = useState(true)
  const { accounts, getTotalAssets, getTotalLiabilities, getNetAssets } = useAccountStore()
  const { transactions, getTodayTotal, getMonthTotal } = useTransactionStore()
  const { goals } = useSavingsStore()
  const todayExpense = getTodayTotal('expense')
  const todayIncome = getTodayTotal('income')
  const monthExpense = getMonthTotal('expense')
  const monthIncome = getMonthTotal('income')
  const netAssets = getNetAssets()
  const activeGoals = goals.filter((g) => g.status === 'active')

  return (
    <div className="px-4 pt-4 space-y-4">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-gray-800 dark:text-white">又一笔记账</h1>
          <p className="text-sm text-gray-400 dark:text-gray-500 mt-0.5">记录每一笔，心中有数</p>
        </div>
        <button
          onClick={() => setShowBalance(!showBalance)}
          className="p-2 rounded-full hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
        >
          {showBalance ? <Eye className="w-5 h-5 text-gray-400" /> : <EyeOff className="w-5 h-5 text-gray-400" />}
        </button>
      </div>

      {/* Net Asset Card */}
      <div className="bg-gradient-to-br from-primary to-primary-dark rounded-2xl p-5 text-white shadow-lg shadow-primary/20">
        <p className="text-sm text-white/70 font-medium">净资产</p>
        <p className="text-3xl font-bold mt-1 tracking-tight">
          ¥{showBalance ? formatAmount(netAssets) : '****'}
        </p>
        <div className="flex gap-4 mt-3">
          <div className="flex items-center gap-1.5">
            <div className="p-1 bg-white/20 rounded-lg">
              <TrendingUp className="w-3.5 h-3.5" />
            </div>
            <div>
              <p className="text-[10px] text-white/60">收入</p>
              <p className="text-sm font-semibold">¥{formatAmount(monthIncome)}</p>
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            <div className="p-1 bg-white/20 rounded-lg">
              <TrendingDown className="w-3.5 h-3.5" />
            </div>
            <div>
              <p className="text-[10px] text-white/60">支出</p>
              <p className="text-sm font-semibold">¥{formatAmount(monthExpense)}</p>
            </div>
          </div>
        </div>
      </div>

      {/* Quick Overview */}
      <div className="grid grid-cols-2 gap-3">
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <p className="text-xs text-gray-400 mb-1">今日支出</p>
          <p className="text-lg font-bold text-expense">¥{formatAmount(todayExpense)}</p>
        </div>
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <p className="text-xs text-gray-400 mb-1">本月结余</p>
          <p className={`text-lg font-bold ${monthIncome - monthExpense >= 0 ? 'text-income' : 'text-expense'}`}>
            ¥{formatAmount(monthIncome - monthExpense)}
          </p>
        </div>
      </div>

      {/* Account Cards */}
      <div>
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-sm font-semibold text-gray-700 dark:text-gray-300">我的账户</h2>
          <button onClick={() => navigate('/profile')} className="text-xs text-primary font-medium">管理</button>
        </div>
        <div className="space-y-2">
          {accounts.filter(a => a.includeInTotal).slice(0, 4).map((account) => (
            <div key={account.id} className="bg-white dark:bg-gray-800 rounded-xl p-3.5 shadow-sm border border-gray-50 dark:border-gray-700 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-9 h-9 rounded-full flex items-center justify-center text-lg" style={{ backgroundColor: account.color + '20' }}>
                  <Wallet className="w-4 h-4" style={{ color: account.color }} />
                </div>
                <div>
                  <p className="text-sm font-medium text-gray-700 dark:text-gray-200">{account.name}</p>
                  <p className="text-xs text-gray-400">{account.institution}</p>
                </div>
              </div>
              <div className="text-right">
                <p className={`text-sm font-semibold ${account.currentBalance < 0 ? 'text-expense' : 'text-gray-800 dark:text-gray-100'}`}>
                  {showBalance ? `¥${formatAmount(account.currentBalance)}` : '****'}
                </p>
                <p className="text-xs text-gray-400">
                  {account.type === 'credit' ? '信用卡' : account.type === 'debit' ? '储蓄卡' : account.type === 'ewallet' ? '电子钱包' : account.type === 'cash' ? '现金' : ''}
                </p>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Savings Goal */}
      {activeGoals.length > 0 && (
        <div>
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-sm font-semibold text-gray-700 dark:text-gray-300">储蓄目标</h2>
            <button onClick={() => navigate('/profile')} className="text-xs text-primary font-medium">查看全部</button>
          </div>
          {activeGoals.slice(0, 1).map((goal) => {
            const progress = Math.min((goal.currentAmount / goal.targetAmount) * 100, 100)
            return (
              <div key={goal.id} className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
                <div className="flex items-center justify-between mb-2">
                  <div className="flex items-center gap-2">
                    <span className="text-lg">{goal.icon === 'plane' ? '✈️' : goal.icon === 'smartphone' ? '📱' : '🎯'}</span>
                    <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{goal.name}</span>
                  </div>
                  <span className="text-xs text-gray-400">{Math.round(progress)}%</span>
                </div>
                <div className="w-full bg-gray-100 dark:bg-gray-700 rounded-full h-2.5 overflow-hidden">
                  <div
                    className="h-full rounded-full transition-all duration-500"
                    style={{ width: `${progress}%`, backgroundColor: goal.color }}
                  />
                </div>
                <div className="flex justify-between mt-1.5">
                  <span className="text-xs text-gray-400">已存 ¥{formatAmount(goal.currentAmount)}</span>
                  <span className="text-xs text-gray-400">目标 ¥{formatAmount(goal.targetAmount)}</span>
                </div>
              </div>
            )
          })}
        </div>
      )}

      {/* Recent Transactions */}
      <div>
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-sm font-semibold text-gray-700 dark:text-gray-300">最近记录</h2>
          <button onClick={() => navigate('/transactions')} className="text-xs text-primary font-medium">查看全部</button>
        </div>
        <div className="space-y-1">
          {transactions.slice(0, 5).map((tx) => (
            <div
              key={tx.id}
              onClick={() => navigate(`/transactions/${tx.id}`)}
              className="bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700 flex items-center justify-between cursor-pointer active:scale-[0.98] transition-transform"
            >
              <div className="flex items-center gap-3">
                <div className={`w-9 h-9 rounded-full flex items-center justify-center text-base ${tx.type === 'expense' ? 'bg-orange-50' : 'bg-green-50'}`}>
                  {tx.type === 'expense' ? '💸' : '💰'}
                </div>
                <div>
                  <p className="text-sm font-medium text-gray-700 dark:text-gray-200">{tx.note || tx.merchant || '未命名'}</p>
                  <p className="text-xs text-gray-400">{tx.date} {tx.merchant ? `· ${tx.merchant}` : ''}</p>
                </div>
              </div>
              <p className={`text-sm font-semibold ${tx.type === 'expense' ? 'text-expense' : 'text-income'}`}>
                {tx.type === 'expense' ? '-' : '+'}¥{formatAmount(tx.amount)}
              </p>
            </div>
          ))}
        </div>
      </div>

      <div className="h-4" />
    </div>
  )
}
