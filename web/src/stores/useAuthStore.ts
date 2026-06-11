import { create } from 'zustand'
import { api } from '../api/client'

interface UserProfile {
  id: number
  email: string
  nickname: string
  avatar?: string
}

interface AuthState {
  isLoggedIn: boolean
  user: UserProfile | null
  loading: boolean
  login: (email: string, password: string) => Promise<boolean>
  register: (email: string, password: string, nickname: string) => Promise<boolean>
  logout: () => void
  checkAuth: () => Promise<void>
}

export const useAuthStore = create<AuthState>((set) => ({
  isLoggedIn: !!localStorage.getItem('auth_token'),
  user: localStorage.getItem('auth_user')
    ? JSON.parse(localStorage.getItem('auth_user')!)
    : null,
  loading: false,

  login: async (email, password) => {
    try {
      const data = await api.post<{ token: string; user: UserProfile }>('/auth/login', { email, password })
      localStorage.setItem('auth_token', data.token)
      localStorage.setItem('auth_user', JSON.stringify(data.user))
      set({ isLoggedIn: true, user: data.user })
      return true
    } catch (err: any) {
      throw new Error(err?.message || '登录失败')
    }
  },

  register: async (email, password, nickname) => {
    try {
      const data = await api.post<{ token: string; user: UserProfile }>('/auth/register', { email, password, nickname })
      localStorage.setItem('auth_token', data.token)
      localStorage.setItem('auth_user', JSON.stringify(data.user))
      set({ isLoggedIn: true, user: data.user })
      return true
    } catch (err: any) {
      throw new Error(err?.message || '注册失败')
    }
  },

  logout: () => {
    localStorage.removeItem('auth_token')
    localStorage.removeItem('auth_user')
    set({ isLoggedIn: false, user: null })
  },

  checkAuth: async () => {
    const token = localStorage.getItem('auth_token')
    if (!token) {
      set({ isLoggedIn: false, user: null })
      return
    }
    try {
      const data = await api.get<{ user: UserProfile }>('/auth/profile')
      set({ isLoggedIn: true, user: data.user })
    } catch {
      localStorage.removeItem('auth_token')
      localStorage.removeItem('auth_user')
      set({ isLoggedIn: false, user: null })
    }
  },
}))
