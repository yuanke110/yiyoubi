import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useSmartRuleStore } from '../../stores/useSmartRuleStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { useAccountStore } from '../../stores/useAccountStore'
import {
  Brain, Plus, X, Trash2, Check, GripVertical
} from 'lucide-react'
import type { SmartRule, RuleCondition, RuleAction } from '../../types'

type ModalMode = 'add' | 'edit'

const fieldLabels: Record<string, string> = {
  note: '备注', amount: '金额', merchant: '商家', category: '分类', timeRange: '时间范围',
}
const operatorLabels: Record<string, string> = {
  contains: '包含', equals: '等于', gt: '大于', lt: '小于', between: '区间', regex: '正则匹配',
}
const actionFieldLabels: Record<string, string> = {
  categoryId: '分类', tags: '标签', accountId: '账户', note: '备注',
}
const operationLabels: Record<string, string> = {
  set: '设为', append: '追加',
}

function formatConditionSummary(c: RuleCondition): string {
  const field = fieldLabels[c.field] || c.field
  const op = operatorLabels[c.operator] || c.operator
  const val = Array.isArray(c.value) ? c.value.join(' ~ ') : String(c.value)
  return `${field} ${op} "${val}"`
}

function formatActionSummary(a: RuleAction): string {
  const field = actionFieldLabels[a.field] || a.field
  const op = operationLabels[a.operation] || a.operation
  const val = Array.isArray(a.value) ? a.value.join(', ') : a.value
  return `${op}${field === '标签' ? '标签' : field}：${val}`
}

function emptyCondition(): RuleCondition { return { field: 'note', operator: 'contains', value: '' } }
function emptyAction(): RuleAction { return { field: 'categoryId', operation: 'set', value: '' } }

interface RuleModalProps {
  mode: ModalMode
  rule?: SmartRule
  onSave: (data: Omit<SmartRule, 'id' | 'hitCount' | 'lastHitAt' | 'createdAt' | 'updatedAt'>) => void
  onClose: () => void
}

function RuleModal({ mode, rule, onSave, onClose }: RuleModalProps) {
  const categories = useCategoryStore((s) => s.categories).filter((c) => !c.parentId)
  const accounts = useAccountStore((s) => s.accounts)
  const [name, setName] = useState(rule?.name || '')
  const [enabled, setEnabled] = useState(rule?.enabled ?? true)
  const [priority, setPriority] = useState(rule?.priority ?? 1)
  const [conditions, setConditions] = useState<RuleCondition[]>(rule?.conditions || [emptyCondition()])
  const [actions, setActions] = useState<RuleAction[]>(rule?.actions || [emptyAction()])

  const addCondition = () => setConditions([...conditions, emptyCondition()])
  const removeCondition = (i: number) => setConditions(conditions.filter((_, idx) => idx !== i))
  const updateCondition = (i: number, patch: Partial<RuleCondition>) =>
    setConditions(conditions.map((c, idx) => idx === i ? { ...c, ...patch } : c))

  const addAction = () => setActions([...actions, emptyAction()])
  const removeAction = (i: number) => setActions(actions.filter((_, idx) => idx !== i))
  const updateAction = (i: number, patch: Partial<RuleAction>) =>
    setActions(actions.map((a, idx) => idx === i ? { ...a, ...patch } : a))

  const isValid = name.trim() && conditions.some(c => String(c.value).trim()) && actions.some(a => String(a.value).trim())

  const handleSave = () => {
    if (!isValid) return
    onSave({
      name: name.trim(),
      enabled,
      priority,
      conditions: conditions.filter(c => String(c.value).trim()),
      actions: actions.filter(a => String(a.value).trim()),
    })
  }

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 backdrop-blur-sm animate-fade-in" onClick={onClose}>
      <div className="bg-white dark:bg-gray-800 rounded-2xl w-full max-w-sm mx-auto p-5 shadow-xl animate-slide-up max-h-[90vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center justify-between mb-5">
          <h3 className="text-base font-bold text-gray-800 dark:text-white">{mode === 'add' ? '新建规则' : '编辑规则'}</h3>
          <button onClick={onClose} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><X className="w-5 h-5 text-gray-400" /></button>
        </div>

        {/* Name */}
        <div className="mb-3">
          <label className="text-xs text-gray-400 mb-1 block">规则名称</label>
          <input type="text" value={name} onChange={(e) => setName(e.target.value)}
            placeholder="如：餐饮消费自动归类" autoFocus
            className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
        </div>

        {/* Priority + Enabled */}
        <div className="flex items-center gap-3 mb-4">
          <div className="flex-1">
            <label className="text-xs text-gray-400 mb-1 block">优先级（数字越小越优先）</label>
            <input type="number" value={priority} min={1} onChange={(e) => setPriority(Math.max(1, parseInt(e.target.value) || 1))}
              className="w-20 h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 text-center" />
          </div>
          <label className="flex items-center gap-2 pt-5 cursor-pointer" onClick={() => setEnabled(!enabled)}>
            <div className={`relative w-10 h-6 rounded-full transition-colors ${enabled ? 'bg-primary' : 'bg-gray-300 dark:bg-gray-600'}`}>
              <div className={`absolute top-0.5 w-5 h-5 bg-white rounded-full shadow transition-transform ${enabled ? 'translate-x-[18px]' : 'translate-x-0.5'}`} />
            </div>
            <span className="text-sm text-gray-600 dark:text-gray-400">{enabled ? '已启用' : '已禁用'}</span>
          </label>
        </div>

        {/* Conditions */}
        <div className="mb-4">
          <div className="flex items-center justify-between mb-2">
            <label className="text-xs text-gray-400 block">触发条件（满足任一即触发）</label>
            <button onClick={addCondition} className="text-xs text-primary font-medium hover:underline">+ 添加条件</button>
          </div>
          <div className="space-y-2">
            {conditions.map((c, i) => (
              <div key={i} className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3">
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-medium text-gray-400">条件 {i + 1}</span>
                  {conditions.length > 1 && (
                    <button onClick={() => removeCondition(i)} className="text-expense hover:bg-expense/10 p-0.5 rounded"><X className="w-3.5 h-3.5" /></button>
                  )}
                </div>
                <div className="grid grid-cols-3 gap-1.5 mb-1.5">
                  <select value={c.field} onChange={(e) => updateCondition(i, { field: e.target.value as RuleCondition['field'] })}
                    className="h-9 px-2 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    {Object.entries(fieldLabels).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                  </select>
                  <select value={c.operator} onChange={(e) => updateCondition(i, { operator: e.target.value as RuleCondition['operator'] })}
                    className="h-9 px-2 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    {Object.entries(operatorLabels).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                  </select>
                </div>
                <input type="text" value={c.value as string} onChange={(e) => updateCondition(i, { value: e.target.value })}
                  placeholder={c.field === 'amount' ? '输入金额' : c.field === 'timeRange' ? 'YYYY-MM-DD,YYYY-MM-DD' : '输入关键词'}
                  className="w-full h-9 px-3 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
              </div>
            ))}
          </div>
        </div>

        {/* Actions */}
        <div className="mb-5">
          <div className="flex items-center justify-between mb-2">
            <label className="text-xs text-gray-400 block">执行动作</label>
            <button onClick={addAction} className="text-xs text-primary font-medium hover:underline">+ 添加动作</button>
          </div>
          <div className="space-y-2">
            {actions.map((a, i) => (
              <div key={i} className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3">
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-medium text-gray-400">动作 {i + 1}</span>
                  {actions.length > 1 && (
                    <button onClick={() => removeAction(i)} className="text-expense hover:bg-expense/10 p-0.5 rounded"><X className="w-3.5 h-3.5" /></button>
                  )}
                </div>
                <div className="grid grid-cols-2 gap-1.5 mb-1.5">
                  <select value={a.field} onChange={(e) => updateAction(i, { field: e.target.value as RuleAction['field'] })}
                    className="h-9 px-2 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    {Object.entries(actionFieldLabels).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                  </select>
                  <select value={a.operation} onChange={(e) => updateAction(i, { operation: e.target.value as RuleAction['operation'] })}
                    className="h-9 px-2 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    {Object.entries(operationLabels).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                  </select>
                </div>
                {a.field === 'categoryId' ? (
                  <select value={a.value as string} onChange={(e) => updateAction(i, { value: e.target.value })}
                    className="w-full h-9 px-3 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    <option value="">选择分类</option>
                    {categories.map((cat) => <option key={cat.id} value={cat.id}>{cat.name}</option>)}
                  </select>
                ) : a.field === 'accountId' ? (
                  <select value={a.value as string} onChange={(e) => updateAction(i, { value: e.target.value })}
                    className="w-full h-9 px-3 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                    <option value="">选择账户</option>
                    {accounts.map((acc) => <option key={acc.id} value={acc.id}>{acc.name}</option>)}
                  </select>
                ) : (
                  <input type="text" value={a.value as string} onChange={(e) => updateAction(i, { value: e.target.value })}
                    placeholder={a.field === 'tags' ? '用逗号分隔多个标签' : '输入内容'}
                    className="w-full h-9 px-3 text-xs rounded-lg bg-white dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30 placeholder-gray-400" />
                )}
              </div>
            ))}
          </div>
        </div>

        <button onClick={handleSave} disabled={!isValid}
          className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
            isValid ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]' : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
          }`}>
          <Check className="w-4 h-4" /> {mode === 'add' ? '创建规则' : '保存修改'}
        </button>
      </div>
    </div>
  )
}

export default function SmartRulesPage() {
  const navigate = useNavigate()
  const { rules, addRule, updateRule, deleteRule, toggleRule } = useSmartRuleStore()
  const categories = useCategoryStore((s) => s.categories)
  const accounts = useAccountStore((s) => s.accounts)
  const [showModal, setShowModal] = useState(false)
  const [editingRule, setEditingRule] = useState<SmartRule | undefined>(undefined)
  const [showDeleted, setShowDeleted] = useState<string | null>(null)

  const sortedRules = [...rules].sort((a, b) => a.priority - b.priority)

  const handleAdd = () => {
    setEditingRule(undefined)
    setShowModal(true)
  }

  const handleEdit = (rule: SmartRule) => {
    setEditingRule(rule)
    setShowModal(true)
  }

  const handleSave = (data: Omit<SmartRule, 'id' | 'hitCount' | 'lastHitAt' | 'createdAt' | 'updatedAt'>) => {
    if (editingRule) {
      updateRule(editingRule.id, data)
    } else {
      addRule(data)
    }
    setShowModal(false)
  }

  const handleDelete = (rule: SmartRule) => {
    if (showDeleted === rule.id) {
      deleteRule(rule.id)
      setShowDeleted(null)
    } else {
      setShowDeleted(rule.id)
      setTimeout(() => setShowDeleted(null), 3000)
    }
  }

  const getCategoryName = (id: string) => {
    const cat = categories.find((c) => c.id === id)
    return cat ? cat.name : id
  }

  const getAccountName = (id: string) => {
    const acc = accounts.find((a) => a.id === id)
    return acc ? acc.name : id
  }

  const formatActionValue = (a: RuleAction): string => {
    if (a.field === 'categoryId') return getCategoryName(a.value as string)
    if (a.field === 'accountId') return getAccountName(a.value as string)
    if (Array.isArray(a.value)) return a.value.join(', ')
    return a.value as string
  }

  return (
    <div className="px-4 pt-4 pb-6">
      {/* Header */}
      <div className="flex items-center gap-3 mb-6">
        <button onClick={() => navigate(-1)} className="text-sm text-primary font-medium">← 返回</button>
        <h2 className="text-lg font-bold text-gray-800 dark:text-white">智能规则</h2>
        <span className="text-xs text-gray-400 ml-auto">{rules.length}条规则</span>
      </div>

      {/* Info Card */}
      <div className="bg-gradient-to-br from-cyan-500 to-cyan-600 rounded-2xl p-4 text-white shadow-lg shadow-cyan-500/20 mb-4">
        <div className="flex items-center gap-2 mb-2">
          <Brain className="w-5 h-5" />
          <span className="text-sm font-semibold">自动归类，省心记账</span>
        </div>
        <p className="text-xs text-white/80 leading-relaxed">
          设置规则后，新增记账时系统会自动匹配条件并执行对应的操作，如自动设置分类、添加标签等。
        </p>
      </div>

      {/* Rule List */}
      {sortedRules.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-16 text-gray-400">
          <Brain className="w-12 h-12 mb-3 opacity-50" />
          <p className="text-sm font-medium">暂无智能规则</p>
          <p className="text-xs mt-1">点击下方按钮创建第一条规则</p>
        </div>
      ) : (
        <div className="space-y-2">
          {sortedRules.map((rule) => (
            <div key={rule.id} className={`bg-white dark:bg-gray-800 rounded-xl shadow-sm border overflow-hidden transition-all ${
              !rule.enabled ? 'border-gray-100 dark:border-gray-700 opacity-70' : 'border-gray-50 dark:border-gray-700'
            }`}>
              <div className="p-4">
                {/* Title row */}
                <div className="flex items-center justify-between mb-2">
                  <div className="flex items-center gap-2 flex-1 min-w-0">
                    <GripVertical className="w-4 h-4 text-gray-300 flex-shrink-0" />
                    <p className="text-sm font-semibold text-gray-700 dark:text-gray-200 truncate">{rule.name}</p>
                    <span className="text-[10px] px-1.5 py-0.5 rounded-full bg-gray-100 dark:bg-gray-700 text-gray-400 flex-shrink-0">P{rule.priority}</span>
                  </div>
                  <label className="flex-shrink-0 cursor-pointer" onClick={(e) => { e.stopPropagation(); toggleRule(rule.id) }}>
                    <div className={`relative w-9 h-5 rounded-full transition-colors ${rule.enabled ? 'bg-primary' : 'bg-gray-300 dark:bg-gray-600'}`}>
                      <div className={`absolute top-0.5 w-4 h-4 bg-white rounded-full shadow transition-transform ${rule.enabled ? 'translate-x-[17px]' : 'translate-x-0.5'}`} />
                    </div>
                  </label>
                </div>

                {/* Conditions summary */}
                <div className="flex flex-wrap gap-1 mb-1.5">
                  {rule.conditions.map((c, i) => (
                    <span key={i} className="text-[10px] px-2 py-0.5 rounded-full bg-blue-50 dark:bg-blue-900/20 text-blue-500 dark:text-blue-400">
                      {formatConditionSummary(c)}
                    </span>
                  ))}
                </div>

                {/* Actions summary */}
                <div className="flex flex-wrap gap-1 mb-2">
                  {rule.actions.map((a, i) => (
                    <span key={i} className="text-[10px] px-2 py-0.5 rounded-full bg-amber-50 dark:bg-amber-900/20 text-amber-600 dark:text-amber-400">
                      {actionFieldLabels[a.field]} → {formatActionValue(a)}
                    </span>
                  ))}
                </div>

                {/* Footer */}
                <div className="flex items-center justify-between pt-2 border-t border-gray-50 dark:border-gray-700">
                  <div className="flex items-center gap-2 text-[10px] text-gray-400">
                    <span>命中 {rule.hitCount} 次</span>
                    {rule.lastHitAt && (
                      <span>· 最近 {new Date(rule.lastHitAt).toLocaleDateString('zh-CN')}</span>
                    )}
                  </div>
                  <div className="flex gap-1.5">
                    <button onClick={() => handleEdit(rule)}
                      className="px-2.5 py-1 text-[10px] font-medium rounded-lg bg-gray-50 dark:bg-gray-700 text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-600 transition-colors">
                      编辑
                    </button>
                    <button onClick={() => handleDelete(rule)}
                      className={`px-2.5 py-1 text-[10px] font-medium rounded-lg transition-colors ${
                        showDeleted === rule.id
                          ? 'bg-expense text-white'
                          : 'bg-expense/5 text-expense hover:bg-expense/10'
                      }`}>
                      {showDeleted === rule.id ? '确认删除' : <Trash2 className="w-3 h-3" />}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add button */}
      <button onClick={handleAdd}
        className="w-full mt-4 h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all flex items-center justify-center gap-2">
        <Plus className="w-4 h-4" /> 添加规则
      </button>

      {/* Modal */}
      {showModal && (
        <RuleModal
          mode={editingRule ? 'edit' : 'add'}
          rule={editingRule}
          onSave={handleSave}
          onClose={() => setShowModal(false)}
        />
      )}
    </div>
  )
}
