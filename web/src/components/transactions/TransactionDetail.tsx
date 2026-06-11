import { useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { ArrowLeft, Edit3, Trash2, Calendar, MapPin, Tag, FileText, Check, X } from 'lucide-react'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useAccountStore } from '../../stores/useAccountStore'
import { formatAmount, formatDate, formatTime, getToday } from '../../utils/format'
import type { TransactionType } from '../../types'

export default function TransactionDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { transactions, updateTransaction, deleteTransaction } = useTransactionStore()
  const { getCategoryById, getParentCategories } = useCategoryStore()
  const { accounts } = useAccountStore()

  // ── Edit Modal State ──
  const [showEdit, setShowEdit] = useState(false)
  const [editAmount, setEditAmount] = useState('')
  const [editType, setEditType] = useState<TransactionType>('expense')
  const [editCategoryId, setEditCategoryId] = useState('')
  const [editAccountId, setEditAccountId] = useState('')
  const [editDate, setEditDate] = useState(getToday())
  const [editNote, setEditNote] = useState('')
  const [editMerchant, setEditMerchant] = useState('')

  const tx = transactions.find((t) => t.id === id)
  if (!tx) {
    return (
      <div className="px-4 pt-4">
        <button onClick={() => navigate(-1)} className="flex items-center gap-1 text-sm text-primary font-medium mb-4">
          <ArrowLeft className="w-4 h-4" /> 返回
        </button>
        <div className="text-center py-16">
          <p className="text-4xl mb-3">🔍</p>
          <p className="text-sm text-gray-400">账单不存在或已被删除</p>
        </div>
      </div>
    )
  }

  const category = getCategoryById(tx.categoryId)
  const account = accounts.find((a) => a.id === tx.accountId)

  const openEdit = () => {
    setEditAmount(String(tx.amount))
    setEditType(tx.type)
    setEditCategoryId(tx.categoryId)
    setEditAccountId(tx.accountId)
    setEditDate(tx.date)
    setEditNote(tx.note || '')
    setEditMerchant(tx.merchant || '')
    setShowEdit(true)
  }

  const handleSaveEdit = async () => {
    if (!editAmount || parseFloat(editAmount) <= 0 || !editCategoryId || !editAccountId) return
    await updateTransaction(tx.id, {
      amount: parseFloat(editAmount),
      type: editType,
      categoryId: editCategoryId,
      accountId: editAccountId,
      date: editDate,
      note: editNote || undefined,
      merchant: editMerchant || undefined,
    })
    setShowEdit(false)
  }

  const handleDelete = () => {
    if (window.confirm('确定要删除这笔账单吗？')) {
      deleteTransaction(tx.id)
      navigate('/')
    }
  }

  return (
    <div className="px-4 pt-4">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <button onClick={() => navigate(-1)} className="p-1 -ml-1"><ArrowLeft className="w-5 h-5 text-gray-400" /></button>
        <div className="flex gap-2">
          <button onClick={openEdit} className="p-2 text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-800 rounded-lg"><Edit3 className="w-4 h-4" /></button>
          <button onClick={handleDelete} className="p-2 text-expense hover:bg-expense/10 rounded-lg"><Trash2 className="w-4 h-4" /></button>
        </div>
      </div>

      {/* Amount Card */}
      <div className="bg-white dark:bg-gray-800 rounded-2xl p-6 shadow-sm border border-gray-50 dark:border-gray-700 text-center mb-4">
        <div className={`inline-flex px-3 py-1 rounded-full text-xs font-semibold mb-3 ${tx.type === 'expense' ? 'bg-expense/10 text-expense' : 'bg-income/10 text-income'}`}>
          {tx.type === 'expense' ? '支出' : '收入'}
        </div>
        <p className={`text-4xl font-bold ${tx.type === 'expense' ? 'text-expense' : 'text-income'}`}>
          {tx.type === 'expense' ? '-' : '+'}¥{formatAmount(tx.amount)}
        </p>
        {tx.note && <p className="text-sm text-gray-500 mt-2">{tx.note}</p>}
      </div>

      {/* Details */}
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 divide-y divide-gray-50 dark:divide-gray-700">
        {category && (
          <div className="flex items-center justify-between px-4 py-3.5">
            <span className="text-sm text-gray-400">分类</span>
            <span className="text-sm font-medium text-gray-700 dark:text-gray-200 flex items-center gap-1.5">
              <span className="w-2.5 h-2.5 rounded-full inline-block" style={{ backgroundColor: category.color }} />
              {category.name}
            </span>
          </div>
        )}
        <div className="flex items-center justify-between px-4 py-3.5">
          <span className="text-sm text-gray-400 flex items-center gap-1.5"><Calendar className="w-3.5 h-3.5" /> 日期</span>
          <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{formatDate(tx.date, 'yyyy年M月d日')} {tx.createdAt ? formatTime(tx.createdAt) : ''}</span>
        </div>
        {account && (
          <div className="flex items-center justify-between px-4 py-3.5">
            <span className="text-sm text-gray-400">账户</span>
            <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{account.name}</span>
          </div>
        )}
        {tx.merchant && (
          <div className="flex items-center justify-between px-4 py-3.5">
            <span className="text-sm text-gray-400 flex items-center gap-1.5"><MapPin className="w-3.5 h-3.5" /> 商家</span>
            <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{tx.merchant}</span>
          </div>
        )}
        {tx.tags && tx.tags.length > 0 && (
          <div className="flex items-center justify-between px-4 py-3.5">
            <span className="text-sm text-gray-400 flex items-center gap-1.5"><Tag className="w-3.5 h-3.5" /> 标签</span>
            <div className="flex gap-1">
              {tx.tags.map((tag) => (
                <span key={tag} className="px-2 py-0.5 bg-gray-100 dark:bg-gray-700 rounded text-xs text-gray-500">{tag}</span>
              ))}
            </div>
          </div>
        )}
      </div>

      <div className="flex justify-center mt-8">
        <button
          onClick={handleDelete}
          className="px-8 py-2.5 rounded-xl border border-expense/30 text-expense text-sm font-medium hover:bg-expense/5 transition-colors"
        >
          删除此账单
        </button>
      </div>

      {/* ── Edit Modal ── */}
      {showEdit && (
        <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowEdit(false)}>
          <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between mb-5">
              <h3 className="text-base font-bold text-gray-800 dark:text-white">编辑账单</h3>
              <button onClick={() => setShowEdit(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg">
                <X className="w-5 h-5 text-gray-400" />
              </button>
            </div>

            {/* Type Toggle */}
            <div className="flex gap-2 mb-3">
              <button onClick={() => setEditType('expense')}
                className={`flex-1 py-2.5 rounded-xl text-xs font-semibold transition-all ${editType === 'expense' ? 'bg-expense text-white shadow-sm' : 'bg-gray-50 dark:bg-gray-700 text-gray-400'}`}>支出</button>
              <button onClick={() => setEditType('income')}
                className={`flex-1 py-2.5 rounded-xl text-xs font-semibold transition-all ${editType === 'income' ? 'bg-income text-white shadow-sm' : 'bg-gray-50 dark:bg-gray-700 text-gray-400'}`}>收入</button>
            </div>

            {/* Amount */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">金额</label>
              <div className="relative">
                <span className="absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">¥</span>
                <input type="number" value={editAmount} onChange={(e) => setEditAmount(e.target.value)}
                  placeholder="0.00" className="w-full h-10 pl-8 pr-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>
            </div>

            {/* Category */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">分类</label>
              <select value={editCategoryId} onChange={(e) => setEditCategoryId(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                <option value="">选择分类</option>
                {getParentCategories(editType).map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>

            {/* Account */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">账户</label>
              <select value={editAccountId} onChange={(e) => setEditAccountId(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                <option value="">选择账户</option>
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>{a.name}</option>
                ))}
              </select>
            </div>

            {/* Date */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">日期</label>
              <input type="date" value={editDate} onChange={(e) => setEditDate(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30" />
            </div>

            {/* Note */}
            <div className="mb-3">
              <label className="text-xs text-gray-400 mb-1 block">备注</label>
              <input type="text" value={editNote} onChange={(e) => setEditNote(e.target.value)}
                placeholder="备注" className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
            </div>

            {/* Merchant */}
            {editType === 'expense' && (
              <div className="mb-4">
                <label className="text-xs text-gray-400 mb-1 block">商家</label>
                <input type="text" value={editMerchant} onChange={(e) => setEditMerchant(e.target.value)}
                  placeholder="消费场所" className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>
            )}

            <button onClick={handleSaveEdit}
              disabled={!editAmount || parseFloat(editAmount) <= 0 || !editCategoryId || !editAccountId}
              className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                editAmount && parseFloat(editAmount) > 0 && editCategoryId && editAccountId
                  ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
                  : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
              }`}>
              <Check className="w-4 h-4" /> 保存修改
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
