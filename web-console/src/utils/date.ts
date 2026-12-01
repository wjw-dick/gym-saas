export function localDate(date: Date = new Date()): string {
  const p = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}`
}

export function localDateTime(date: Date = new Date()): string {
  const p = (n: number) => String(n).padStart(2, '0')
  return `${localDate(date)}T${p(date.getHours())}:${p(date.getMinutes())}:${p(date.getSeconds())}`
}

export function localMonth(date: Date = new Date()): string {
  return localDate(date).slice(0, 7)
}

export function addDays(days: number, base: Date = new Date()): string {
  return localDate(new Date(base.getTime() + days * 86400000))
}
