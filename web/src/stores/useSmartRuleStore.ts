import { create } from 'zustand'
import { api } from '../api/client'
import type { SmartRule } from '../types'

interface SmartRuleState {
  rules: SmartRule[]
  loading: boolean
  fetchRules: () => Promise<void>
  addRule: (data: Omit<SmartRule, 'id' | 'hitCount' | 'lastHitAt' | 'createdAt' | 'updatedAt'>) => Promise<void>
  updateRule: (id: string | number, data: Partial<SmartRule>) => Promise<void>
  deleteRule: (id: string | number) => Promise<void>
  toggleRule: (id: string | number) => Promise<void>
}

export const useSmartRuleStore = create<SmartRuleState>((set, get) => ({
  rules: [],
  loading: false,

  fetchRules: async () => {
    try {
      const data = await api.get<{ rules: any[] }>('/smart-rules')
      set({ rules: data.rules.map(normalizeRule) })
    } catch (err) {
      console.error('Failed to fetch rules:', err)
    }
  },

  addRule: async (data) => {
    const res = await api.post<{ rule: any }>('/smart-rules', {
      name: data.name,
      enabled: data.enabled,
      priority: data.priority,
      conditions: data.conditions,
      actions: data.actions,
    })
    set((s) => ({ rules: [...s.rules, normalizeRule(res.rule)] }))
  },

  updateRule: async (id, data) => {
    const res = await api.put<{ rule: any }>(`/smart-rules/${id}`, {
      name: data.name,
      enabled: data.enabled,
      priority: data.priority,
      conditions: data.conditions,
      actions: data.actions,
    })
    const updated = normalizeRule(res.rule)
    set((s) => ({ rules: s.rules.map((r) => (String(r.id) === String(id) ? updated : r)) }))
  },

  deleteRule: async (id) => {
    await api.delete(`/smart-rules/${id}`)
    set((s) => ({ rules: s.rules.filter((r) => String(r.id) !== String(id)) }))
  },

  toggleRule: async (id) => {
    const rule = get().rules.find((r) => String(r.id) === String(id))
    if (!rule) return
    const res = await api.put<{ rule: any }>(`/smart-rules/${id}`, { enabled: !rule.enabled })
    const updated = normalizeRule(res.rule)
    set((s) => ({ rules: s.rules.map((r) => (String(r.id) === String(id) ? updated : r)) }))
  },
}))

function normalizeRule(r: any): SmartRule {
  return {
    id: String(r.id),
    name: r.name,
    enabled: !!r.enabled,
    priority: r.priority,
    conditions: typeof r.conditions === 'string' ? JSON.parse(r.conditions) : r.conditions,
    actions: typeof r.actions === 'string' ? JSON.parse(r.actions) : r.actions,
    hitCount: r.hit_count || 0,
    lastHitAt: r.last_hit_at || undefined,
    createdAt: r.created_at,
    updatedAt: r.updated_at,
  }
}
