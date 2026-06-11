import { create } from 'zustand'
import { api } from '../api/client'
import type { Transaction, TransactionType } from '../types'
import type { RuleMatch } from '../utils/smartRuleEngine'
import { useAccountStore } from './useAccountStore'

interface TransactionState {
  transactions: Transaction[]
  loading: boolean
  total: number
  fetchTransactions: (params?: { startDate?: string; endDate?: string; type?: string; categoryId?: number; page?: number }) => Promise<void>
  addTransaction: (tx: Omit<Transaction, 'id' | 'createdAt' | 'updatedAt'>) => Promise<{ transaction: Transaction; ruleMatches: RuleMatch[] }>
  updateTransaction: (id: string | number, tx: Partial<Transaction>) => Promise<void>
  deleteTransaction: (id: string | number) => Promise<void>
  getTodayTotal: (type: TransactionType) => number
  getMonthTotal: (type: TransactionType) => number
}

export const useTransactionStore = create<TransactionState>((set, get) => ({
  transactions: [],
  loading: false,
  total: 0,

  fetchTransactions: async (params) => {
    set({ loading: true })
    try {
      const query = new URLSearchParams()
      if (params?.startDate) query.set('startDate', params.startDate)
      if (params?.endDate) query.set('endDate', params.endDate)
      if (params?.type) query.set('type', params.type)
      if (params?.categoryId) query.set('categoryId', String(params.categoryId))
      if (params?.page) query.set('page', String(params.page))
      const qs = query.toString()
      const data = await api.get<{ transactions: any[]; total: number }>(`/transactions${qs ? `?${qs}` : ''}`)
      set({
        transactions: data.transactions.map(normalizeTx),
        total: data.total,
        loading: false,
      })
    } catch {
      set({ loading: false })
    }
  },

  addTransaction: async (tx) => {
    const data = await api.post<{ transaction: any; ruleMatches?: any[] }>('/transactions', {
      amount: tx.amount,
      type: tx.type,
      categoryId: tx.categoryId ? Number(tx.categoryId) : undefined,
      accountId: tx.accountId ? Number(tx.accountId) : undefined,
      date: tx.date,
      note: tx.note,
      merchant: tx.merchant,
      tags: tx.tags,
    })
    const normalized = normalizeTx(data.transaction)
    set((s) => ({ transactions: [normalized, ...s.transactions] }))
    // Refresh account balances
    useAccountStore.getState().fetchAccounts()
    return { transaction: normalized, ruleMatches: data.ruleMatches || [] }
  },

  updateTransaction: async (id, tx) => {
    const data = await api.put<{ transaction: any }>(`/transactions/${id}`, {
      amount: tx.amount,
      type: tx.type,
      categoryId: tx.categoryId ? Number(tx.categoryId) : undefined,
      accountId: tx.accountId ? Number(tx.accountId) : undefined,
      date: tx.date,
      note: tx.note,
      merchant: tx.merchant,
    })
    const normalized = normalizeTx(data.transaction)
    set((s) => ({
      transactions: s.transactions.map((t) => (String(t.id) === String(id) ? normalized : t)),
    }))
    // Refresh account balances
    useAccountStore.getState().fetchAccounts()
  },

  deleteTransaction: async (id) => {
    await api.delete(`/transactions/${id}`)
    set((s) => ({ transactions: s.transactions.filter((t) => String(t.id) !== String(id)) }))
    // Refresh account balances
    useAccountStore.getState().fetchAccounts()
  },

  getTodayTotal: (type) => {
    const today = new Date().toISOString().slice(0, 10)
    return get()
      .transactions.filter((tx) => tx.date === today && tx.type === type)
      .reduce((sum, tx) => sum + tx.amount, 0)
  },

  getMonthTotal: (type) => {
    const month = new Date().toISOString().slice(0, 7)
    return get()
      .transactions.filter((tx) => tx.date.startsWith(month) && tx.type === type)
      .reduce((sum, tx) => sum + tx.amount, 0)
  },
}))

function normalizeTx(t: any): Transaction {
  return {
    id: String(t.id),
    amount: t.amount,
    type: t.type,
    categoryId: String(t.category_id),
    subcategoryId: t.subcategory_id ? String(t.subcategory_id) : undefined,
    accountId: String(t.account_id),
    date: t.date,
    note: t.note || undefined,
    merchant: t.merchant || undefined,
    tags: typeof t.tags === 'string' ? JSON.parse(t.tags) : (t.tags || []),
    createdAt: t.created_at,
    updatedAt: t.updated_at,
  }
}
