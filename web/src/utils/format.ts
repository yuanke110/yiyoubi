import { format, parseISO, startOfWeek, startOfMonth, endOfWeek, endOfMonth, eachDayOfInterval, isSameDay, isToday, isSameMonth } from 'date-fns'
import { zhCN } from 'date-fns/locale'

export function formatAmount(amount: number): string {
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function formatDate(dateStr: string, fmt: string = 'MM月dd日'): string {
  return format(parseISO(dateStr), fmt, { locale: zhCN })
}

export function formatTime(dateStr: string): string {
  return format(parseISO(dateStr), 'HH:mm')
}

export function getToday(): string {
  return format(new Date(), 'yyyy-MM-dd')
}

export function getCurrentMonth(): string {
  return format(new Date(), 'yyyy-MM')
}

export function getWeekRange(date: Date = new Date()): { start: Date; end: Date } {
  return {
    start: startOfWeek(date, { weekStartsOn: 1 }),
    end: endOfWeek(date, { weekStartsOn: 1 }),
  }
}

export function getMonthRange(date: Date = new Date()): { start: Date; end: Date } {
  return {
    start: startOfMonth(date),
    end: endOfMonth(date),
  }
}

export function getDaysInMonth(date: Date): Date[] {
  const { start, end } = getMonthRange(date)
  return eachDayOfInterval({ start, end })
}

export function getYearRange(date: Date = new Date()): { start: Date; end: Date } {
  const year = date.getFullYear()
  return { start: new Date(year, 0, 1), end: new Date(year, 11, 31) }
}

export function getMonthsInYear(date: Date): Date[] {
  const year = date.getFullYear()
  return Array.from({ length: 12 }, (_, i) => new Date(year, i, 1))
}

export { isSameDay, isToday, isSameMonth, format, parseISO }
