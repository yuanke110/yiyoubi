import { execute } from './database'

/** Default preset categories for a new user */
const DEFAULT_CATEGORIES: { name: string; type: 'expense' | 'income'; icon: string; color: string }[] = [
  // expense
  { name: '餐饮', type: 'expense', icon: 'utensils', color: '#ef4444' },
  { name: '交通', type: 'expense', icon: 'car', color: '#f97316' },
  { name: '购物', type: 'expense', icon: 'shopping-bag', color: '#eab308' },
  { name: '居住', type: 'expense', icon: 'home', color: '#22c55e' },
  { name: '娱乐', type: 'expense', icon: 'gamepad-2', color: '#06b6d4' },
  { name: '医疗', type: 'expense', icon: 'heart-pulse', color: '#ec4899' },
  { name: '教育', type: 'expense', icon: 'book-open', color: '#8b5cf6' },
  { name: '通讯', type: 'expense', icon: 'smartphone', color: '#6366f1' },
  { name: '服饰', type: 'expense', icon: 'shirt', color: '#d946ef' },
  { name: '日用品', type: 'expense', icon: 'package', color: '#14b8a6' },
  { name: '社交', type: 'expense', icon: 'users', color: '#f43f5e' },
  { name: '其他支出', type: 'expense', icon: 'ellipsis', color: '#6b7280' },
  // income
  { name: '工资', type: 'income', icon: 'briefcase', color: '#22c55e' },
  { name: '奖金', type: 'income', icon: 'award', color: '#eab308' },
  { name: '理财', type: 'income', icon: 'trending-up', color: '#06b6d4' },
  { name: '兼职', type: 'income', icon: 'laptop', color: '#8b5cf6' },
  { name: '红包', type: 'income', icon: 'gift', color: '#ef4444' },
  { name: '其他收入', type: 'income', icon: 'ellipsis', color: '#6b7280' },
]

export function seedDefaultCategories(userId: number): void {
  for (const cat of DEFAULT_CATEGORIES) {
    execute(
      `INSERT INTO categories (user_id, name, type, icon, color, sort_order, is_preset, is_active)
       VALUES (?, ?, ?, ?, ?, ?, 1, 1)`,
      [userId, cat.name, cat.type, cat.icon, cat.color, 0],
    )
  }
}
