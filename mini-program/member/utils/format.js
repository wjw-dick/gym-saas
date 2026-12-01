function pad(n) {
  return String(n).padStart(2, '0')
}

function localDate(date) {
  const d = date || new Date()
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
}

function addDays(days) {
  return new Date(Date.now() + days * 86400000)
}

function weekday(date) {
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
}

function hhmm(value) {
  return value ? value.slice(11, 16) : ''
}

function dateText(value) {
  return value ? value.replace('T', ' ').slice(5, 16) : ''
}

module.exports = { localDate, addDays, weekday, hhmm, dateText, pad }
