import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Wallet, FolderTree, Target, SlidersHorizontal, Download, Upload,
  Moon, ChevronRight, PiggyBank, Brain, Plus, LogOut,
  CreditCard, Smartphone, Building2, Banknote, X, Check,
  Palette, Trash2, ChevronDown, Utensils, ShoppingBag, Car, Home,
  Film, HeartPulse, BookOpen, Zap, Coffee, CookingPot, CakeSlice,
  Train, Bus, Fuel, CupSoda, TrendingUp, Music, Gamepad2,
  Dumbbell, Shirt, Gem, Pen, MoreHorizontal, Gift, Briefcase,
  Plane, Camera, Headphones, Tv, Trophy, Globe, MapPin, Compass,
  Key, Lightbulb, Ticket, Pill, Leaf, Droplet, Wine, Beer, Bone,
  Pizza, Salad, Store, Tag, Building, Baby, Dog, Cat, Sparkles,
  Scissors, Crown, Receipt, Laptop, PawPrint
} from 'lucide-react'
import { useAccountStore } from '../../stores/useAccountStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useSavingsStore } from '../../stores/useSavingsStore'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useAuthStore } from '../../stores/useAuthStore'
import { formatAmount } from '../../utils/format'
import type { Account, AccountType, Category } from '../../types'

type Section = 'main' | 'accounts' | 'goals' | 'categories'

function generateId() {
  return 'acc-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6)
}

const accountTypeInfo: { value: AccountType; label: string; icon: string; desc: string }[] = [
  { value: 'cash', label: '现金', icon: '💰', desc: '实体现金' },
  { value: 'debit', label: '储蓄卡', icon: '💳', desc: '银行借记卡' },
  { value: 'credit', label: '信用卡', icon: '🏦', desc: '银行信用卡' },
  { value: 'ewallet', label: '电子钱包', icon: '📱', desc: '微信/支付宝等' },
  { value: 'virtual', label: '虚拟资产', icon: '🎫', desc: '储值卡/礼品卡' },
  { value: 'investment', label: '投资账户', icon: '📈', desc: '理财/基金' },
]

const colorOptions = [
  '#f472b6', '#fb7185', '#ef4444', '#f97316', '#f59e0b',
  '#a3e635', '#10b981', '#14b8a6', '#06b6d4', '#3b82f6',
  '#6366f1', '#8b5cf6', '#a855f7', '#6b7280',
]

const accountIcons: [string, React.ReactNode][] = [
  ['Wallet', <Wallet className="w-5 h-5" />],
  ['CreditCard', <CreditCard className="w-5 h-5" />],
  ['Smartphone', <Smartphone className="w-5 h-5" />],
  ['Building2', <Building2 className="w-5 h-5" />],
  ['Banknote', <Banknote className="w-5 h-5" />],
  ['PiggyBank', <PiggyBank className="w-5 h-5" />],
]

const catIconList: [string, React.ReactNode][] = [
  ['Utensils', <Utensils className="w-5 h-5" />],
  ['ShoppingBag', <ShoppingBag className="w-5 h-5" />],
  ['Car', <Car className="w-5 h-5" />],
  ['Home', <Home className="w-5 h-5" />],
  ['Film', <Film className="w-5 h-5" />],
  ['HeartPulse', <HeartPulse className="w-5 h-5" />],
  ['BookOpen', <BookOpen className="w-5 h-5" />],
  ['Zap', <Zap className="w-5 h-5" />],
  ['Coffee', <Coffee className="w-5 h-5" />],
  ['CookingPot', <CookingPot className="w-5 h-5" />],
  ['CakeSlice', <CakeSlice className="w-5 h-5" />],
  ['Pizza', <Pizza className="w-5 h-5" />],
  ['Salad', <Salad className="w-5 h-5" />],
  ['Bone', <Bone className="w-5 h-5" />],
  ['Wine', <Wine className="w-5 h-5" />],
  ['Beer', <Beer className="w-5 h-5" />],
  ['Droplet', <Droplet className="w-5 h-5" />],
  ['CupSoda', <CupSoda className="w-5 h-5" />],
  ['Train', <Train className="w-5 h-5" />],
  ['Bus', <Bus className="w-5 h-5" />],
  ['Fuel', <Fuel className="w-5 h-5" />],
  ['Plane', <Plane className="w-5 h-5" />],
  ['MapPin', <MapPin className="w-5 h-5" />],
  ['Compass', <Compass className="w-5 h-5" />],
  ['Smartphone', <Smartphone className="w-5 h-5" />],
  ['Laptop', <Laptop className="w-5 h-5" />],
  ['Tv', <Tv className="w-5 h-5" />],
  ['Camera', <Camera className="w-5 h-5" />],
  ['Headphones', <Headphones className="w-5 h-5" />],
  ['Gamepad2', <Gamepad2 className="w-5 h-5" />],
  ['Ticket', <Ticket className="w-5 h-5" />],
  ['Trophy', <Trophy className="w-5 h-5" />],
  ['Gift', <Gift className="w-5 h-5" />],
  ['Store', <Store className="w-5 h-5" />],
  ['Tag', <Tag className="w-5 h-5" />],
  ['Building', <Building className="w-5 h-5" />],
  ['Briefcase', <Briefcase className="w-5 h-5" />],
  ['TrendingUp', <TrendingUp className="w-5 h-5" />],
  ['Wallet', <Wallet className="w-5 h-5" />],
  ['Pill', <Pill className="w-5 h-5" />],
  ['Leaf', <Leaf className="w-5 h-5" />],
  ['Key', <Key className="w-5 h-5" />],
  ['Lightbulb', <Lightbulb className="w-5 h-5" />],
  ['Scissors', <Scissors className="w-5 h-5" />],
  ['Sparkles', <Sparkles className="w-5 h-5" />],
  ['Crown', <Crown className="w-5 h-5" />],
  ['Receipt', <Receipt className="w-5 h-5" />],
  ['Globe', <Globe className="w-5 h-5" />],
  ['Baby', <Baby className="w-5 h-5" />],
  ['Dog', <Dog className="w-5 h-5" />],
  ['Cat', <Cat className="w-5 h-5" />],
  ['PawPrint', <PawPrint className="w-5 h-5" />],
  ['Music', <Music className="w-5 h-5" />],
  ['Dumbbell', <Dumbbell className="w-5 h-5" />],
  ['Shirt', <Shirt className="w-5 h-5" />],
  ['Gem', <Gem className="w-5 h-5" />],
  ['Pen', <Pen className="w-5 h-5" />],
  ['Ellipsis', <MoreHorizontal className="w-5 h-5" />],
]

export default function ProfilePage() {
  const navigate = useNavigate()
  const [section, setSection] = useState<Section>('main')
  const { accounts, addAccount, updateAccount, deleteAccount, getTotalAssets, getTotalLiabilities, getNetAssets } = useAccountStore()
  const { goals, deleteGoal, updateGoal, addGoal } = useSavingsStore()
  const { transactions } = useTransactionStore()
  const { user, logout } = useAuthStore()

  // ── Account form state ──
  const [showAccountModal, setShowAccountModal] = useState(false)
  const [editingAccount, setEditingAccount] = useState<string | null>(null)
  const [accName, setAccName] = useState('')
  const [accType, setAccType] = useState<AccountType>('debit')
  const [accInstitution, setAccInstitution] = useState('')
  const [accLastFour, setAccLastFour] = useState('')
  const [accBalance, setAccBalance] = useState('')
  const [accColor, setAccColor] = useState('#3b82f6')
  const [accIcon, setAccIcon] = useState('Wallet')
  const [accIncludeTotal, setAccIncludeTotal] = useState(true)

  // ── Goal form state ──
  const [showGoalModal, setShowGoalModal] = useState(false)
  const [editingGoalId, setEditingGoalId] = useState<string | null>(null)
  const [goalName, setGoalName] = useState('')
  const [goalTarget, setGoalTarget] = useState('')
  const [goalCurrent, setGoalCurrent] = useState('')
  const [goalIcon, setGoalIcon] = useState('piggy-bank')
  const [goalColor, setGoalColor] = useState('#06b6d4')
  const [goalDeadline, setGoalDeadline] = useState('')

  const openAddAccount = () => {
    setEditingAccount(null)
    setAccName(''); setAccType('debit'); setAccInstitution('')
    setAccLastFour(''); setAccBalance(''); setAccColor('#3b82f6')
    setAccIcon('Wallet'); setAccIncludeTotal(true)
    setShowAccountModal(true)
  }

  const openEditAccount = (a: Account) => {
    setEditingAccount(a.id)
    setAccName(a.name); setAccType(a.type); setAccInstitution(a.institution || '')
    setAccLastFour(a.lastFour || ''); setAccBalance(String(a.initialBalance))
    setAccColor(a.color || '#3b82f6'); setAccIcon(a.icon || 'Wallet')
    setAccIncludeTotal(a.includeInTotal)
    setShowAccountModal(true)
  }

  const handleSaveAccount = () => {
    if (!accName.trim()) return
    const now = new Date().toISOString()
    const data = {
      name: accName.trim(),
      type: accType,
      institution: accInstitution.trim() || undefined,
      lastFour: accLastFour.trim() || undefined,
      currency: 'CNY' as const,
      initialBalance: parseFloat(accBalance) || 0,
      color: accColor,
      icon: accIcon,
      includeInTotal: accIncludeTotal,
    }
    if (editingAccount) {
      updateAccount(editingAccount, data)
    } else {
      addAccount({
        ...data,
        id: generateId(),
        currentBalance: parseFloat(accBalance) || 0,
        isLiability: accType === 'credit',
        sortOrder: accounts.length,
        createdAt: now,
        updatedAt: now,
      })
    }
    setShowAccountModal(false)
  }

  const handleDeleteAccount = (id: string, name: string) => {
    if (confirm(`确定要删除账户"${name}"吗？\n该账户下的账单将保留但解除关联。`)) {
      deleteAccount(id)
    }
  }

  // ── Category Management ──
  const { categories, addCategory, updateCategory, deleteCategory } = useCategoryStore()
  const [catType, setCatType] = useState<'expense' | 'income'>('expense')
  const [showCatModal, setShowCatModal] = useState(false)
  const [editingCatId, setEditingCatId] = useState<string | null>(null)
  const [catName, setCatName] = useState('')
  const [catIcon, setCatIcon] = useState('Ellipsis')
  const [catColor, setCatColor] = useState('#f59e0b')
  const [showHidden, setShowHidden] = useState(false)

  const parentCats = categories.filter((c) => !c.parentId && c.type === catType && c.isActive).sort((a, b) => a.order - b.order)
  const hiddenPresets = categories.filter((c) => !c.parentId && c.type === catType && c.isPreset && !c.isActive)

  const openAddCategory = () => {
    setEditingCatId(null); setCatName(''); setCatIcon('Ellipsis'); setCatColor('#f59e0b')
    setShowCatModal(true)
  }

  const openEditCategory = (cat: Category) => {
    setEditingCatId(cat.id); setCatName(cat.name); setCatIcon(cat.icon); setCatColor(cat.color)
    setShowCatModal(true)
  }

  const handleSaveCategory = () => {
    if (!catName.trim()) return
    if (editingCatId) {
      updateCategory(editingCatId, { name: catName.trim(), icon: catIcon, color: catColor })
    } else {
      addCategory({
        id: 'cat-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6),
        name: catName.trim(),
        icon: catIcon.toLowerCase(),
        color: catColor,
        type: catType,
        order: parentCats.length,
        isPreset: false,
        isActive: true,
      })
    }
    setShowCatModal(false)
  }

  const handleDeleteCategory = (cat: Category) => {
    if (cat.isPreset) {
      if (confirm(`确定要隐藏"${cat.name}"分类吗？可以在底部恢复`)) {
        updateCategory(cat.id, { isActive: false })
      }
    } else {
      if (confirm(`确定要删除"${cat.name}"分类吗？`)) {
        deleteCategory(cat.id)
      }
    }
  }

  // ── Goal handlers ──
  const openAddGoal = () => {
    setEditingGoalId(null)
    setGoalName(''); setGoalTarget(''); setGoalCurrent('')
    setGoalIcon('piggy-bank'); setGoalColor('#06b6d4'); setGoalDeadline('')
    setShowGoalModal(true)
  }

  const openEditGoal = (g: SavingsGoal) => {
    setEditingGoalId(g.id)
    setGoalName(g.name); setGoalTarget(String(g.targetAmount)); setGoalCurrent(String(g.currentAmount))
    setGoalIcon(g.icon); setGoalColor(g.color); setGoalDeadline(g.deadline || '')
    setShowGoalModal(true)
  }

  const handleSaveGoal = () => {
    if (!goalName.trim() || !goalTarget || parseFloat(goalTarget) <= 0) return
    const now = new Date().toISOString()
    if (editingGoalId) {
      updateGoal(editingGoalId, {
        name: goalName.trim(),
        targetAmount: parseFloat(goalTarget),
        currentAmount: parseFloat(goalCurrent) || 0,
        icon: goalIcon,
        color: goalColor,
        deadline: goalDeadline || undefined,
      })
    } else {
      addGoal({
        id: 'goal-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6),
        name: goalName.trim(),
        targetAmount: parseFloat(goalTarget),
        currentAmount: parseFloat(goalCurrent) || 0,
        currency: 'CNY',
        icon: goalIcon,
        color: goalColor,
        deadline: goalDeadline || undefined,
        status: 'active',
        createdAt: now,
        updatedAt: now,
      })
    }
    setShowGoalModal(false)
  }

  const handleDeleteGoal = (id: string, name: string) => {
    if (confirm(`确定要删除储蓄目标"${name}"吗？`)) {
      deleteGoal(id)
    }
  }

  // ── Dark Mode ──
  const [isDark, setIsDark] = useState(() => document.documentElement.classList.contains('dark'))

  const handleToggleTheme = () => {
    const next = !isDark
    setIsDark(next)
    if (next) {
      document.documentElement.classList.add('dark')
      localStorage.setItem('theme', 'dark')
    } else {
      document.documentElement.classList.remove('dark')
      localStorage.setItem('theme', 'light')
    }
  }

  // ── Export ──
  const handleExport = () => {
    if (transactions.length === 0) {
      alert('没有可导出的账单数据')
      return
    }
    // Build CSV
    const headers = ['日期', '类型', '金额', '分类', '账户', '商家', '备注', '标签']
    const rows = transactions.map((tx) => {
      const cat = categories.find((c) => c.id === tx.categoryId)
      const acct = accounts.find((a) => a.id === tx.accountId)
      return [
        tx.date,
        tx.type === 'expense' ? '支出' : '收入',
        tx.amount.toFixed(2),
        cat?.name || '未分类',
        acct?.name || '未知账户',
        tx.merchant || '',
        tx.note || '',
        (tx.tags || []).join(';'),
      ].map((v) => `"${v}"`).join(',')
    }).join('\n')

    const csv = '﻿' + headers.join(',') + '\n' + rows
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `账单导出_${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
  }

  // ── Account Management View ──
  if (section === 'accounts') {
    return (
      <div className="px-4 pt-4">
        <div className="flex items-center gap-3 mb-6">
          <button onClick={() => setSection('main')} className="text-sm text-primary font-medium">← 返回</button>
          <h2 className="text-lg font-bold text-gray-800 dark:text-white">账户管理</h2>
          <span className="text-xs text-gray-400 ml-auto">{accounts.length}个账户</span>
        </div>

        {/* Total Assets Card */}
        <div className="bg-gradient-to-br from-primary to-primary-dark rounded-2xl p-5 text-white shadow-lg shadow-primary/20 mb-4">
          <div className="grid grid-cols-3 gap-3 text-center">
            <div>
              <p className="text-xs text-white/70">总资产</p>
              <p className="text-lg font-bold mt-0.5">¥{formatAmount(getTotalAssets())}</p>
            </div>
            <div>
              <p className="text-xs text-white/70">负债</p>
              <p className="text-lg font-bold mt-0.5">¥{formatAmount(getTotalLiabilities())}</p>
            </div>
            <div>
              <p className="text-xs text-white/70">净资产</p>
              <p className="text-lg font-bold mt-0.5">¥{formatAmount(getNetAssets())}</p>
            </div>
          </div>
        </div>

        {/* Account List */}
        <div className="space-y-2">
          {accounts.map((account) => {
            const typeLabel = accountTypeInfo.find(t => t.value === account.type)?.label || account.type
            return (
              <div
                key={account.id}
                className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 overflow-hidden"
              >
                <div className="p-4">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-3 flex-1 min-w-0">
                      <div className="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0" style={{ backgroundColor: (account.color || '#3b82f6') + '18' }}>
                        {accountIcons.find(i => i[0] === (account.icon || 'Wallet'))?.[1] || <Wallet className="w-5 h-5" style={{ color: account.color }} />}
                      </div>
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2">
                          <p className="text-sm font-semibold text-gray-700 dark:text-gray-200 truncate">{account.name}</p>
                          <span className="text-[10px] px-1.5 py-0.5 rounded-full bg-gray-100 dark:bg-gray-700 text-gray-400 flex-shrink-0">{typeLabel}</span>
                          {account.isLiability && <span className="text-[10px] px-1.5 py-0.5 rounded-full bg-expense/10 text-expense flex-shrink-0">负债</span>}
                        </div>
                        <p className="text-xs text-gray-400 mt-0.5">
                          {account.institution || ''} {account.lastFour ? `(${account.lastFour})` : ''}
                          {!account.includeInTotal && ' · 不计入总资产'}
                        </p>
                      </div>
                    </div>
                    <div className="text-right flex-shrink-0 ml-2">
                      <p className={`text-sm font-bold ${account.currentBalance < 0 ? 'text-expense' : 'text-gray-800 dark:text-gray-100'}`}>
                        ¥{formatAmount(account.currentBalance)}
                      </p>
                    </div>
                  </div>
                  {/* Action buttons */}
                  <div className="flex gap-2 mt-3 pt-3 border-t border-gray-50 dark:border-gray-700">
                    <button
                      onClick={() => openEditAccount(account)}
                      className="flex-1 py-1.5 text-xs font-medium rounded-lg bg-gray-50 dark:bg-gray-700 text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-600 transition-colors"
                    >
                      编辑
                    </button>
                    <button
                      onClick={() => handleDeleteAccount(account.id, account.name)}
                      className="py-1.5 px-3 text-xs font-medium rounded-lg bg-expense/5 text-expense hover:bg-expense/10 transition-colors"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              </div>
            )
          })}
        </div>

        <button
          onClick={openAddAccount}
          className="w-full mt-4 h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all flex items-center justify-center gap-2"
        >
          <Plus className="w-4 h-4" /> 添加账户
        </button>

        {/* Add/Edit Account Modal */}
        {showAccountModal && (
          <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowAccountModal(false)}>
            <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
              <div className="flex items-center justify-between mb-5">
                <h3 className="text-base font-bold text-gray-800 dark:text-white">
                  {editingAccount ? '编辑账户' : '添加账户'}
                </h3>
                <button onClick={() => setShowAccountModal(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg">
                  <X className="w-5 h-5 text-gray-400" />
                </button>
              </div>

              {/* Account Type */}
              <div className="mb-4">
                <label className="text-xs text-gray-400 mb-2 block">账户类型</label>
                <div className="grid grid-cols-3 gap-2">
                  {accountTypeInfo.map((t) => (
                    <button
                      key={t.value}
                      onClick={() => setAccType(t.value)}
                      className={`py-2.5 px-2 rounded-xl text-center transition-all ${
                        accType === t.value
                          ? 'bg-primary-bg ring-2 ring-primary'
                          : 'bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600'
                      }`}
                    >
                      <span className="text-lg block">{t.icon}</span>
                      <span className={`text-[10px] font-medium block mt-0.5 ${accType === t.value ? 'text-primary' : 'text-gray-400'}`}>{t.label}</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Name */}
              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">账户名称</label>
                <input
                  type="text" value={accName}
                  onChange={(e) => setAccName(e.target.value)}
                  placeholder="如：工资卡、日常消费卡"
                  className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400"
                />
              </div>

              {/* Institution + LastFour */}
              <div className="flex gap-2 mb-3">
                <div className="flex-1">
                  <label className="text-xs text-gray-400 mb-1 block">所属机构</label>
                  <input type="text" value={accInstitution} onChange={(e) => setAccInstitution(e.target.value)} placeholder="招商银行" className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                </div>
                <div className="w-24">
                  <label className="text-xs text-gray-400 mb-1 block">尾号</label>
                  <input type="text" value={accLastFour} onChange={(e) => setAccLastFour(e.target.value.slice(0, 4))} placeholder="8888" maxLength={4} className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                </div>
              </div>

              {/* Initial Balance */}
              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">初始余额</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">¥</span>
                  <input type="number" value={accBalance} onChange={(e) => setAccBalance(e.target.value)} placeholder="0.00" className="w-full h-10 pl-8 pr-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                </div>
              </div>

              {/* Color + Icon */}
              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1.5 block">颜色</label>
                <div className="flex gap-2 flex-wrap">
                  {colorOptions.map((c) => (
                    <button key={c} onClick={() => setAccColor(c)}
                      className={`w-7 h-7 rounded-full transition-all ${accColor === c ? 'ring-2 ring-offset-2 ring-gray-300 scale-110' : ''}`}
                      style={{ backgroundColor: c }}
                    />
                  ))}
                </div>
              </div>

              <div className="mb-4">
                <label className="text-xs text-gray-400 mb-1.5 block">图标</label>
                <div className="flex gap-2">
                  {accountIcons.map(([name, icon]) => (
                    <button key={name} onClick={() => setAccIcon(name)}
                      className={`w-9 h-9 rounded-xl flex items-center justify-center transition-all ${accIcon === name ? 'bg-primary text-white shadow-sm' : 'bg-gray-50 dark:bg-gray-700 text-gray-500 hover:bg-gray-100 dark:hover:bg-gray-600'}`}
                    >
                      {icon}
                    </button>
                  ))}
                </div>
              </div>

              {/* Include in total toggle */}
              <label className="flex items-center gap-2 mb-5 text-sm text-gray-600 dark:text-gray-400">
                <input type="checkbox" checked={accIncludeTotal} onChange={(e) => setAccIncludeTotal(e.target.checked)}
                  className="w-4 h-4 rounded border-gray-300 text-primary focus:ring-primary" />
                计入总资产
              </label>

              <button onClick={handleSaveAccount} disabled={!accName.trim()}
                className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                  accName.trim() ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]' : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
                }`}
              >
                <Check className="w-4 h-4" /> {editingAccount ? '保存修改' : '添加账户'}
              </button>
            </div>
          </div>
        )}

        <div className="h-4" />
      </div>
    )
  }

  // ── Goals View ──
  if (section === 'goals') {
    return (
      <div className="px-4 pt-4">
        <div className="flex items-center gap-3 mb-6">
          <button onClick={() => setSection('main')} className="text-sm text-primary font-medium">← 返回</button>
          <h2 className="text-lg font-bold text-gray-800 dark:text-white">储蓄目标</h2>
        </div>

        {goals.map((goal) => {
          const progress = Math.min((goal.currentAmount / goal.targetAmount) * 100, 100)
          return (
            <div key={goal.id} className="bg-white dark:bg-gray-800 rounded-xl p-5 shadow-sm border border-gray-50 dark:border-gray-700 mb-3">
              <div className="flex items-center gap-3 mb-3">
                <div className="w-12 h-12 rounded-xl flex items-center justify-center" style={{ backgroundColor: goal.color + '20' }}>
                  {catIconList.find(i => i[0].toLowerCase() === goal.icon)?.[1] || <PiggyBank className="w-6 h-6" style={{ color: goal.color }} />}
                </div>
                <div className="flex-1">
                  <p className="text-sm font-bold text-gray-700 dark:text-gray-200">{goal.name}</p>
                  <p className="text-xs text-gray-400">{goal.status === 'completed' ? '已完成' : goal.deadline ? `截止 ${goal.deadline}` : '进行中'}</p>
                </div>
                <span className={`px-2.5 py-1 rounded-full text-[10px] font-semibold ${goal.status === 'completed' ? 'bg-income/10 text-income' : 'bg-primary-bg text-primary'}`}>
                  {goal.status === 'completed' ? '已完成' : `${Math.round(progress)}%`}
                </span>
              </div>
              <div className="w-full bg-gray-100 dark:bg-gray-700 rounded-full h-3 overflow-hidden">
                <div className="h-full rounded-full transition-all duration-700" style={{ width: `${progress}%`, backgroundColor: goal.color }} />
              </div>
              <div className="flex justify-between mt-2 text-xs">
                <span className="text-gray-400">已存 ¥{formatAmount(goal.currentAmount)}</span>
                <span className="text-gray-400">目标 ¥{formatAmount(goal.targetAmount)}</span>
              </div>
              {goal.autoSaveRule && (
                <div className="mt-3 pt-3 border-t border-gray-100 dark:border-gray-700 text-xs text-gray-400 flex items-center gap-1">
                  <PiggyBank className="w-3.5 h-3.5" /> 每月自动存入 ¥{goal.autoSaveRule.amount}
                </div>
              )}
              <div className="flex gap-2 mt-3 pt-3 border-t border-gray-100 dark:border-gray-700">
                <button onClick={() => openEditGoal(goal)}
                  className="flex-1 py-1.5 text-xs font-medium rounded-lg bg-gray-50 dark:bg-gray-700 text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-600 transition-colors">编辑</button>
                <button onClick={() => handleDeleteGoal(goal.id, goal.name)}
                  className="py-1.5 px-3 text-xs font-medium rounded-lg bg-expense/5 text-expense hover:bg-expense/10 transition-colors"><Trash2 className="w-3.5 h-3.5" /></button>
              </div>
            </div>
          )
        })}

        <button onClick={openAddGoal}
          className="w-full h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all flex items-center justify-center gap-2">
          <Plus className="w-4 h-4" /> 新建储蓄目标
        </button>

        {/* ── Goal Modal ── */}
        {showGoalModal && (
          <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowGoalModal(false)}>
            <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
              <div className="flex items-center justify-between mb-5">
                <h3 className="text-base font-bold text-gray-800 dark:text-white">
                  {editingGoalId ? '编辑储蓄目标' : '新建储蓄目标'}
                </h3>
                <button onClick={() => setShowGoalModal(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg">
                  <X className="w-5 h-5 text-gray-400" />
                </button>
              </div>

              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">目标名称</label>
                <input type="text" value={goalName} onChange={(e) => setGoalName(e.target.value)}
                  placeholder="如：日本旅行、换新手机" autoFocus
                  className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>

              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">目标金额</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">¥</span>
                  <input type="number" value={goalTarget} onChange={(e) => setGoalTarget(e.target.value)}
                    placeholder="0.00" className="w-full h-10 pl-8 pr-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                </div>
              </div>

              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">已存金额</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">¥</span>
                  <input type="number" value={goalCurrent} onChange={(e) => setGoalCurrent(e.target.value)}
                    placeholder="0.00" className="w-full h-10 pl-8 pr-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                </div>
              </div>

              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1 block">截止日期（可选）</label>
                <input type="date" value={goalDeadline} onChange={(e) => setGoalDeadline(e.target.value)}
                  className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30" />
              </div>

              <div className="mb-3">
                <label className="text-xs text-gray-400 mb-1.5 block">图标</label>
                <div className="grid grid-cols-7 gap-1.5 p-2 bg-gray-50 dark:bg-gray-700 rounded-xl max-h-24 overflow-y-auto">
                  {catIconList.map(([name]) => (
                    <button key={name} onClick={() => setGoalIcon(name.toLowerCase())}
                      className={`w-8 h-8 rounded-lg flex items-center justify-center transition-all ${
                        goalIcon === name.toLowerCase() ? 'bg-primary text-white shadow-sm scale-110' : 'text-gray-500 hover:bg-white dark:hover:bg-gray-600'
                      }`}>{catIconList.find(i => i[0] === name)?.[1]}</button>
                  ))}
                </div>
              </div>

              <div className="mb-5">
                <label className="text-xs text-gray-400 mb-1.5 block">颜色</label>
                <div className="flex gap-2 flex-wrap">
                  {colorOptions.map((c) => (
                    <button key={c} onClick={() => setGoalColor(c)}
                      className={`w-7 h-7 rounded-full transition-all ${goalColor === c ? 'ring-2 ring-offset-2 ring-gray-300 scale-110' : ''}`}
                      style={{ backgroundColor: c }} />
                  ))}
                </div>
              </div>

              <button onClick={handleSaveGoal}
                disabled={!goalName.trim() || !goalTarget || parseFloat(goalTarget) <= 0}
                className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                  goalName.trim() && goalTarget && parseFloat(goalTarget) > 0
                    ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
                    : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
                }`}>
                <Check className="w-4 h-4" /> {editingGoalId ? '保存修改' : '创建目标'}
              </button>
            </div>
          </div>
        )}

        <div className="h-4" />
      </div>
    )
  }

  // ── Category Management View ──
  if (section === 'categories') {
    return (
      <div className="px-4 pt-4">
        {/* Header */}
        <div className="flex items-center gap-3 mb-6">
          <button onClick={() => setSection('main')} className="text-sm text-primary font-medium">← 返回</button>
          <h2 className="text-lg font-bold text-gray-800 dark:text-white">分类管理</h2>
        </div>

        {/* Type Toggle */}
        <div className="flex items-center gap-2 mb-4">
          <button
            onClick={() => setCatType('expense')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${catType === 'expense' ? 'bg-expense text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}
          >支出分类</button>
          <button
            onClick={() => setCatType('income')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${catType === 'income' ? 'bg-income text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}
          >收入分类</button>
          <span className="text-xs text-gray-400 ml-auto">{parentCats.length}个分类</span>
        </div>

        {/* Category List */}
        <div className="space-y-2">
          {parentCats.map((cat) => {
            const subcats = categories.filter((c) => c.parentId === cat.id && c.isActive)
            return (
              <div key={cat.id} className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 overflow-hidden">
                <div className="p-4">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-3 flex-1 min-w-0">
                      <div className="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0" style={{ backgroundColor: cat.color + '18' }}>
                        {catIconList.find(i => i[0].toLowerCase() === cat.icon)?.[1] || <MoreHorizontal className="w-5 h-5" style={{ color: cat.color }} />}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-semibold text-gray-700 dark:text-gray-200">{cat.name}</p>
                        {subcats.length > 0 && (
                          <p className="text-xs text-gray-400 mt-0.5">{subcats.map(s => s.name).join(' · ')}</p>
                        )}
                      </div>
                    </div>
                  </div>
                  <div className="flex gap-2 mt-3 pt-3 border-t border-gray-50 dark:border-gray-700">
                    <button onClick={() => openEditCategory(cat)}
                      className="flex-1 py-1.5 text-xs font-medium rounded-lg bg-gray-50 dark:bg-gray-700 text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-600 transition-colors">编辑</button>
                    <button onClick={() => handleDeleteCategory(cat)}
                      className="py-1.5 px-3 text-xs font-medium rounded-lg bg-expense/5 text-expense hover:bg-expense/10 transition-colors"><Trash2 className="w-3.5 h-3.5" /></button>
                  </div>
                </div>
              </div>
            )
          })}
        </div>

        {/* Add Button */}
        <button onClick={openAddCategory}
          className="w-full mt-4 h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all flex items-center justify-center gap-2">
          <Plus className="w-4 h-4" /> 添加分类
        </button>

        {/* Restore Hidden Presets */}
        {hiddenPresets.length > 0 && (
          <div className="mt-6">
            <button onClick={() => setShowHidden(!showHidden)}
              className="flex items-center gap-1 text-xs text-gray-400 hover:text-gray-600 transition-colors">
              <ChevronDown className={`w-3.5 h-3.5 transition-transform ${showHidden ? 'rotate-180' : ''}`} />
              已隐藏 {hiddenPresets.length} 个预设分类
            </button>
            {showHidden && (
              <div className="mt-2 space-y-1.5">
                {hiddenPresets.map((cat) => (
                  <div key={cat.id} className="flex items-center justify-between bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700">
                    <div className="flex items-center gap-2.5">
                      <div className="w-8 h-8 rounded-lg flex items-center justify-center" style={{ backgroundColor: cat.color + '18' }}>
                        {catIconList.find(i => i[0].toLowerCase() === cat.icon)?.[1] || <MoreHorizontal className="w-4 h-4" style={{ color: cat.color }} />}
                      </div>
                      <span className="text-sm text-gray-500">{cat.name}</span>
                    </div>
                    <button onClick={() => updateCategory(cat.id, { isActive: true })}
                      className="text-xs font-medium text-primary bg-primary-bg px-3 py-1 rounded-full hover:bg-primary/20 transition-colors">恢复</button>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* Add/Edit Category Modal */}
        {showCatModal && (
          <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowCatModal(false)}>
            <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
              <div className="flex items-center justify-between mb-5">
                <h3 className="text-base font-bold text-gray-800 dark:text-white">
                  {editingCatId ? '编辑分类' : '添加分类'}
                </h3>
                <button onClick={() => setShowCatModal(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg">
                  <X className="w-5 h-5 text-gray-400" />
                </button>
              </div>

              {/* Name */}
              <div className="mb-4">
                <label className="text-xs text-gray-400 mb-1 block">分类名称</label>
                <input type="text" value={catName} onChange={(e) => setCatName(e.target.value)}
                  placeholder="输入分类名称..." autoFocus
                  className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>

              {/* Icon Selection */}
              <div className="mb-4">
                <label className="text-xs text-gray-400 mb-1.5 block">选择图标</label>
                <div className="grid grid-cols-7 gap-1.5 max-h-32 overflow-y-auto p-2 bg-gray-50 dark:bg-gray-700 rounded-xl">
                  {catIconList.map(([name, icon]) => (
                    <button key={name} onClick={() => setCatIcon(name)}
                      className={`w-8 h-8 rounded-lg flex items-center justify-center transition-all ${
                        catIcon === name ? 'bg-primary text-white shadow-sm scale-110' : 'text-gray-500 hover:bg-white dark:hover:bg-gray-600'
                      }`}>{icon}</button>
                  ))}
                </div>
              </div>

              {/* Color Selection */}
              <div className="mb-5">
                <label className="text-xs text-gray-400 mb-1.5 block">选择颜色</label>
                <div className="flex gap-2 flex-wrap">
                  {colorOptions.map((c) => (
                    <button key={c} onClick={() => setCatColor(c)}
                      className={`w-7 h-7 rounded-full transition-all ${catColor === c ? 'ring-2 ring-offset-2 ring-gray-300 scale-110' : ''}`}
                      style={{ backgroundColor: c }} />
                  ))}
                </div>
              </div>

              <button onClick={handleSaveCategory} disabled={!catName.trim()}
                className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                  catName.trim() ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]' : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
                }`}>
                <Check className="w-4 h-4" /> {editingCatId ? '保存修改' : '添加分类'}
              </button>
            </div>
          </div>
        )}

        <div className="h-4" />
      </div>
    )
  }

  // ── Main Settings ──
  const menuItems = [
    { icon: Wallet, label: '账户管理', color: '#0891b2', desc: `${accounts.length}个账户`, onClick: () => setSection('accounts') },
    { icon: Target, label: '储蓄目标', color: '#8b5cf6', desc: `${goals.filter(g => g.status === 'active').length}个进行中`, onClick: () => setSection('goals') },
    { icon: FolderTree, label: '分类管理', color: '#f59e0b', desc: '自定义分类', onClick: () => setSection('categories') },
    { icon: Brain, label: '智能规则', color: '#06b6d4', desc: '自动归类', onClick: () => navigate('/smart-rules') },
    { icon: SlidersHorizontal, label: '预算设置', color: '#ef4444', desc: '消费上限', onClick: () => navigate('/budget') },
  ]

  return (
    <div className="px-4 pt-4 space-y-4">
      {/* Profile Header */}
      <div className="bg-white dark:bg-gray-800 rounded-2xl p-5 shadow-sm border border-gray-50 dark:border-gray-700">
        <div className="flex items-center gap-4">
          <div className="w-14 h-14 rounded-full bg-gradient-to-br from-primary to-primary-light flex items-center justify-center text-white text-lg font-bold shadow-lg">
            {user?.nickname?.charAt(0) || '我'}
          </div>
          <div className="flex-1">
            <p className="text-lg font-bold text-gray-800 dark:text-white">{user?.nickname || '未设置'}</p>
            <p className="text-sm text-gray-400">净资产 ¥{formatAmount(getNetAssets())}</p>
          </div>
          <ChevronRight className="w-5 h-5 text-gray-300" />
        </div>
      </div>

      {/* Menu */}
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 divide-y divide-gray-50 dark:divide-gray-700">
        {menuItems.map((item) => {
          const Icon = item.icon
          return (
            <button key={item.label} onClick={item.onClick}
              className="w-full flex items-center gap-3 px-4 py-3.5 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition-colors text-left"
            >
              <div className="w-9 h-9 rounded-lg flex items-center justify-center" style={{ backgroundColor: item.color + '15' }}>
                <Icon className="w-5 h-5" style={{ color: item.color }} />
              </div>
              <div className="flex-1">
                <p className="text-sm font-semibold text-gray-700 dark:text-gray-200">{item.label}</p>
                <p className="text-xs text-gray-400">{item.desc}</p>
              </div>
              <ChevronRight className="w-4 h-4 text-gray-300" />
            </button>
          )
        })}
      </div>

      {/* Data Management */}
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 divide-y divide-gray-50 dark:divide-gray-700">
        <button onClick={() => navigate('/import')} className="w-full flex items-center gap-3 px-4 py-3.5 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition-colors">
          <div className="w-9 h-9 rounded-lg bg-green-50 dark:bg-green-900/20 flex items-center justify-center"><Download className="w-5 h-5 text-income" /></div>
          <div className="flex-1 text-left"><p className="text-sm font-semibold text-gray-700 dark:text-gray-200">导入数据</p><p className="text-xs text-gray-400">支持微信、支付宝账单</p></div>
          <ChevronRight className="w-4 h-4 text-gray-300" />
        </button>
        <button onClick={handleExport} className="w-full flex items-center gap-3 px-4 py-3.5 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition-colors">
          <div className="w-9 h-9 rounded-lg bg-blue-50 dark:bg-blue-900/20 flex items-center justify-center"><Upload className="w-5 h-5 text-blue-500" /></div>
          <div className="flex-1 text-left"><p className="text-sm font-semibold text-gray-700 dark:text-gray-200">导出数据</p><p className="text-xs text-gray-400">导出为 CSV / PDF</p></div>
          <ChevronRight className="w-4 h-4 text-gray-300" />
        </button>
      </div>

      {/* Theme Toggle */}
      <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700">
        <button onClick={handleToggleTheme} className="w-full flex items-center gap-3 px-4 py-3.5 hover:bg-gray-50 dark:hover:bg-gray-700/50 transition-colors">
          <div className="w-9 h-9 rounded-lg bg-gray-50 dark:bg-gray-700 flex items-center justify-center"><Moon className="w-5 h-5 text-gray-500" /></div>
          <div className="flex-1 text-left"><p className="text-sm font-semibold text-gray-700 dark:text-gray-200">深色模式</p><p className="text-xs text-gray-400">{isDark ? '已开启' : '已关闭'}</p></div>
          <ChevronRight className="w-4 h-4 text-gray-300" />
        </button>
      </div>

      {/* Logout */}
      <button onClick={() => { logout(); navigate('/') }}
        className="w-full flex items-center justify-center gap-2 py-3 rounded-xl border border-gray-200 dark:border-gray-700 text-sm text-gray-400 hover:text-expense hover:border-expense/30 hover:bg-expense/5 transition-all"
      >
        <LogOut className="w-4 h-4" /> 退出登录
      </button>

      <p className="text-center text-xs text-gray-300 dark:text-gray-600 pb-4">又一笔记账 v1.0.0</p>
    </div>
  )
}
