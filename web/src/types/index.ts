// ============ Account ============
export type AccountType = 'cash' | 'debit' | 'credit' | 'ewallet' | 'virtual' | 'investment'

export interface Account {
  id: string
  name: string
  type: AccountType
  institution?: string
  lastFour?: string
  currency: string
  initialBalance: number
  currentBalance: number
  isLiability: boolean
  includeInTotal: boolean
  icon?: string
  color?: string
  sortOrder: number
  createdAt: string
  updatedAt: string
}

// ============ Transaction ============
export type TransactionType = 'expense' | 'income'

export interface Transaction {
  id: string
  amount: number
  type: TransactionType
  categoryId: string
  subcategoryId?: string
  accountId: string
  date: string
  note?: string
  merchant?: string
  tags?: string[]
  attachments?: string[]
  createdAt: string
  updatedAt: string
}

// ============ Category ============
export interface Category {
  id: string
  name: string
  icon: string
  color: string
  type: 'expense' | 'income' | 'both'
  parentId?: string
  order: number
  isPreset: boolean
  isActive: boolean
}

// ============ Budget ============
export interface Budget {
  id: string
  type: 'total' | 'category'
  categoryId?: string
  amount: number
  period: 'monthly' | 'weekly' | 'yearly'
  startDate: string
  alerts: boolean
}

// ============ Savings Goal ============
export interface SavingsGoal {
  id: string
  name: string
  targetAmount: number
  currentAmount: number
  currency: string
  deadline?: string
  icon: string
  color: string
  linkedAccountId?: string
  status: 'active' | 'completed' | 'cancelled'
  autoSaveRule?: AutoSaveRule
  createdAt: string
  updatedAt: string
  completedAt?: string
}

export interface AutoSaveRule {
  frequency: 'weekly' | 'monthly'
  amount: number
  targetAccountId: string
  nextRunDate: string
}

// ============ Smart Rule ============
export interface SmartRule {
  id: string
  name: string
  enabled: boolean
  priority: number
  conditions: RuleCondition[]
  actions: RuleAction[]
  hitCount: number
  lastHitAt?: string
  createdAt: string
  updatedAt: string
}

export interface RuleCondition {
  field: 'note' | 'amount' | 'merchant' | 'category' | 'timeRange'
  operator: 'contains' | 'equals' | 'gt' | 'lt' | 'between' | 'regex'
  value: string | number | string[]
}

export interface RuleAction {
  field: 'categoryId' | 'tags' | 'accountId' | 'note'
  operation: 'set' | 'append'
  value: string | string[]
}

// ============ AI ============
export interface AIRecognition {
  id: string
  inputType: 'text' | 'image' | 'voice'
  rawInput: string
  parsedResult: Partial<Transaction>
  confidence: number
  userConfirmed: boolean
  userCorrections?: Partial<Transaction>
  createdAt: string
}

export interface ParsedTransaction {
  amount?: number
  type?: TransactionType
  categoryId?: string
  subcategoryId?: string
  accountId?: string
  date?: string
  note?: string
  merchant?: string
  tags?: string[]
}

// ============ Tab Navigation ============
export type TabId = 'home' | 'record' | 'reports' | 'ai' | 'profile'
