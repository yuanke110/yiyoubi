import { create } from 'zustand'
import { api } from '../api/client'
import type { Category } from '../types'

interface CategoryState {
  categories: Category[]
  loading: boolean
  fetchCategories: () => Promise<void>
  addCategory: (cat: Omit<Category, 'id'>) => Promise<void>
  updateCategory: (id: string | number, data: Partial<Category>) => Promise<void>
  deleteCategory: (id: string | number) => Promise<void>
  getCategoryById: (id: string) => Category | undefined
  getParentCategories: (type: 'expense' | 'income') => Category[]
  getSubcategories: (parentId: string) => Category[]
  getCategoriesByType: (type: 'expense' | 'income') => Category[]
}

export const useCategoryStore = create<CategoryState>((set, get) => ({
  categories: [],
  loading: false,

  fetchCategories: async () => {
    try {
      const data = await api.get<{ categories: any[] }>('/categories')
      set({ categories: data.categories.map(normalizeCat) })
    } catch (err) {
      console.error('Failed to fetch categories:', err)
    }
  },

  addCategory: async (cat) => {
    const data = await api.post<{ category: any }>('/categories', {
      name: cat.name,
      type: cat.type,
      icon: cat.icon,
      color: cat.color,
      parentId: cat.parentId ? Number(cat.parentId) : undefined,
    })
    set((s) => ({ categories: [...s.categories, normalizeCat(data.category)] }))
  },

  updateCategory: async (id, data) => {
    const res = await api.put<{ category: any }>(`/categories/${id}`, {
      name: data.name,
      icon: data.icon,
      color: data.color,
      type: data.type,
      parentId: data.parentId ? Number(data.parentId) : undefined,
      isActive: data.isActive,
    })
    const updated = normalizeCat(res.category)
    set((s) => ({ categories: s.categories.map((c) => (String(c.id) === String(id) ? updated : c)) }))
  },

  deleteCategory: async (id) => {
    await api.delete(`/categories/${id}`)
    set((s) => ({ categories: s.categories.filter((c) => String(c.id) !== String(id)) }))
  },

  getCategoryById: (id) =>
    get().categories.find((c) => c.id === id || String(c.id) === id),

  getParentCategories: (type) =>
    get().categories.filter((c) => !c.parentId && c.type === type && c.isActive),

  getSubcategories: (parentId) =>
    get().categories.filter((c) => c.parentId === parentId && c.isActive),

  getCategoriesByType: (type) =>
    get().categories.filter((c) => (c.type === type || c.type === 'both') && c.isActive),
}))

function normalizeCat(c: any): Category {
  return {
    id: c.id,
    name: c.name,
    icon: c.icon || 'ellipsis',
    color: c.color || '#6b7280',
    type: c.type,
    parentId: c.parent_id ? String(c.parent_id) : undefined,
    order: c.sort_order,
    isPreset: !!c.is_preset,
    isActive: c.is_active === 1 || c.is_active === true,
  }
}
