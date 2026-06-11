interface RuleCondition {
  field: 'note' | 'amount' | 'merchant' | 'category' | 'timeRange'
  operator: 'contains' | 'equals' | 'gt' | 'lt' | 'between' | 'regex'
  value: string | number | string[]
}

interface RuleAction {
  field: 'categoryId' | 'tags' | 'accountId' | 'note'
  operation: 'set' | 'append'
  value: string | string[]
}

interface Rule {
  id: number
  name: string
  enabled: boolean
  priority: number
  conditions: RuleCondition[]
  actions: RuleAction[]
}

interface TxContext {
  amount: number
  note: string
  merchant: string
  categoryId: string
  categoryName: string
  date: string
}

function matchCondition(c: RuleCondition, ctx: TxContext): boolean {
  const val = String(c.value)
  let target = ''

  switch (c.field) {
    case 'note':
      target = ctx.note; break
    case 'merchant':
      target = ctx.merchant; break
    case 'amount':
      target = String(ctx.amount); break
    case 'category':
      target = ctx.categoryName; break
    case 'timeRange':
      target = ctx.date; break
  }

  switch (c.operator) {
    case 'contains':
      return target.toLowerCase().includes(val.toLowerCase())
    case 'equals':
      return target.toLowerCase() === val.toLowerCase()
    case 'gt':
      return parseFloat(target) > parseFloat(val)
    case 'lt':
      return parseFloat(target) < parseFloat(val)
    case 'between': {
      const [min, max] = val.split(',').map(s => parseFloat(s.trim()))
      const num = parseFloat(target)
      return !isNaN(num) && !isNaN(min) && !isNaN(max) && num >= min && num <= max
    }
    case 'regex':
      try { return new RegExp(val, 'i').test(target) } catch { return false }
    default:
      return false
  }
}

function applyAction(actions: RuleAction[], categories: { id: string; name: string }[]): Record<string, any> {
  const changes: Record<string, any> = {}
  for (const a of actions) {
    switch (a.field) {
      case 'categoryId': {
        const catId = String(a.value)
        if (catId && categories.some(c => c.id === catId)) {
          changes.category_id = catId
        }
        break
      }
      case 'accountId': {
        changes.account_id = String(a.value)
        break
      }
      case 'tags': {
        const tags = Array.isArray(a.value) ? a.value : String(a.value).split(',').map(t => t.trim()).filter(Boolean)
        if (a.operation === 'set') {
          changes.tags = tags
        } else if (a.operation === 'append') {
          changes.tags = [...(changes.tags || []), ...tags]
        }
        break
      }
      case 'note': {
        if (a.operation === 'set') {
          changes.note = String(a.value)
        } else if (a.operation === 'append') {
          changes.note = (changes.note || '') + String(a.value)
        }
        break
      }
    }
  }
  return changes
}

export interface RuleMatch {
  rule: { id: number; name: string; priority: number }
  appliedChanges: Record<string, any>
}

export function evaluateSmartRules(
  tx: { amount: number; note?: string; merchant?: string; categoryId: number; categoryName: string; date: string },
  rules: Rule[],
  categories: { id: string; name: string }[],
): { matches: RuleMatch[]; combinedChanges: Record<string, any> } {
  const ctx: TxContext = {
    amount: tx.amount,
    note: tx.note || '',
    merchant: tx.merchant || '',
    categoryId: String(tx.categoryId),
    categoryName: tx.categoryName,
    date: tx.date,
  }

  const enabled = rules.filter(r => r.enabled).sort((a, b) => a.priority - b.priority)
  const matches: RuleMatch[] = []
  let combinedChanges: Record<string, any> = {}

  for (const rule of enabled) {
    const matched = rule.conditions.some(c => matchCondition(c, ctx))
    if (!matched) continue

    const changes = applyAction(rule.actions, categories)
    matches.push({
      rule: { id: rule.id, name: rule.name, priority: rule.priority },
      appliedChanges: changes,
    })
    combinedChanges = { ...combinedChanges, ...changes }
  }

  return { matches, combinedChanges }
}
