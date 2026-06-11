import { useState, useMemo } from 'react'
import { TrendingUp, TrendingDown, Calendar, ChevronLeft, ChevronRight } from 'lucide-react'
import { useTransactionStore } from '../../stores/useTransactionStore'
import { useCategoryStore } from '../../stores/useCategoryStore'
import { formatAmount, formatDate, format, getWeekRange, getMonthRange, getYearRange, getDaysInMonth, getMonthsInYear, isSameDay, isToday, isSameMonth, parseISO } from '../../utils/format'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell, LineChart, Line, CartesianGrid } from 'recharts'

type Period = 'week' | 'month' | 'year'

const CHART_COLORS = ['#f59e0b', '#3b82f6', '#ec4899', '#8b5cf6', '#14b8a6', '#f97316', '#ef4444', '#6366f1', '#06b6d4', '#a855f7']

export default function ReportsPage() {
  const [period, setPeriod] = useState<Period>('month')
  const [currentDate, setCurrentDate] = useState(new Date())
  const { transactions } = useTransactionStore()
  const { getCategoryById } = useCategoryStore()

  const range = period === 'week' ? getWeekRange(currentDate) : period === 'month' ? getMonthRange(currentDate) : getYearRange(currentDate)
  const filtered = transactions.filter((tx) => {
    const d = new Date(tx.date)
    return d >= range.start && d <= range.end && tx.type === 'expense'
  })

  const totalExpense = filtered.reduce((s, t) => s + t.amount, 0)
  const totalIncome = transactions.filter((tx) => {
    const d = new Date(tx.date)
    return d >= range.start && d <= range.end && tx.type === 'income'
  }).reduce((s, t) => s + t.amount, 0)

  const daysInRange = useMemo(() => {
    if (period === 'year') return getMonthsInYear(currentDate)
    if (period === 'month') return getDaysInMonth(currentDate)
    const d = []
    let day = new Date(range.start)
    while (day <= range.end) {
      d.push(new Date(day))
      day.setDate(day.getDate() + 1)
    }
    return d
  }, [period, currentDate])

  const dailyData = daysInRange.map((day) => {
    if (period === 'year') {
      const year = day.getFullYear()
      const month = day.getMonth()
      const monthTotal = filtered.filter((t) => {
        const d = parseISO(t.date)
        return d.getFullYear() === year && d.getMonth() === month
      }).reduce((s, t) => s + t.amount, 0)
      return { date: `${month + 1}月`, amount: monthTotal }
    }
    const dateStr = format(day, 'yyyy-MM-dd')
    const dayTotal = filtered.filter((t) => t.date === dateStr).reduce((s, t) => s + t.amount, 0)
    return { date: dateStr.slice(5), amount: dayTotal }
  })

  const categoryTotals = useMemo(() => {
    const map = new Map<string, number>()
    filtered.forEach((tx) => {
      map.set(tx.categoryId, (map.get(tx.categoryId) || 0) + tx.amount)
    })
    return Array.from(map.entries())
      .map(([id, amount]) => ({ id, name: getCategoryById(id)?.name || '未知', amount, color: getCategoryById(id)?.color || '#6b7280' }))
      .sort((a, b) => b.amount - a.amount)
  }, [filtered])

  const prev = () => {
    const d = new Date(currentDate)
    if (period === 'year') d.setFullYear(d.getFullYear() - 1)
    else if (period === 'week') d.setDate(d.getDate() - 7)
    else d.setMonth(d.getMonth() - 1)
    setCurrentDate(d)
  }

  const next = () => {
    const d = new Date(currentDate)
    if (period === 'year') d.setFullYear(d.getFullYear() + 1)
    else if (period === 'week') d.setDate(d.getDate() + 7)
    else d.setMonth(d.getMonth() + 1)
    setCurrentDate(d)
  }

  const title = period === 'year'
    ? `${currentDate.getFullYear()}年`
    : period === 'month'
    ? `${currentDate.getFullYear()}年${currentDate.getMonth() + 1}月`
    : `${formatDate(range.start.toISOString(), 'MM月dd日')} - ${formatDate(range.end.toISOString(), 'MM月dd日')}`

  // Calendar data
  const calendarDays = period === 'month' ? getDaysInMonth(currentDate) : []
  const firstDayOfMonth = new Date(currentDate.getFullYear(), currentDate.getMonth(), 1).getDay()

  return (
    <div className="px-4 pt-4 space-y-4">
      {/* Header */}
      <div className="flex items-center justify-between mb-2">
        <div className="flex gap-2">
          <button
            onClick={() => setPeriod('week')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${period === 'week' ? 'bg-primary text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}
          >周报</button>
          <button
            onClick={() => setPeriod('month')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${period === 'month' ? 'bg-primary text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}
          >月报</button>
          <button
            onClick={() => setPeriod('year')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${period === 'year' ? 'bg-primary text-white shadow-sm' : 'bg-gray-100 dark:bg-gray-800 text-gray-400'}`}
          >年报</button>
        </div>
      </div>

      {/* Date Navigation */}
      <div className="flex items-center justify-between bg-white dark:bg-gray-800 rounded-xl px-4 py-3 shadow-sm border border-gray-50 dark:border-gray-700">
        <button onClick={prev} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><ChevronLeft className="w-5 h-5 text-gray-400" /></button>
        <div className="flex items-center gap-2">
          <Calendar className="w-4 h-4 text-primary" />
          <span className="text-sm font-medium text-gray-700 dark:text-gray-200">{title}</span>
        </div>
        <button onClick={next} className="p-1 hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"><ChevronRight className="w-5 h-5 text-gray-400" /></button>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-2 gap-3">
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <div className="flex items-center gap-2 mb-2">
            <div className="p-1.5 bg-expense/10 rounded-lg"><TrendingDown className="w-4 h-4 text-expense" /></div>
            <span className="text-xs text-gray-400">总支出</span>
          </div>
          <p className="text-xl font-bold text-expense">¥{formatAmount(totalExpense)}</p>
        </div>
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <div className="flex items-center gap-2 mb-2">
            <div className="p-1.5 bg-income/10 rounded-lg"><TrendingUp className="w-4 h-4 text-income" /></div>
            <span className="text-xs text-gray-400">总收入</span>
          </div>
          <p className="text-xl font-bold text-income">¥{formatAmount(totalIncome)}</p>
        </div>
      </div>

      {/* Daily Trend Chart */}
      <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
        <h3 className="text-sm font-semibold text-gray-700 dark:text-gray-200 mb-3">{period === 'year' ? '每月支出趋势' : '每日支出趋势'}</h3>
        <div className="h-48">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={dailyData} barCategoryGap="20%">
              <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
              <YAxis hide />
              <Tooltip
                contentStyle={{ borderRadius: 12, border: 'none', boxShadow: '0 4px 12px rgba(0,0,0,0.1)', fontSize: 12 }}
                formatter={(value) => [`¥${formatAmount(Number(value))}`, '支出']}
              />
              <Bar dataKey="amount" fill="#0891b2" radius={[6, 6, 0, 0]} maxBarSize={24} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Category Pie Chart */}
      {categoryTotals.length > 0 && (
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <h3 className="text-sm font-semibold text-gray-700 dark:text-gray-200 mb-3">分类支出占比</h3>
          <div className="flex items-center gap-4">
            <div className="w-36 h-36 flex-shrink-0">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={categoryTotals} cx="50%" cy="50%" innerRadius={28} outerRadius={52} paddingAngle={3} dataKey="amount" nameKey="name">
                    {categoryTotals.map((entry, i) => (
                      <Cell key={entry.id} fill={entry.color || CHART_COLORS[i % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip
                    contentStyle={{ borderRadius: 12, border: 'none', boxShadow: '0 4px 12px rgba(0,0,0,0.1)', fontSize: 12 }}
                    formatter={(value, name) => [`¥${formatAmount(Number(value))}`, name]}
                  />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <div className="flex-1 space-y-1.5">
              {categoryTotals.slice(0, 6).map((cat, i) => (
                <div key={cat.id} className="flex items-center justify-between text-xs">
                  <div className="flex items-center gap-1.5">
                    <div className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: cat.color || CHART_COLORS[i] }} />
                    <span className="text-gray-500">{cat.name}</span>
                  </div>
                  <span className="font-medium text-gray-700 dark:text-gray-300">¥{formatAmount(cat.amount)}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Category Ranking */}
      <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
        <h3 className="text-sm font-semibold text-gray-700 dark:text-gray-200 mb-3">分类支出排行</h3>
        <div className="h-48">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={categoryTotals.slice(0, 8)} layout="vertical" barCategoryGap="30%">
              <XAxis type="number" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
              <YAxis type="category" dataKey="name" tick={{ fontSize: 11, fill: '#6b7280' }} axisLine={false} tickLine={false} width={50} />
              <Tooltip
                contentStyle={{ borderRadius: 12, border: 'none', boxShadow: '0 4px 12px rgba(0,0,0,0.1)', fontSize: 12 }}
                formatter={(value) => [`¥${formatAmount(Number(value))}`, '支出']}
              />
              <Bar dataKey="amount" radius={[0, 6, 6, 0]} maxBarSize={18}>
                {categoryTotals.slice(0, 8).map((entry, i) => (
                  <Cell key={entry.id} fill={entry.color || CHART_COLORS[i % CHART_COLORS.length]} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Calendar View */}
      {period === 'month' && (
        <div className="bg-white dark:bg-gray-800 rounded-xl p-4 shadow-sm border border-gray-50 dark:border-gray-700">
          <h3 className="text-sm font-semibold text-gray-700 dark:text-gray-200 mb-3">日历视图</h3>
          <div className="grid grid-cols-7 gap-1">
            {['一', '二', '三', '四', '五', '六', '日'].map((d) => (
              <div key={d} className="text-center text-xs text-gray-400 py-1 font-medium">{d}</div>
            ))}
            {Array.from({ length: firstDayOfMonth === 0 ? 6 : firstDayOfMonth - 1 }).map((_, i) => (
              <div key={`empty-${i}`} />
            ))}
            {calendarDays.map((day) => {
              const dateStr = format(day, 'yyyy-MM-dd')
              const dayTransactions = filtered.filter((t) => t.date === dateStr)
              const dayTotal = dayTransactions.reduce((s, t) => s + t.amount, 0)
              const isCurrent = isToday(day)
              return (
                <div
                  key={dateStr}
                  className={`text-center py-2 rounded-lg text-xs relative ${isCurrent ? 'bg-primary-bg ring-1 ring-primary' : 'hover:bg-gray-50 dark:hover:bg-gray-700'}`}
                >
                  <span className={`font-medium ${isCurrent ? 'text-primary' : 'text-gray-600 dark:text-gray-400'}`}>
                    {day.getDate()}
                  </span>
                  {dayTotal > 0 && (
                    <p className="text-[9px] text-expense font-medium mt-0.5 leading-tight">¥{dayTotal.toFixed(0)}</p>
                  )}
                </div>
              )
            })}
          </div>
        </div>
      )}

      <div className="h-4" />
    </div>
  )
}
