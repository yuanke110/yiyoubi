import { useState, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useAccountStore } from '../../stores/useAccountStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import {
  Download, Upload, X, Check, ChevronRight, AlertTriangle, FileText, FileSpreadsheet
} from 'lucide-react'
import { formatAmount } from '../../utils/format'
import { parseCSV, parseImportFile, parseWeChat, parseAlipay, parseGenericCSV } from '../../utils/importParsers'
import type { ImportRow, ParseResult } from '../../utils/importParsers'

type Step = 'upload' | 'preview' | 'mapping' | 'done'

function generateId() {
  return Date.now().toString(36) + Math.random().toString(36).slice(2, 8)
}

export default function ImportPage() {
  const navigate = useNavigate()
  const { addTransaction } = useTransactionStore()
  const { accounts } = useAccountStore()
  const categories = useCategoryStore((s) => s.categories).filter((c) => !c.parentId && c.isActive)

  const fileRef = useRef<HTMLInputElement>(null)
  const [step, setStep] = useState<Step>('upload')
  const [fileName, setFileName] = useState('')
  const [rawRows, setRawRows] = useState<string[][]>([])
  const [parseResult, setParseResult] = useState<ParseResult | null>(null)
  const [selectedAccount, setSelectedAccount] = useState('')
  const [defaultCategory, setDefaultCategory] = useState('')
  const [imported, setImported] = useState(0)
  const [importErrors, setImportErrors] = useState<string[]>([])

  // Column mapping
  const [dateCol, setDateCol] = useState(0)
  const [amountCol, setAmountCol] = useState(1)
  const [typeCol, setTypeCol] = useState<number | undefined>(undefined)
  const [merchantCol, setMerchantCol] = useState<number | undefined>(undefined)
  const [noteCol, setNoteCol] = useState<number | undefined>(undefined)

  const handleFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    setFileName(file.name)
    const text = await file.text()
    const result = parseImportFile(text)
    setRawRows(parseCSV(text))

    if (result.detectedFormat === 'csv' && result.rows.length === 0) {
      // Generic CSV needs manual mapping
      setStep('mapping')
      return
    }

    setParseResult(result)
    setStep('preview')
  }

  const handleAutoParse = (format: 'wechat' | 'alipay') => {
    const result = format === 'wechat' ? parseWeChat(rawRows) : parseAlipay(rawRows)
    setParseResult(result)
    setStep('preview')
  }

  const handleApplyMapping = () => {
    const result = parseGenericCSV(rawRows, { dateCol, amountCol, typeCol, merchantCol, noteCol })
    setParseResult(result)
    setStep('preview')
  }

  const handleImport = async () => {
    if (!parseResult || !selectedAccount) return
    const errors: string[] = []
    let count = 0

    for (const row of parseResult.rows) {
      // Find matching category by name
      let catId = defaultCategory
      if (row.categoryName) {
        const cat = categories.find(
          (c) => c.name.includes(row.categoryName!) || row.categoryName!.includes(c.name),
        )
        if (cat) catId = cat.id
      }

      if (!catId) {
        // Try to find first matching type category
        const fallback = categories.find((c) => c.type === row.type)
        if (fallback) catId = fallback.id
      }

      if (!catId) {
        errors.push(`第${count + 1}条无法确定分类: ${row.note || row.merchant || ''}`)
        continue
      }

      try {
        await addTransaction({
          amount: row.amount,
          type: row.type,
          categoryId: catId,
          accountId: selectedAccount,
          date: row.date,
          note: row.note,
          merchant: row.merchant,
          tags: [],
        })
        count++
      } catch {
        errors.push(`第${count + 1}条导入失败: ${row.note || row.merchant || ''}`)
      }
    }

    setImported(count)
    setImportErrors(errors)
    setStep('done')
  }

  const reset = () => {
    setStep('upload'); setFileName(''); setRawRows([])
    setParseResult(null); setSelectedAccount(''); setDefaultCategory('')
    setImported(0); setImportErrors([])
    setDateCol(0); setAmountCol(1); setTypeCol(undefined)
    setMerchantCol(undefined); setNoteCol(undefined)
  }

  return (
    <div className="px-4 pt-4 pb-6">
      {/* Header */}
      <div className="flex items-center gap-3 mb-6">
        <button onClick={() => step === 'done' ? navigate(-1) : navigate(-1)}
          className="text-sm text-primary font-medium">← 返回</button>
        <h2 className="text-lg font-bold text-gray-800 dark:text-white">导入数据</h2>
      </div>

      {/* Step indicator */}
      <div className="flex items-center gap-2 mb-6">
        {['upload', 'preview', 'done'].map((s, i) => (
          <div key={s} className="flex items-center gap-2 flex-1">
            <div className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold ${
              step === s || (step === 'mapping' && s === 'upload') || (step === 'preview' && (s === 'upload' || s === 'preview'))
              || (step === 'done' && s !== 'done' ? false : step === 'done' && s === 'done')
                ? 'bg-primary text-white' : 'bg-gray-100 dark:bg-gray-700 text-gray-400'
            }`}>
              {step === 'done' && s !== 'done' ? <Check className="w-3.5 h-3.5" /> : i + 1}
            </div>
            <span className="text-[10px] text-gray-400 hidden sm:inline">
              {s === 'upload' ? '上传文件' : s === 'preview' ? '预览确认' : '完成'}
            </span>
            {i < 2 && <div className="flex-1 h-px bg-gray-200 dark:bg-gray-700" />}
          </div>
        ))}
      </div>

      {/* Step: Upload */}
      {step === 'upload' && (
        <>
          <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-50 dark:border-gray-700 p-6 text-center"
            onDragOver={(e) => e.preventDefault()}
            onDrop={async (e) => {
              e.preventDefault()
              const file = e.dataTransfer.files[0]
              if (file) {
                setFileName(file.name)
                const text = await file.text()
                const result = parseImportFile(text)
                setRawRows(parseCSV(text))
                if (result.detectedFormat === 'csv' && result.rows.length === 0) {
                  setStep('mapping')
                  return
                }
                setParseResult(result)
                setStep('preview')
              }
            }}>
            <div className="w-16 h-16 rounded-2xl bg-primary-bg flex items-center justify-center mx-auto mb-4">
              <Upload className="w-8 h-8 text-primary" />
            </div>
            <p className="text-sm font-semibold text-gray-700 dark:text-gray-200 mb-1">上传账单文件</p>
            <p className="text-xs text-gray-400 mb-4">支持 CSV 格式，自动识别微信/支付宝账单</p>
            <button onClick={() => fileRef.current?.click()}
              className="inline-flex items-center gap-2 px-5 h-10 rounded-xl bg-primary text-white text-sm font-semibold shadow-lg shadow-primary/30 hover:opacity-90 transition-all active:scale-[0.98]">
              <Download className="w-4 h-4" /> 选择文件
            </button>
            <input ref={fileRef} type="file" accept=".csv,.txt" className="hidden" onChange={handleFile} />
            {fileName && <p className="text-xs text-gray-400 mt-3">{fileName}</p>}
          </div>

          {/* Quick format guide */}
          <div className="mt-4 bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 p-4">
            <p className="text-xs font-semibold text-gray-500 dark:text-gray-400 mb-3">支持的文件格式</p>
            <div className="space-y-3">
              <div className="flex items-start gap-3">
                <div className="w-8 h-8 rounded-lg bg-green-50 dark:bg-green-900/20 flex items-center justify-center flex-shrink-0"><FileSpreadsheet className="w-4 h-4 text-income" /></div>
                <div>
                  <p className="text-xs font-medium text-gray-700 dark:text-gray-200">微信账单 CSV</p>
                  <p className="text-[10px] text-gray-400">交易时间, 交易类型, 交易对方, 商品, 金额(元), ...</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <div className="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-900/20 flex items-center justify-center flex-shrink-0"><FileText className="w-4 h-4 text-blue-500" /></div>
                <div>
                  <p className="text-xs font-medium text-gray-700 dark:text-gray-200">支付宝账单 CSV</p>
                  <p className="text-[10px] text-gray-400">交易时间, 交易类型, 交易对方, 商品说明, 金额, 收支</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <div className="w-8 h-8 rounded-lg bg-amber-50 dark:bg-amber-900/20 flex items-center justify-center flex-shrink-0"><FileText className="w-4 h-4 text-amber-500" /></div>
                <div>
                  <p className="text-xs font-medium text-gray-700 dark:text-gray-200">通用 CSV</p>
                  <p className="text-[10px] text-gray-400">自定义列映射，支持任意格式</p>
                </div>
              </div>
            </div>
          </div>
        </>
      )}

      {/* Step: Column Mapping (for unrecognized CSV) */}
      {step === 'mapping' && (
        <>
          <div className="bg-amber-50 dark:bg-amber-900/20 rounded-xl p-4 border border-amber-200 dark:border-amber-800 mb-4">
            <div className="flex items-center gap-2 mb-1">
              <AlertTriangle className="w-4 h-4 text-amber-500" />
              <span className="text-xs font-semibold text-amber-700 dark:text-amber-300">无法自动识别格式</span>
            </div>
            <p className="text-[11px] text-amber-600 dark:text-amber-400">请手动选择列对应关系，或选择预设格式</p>
          </div>

          {/* Quick format buttons */}
          <div className="flex gap-2 mb-4">
            <button onClick={() => handleAutoParse('wechat')}
              className="flex-1 py-2 rounded-xl text-xs font-semibold bg-green-50 dark:bg-green-900/20 text-income border border-green-200 dark:border-green-800 hover:bg-green-100 dark:hover:bg-green-900/30 transition-colors">
              微信格式解析
            </button>
            <button onClick={() => handleAutoParse('alipay')}
              className="flex-1 py-2 rounded-xl text-xs font-semibold bg-blue-50 dark:bg-blue-900/20 text-blue-500 border border-blue-200 dark:border-blue-800 hover:bg-blue-100 dark:hover:bg-blue-900/30 transition-colors">
              支付宝格式解析
            </button>
          </div>

          {/* Manual mapping */}
          <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 p-4 space-y-3">
            <p className="text-xs font-semibold text-gray-500 dark:text-gray-400 mb-1">手动列映射</p>
            <p className="text-[10px] text-gray-400">共 {rawRows.length - 1} 条数据，{rawRows[0]?.length || 0} 列</p>

            {/* Preview first row */}
            {rawRows[0] && (
              <div className="bg-gray-50 dark:bg-gray-700 rounded-lg p-2">
                <p className="text-[10px] text-gray-400 mb-1">表头: {rawRows[0].join(' | ')}</p>
                {rawRows[1] && <p className="text-[10px] text-gray-500">首行: {rawRows[1].join(' | ')}</p>}
              </div>
            )}

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[10px] text-gray-400 mb-1 block">日期列</label>
                <select value={dateCol} onChange={(e) => setDateCol(Number(e.target.value))}
                  className="w-full h-9 px-2 text-xs rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none">
                  {rawRows[0]?.map((h, i) => <option key={i} value={i}>{h || `列${i + 1}`}</option>)}
                </select>
              </div>
              <div>
                <label className="text-[10px] text-gray-400 mb-1 block">金额列</label>
                <select value={amountCol} onChange={(e) => setAmountCol(Number(e.target.value))}
                  className="w-full h-9 px-2 text-xs rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none">
                  {rawRows[0]?.map((h, i) => <option key={i} value={i}>{h || `列${i + 1}`}</option>)}
                </select>
              </div>
              <div>
                <label className="text-[10px] text-gray-400 mb-1 block">收支类型列</label>
                <select value={typeCol ?? -1} onChange={(e) => setTypeCol(Number(e.target.value) >= 0 ? Number(e.target.value) : undefined)}
                  className="w-full h-9 px-2 text-xs rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none">
                  <option value={-1}>不指定</option>
                  {rawRows[0]?.map((h, i) => <option key={i} value={i}>{h || `列${i + 1}`}</option>)}
                </select>
              </div>
              <div>
                <label className="text-[10px] text-gray-400 mb-1 block">商家列</label>
                <select value={merchantCol ?? -1} onChange={(e) => setMerchantCol(Number(e.target.value) >= 0 ? Number(e.target.value) : undefined)}
                  className="w-full h-9 px-2 text-xs rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none">
                  <option value={-1}>不指定</option>
                  {rawRows[0]?.map((h, i) => <option key={i} value={i}>{h || `列${i + 1}`}</option>)}
                </select>
              </div>
              <div className="col-span-2">
                <label className="text-[10px] text-gray-400 mb-1 block">备注列</label>
                <select value={noteCol ?? -1} onChange={(e) => setNoteCol(Number(e.target.value) >= 0 ? Number(e.target.value) : undefined)}
                  className="w-full h-9 px-2 text-xs rounded-lg bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none">
                  <option value={-1}>不指定</option>
                  {rawRows[0]?.map((h, i) => <option key={i} value={i}>{h || `列${i + 1}`}</option>)}
                </select>
              </div>
            </div>

            <button onClick={handleApplyMapping}
              className="w-full h-10 rounded-xl bg-primary text-white text-sm font-semibold shadow-lg shadow-primary/30 hover:opacity-90 transition-all active:scale-[0.98] flex items-center justify-center gap-2">
              <Check className="w-4 h-4" /> 应用映射并预览
            </button>
          </div>
        </>
      )}

      {/* Step: Preview */}
      {step === 'preview' && parseResult && (
        <>
          {/* Account & Category select */}
          <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 p-4 mb-4 space-y-3">
            <div>
              <label className="text-xs text-gray-400 mb-1 block">导入到账户</label>
              <select value={selectedAccount} onChange={(e) => setSelectedAccount(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                <option value="">选择账户</option>
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>{a.name} (¥{formatAmount(a.currentBalance)})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="text-xs text-gray-400 mb-1 block">默认分类（未匹配到时使用）</label>
              <select value={defaultCategory} onChange={(e) => setDefaultCategory(e.target.value)}
                className="w-full h-10 px-3 text-sm rounded-xl bg-gray-50 dark:bg-gray-700 border border-gray-100 dark:border-gray-600 focus:outline-none focus:ring-2 focus:ring-primary/30">
                <option value="">自动匹配</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>
          </div>

          {/* Preview table */}
          <div className="bg-white dark:bg-gray-800 rounded-xl shadow-sm border border-gray-50 dark:border-gray-700 overflow-hidden mb-4">
            <div className="px-4 py-3 border-b border-gray-50 dark:border-gray-700 flex items-center justify-between">
              <p className="text-xs font-semibold text-gray-500 dark:text-gray-400">
                预览（共 {parseResult.rows.length} 条）
              </p>
              {parseResult.detectedFormat && (
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-primary-bg text-primary">
                  {parseResult.detectedFormat === 'wechat' ? '微信' : parseResult.detectedFormat === 'alipay' ? '支付宝' : 'CSV'}
                </span>
              )}
            </div>
            <div className="max-h-64 overflow-y-auto">
              <table className="w-full text-xs">
                <thead className="bg-gray-50 dark:bg-gray-700/50">
                  <tr>
                    <th className="px-3 py-2 text-left text-gray-400 font-medium">日期</th>
                    <th className="px-3 py-2 text-left text-gray-400 font-medium">类型</th>
                    <th className="px-3 py-2 text-right text-gray-400 font-medium">金额</th>
                    <th className="px-3 py-2 text-left text-gray-400 font-medium">商家</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-50 dark:divide-gray-700">
                  {parseResult.rows.slice(0, 50).map((row, i) => (
                    <tr key={i} className="hover:bg-gray-50 dark:hover:bg-gray-700/30">
                      <td className="px-3 py-2 text-gray-600 dark:text-gray-400">{row.date}</td>
                      <td className="px-3 py-2">
                        <span className={`text-[10px] px-1.5 py-0.5 rounded-full ${
                          row.type === 'expense' ? 'bg-expense/10 text-expense' : 'bg-income/10 text-income'
                        }`}>{row.type === 'expense' ? '支出' : '收入'}</span>
                      </td>
                      <td className="px-3 py-2 text-right font-medium text-gray-700 dark:text-gray-200">
                        ¥{formatAmount(row.amount)}
                      </td>
                      <td className="px-3 py-2 text-gray-500 truncate max-w-24">{row.merchant || '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {parseResult.rows.length > 50 && (
                <p className="text-center text-[10px] text-gray-400 py-2">仅显示前 50 条，共 {parseResult.rows.length} 条</p>
              )}
            </div>
          </div>

          {/* Errors */}
          {parseResult.errors.length > 0 && (
            <div className="bg-expense/5 rounded-xl p-3 border border-expense/10 mb-4">
              <div className="flex items-center gap-1.5 mb-1">
                <AlertTriangle className="w-3.5 h-3.5 text-expense" />
                <span className="text-xs font-medium text-expense">{parseResult.errors.length} 条解析警告</span>
              </div>
              <div className="max-h-20 overflow-y-auto">
                {parseResult.errors.slice(0, 5).map((err, i) => (
                  <p key={i} className="text-[10px] text-gray-500">{err}</p>
                ))}
              </div>
            </div>
          )}

          <button onClick={handleImport} disabled={!selectedAccount || parseResult.rows.length === 0}
            className={`w-full h-11 rounded-xl font-semibold text-sm transition-all flex items-center justify-center gap-2 ${
              selectedAccount && parseResult.rows.length > 0
                ? 'bg-primary text-white shadow-lg shadow-primary/30 active:scale-[0.98]'
                : 'bg-gray-100 dark:bg-gray-700 text-gray-300 dark:text-gray-600'
            }`}>
            <Check className="w-4 h-4" /> 导入 {parseResult.rows.length} 条账单
          </button>
        </>
      )}

      {/* Step: Done */}
      {step === 'done' && (
        <div className="bg-white dark:bg-gray-800 rounded-2xl shadow-sm border border-gray-50 dark:border-gray-700 p-6 text-center">
          <div className="w-16 h-16 rounded-2xl bg-income/10 flex items-center justify-center mx-auto mb-4">
            <Check className="w-8 h-8 text-income" />
          </div>
          <p className="text-lg font-bold text-gray-800 dark:text-white mb-1">导入完成</p>
          <p className="text-sm text-gray-400 mb-2">成功导入 {imported} 条账单</p>
          {importErrors.length > 0 && (
            <div className="bg-amber-50 dark:bg-amber-900/20 rounded-xl p-3 border border-amber-200 dark:border-amber-800 mb-4 text-left">
              <div className="flex items-center gap-1.5 mb-1">
                <AlertTriangle className="w-3.5 h-3.5 text-amber-500" />
                <span className="text-xs font-medium text-amber-700 dark:text-amber-300">{importErrors.length} 条导入失败</span>
              </div>
              <div className="max-h-20 overflow-y-auto">
                {importErrors.slice(0, 5).map((err, i) => (
                  <p key={i} className="text-[10px] text-gray-500">{err}</p>
                ))}
              </div>
            </div>
          )}
          <div className="flex gap-2">
            <button onClick={reset}
              className="flex-1 h-11 rounded-xl border-2 border-dashed border-gray-200 dark:border-gray-700 text-sm text-gray-400 font-medium hover:border-primary/50 hover:text-primary transition-all">
              继续导入
            </button>
            <button onClick={() => navigate(-1)}
              className="flex-1 h-11 rounded-xl bg-primary text-white text-sm font-semibold shadow-lg shadow-primary/30 hover:opacity-90 transition-all active:scale-[0.98]">
              完成
            </button>
          </div>
        </div>
      )}

      <div className="h-4" />
    </div>
  )
}
