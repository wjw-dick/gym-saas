const pad = n => String(n).padStart(2, '0')
module.exports = {
  localDate(date) {
    const d = date || new Date()
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
  },
  hhmm(value) {
    return value ? value.slice(11, 16) : ''
  }
}
