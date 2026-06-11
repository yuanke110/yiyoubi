import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Check, X, Utensils, ShoppingBag, Car, Home, Film, HeartPulse,
  BookOpen, Zap, MoreHorizontal, Plus, Coffee, CookingPot,
  CakeSlice, Train, Fuel, Gift, Briefcase, TrendingUp,
  Wallet, CupSoda, Smartphone, CreditCard, Plane, PiggyBank,
  Music, Gamepad2, Dumbbell, PawPrint, Shirt, Gem, Pen, Bus,
  Pizza, Salad, Bone, Wine, Beer, Droplet, MapPin, Compass,
  Laptop, Tv, Camera, Headphones, Ticket, Trophy, Store, Tag,
  Building, Pill, Leaf, Key, Lightbulb, Scissors, Sparkles,
  Crown, Receipt, Globe, Baby, Dog, Cat, Brain
} from 'lucide-react'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useAccountStore } from '../../stores/useAccountStore'
import { getToday } from '../../utils/format'
import type { TransactionType, Category } from '../../types'

const iconList = [
  { name: 'utensils-crossed', icon: <Utensils className="w-6 h-6" /> },
  { name: 'shopping-bag', icon: <ShoppingBag className="w-6 h-6" /> },
  { name: 'car', icon: <Car className="w-6 h-6" /> },
  { name: 'home', icon: <Home className="w-6 h-6" /> },
  { name: 'film', icon: <Film className="w-6 h-6" /> },
  { name: 'heart-pulse', icon: <HeartPulse className="w-6 h-6" /> },
  { name: 'book-open', icon: <BookOpen className="w-6 h-6" /> },
  { name: 'zap', icon: <Zap className="w-6 h-6" /> },
  { name: 'coffee', icon: <Coffee className="w-6 h-6" /> },
  { name: 'cooking-pot', icon: <CookingPot className="w-6 h-6" /> },
  { name: 'cake-slice', icon: <CakeSlice className="w-6 h-6" /> },
  { name: 'pizza', icon: <Pizza className="w-6 h-6" /> },
  { name: 'salad', icon: <Salad className="w-6 h-6" /> },
  { name: 'bone', icon: <Bone className="w-6 h-6" /> },
  { name: 'wine', icon: <Wine className="w-6 h-6" /> },
  { name: 'beer', icon: <Beer className="w-6 h-6" /> },
  { name: 'drop', icon: <Droplet className="w-6 h-6" /> },
  { name: 'cup-soda', icon: <CupSoda className="w-6 h-6" /> },
  { name: 'train', icon: <Train className="w-6 h-6" /> },
  { name: 'bus', icon: <Bus className="w-6 h-6" /> },
  { name: 'fuel', icon: <Fuel className="w-6 h-6" /> },
  { name: 'plane', icon: <Plane className="w-6 h-6" /> },
  { name: 'map-pin', icon: <MapPin className="w-6 h-6" /> },
  { name: 'compass', icon: <Compass className="w-6 h-6" /> },
  { name: 'smartphone', icon: <Smartphone className="w-6 h-6" /> },
  { name: 'laptop', icon: <Laptop className="w-6 h-6" /> },
  { name: 'tv', icon: <Tv className="w-6 h-6" /> },
  { name: 'camera', icon: <Camera className="w-6 h-6" /> },
  { name: 'headphones', icon: <Headphones className="w-6 h-6" /> },
  { name: 'gamepad-2', icon: <Gamepad2 className="w-6 h-6" /> },
  { name: 'ticket', icon: <Ticket className="w-6 h-6" /> },
  { name: 'trophy', icon: <Trophy className="w-6 h-6" /> },
  { name: 'gift', icon: <Gift className="w-6 h-6" /> },
  { name: 'store', icon: <Store className="w-6 h-6" /> },
  { name: 'tag', icon: <Tag className="w-6 h-6" /> },
  { name: 'building', icon: <Building className="w-6 h-6" /> },
  { name: 'briefcase', icon: <Briefcase className="w-6 h-6" /> },
  { name: 'trending-up', icon: <TrendingUp className="w-6 h-6" /> },
  { name: 'wallet', icon: <Wallet className="w-6 h-6" /> },
  { name: 'pill', icon: <Pill className="w-6 h-6" /> },
  { name: 'leaf', icon: <Leaf className="w-6 h-6" /> },
  { name: 'key', icon: <Key className="w-6 h-6" /> },
  { name: 'lightbulb', icon: <Lightbulb className="w-6 h-6" /> },
  { name: 'scissors', icon: <Scissors className="w-6 h-6" /> },
  { name: 'sparkles', icon: <Sparkles className="w-6 h-6" /> },
  { name: 'crown', icon: <Crown className="w-6 h-6" /> },
  { name: 'receipt', icon: <Receipt className="w-6 h-6" /> },
  { name: 'globe', icon: <Globe className="w-6 h-6" /> },
  { name: 'baby', icon: <Baby className="w-6 h-6" /> },
  { name: 'dog', icon: <Dog className="w-6 h-6" /> },
  { name: 'cat', icon: <Cat className="w-6 h-6" /> },
  { name: 'paw-print', icon: <PawPrint className="w-6 h-6" /> },
  { name: 'piggy-bank', icon: <PiggyBank className="w-6 h-6" /> },
  { name: 'music', icon: <Music className="w-6 h-6" /> },
  { name: 'dumbbell', icon: <Dumbbell className="w-6 h-6" /> },
  { name: 'shirt', icon: <Shirt className="w-6 h-6" /> },
  { name: 'gem', icon: <Gem className="w-6 h-6" /> },
  { name: 'pen', icon: <Pen className="w-6 h-6" /> },
  { name: 'ellipsis', icon: <MoreHorizontal className="w-6 h-6" /> },
]

const iconMap: Record<string, React.ReactNode> = {}
iconList.forEach((item) => { iconMap[item.name] = item.icon })

const colorOptions = [
  '#f472b6', '#f9a8d4', '#fbcfe8', '#fda4af', '#fb7185',
  '#f43f5e', '#f97316', '#f59e0b', '#a3e635', '#10b981',
  '#14b8a6', '#38bdf8', '#6366f1', '#a855f7',
]

function generateId() {
  return 'cat-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6)
}

export default function RecordPage() {
  const navigate = useNavigate()
  const [type, setType] = useState<TransactionType>('expense')
  const [amount, setAmount] = useState('')
  const [selectedCategory, setSelectedCategory] = useState('')
  const [selectedAccount, setSelectedAccount] = useState('')
  const [note, setNote] = useState('')
  const [merchant, setMerchant] = useState('')
  const [date, setDate] = useState(getToday())
  const [showForm, setShowForm] = useState(false)
  const [editingCategories, setEditingCategories] = useState(false)
  const [showAddModal, setShowAddModal] = useState(false)
  const [newCatName, setNewCatName] = useState('')
  const [newCatIcon, setNewCatIcon] = useState('ellipsis')
  const [newCatColor, setNewCatColor] = useState('#f472b6')

  const { getParentCategories, addCategory, deleteCategory } = useCategoryStore()
  const { addTransaction } = useTransactionStore()
  const { accounts } = useAccountStore()
  const categories = getParentCategories(type)
  const [ruleToast, setRuleToast] = useState<{ name: string; changes: string[] } | null>(null)

  const handleNumberClick = (val: string) => {
    if (val === '.' && amount.includes('.')) return
    if (val === '.' && amount === '') { setAmount('0.'); return }
    if (amount.includes('.') && amount.split('.')[1].length >= 2) return
    setAmount((prev) => prev + val)
  }

  const handleDelete = () => {
    setAmount((prev) => prev.slice(0, -1))
  }

  const handleSave = async () => {
    if (!amount || !selectedCategory || !selectedAccount) return
    const { ruleMatches } = await addTransaction({
      amount: parseFloat(amount),
      type,
      categoryId: selectedCategory,
      accountId: selectedAccount,
      date,
      note: note || undefined,
      merchant: merchant || undefined,
      tags: [],
    })
    if (ruleMatches.length > 0) {
      const match = ruleMatches[0]
      const changes: string[] = []
      if (match.appliedChanges.categoryId && match.appliedChanges.categoryId !== selectedCategory) {
        changes.push('分类已自动调整')
      }
      if (match.appliedChanges.tags && match.appliedChanges.tags.length > 0) {
        changes.push(`添加了标签`)
      }
      if (match.appliedChanges.note && match.appliedChanges.note !== note) {
        changes.push('备注已更新')
      }
      setRuleToast({ name: match.rule.name, changes })
      setTimeout(() => { setRuleToast(null); navigate('/') }, 1500)
    } else {
      navigate('/')
    }
  }

  const handleAddCategory = () => {
    if (!newCatName.trim()) return
    const newCat: Category = {
      id: generateId(),
      name: newCatName.trim(),
      icon: newCatIcon,
      color: newCatColor,
      type: type === 'expense' ? 'expense' : 'income',
      order: categories.length,
      isPreset: false,
      isActive: true,
    }
    addCategory(newCat)
    setNewCatName('')
    setNewCatIcon('ellipsis')
    setNewCatColor('#f472b6')
    setShowAddModal(false)
  }

  const handleDeleteCategory = (cat: Category) => {
    if (cat.isPreset) {
      // For preset categories, just deactivate them instead of deleting
      if (confirm(`确定要隐藏"${cat.name}"分类吗？可以在设置中恢复`)) {
        useCategoryStore.getState().updateCategory(cat.id, { isActive: false })
      }
    } else {
      if (confirm(`确定要删除"${cat.name}"分类吗？`)) {
        deleteCategory(cat.id)
      }
    }
  }

  return (
    <div className="px-4 pt-4">
      {/* Type Toggle */}
      <div className="flex items-center justify-center gap-4 mb-6">
        <button
          onClick={() => { setType('expense'); setSelectedCategory(''); setSelectedAccount('') }}
          className={`px-6 py-2 rounded-full text-sm font-semibold transition-all ${
            type === 'expense'
              ? 'bg-expense text-white shadow-lg shadow-expense/30'
              : 'bg-gray-100 dark:bg-gray-800 text-gray-400'
          }`}
        >
          支出
        </button>
        <button
          onClick={() => { setType('income'); setSelectedCategory(''); setSelectedAccount('') }}
          className={`px-6 py-2 rounded-full text-sm font-semibold transition-all ${
            type === 'income'
              ? 'bg-income text-white shadow-lg shadow-income/30'
              : 'bg-gray-100 dark:bg-gray-800 text-gray-400'
          }`}
        >
          收入
        </button>
      </div>

      {/* Amount Display */}
      <div className="text-center mb-6">
        <div className="text-5xl font-bold text-gray-800 dark:text-white tracking-tight mb-1">
          <span className="text-2xl mr-1 align-middle">¥</span>
          {amount || <span className="text-gray-300 dark:text-gray-600 text-3xl">0.00</span>}
        </div>
        <p className="text-xs text-gray-400">请输入金额</p>
      </div>

      {/* Category Grid */}
      <div className="mb-4">
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs text-gray-400 font-medium">选择分类</span>
          <button
            onClick={() => setEditingCategories(!editingCategories)}
            className={`text-xs font-medium px-2.5 py-1 rounded-full transition-colors ${
              editingCategories
                ? 'bg-primary/10 text-primary'
                : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            {editingCategories ? '完成' : '管理'}
          </button>
        </div>
        <div className="grid grid-cols-5 gap-2">
          {categories.map((cat) => (
            <div key={cat.id} className="relative">
              <button
                onClick={() => {
                  if (editingCategories) return
                  setSelectedCategory(cat.id)
                  setShowForm(true)
                }}
                className={`flex flex-col items-center gap-1 p-3 rounded-xl transition-all w-full ${
                  selectedCategory === cat.id && !editingCategories
                    ? 'bg-primary-bg ring-2 ring-primary scale-105'
                    : 'bg-white dark:bg-gray-800 hover:bg-gray-50 dark:hover:bg-gray-700 border border-gray-100 dark:border-gray-700'
                } ${editingCategories ? 'opacity-90' : ''}`}
              >
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center"
                  style={{ backgroundColor: cat.color + '15', color: cat.color }}
                >
                  {iconMap[cat.icon] || <MoreHorizontal className="w-6 h-6" />}
                </div>
                <span className="text-[11px] text-gray-600 dark:text-gray-400 font-medium truncate w-full text-center">
                  {cat.name}
                </span>
              </button>
              {editingCategories && (
                <button
                  onClick={() => handleDeleteCategory(cat)}
                  className="absolute -top-1.5 -right-1.5 w-5 h-5 bg-expense text-white rounded-full flex items-center justify-center shadow-md hover:scale-110 transition-transform"
                >
                  <X className="w-3 h-3" />
                </button>
              )}
            </div>
          ))}

          {/* Add Button */}
          <button
            onClick={() => setShowAddModal(true)}
            className="flex flex-col items-center gap-1 p-3 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 bg-white/50 dark:bg-gray-800/50 hover:border-primary/40 hover:bg-primary-bg/30 transition-all"
          >
            <div className="w-10 h-10 rounded-xl flex items-center justify-center text-gray-300 dark:text-gray-600">
              <Plus className="w-6 h-6" />
            </div>
            <span className="text-[11px] text-gray-300 dark:text-gray-600 font-medium">添加</span>
          </button>
        </div>
      </div>

      {/* Numeric Keypad */}
      <div className="grid grid-cols-4 gap-2 mb-4">
        {['1','2','3','4','5','6','7','8','9','.',0,''].map((key, i) => (
          <button
            key={i}
            onClick={() => key !== '' && handleNumberClick(String(key))}
            disabled={key === ''}
            className={`h-14 text-xl font-semibold rounded-xl transition-all active:scale-95 ${
              key !== ''
                ? 'bg-white dark:bg-gray-800 text-gray-700 dark:text-gray-200 shadow-sm border border-gray-100 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700'
                : 'bg-transparent'
            }`}
          >
            {key}
          </button>
        ))}
        <button
          onClick={handleDelete}
          className="h-14 text-lg font-semibold rounded-xl bg-white dark:bg-gray-800 text-gray-400 shadow-sm border border-gray-100 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-700 active:scale-95"
        >
          删除
        </button>
      </div>

      {/* Quick Note */}
      <div className="flex gap-2 mb-4">
        <input
          type="text"
          value={note}
          onChange={(e) => setNote(e.target.value)}
          placeholder="添加备注..."
          className="flex-1 h-10 px-4 text-sm rounded-xl bg-white dark:bg-gray-800 border border-gray-100 dark:border-gray-700 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400"
        />
        <button
          onClick={() => setShowForm(!showForm)}
          className={`px-3 h-10 rounded-xl text-xs font-medium transition-colors ${
            showForm
              ? 'bg-primary text-white'
              : 'bg-white dark:bg-gray-800 text-gray-500 border border-gray-100 dark:border-gray-700'
          }`}
        >
          更多
        </button>
      </div>

      {/* Expandable Form */}
      {showForm && (
        <div className="animate-slide-down space-y-3 mb-4 bg-white dark:bg-gray-800 rounded-xl p-4 border border-gray-100 dark:border-gray-700">
          <div>
            <label className="text-xs text-gray-400 mb-1 block">付款账户</label>
            <select
              value={selectedAccount}
              onChange={(e) => setSelectedAccount(e.target.value)}
              className="w-full h-10 px-3 text-sm rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30"
            >
              <option value="">选择账户</option>
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>{a.name} (¥{a.currentBalance.toFixed(2)})</option>
              ))}
            </select>
          </div>
          <div className="flex gap-2">
            <div className="flex-1">
              <label className="text-xs text-gray-400 mb-1 block">日期</label>
              <input
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            {type === 'expense' && (
              <div className="flex-1">
                <label className="text-xs text-gray-400 mb-1 block">商家</label>
                <input
                  type="text"
                  value={merchant}
                  onChange={(e) => setMerchant(e.target.value)}
                  placeholder="消费场所"
                  className="w-full h-10 px-3 text-sm rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400"
                />
              </div>
            )}
          </div>
        </div>
      )}

      {/* Rule Match Toast */}
      {ruleToast && (
        <div className="mb-3 p-3 rounded-xl bg-cyan-50 dark:bg-cyan-900/20 border border-cyan-200 dark:border-cyan-800 animate-slide-down">
          <div className="flex items-center gap-2 mb-1">
            <Brain className="w-4 h-4 text-cyan-500" />
            <span className="text-xs font-semibold text-cyan-700 dark:text-cyan-300">智能规则已应用</span>
          </div>
          <p className="text-[11px] text-cyan-600 dark:text-cyan-400">
            「{ruleToast.name}」：{ruleToast.changes.join('、')}
          </p>
        </div>
      )}

      {/* Save Button */}
      <button
        onClick={handleSave}
        disabled={!amount || !selectedCategory || !selectedAccount}
        className={`w-full h-12 rounded-xl font-semibold text-base transition-all flex items-center justify-center gap-2 ${
          amount && selectedCategory && selectedAccount
            ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
            : 'bg-gray-100 dark:bg-gray-800 text-gray-300 dark:text-gray-600'
        }`}
      >
        确认记账 <Check className="w-5 h-5" />
      </button>

      {/* Add Category Modal */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={() => setShowAddModal(false)}>
          <div className="bg-white dark:bg-gray-800 rounded-2xl w-[90%] max-w-sm p-5 shadow-xl animate-scale-in" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-base font-bold text-gray-800 dark:text-white">添加分类</h3>
              <button onClick={() => setShowAddModal(false)} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg">
                <X className="w-5 h-5 text-gray-400" />
              </button>
            </div>

            {/* Category Name */}
            <div className="mb-4">
              <label className="text-xs text-gray-400 mb-1.5 block">分类名称</label>
              <input
                type="text"
                value={newCatName}
                onChange={(e) => setNewCatName(e.target.value)}
                placeholder="输入分类名称..."
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400"
                autoFocus
              />
            </div>

            {/* Icon Selection */}
            <div className="mb-4">
              <label className="text-xs text-gray-400 mb-1.5 block">选择图标</label>
              <div className="grid grid-cols-8 gap-1.5 max-h-32 overflow-y-auto p-2 bg-gray-50 dark:bg-gray-700 rounded-xl">
                {iconList.map((item) => (
                  <button
                    key={item.name}
                    onClick={() => setNewCatIcon(item.name)}
                    className={`w-8 h-8 rounded-lg flex items-center justify-center transition-all ${
                      newCatIcon === item.name
                        ? 'bg-primary text-white shadow-sm scale-110'
                        : 'text-gray-500 hover:bg-white dark:hover:bg-gray-600'
                    }`}
                  >
                    {item.icon}
                  </button>
                ))}
              </div>
            </div>

            {/* Color Selection */}
            <div className="mb-5">
              <label className="text-xs text-gray-400 mb-1.5 block">选择颜色</label>
              <div className="flex gap-2 flex-wrap">
                {colorOptions.map((c) => (
                  <button
                    key={c}
                    onClick={() => setNewCatColor(c)}
                    className={`w-7 h-7 rounded-full transition-all ${
                      newCatColor === c ? 'ring-2 ring-offset-2 ring-gray-300 scale-110' : ''
                    }`}
                    style={{ backgroundColor: c }}
                  />
                ))}
              </div>
            </div>

            <button
              onClick={handleAddCategory}
              disabled={!newCatName.trim()}
              className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
                newCatName.trim()
                  ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
                  : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
              }`}
            >
              <Plus className="w-4 h-4" /> 添加
            </button>
          </div>
        </div>
      )}

      <div className="h-4" />
    </div>
  )
}
