import { create } from 'zustand'
import { api } from '../api/client'
import type { SavingsGoal } from '../types'

interface SavingsState {
  goals: SavingsGoal[]
  loading: boolean
  fetchGoals: () => Promise<void>
  addGoal: (data: Omit<SavingsGoal, 'id'>) => Promise<void>
  updateGoal: (id: string | number, data: Partial<SavingsGoal>) => Promise<void>
  deleteGoal: (id: string | number) => Promise<void>
}

export const useSavingsStore = create<SavingsState>((set) => ({
  goals: [],
  loading: false,

  fetchGoals: async () => {
    try {
      const data = await api.get<{ goals: any[] }>('/savings-goals')
      set({ goals: data.goals.map(normalizeGoal) })
    } catch (err) {
      console.error('Failed to fetch goals:', err)
    }
  },

  addGoal: async (data) => {
    const res = await api.post<{ goal: any }>('/savings-goals', {
      name: data.name,
      targetAmount: data.targetAmount,
      currentAmount: data.currentAmount || 0,
      icon: data.icon,
      color: data.color,
      deadline: data.deadline,
    })
    set((s) => ({ goals: [...s.goals, normalizeGoal(res.goal)] }))
  },

  updateGoal: async (id, data) => {
    const res = await api.put<{ goal: any }>(`/savings-goals/${id}`, {
      name: data.name,
      targetAmount: data.targetAmount,
      currentAmount: data.currentAmount,
      icon: data.icon,
      color: data.color,
      deadline: data.deadline,
    })
    const updated = normalizeGoal(res.goal)
    set((s) => ({ goals: s.goals.map((g) => (String(g.id) === String(id) ? updated : g)) }))
  },

  deleteGoal: async (id) => {
    await api.delete(`/savings-goals/${id}`)
    set((s) => ({ goals: s.goals.filter((g) => String(g.id) !== String(id)) }))
  },
}))

function normalizeGoal(g: any): SavingsGoal {
  return {
    id: String(g.id),
    name: g.name,
    targetAmount: g.target_amount,
    currentAmount: g.current_amount,
    currency: g.currency || 'CNY',
    icon: g.icon || 'piggy-bank',
    color: g.color || '#06b6d4',
    deadline: g.deadline || undefined,
    linkedAccountId: g.linked_account_id ? String(g.linked_account_id) : undefined,
    status: g.status || 'active',
    autoSaveRule: typeof g.auto_save_rule === 'string' ? JSON.parse(g.auto_save_rule) : g.auto_save_rule,
    createdAt: g.created_at,
    updatedAt: g.updated_at,
    completedAt: g.completed_at || undefined,
  }
}
