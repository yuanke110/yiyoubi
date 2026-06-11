export interface ImportRow {
  date: string
  type: 'expense' | 'income'
  amount: number
  categoryName?: string
  merchant?: string
  note?: string
}

export interface ParseResult {
  rows: ImportRow[]
  errors: string[]
  detectedFormat?: string
}

/** Parse a CSV string into rows */
export function parseCSV(text: string): string[][] {
  const lines: string[][] = []
  let current: string[] = []
  let field = ''
  let inQuotes = false

  for (let i = 0; i < text.length; i++) {
    const ch = text[i]
    const next = text[i + 1]

    if (inQuotes) {
      if (ch === '"' && next === '"') {
        field += '"'
        i++
      } else if (ch === '"') {
        inQuotes = false
      } else {
        field += ch
      }
    } else {
      if (ch === '"') {
        inQuotes = true
      } else if (ch === ',') {
        current.push(field.trim())
        field = ''
      } else if (ch === '\n') {
        current.push(field.trim())
        if (current.some((f) => f)) lines.push(current)
        current = []
        field = ''
      } else if (ch === '\r') {
        // skip
      } else {
        field += ch
      }
    }
  }
  if (field.trim() || current.length > 0) {
    current.push(field.trim())
    if (current.some((f) => f)) lines.push(current)
  }
  return lines
}

function detectDateFormat(text: string): string {
  // Try common Chinese date formats
  const m = text.match(/(\d{4})[年/-](\d{1,2})[月/-](\d{1,2})/)
  if (m) return `${m[1]}-${m[2].padStart(2, '0')}-${m[3].padStart(2, '0')}`
  // Try YYYY-MM-DD
  const m2 = text.match(/(\d{4})-(\d{1,2})-(\d{1,2})/)
  if (m2) return text
  // Try MM/DD/YYYY
  const m3 = text.match(/(\d{1,2})\/(\d{1,2})\/(\d{4})/)
  if (m3) return `${m3[3]}-${m3[1].padStart(2, '0')}-${m3[2].padStart(2, '0')}`
  return text
}

/** Try to detect if CSV follows WeChat/Alipay format */
export function detectFormat(rows: string[][]): { format: string; headers: string[] } | null {
  if (rows.length < 2) return null

  const headerText = rows[0].join(',').toLowerCase()

  // WeChat bill: 交易时间, 交易类型, 交易对方, 商品, 金额(元), 支付方式, 当前状态
  if (headerText.includes('交易时间') && headerText.includes('金额') && headerText.includes('交易类型')) {
    return { format: 'wechat', headers: rows[0] }
  }
  // Alipay bill: 交易时间, 交易类型, 交易对方, 商品说明, 金额, 收支, 状态
  if (headerText.includes('交易时间') && headerText.includes('商品说明') && headerText.includes('收支')) {
    return { format: 'alipay', headers: rows[0] }
  }
  // Generic: check if headers contain date/amount keywords
  if (headerText.includes('date') || headerText.includes('amount') || headerText.includes('金额')) {
    return { format: 'csv', headers: rows[0] }
  }

  return null
}

/** Parse WeChat bill rows */
export function parseWeChat(rows: string[][]): ParseResult {
  const result: ParseResult = { rows: [], errors: [] }
  const dataRows = rows.slice(1) // skip header

  // Find column indices
  const headers = rows[0].map((h) => h.toLowerCase())
  const dateIdx = headers.findIndex((h) => h.includes('交易时间'))
  const typeIdx = headers.findIndex((h) => h.includes('交易类型'))
  const amountIdx = headers.findIndex((h) => h.includes('金额'))
  const merchantIdx = headers.findIndex((h) => h.includes('交易对方') || h.includes('商品'))
  const noteIdx = headers.findIndex((h) => h.includes('商品') || h.includes('备注'))

  for (const row of dataRows) {
    try {
      if (row.length < Math.max(dateIdx, typeIdx, amountIdx) + 1) continue

      const date = detectDateFormat(row[dateIdx])
      const typeStr = (row[typeIdx] || '').toLowerCase()
      const rawAmount = (row[amountIdx] || '').replace(/[¥￥,]/g, '')
      const amount = parseFloat(rawAmount)

      if (isNaN(amount) || amount <= 0) {
        result.errors.push(`无法解析金额: ${row[amountIdx]}`)
        continue
      }

      // Determine expense/income from type or sign
      let type: 'expense' | 'income'
      if (typeStr.includes('收入') || typeStr.includes('退款')) {
        type = 'income'
      } else if (typeStr.includes('支出') || typeStr.includes('消费')) {
        type = 'expense'
      } else {
        type = amount >= 0 ? 'expense' : 'income'
      }

      result.rows.push({
        date,
        type,
        amount: Math.abs(amount),
        merchant: merchantIdx >= 0 ? row[merchantIdx] : undefined,
        note: noteIdx >= 0 ? row[noteIdx] : undefined,
      })
    } catch {
      result.errors.push(`解析行失败: ${row.join(', ')}`)
    }
  }

  result.detectedFormat = 'wechat'
  return result
}

/** Parse Alipay bill rows */
export function parseAlipay(rows: string[][]): ParseResult {
  const result: ParseResult = { rows: [], errors: [] }
  const dataRows = rows.slice(1)

  const headers = rows[0].map((h) => h.toLowerCase())
  const dateIdx = headers.findIndex((h) => h.includes('交易时间'))
  const typeIdx = headers.findIndex((h) => h.includes('交易类型') || h.includes('收/支') || h.includes('收支'))
  const amountIdx = headers.findIndex((h) => h.includes('金额'))
  const merchantIdx = headers.findIndex((h) => h.includes('交易对方'))
  const noteIdx = headers.findIndex((h) => h.includes('商品说明') || h.includes('备注'))

  for (const row of dataRows) {
    try {
      if (row.length < Math.max(dateIdx, amountIdx) + 1) continue

      const date = detectDateFormat(row[dateIdx])
      const rawAmount = (row[amountIdx] || '').replace(/[¥￥,]/g, '')
      const amount = parseFloat(rawAmount)

      if (isNaN(amount) || amount <= 0) continue

      let type: 'expense' | 'income' = 'expense'
      if (typeIdx >= 0) {
        const t = (row[typeIdx] || '').toLowerCase()
        if (t.includes('收入') || t.includes('收款')) type = 'income'
        else if (t.includes('支出') || t.includes('付款')) type = 'expense'
      }

      result.rows.push({
        date,
        type,
        amount: Math.abs(amount),
        merchant: merchantIdx >= 0 ? row[merchantIdx] : undefined,
        note: noteIdx >= 0 ? row[noteIdx] : undefined,
      })
    } catch {
      result.errors.push(`解析行失败: ${row.join(', ')}`)
    }
  }

  result.detectedFormat = 'alipay'
  return result
}

/** Parse a generic CSV with column mapping */
export function parseGenericCSV(
  rows: string[][],
  mapping: { dateCol: number; amountCol: number; typeCol?: number; merchantCol?: number; noteCol?: number },
): ParseResult {
  const result: ParseResult = { rows: [], errors: [] }
  const dataRows = rows.slice(1)

  for (const row of dataRows) {
    try {
      const rawAmount = (row[mapping.amountCol] || '').replace(/[¥￥,]/g, '')
      const amount = Math.abs(parseFloat(rawAmount))

      if (isNaN(amount) || amount <= 0) {
        result.errors.push(`无法解析金额: ${row[mapping.amountCol] || ''}`)
        continue
      }

      let type: 'expense' | 'income' = 'expense'
      if (mapping.typeCol !== undefined && mapping.typeCol >= 0 && row[mapping.typeCol]) {
        const t = row[mapping.typeCol].toLowerCase()
        if (t.includes('收入') || t.includes('收入') || t === 'in') type = 'income'
        else type = 'expense'
      }

      const dateStr = row[mapping.dateCol] || ''
      const date = detectDateFormat(dateStr)

      result.rows.push({
        date,
        type,
        amount,
        merchant: mapping.merchantCol !== undefined && row[mapping.merchantCol] ? row[mapping.merchantCol] : undefined,
        note: mapping.noteCol !== undefined && row[mapping.noteCol] ? row[mapping.noteCol] : undefined,
      })
    } catch {
      result.errors.push(`解析行失败: ${row.join(', ')}`)
    }
  }

  result.detectedFormat = 'csv'
  return result
}

/** Main parse entry: detect format then parse */
export function parseImportFile(text: string): ParseResult {
  const rows = parseCSV(text)
  if (rows.length < 2) return { rows: [], errors: ['文件为空或格式不正确'] }

  const detected = detectFormat(rows)
  if (!detected) return { rows: [], errors: ['无法识别文件格式，请确保包含表头行'] }

  switch (detected.format) {
    case 'wechat':
      return parseWeChat(rows)
    case 'alipay':
      return parseAlipay(rows)
    default:
      // Can't auto-parse, return raw rows for manual mapping
      return { rows: [], errors: [], detectedFormat: 'csv' }
  }
}
