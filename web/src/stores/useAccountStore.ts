import { create } from 'zustand'
import { api } from '../api/client'
import type { Account, AccountType } from '../types'

interface AccountState {
  accounts: Account[]
  loading: boolean
  fetchAccounts: () => Promise<void>
  addAccount: (data: { name: string; type: AccountType; institution?: string; lastFour?: string; initialBalance: number; currency?: string; isLiability?: boolean; includeInTotal?: boolean; icon?: string; color?: string }) => Promise<void>
  updateAccount: (id: string | number, data: Partial<Account>) => Promise<void>
  deleteAccount: (id: string | number) => Promise<void>
  getAccountById: (id: string) => Account | undefined
  getTotalAssets: () => number
  getTotalLiabilities: () => number
  getNetAssets: () => number
}

export const useAccountStore = create<AccountState>((set, get) => ({
  accounts: [],
  loading: false,

  fetchAccounts: async () => {
    try {
      const data = await api.get<{ accounts: any[] }>('/accounts')
      set({ accounts: data.accounts.map(normalizeAcc) })
    } catch (err) {
      console.error('Failed to fetch accounts:', err)
    }
  },

  addAccount: async (data) => {
    const res = await api.post<{ account: any }>('/accounts', {
      name: data.name,
      type: data.type,
      institution: data.institution,
      lastFour: data.lastFour,
      initialBalance: data.initialBalance,
      currency: data.currency || 'CNY',
      isLiability: data.isLiability || false,
      includeInTotal: data.includeInTotal !== false,
      icon: data.icon,
      color: data.color,
    })
    set((s) => ({ accounts: [...s.accounts, normalizeAcc(res.account)] }))
  },

  updateAccount: async (id, data) => {
    const res = await api.put<{ account: any }>(`/accounts/${id}`, {
      name: data.name,
      type: data.type,
      institution: data.institution,
      lastFour: data.lastFour,
      initialBalance: data.initialBalance,
      icon: data.icon,
      color: data.color,
      includeInTotal: data.includeInTotal,
    })
    const updated = normalizeAcc(res.account)
    set((s) => ({ accounts: s.accounts.map((a) => (String(a.id) === String(id) ? updated : a)) }))
  },

  deleteAccount: async (id) => {
    await api.delete(`/accounts/${id}`)
    set((s) => ({ accounts: s.accounts.filter((a) => String(a.id) !== String(id)) }))
  },

  getAccountById: (id) =>
    get().accounts.find((a) => String(a.id) === String(id)),

  getTotalAssets: () =>
    get().accounts
      .filter((a) => a.includeInTotal && !a.isLiability)
      .reduce((sum, a) => sum + a.currentBalance, 0),

  getTotalLiabilities: () =>
    get().accounts
      .filter((a) => a.isLiability)
      .reduce((sum, a) => sum + Math.abs(a.currentBalance), 0),

  getNetAssets: () => {
    const state = get()
    return state.getTotalAssets() - state.getTotalLiabilities()
  },
}))

function normalizeAcc(a: any): Account {
  return {
    id: a.id,
    name: a.name,
    type: a.type,
    institution: a.institution || undefined,
    lastFour: a.last_four || undefined,
    currency: a.currency || 'CNY',
    initialBalance: a.initial_balance,
    currentBalance: a.current_balance,
    isLiability: !!a.is_liability,
    includeInTotal: a.include_in_total === 1 || a.include_in_total === true,
    icon: a.icon || 'Wallet',
    color: a.color || '#3b82f6',
    sortOrder: a.sort_order,
    createdAt: a.created_at,
    updatedAt: a.updated_at,
  }
}
