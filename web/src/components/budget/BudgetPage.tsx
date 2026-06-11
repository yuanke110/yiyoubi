import { useState, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { useBudgetStore } from '../../stores/useBudgetStore'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import {
  SlidersHorizontal, Plus, X, Trash2, Check, AlertTriangle, Calendar, ChevronLeft, ChevronRight, PiggyBank
} from 'lucide-react'
import { formatAmount } from '../../utils/format'
import type { Budget } from '../../types'

type PeriodFilter = 'monthly' | 'weekly' | 'yearly'
type ModalMode = 'add' | 'edit'

const periodLabels: Record<PeriodFilter, string> = { monthly: '月', weekly: '周', yearly: '年' }

export default function BudgetPage() {
  const navigate = useNavigate()
  const { budgets, addBudget, updateBudget, deleteBudget } = useBudgetStore()
  const { transactions } = useTransactionStore()
  const categories = useCategoryStore((s) => s.categories)

  const [periodFilter, setPeriodFilter] = useState<PeriodFilter>('monthly')
  const [currentMonth, setCurrentMonth] = useState(() => {
    const now = new Date()
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
  })
  const [showModal, setShowModal] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [deleteConfirm, setDeleteConfirm] = useState<string | null>(null)

  // Modal form state
  const [formType, setFormType] = useState<'total' | 'category'>('total')
  const [formCategoryId, setFormCategoryId] = useState('')
  const [formAmount, setFormAmount] = useState('')
  const [formPeriod, setFormPeriod] = useState<PeriodFilter>('monthly')
  const [formAlerts, setFormAlerts] = useState(true)

  // Calculate spending for the current month
  const monthSpending = useMemo(() => {
    const total = transactions
      .filter((tx) => tx.date.startsWith(currentMonth) && tx.type === 'expense')
      .reduce((s, tx) => s + tx.amount, 0)

    const byCategory: Record<string, number> = {}
    transactions
      .filter((tx) => tx.date.startsWith(currentMonth) && tx.type === 'expense')
      .forEach((tx) => {
        byCategory[tx.categoryId] = (byCategory[tx.categoryId] || 0) + tx.amount
      })

    return { total, byCategory }
  }, [transactions, currentMonth])

  const filteredBudgets = budgets.filter((b) => b.period === periodFilter)

  const openAdd = () => {
    setEditingId(null); setFormType('total'); setFormCategoryId('')
    setFormAmount(''); setFormPeriod(periodFilter); setFormAlerts(true)
    setShowModal(true)
  }

  const openEdit = (b: Budget) => {
    setEditingId(b.id); setFormType(b.type); setFormCategoryId(b.categoryId || '')
    setFormAmount(String(b.amount)); setFormPeriod(b.period); setFormAlerts(b.alerts)
    setShowModal(true)
  }

  const handleSave = () => {
    if (!formAmount || parseFloat(formAmount) <= 0) return
    if (formType === 'category' && !formCategoryId) return

    const data = {
      type: formType as 'total' | 'category',
      categoryId: formType === 'category' ? formCategoryId : undefined,
      amount: parseFloat(formAmount),
      period: formPeriod,
      startDate: `${currentMonth}-01`,
      alerts: formAlerts,
    }

    if (editingId) {
      updateBudget(editingId, data)
    } else {
      addBudget(data)
    }
    setShowModal(false)
  }

  const handleDelete = (id: string) => {
    if (deleteConfirm === id) {
      deleteBudget(id)
      setDeleteConfirm(null)
    } else {
      setDeleteConfirm(id)
      setTimeout(() => setDeleteConfirm(null), 3000)
    }
  }

  const prevMonth = () => {
    const [y, m] = currentMonth.split('-').map(Number)
    const d = new Date(y, m - 2, 1)
    setCurrentMonth(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
  }

  const nextMonth = () => {
    const [y, m] = currentMonth.split('-').map(Number)
    const d = new Date(y, m, 1)
    setCurrentMonth(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
  }

  return (
    <div className="px-4 pt-4 pb-6">
      {/* Header */}
      <div className="flex items-center gap-3 mb-6">
        <button onClick={() => navigate(-1)} className="text-sm text-primary font-medium">← 返回</button>
        <h2 className="text-lg font-bold text-gray-800 dark:text-white">预算设置</h2>
      </div>

      {/* Period Tabs */}
      <div className="flex items-center gap-2 mb-4">
        {(['monthly', 'weekly', 'yearly'] as PeriodFilter[]).map((p) => (
          <button key={p} onClick={() => { setPeriodFilter(p); setDeleteConfirm(null) }}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${periodFilter === p ? 'bg-primary text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}>
            {p === 'monthly' ? '月度' : p === 'weekly' ? '周度' : '年度'}
          </button>
        ))}
      </div>

      {/* Month Navigation */}
      <div className="flex items-center justify-between bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700 mb-4">
        <button onClick={prevMonth} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><ChevronLeft className="w-5 h-5 text-gray-400" /></button>
        <div className="flex items-center gap-2">
          <Calendar className="w-4 h-5 text-primary" />
          <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{currentMonth}</span>
        </div>
        <button onClick={nextMonth} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><ChevronRight className="w-5 h-5 text-gray-400" /></button>
      </div>

      {/* Total Budget Overview */}
      <div className="bg-gradient-to-br from-rose-500 to-rose-600 rounded-2xl p-5 text-white shadow-lg shadow-rose-500/20 mb-4">
        <div className="flex items-center gap-2 mb-3">
          <PiggyBank className="w-5 h-5" />
          <span className="text-sm font-semibold">本月预算概览</span>
        </div>
        <div className="flex items-end gap-4">
          <div className="flex-1">
            <p className="text-xs text-white/70 mb-1">总支出</p>
            <p className="text-2xl font-bold">¥{formatAmount(monthSpending.total)}</p>
          </div>
          <div className="text-right">
            <p className="text-xs text-white/70 mb-1">总预算</p>
            <p className="text-2xl font-bold">
              ¥{formatAmount(
                filteredBudgets.filter((b) => b.type === 'total').reduce((s, b) => s + b.amount, 0)
              )}
            </p>
          </div>
        </div>
        {filteredBudgets.filter((b) => b.type === 'total').length > 0 && (
          <div className="mt-3 w-full bg-white/20 rounded-full h-2 overflow-hidden">
            <div
              className="h-full rounded-full bg-white transition-all duration-500"
              style={{
                width: `${Math.min(
                  (monthSpending.total /
                    filteredBudgets.filter((b) => b.type === 'total')
                      .reduce((s, b) => s + b.amount, 0)) * 100,
                  100
                )}%`,
              }}
            />
          </div>
        )}
      </div>

      {/* Budget List */}
      {filteredBudgets.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <SlidersHorizontal className="w-12 h-12 mb-3 opacity-50" />
          <p className="text-sm font-medium">暂无{periodLabels[periodFilter]}预算</p>
          <p className="text-xs mt-1">点击下方按钮添加预算</p>
        </div>
      ) : (
        <div className="space-y-2">
          {filteredBudgets.map((b) => {
            const spent = b.type === 'total' ? monthSpending.total : (monthSpending.byCategory[b.categoryId || ''] || 0)
            const progress = Math.min((spent / b.amount) * 100, 100)
            const isOver = spent > b.amount

            return (
              <div key={b.id} className={`bg-white dark:bg-gray-800 rounded-xl shadow-sm border overflow-hidden ${
                isOver ? 'border-expense/30' : 'border-gray-50 dark:border-gray-700'
              }`}>
                <div className="p-4">
                  <div className="flex items-center justify-between mb-2">
                    <div className="flex items-center gap-2 flex-1 min-w-0">
                      {b.type === 'total' ? (
                        <div className="w-8 h-8 rounded-lg bg-rose-100 dark:bg-rose-900/20 flex items-center justify-center">
                          <SlidersHorizontal className="w-4 h-4 text-rose-500" />
                        </div>
                      ) : (
                        <div className="w-8 h-8 rounded-lg flex items-center justify-center"
                          style={{ backgroundColor: (categories.find(c => c.id === b.categoryId)?.color || '#6b7280') + '20' }}>
                          <span className="text-xs font-bold" style={{ color: categories.find(c => c.id === b.categoryId)?.color || '#6b7280' }}>
                            {categories.find(c => c.id === b.categoryId)?.name?.charAt(0) || '?'}
                          </span>
                        </div>
                      )}
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-semibold text-gray-700 dark:text-gray-200 truncate">
                          {b.type === 'total' ? '总预算' : (categories.find(c => c.id === b.categoryId)?.name || '未知分类')}
                        </p>
                        <p className="text-[10px] text-gray-400">
                          已花 ¥{formatAmount(spent)} / ¥{formatAmount(b.amount)}
                          {isOver && <span className="text-expense ml-1 font-medium">超支 ¥{formatAmount(spent - b.amount)}</span>}
                        </p>
                      </div>
                      {isOver && <AlertTriangle className="w-5 h-5 text-expense flex-shrink-0" />}
                    </div>
                  </div>

                  <div className="w-full bg-gray-100 dark:bg-gray-700 rounded-full h-2.5 overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all duration-500 ${
                        isOver ? 'bg-expense' : progress > 80 ? 'bg-amber-400' : 'bg-primary'
                      }`}
                      style={{ width: `${Math.min(progress, 100)}%` }}
                    />
                  </div>

                  <div className="flex items-center justify-between mt-3 pt-3 border-t border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2">
                      {!b.alerts && <span className="text-[10px] px-1.5 py-0.5 rounded-full bg-gray-100 dark:bg-gray-700 text-gray-400">不提醒</span>}
                      <span className="text-[10px] text-gray-400">{periodLabels[b.period]}预算</span>
                    </div>
                    <div className="flex gap-1.5">
                      <button onClick={() => openEdit(b)}
                        className="px-2.5 py-1 text-[10px] font-medium rounded-lg bg-gray-50 dark:bg-gray-700 text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-600 transition-colors">编辑</button>
                      <button onClick={() => handleDelete(b.id)}
                        className={`px-2.5 py-1 text-[10px] font-medium rounded-lg transition-colors ${
                          deleteConfirm === b.id ? 'bg-expense text-white' : 'bg-expense/5 text-expense hover:bg-expense/10'
                        }`}>
                        {deleteConfirm === b.id ? '确认删除' : <Trash2 className="w-3 h-3" />}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            )
          })}
        </div>
      )}

      {/* Add Button */}
      <button onClick={openAdd}
        className="w-full mt-4 h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all flex items-center justify-center gap-2">
        <Plus className="w-4 h-4" /> 添加预算
      </button>

      {/* Add/Edit Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowModal(false)}>
          <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between mb-5">
              <h3 className="text-base font-bold text-gray-800 dark:text-white">{editingId ? '编辑预算' : '添加预算'}</h3>
              <button onClick={() => setShowModal(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><X className="w-5 h-5 text-gray-400" /></button>
            </div>

            {/* Type */}
            <div className="mb-4">
              <label className="text-xs text-gray-400 mb-2 block">预算类型</label>
              <div className="flex gap-2">
                <button onClick={() => setFormType('total')}
                  className={`flex-1 py-2.5 rounded-xl text-xs font-semibold transition-all ${formType === 'total' ? 'bg-primary-bg ring-2 ring-primary text-primary' : 'bg-gray-50 dark:bg-gray-700 text-gray-400 border border-gray-100 dark:border-gray-600'}`}>总预算</button>
                <button onClick={() => setFormType('category')}
                  className={`flex-1 py-2.5 rounded-xl text-xs font-semibold transition-all ${formType === 'category' ? 'bg-primary-bg ring-2 ring-primary text-primary' : 'bg-gray-50 dark:bg-gray-700 text-gray-400 border border-gray-100 dark:border-gray-600'}`}>分类预算</button>
              </div>
            </div>

            {/* Category (only for category type) */}
            {formType === 'category' && (
              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">选择分类</label>
                <select value={formCategoryId} onChange={(e) => setFormCategoryId(e.target.value)}
                  className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                  <option value="">选择支出分类</option>
                  {categories.filter((c) => !c.parentId && c.type === 'expense' && c.isActive).map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
              </div>
            )}

            {/* Amount */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">预算金额</label>
              <div className="relative">
                <span className="absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">¥</span>
                <input type="number" value={formAmount} onChange={(e) => setFormAmount(e.target.value)}
                  placeholder="0.00" className="w-full h-10 pl-8 pr-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>
            </div>

            {/* Period */}
            <div className="mb-4">
              <label className="text-xs text-gray-400 mb-2 block">预算周期</label>
              <div className="flex gap-2">
                {(['monthly', 'weekly', 'yearly'] as PeriodFilter[]).map((p) => (
                  <button key={p} onClick={() => setFormPeriod(p)}
                    className={`flex-1 py-2 rounded-xl text-xs font-semibold transition-all ${formPeriod === p ? 'bg-primary-bg ring-2 ring-primary text-primary' : 'bg-gray-50 dark:bg-gray-700 text-gray-400 border border-gray-100 dark:border-gray-600'}`}>
                    {p === 'monthly' ? '月度' : p === 'weekly' ? '周度' : '年度'}
                  </button>
                ))}
              </div>
            </div>

            {/* Alerts toggle */}
            <label className="flex items-center gap-2 mb-5 cursor-pointer" onClick={() => setFormAlerts(!formAlerts)}>
              <div className={`relative w-10 h-6 rounded-full transition-colors ${formAlerts ? 'bg-primary' : 'bg-gray-300 dark:bg-gray-600'}`}>
                <div className={`absolute top-0.5 w-5 h-5 bg-white rounded-full shadow transition-transform ${formAlerts ? 'translate-x-[18px]' : 'translate-x-0.5'}`} />
              </div>
              <span className="text-sm text-gray-600 dark:text-gray-400">超支提醒</span>
            </label>

            <button onClick={handleSave}
              disabled={!formAmount || parseFloat(formAmount) <= 0 || (formType === 'category' && !formCategoryId)}
              className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                formAmount && parseFloat(formAmount) > 0 && (formType !== 'category' || formCategoryId)
                  ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
                  : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
              }`}>
              <Check className="w-4 h-4" /> {editingId ? '保存修改' : '添加预算'}
            </button>
          </div>
        </div>
      )}

      <div className="h-4" />
    </div>
  )
}
