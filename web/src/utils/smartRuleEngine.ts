import type { SmartRule, RuleCondition, RuleAction, Transaction } from '../types'

interface MatchContext {
  amount: number
  note: string
  merchant: string
  categoryId: string
  categoryName: string
  date: string
}

function matchCondition(c: RuleCondition, ctx: MatchContext): boolean {
  const val = String(c.value)
  let target = ''

  switch (c.field) {
    case 'note':
      target = ctx.note
      break
    case 'merchant':
      target = ctx.merchant
      break
    case 'amount':
      target = String(ctx.amount)
      break
    case 'category':
      target = ctx.categoryName
      break
    case 'timeRange':
      target = ctx.date
      break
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
      const [min, max] = val.split(',').map((s) => parseFloat(s.trim()))
      const num = parseFloat(target)
      return !isNaN(num) && !isNaN(min) && !isNaN(max) && num >= min && num <= max
    }
    case 'regex':
      try {
        return new RegExp(val, 'i').test(target)
      } catch {
        return false
      }
    default:
      return false
  }
}

function applyAction(actions: RuleAction[], draft: Partial<Transaction>, categories: { id: string; name: string }[]): Partial<Transaction> {
  const result = { ...draft }
  for (const a of actions) {
    switch (a.field) {
      case 'categoryId': {
        const catId = a.value as string
        if (catId && categories.some((c) => c.id === catId)) {
          result.categoryId = catId
        }
        break
      }
      case 'accountId': {
        result.accountId = a.value as string
        break
      }
      case 'tags': {
        const tags = Array.isArray(a.value) ? a.value : String(a.value).split(',').map((t) => t.trim()).filter(Boolean)
        if (a.operation === 'set') {
          result.tags = tags
        } else if (a.operation === 'append') {
          result.tags = [...(result.tags || []), ...tags]
        }
        break
      }
      case 'note': {
        const noteVal = a.value as string
        if (a.operation === 'set') {
          result.note = noteVal
        } else if (a.operation === 'append') {
          result.note = (result.note || '') + noteVal
        }
        break
      }
    }
  }
  return result
}

export interface RuleMatch {
  rule: SmartRule
  appliedChanges: Partial<Transaction>
}

export function evaluateSmartRules(
  draft: Omit<Transaction, 'id' | 'createdAt' | 'updatedAt'>,
  rules: SmartRule[],
  categories: { id: string; name: string }[],
): { modified: Partial<Transaction>; matches: RuleMatch[] } {
  const ctx: MatchContext = {
    amount: draft.amount,
    note: draft.note || '',
    merchant: draft.merchant || '',
    categoryId: draft.categoryId,
    categoryName: categories.find((c) => c.id === draft.categoryId)?.name || '',
    date: draft.date,
  }

  const enabled = rules.filter((r) => r.enabled).sort((a, b) => a.priority - b.priority)
  let modified: Partial<Transaction> = {}
  const matches: RuleMatch[] = []

  for (const rule of enabled) {
    const matched = rule.conditions.some((c) => matchCondition(c, ctx))
    if (!matched) continue

    const changes = applyAction(rule.actions, { ...modified, ...draft }, categories)
    matches.push({ rule, appliedChanges: changes })
    modified = { ...modified, ...changes }
  }

  return { modified, matches }
}
