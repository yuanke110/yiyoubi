import { create } from 'zustand'
import { api } from '../api/client'
import type { Budget } from '../types'

interface BudgetState {
  budgets: Budget[]
  loading: boolean
  fetchBudgets: () => Promise<void>
  addBudget: (data: Omit<Budget, 'id'>) => Promise<void>
  updateBudget: (id: string | number, data: Partial<Budget>) => Promise<void>
  deleteBudget: (id: string | number) => Promise<void>
}

export const useBudgetStore = create<BudgetState>((set) => ({
  budgets: [],
  loading: false,

  fetchBudgets: async () => {
    try {
      const data = await api.get<{ budgets: any[] }>('/budgets')
      set({ budgets: data.budgets.map(normalizeBudget) })
    } catch (err) {
      console.error('Failed to fetch budgets:', err)
    }
  },

  addBudget: async (data) => {
    const res = await api.post<{ budget: any }>('/budgets', {
      type: data.type,
      categoryId: data.categoryId ? Number(data.categoryId) : undefined,
      amount: data.amount,
      period: data.period,
      startDate: data.startDate,
      alerts: data.alerts,
    })
    set((s) => ({ budgets: [...s.budgets, normalizeBudget(res.budget)] }))
  },

  updateBudget: async (id, data) => {
    const res = await api.put<{ budget: any }>(`/budgets/${id}`, {
      type: data.type,
      categoryId: data.categoryId ? Number(data.categoryId) : undefined,
      amount: data.amount,
      period: data.period,
      startDate: data.startDate,
      alerts: data.alerts,
    })
    const updated = normalizeBudget(res.budget)
    set((s) => ({ budgets: s.budgets.map((b) => (String(b.id) === String(id) ? updated : b)) }))
  },

  deleteBudget: async (id) => {
    await api.delete(`/budgets/${id}`)
    set((s) => ({ budgets: s.budgets.filter((b) => String(b.id) !== String(id)) }))
  },
}))

function normalizeBudget(b: any): Budget {
  return {
    id: String(b.id),
    type: b.type,
    categoryId: b.category_id ? String(b.category_id) : undefined,
    amount: b.amount,
    period: b.period,
    startDate: b.start_date,
    alerts: !!b.alerts,
  }
}
