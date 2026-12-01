export function localDate(date: Date = new Date()): string {
  const p = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}`
}

export function addDays(days: number): Date {
  return new Date(Date.now() + days * 86400000)
}

export function weekdayLabel(date: Date): string {
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
}

export function hhmm(value: string): string {
  return value ? value.slice(11, 16) : ''
}

export function dateText(value: string): string {
  return value ? value.replace('T', ' ').slice(5, 16) : ''
}
