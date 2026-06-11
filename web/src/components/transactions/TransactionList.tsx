import { useState, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search, ArrowLeft, SlidersHorizontal, X } from 'lucide-react'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useAccountStore } from '../../stores/useAccountStore'
import { formatAmount, formatDate } from '../../utils/format'

export default function TransactionList() {
  const navigate = useNavigate()
  const [searchQuery, setSearchQuery] = useState('')
  const [showFilter, setShowFilter] = useState(false)
  const [filterType, setFilterType] = useState<'all' | 'expense' | 'income'>('all')
  const [filterAccount, setFilterAccount] = useState('all')
  const { transactions, deleteTransaction } = useTransactionStore()
  const { getCategoryById } = useCategoryStore()
  const { accounts } = useAccountStore()

  const filtered = useMemo(() => {
    return transactions
      .filter((tx) => {
        if (filterType !== 'all' && tx.type !== filterType) return false
        if (filterAccount !== 'all' && tx.accountId !== filterAccount) return false
        if (searchQuery) {
          const q = searchQuery.toLowerCase()
          return (tx.note?.toLowerCase().includes(q) ||
                  tx.merchant?.toLowerCase().includes(q) ||
                  formatAmount(tx.amount).includes(q))
        }
        return true
      })
      .sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime())
  }, [transactions, searchQuery, filterType, filterAccount])

  // Group by date
  const grouped = useMemo(() => {
    const groups: Record<string, typeof transactions> = {}
    filtered.forEach((tx) => {
      if (!groups[tx.date]) groups[tx.date] = []
      groups[tx.date].push(tx)
    })
    return Object.entries(groups).sort(([a], [b]) => b.localeCompare(a))
  }, [filtered])

  return (
    <div className="px-4 pt-4">
      {/* Header */}
      <div className="flex items-center gap-3 mb-4">
        <button onClick={() => navigate('/')} className="p-1 -ml-1"><ArrowLeft className="w-5 h-5 text-gray-400" /></button>
        <h1 className="text-lg font-bold text-gray-800 dark:text-white">账单记录</h1>
        <button onClick={() => setShowFilter(!showFilter)} className={`ml-auto p-2 rounded-lg transition-colors ${showFilter ? 'bg-primary-bg text-primary' : 'text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-800'}`}>
          <SlidersHorizontal className="w-5 h-5" />
        </button>
      </div>

      {/* Search */}
      <div className="relative mb-3">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
        <input
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="搜索备注、金额、商家..."
          className="w-full h-10 pl-10 pr-8 text-sm rounded-xl bg-white dark:bg-gray-800 border border-gray-100 dark:border-gray-700 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400"
        />
        {searchQuery && (
          <button onClick={() => setSearchQuery('')} className="absolute right-3 top-1/2 -translate-y-1/2">
            <X className="w-4 h-4 text-gray-400" />
          </button>
        )}
      </div>

      {/* Filter Bar */}
      {showFilter && (
        <div className="animate-slide-down bg-white dark:bg-gray-800 rounded-xl p-3 shadow-sm border border-gray-50 dark:border-gray-700 mb-3 space-y-2">
          <div className="flex gap-2">
            {(['all', 'expense', 'income'] as const).map((t) => (
              <button
                key={t}
                onClick={() => setFilterType(t)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
                  filterType === t
                    ? t === 'all' ? 'bg-gray-800 dark:bg-gray-600 text-white'
                      : t === 'expense' ? 'bg-expense/10 text-expense'
                      : 'bg-income/10 text-income'
                    : 'bg-gray-50 dark:bg-gray-700 text-gray-400'
                }`}
              >
                {t === 'all' ? '全部' : t === 'expense' ? '支出' : '收入'}
              </button>
            ))}
          </div>
          <div className="flex gap-2 flex-wrap">
            <button
              onClick={() => setFilterAccount('all')}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${filterAccount === 'all' ? 'bg-primary text-white' : 'bg-gray-50 dark:bg-gray-700 text-gray-400'}`}
            >全部账户</button>
            {accounts.map((a) => (
              <button
                key={a.id}
                onClick={() => setFilterAccount(a.id)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${filterAccount === a.id ? 'bg-primary text-white' : 'bg-gray-50 dark:bg-gray-700 text-gray-400'}`}
              >{a.name}</button>
            ))}
          </div>
        </div>
      )}

      {/* List */}
      <div className="space-y-4">
        {grouped.map(([date, items]) => (
          <div key={date}>
            <p className="text-xs font-medium text-gray-400 mb-2">{formatDate(date, 'M月d日 EEEE')}</p>
            <div className="space-y-1">
              {items.map((tx) => {
                const cat = getCategoryById(tx.categoryId)
                return (
                  <div
                    key={tx.id}
                    onClick={() => navigate(`/transactions/${tx.id}`)}
                    className="bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700 flex items-center justify-between cursor-pointer active:scale-[0.98] transition-transform"
                  >
                    <div className="flex items-center gap-3">
                      <div className="w-9 h-9 rounded-full flex items-center justify-center text-sm" style={{ backgroundColor: (cat?.color || '#6b7280') + '15' }}>
                        {tx.type === 'expense' ? '💸' : '💰'}
                      </div>
                      <div>
                        <p className="text-sm font-medium text-gray-700 dark:text-gray-200">
                          {cat?.name || '未分类'}
                          {tx.merchant ? ` · ${tx.merchant}` : ''}
                        </p>
                        <p className="text-xs text-gray-400">{tx.note || tx.merchant || '无备注'}</p>
                      </div>
                    </div>
                    <p className={`text-sm font-semibold ${tx.type === 'expense' ? 'text-expense' : 'text-income'}`}>
                      {tx.type === 'expense' ? '-' : '+'}¥{formatAmount(tx.amount)}
                    </p>
                  </div>
                )
              })}
            </div>
          </div>
        ))}
        {grouped.length === 0 && (
          <div className="text-center py-16">
            <p className="text-4xl mb-3">📭</p>
            <p className="text-sm text-gray-400">没有找到匹配的记录</p>
          </div>
        )}
      </div>

      <div className="h-4" />
    </div>
  )
}
