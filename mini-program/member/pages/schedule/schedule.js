const api = require('../../utils/api')
const fmt = require('../../utils/format')

function statusText(status) {
  return ({
    WAITLIST: '候补中',
    PENDING_COACH: '待教练确认',
    CONFIRMED: '已确认',
    CHECKED_IN: '已签到',
    REJECTED: '已拒绝',
    NO_SHOW: '已爽约'
  })[status] || '已预约'
}

Page({
  data: {
    days: [],
    selectedDate: '',
    tab: 0,
    schedules: [],
    bookings: []
  },
  onLoad() {
    const days = []
    for (let i = 0; i < 7; i++) {
      const date = fmt.addDays(i)
      days.push({
        value: fmt.localDate(date),
        label: i === 0 ? '今天' : i === 1 ? '明天' : fmt.localDate(date).slice(5),
        week: fmt.weekday(date)
      })
    }
    this.setData({ days, selectedDate: fmt.localDate() })
  },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  selectDate(e) {
    this.setData({ selectedDate: e.currentTarget.dataset.value })
    this.load()
  },
  switchTab(e) {
    this.setData({ tab: Number(e.currentTarget.dataset.tab) })
  },
  async load() {
    const [data, bookings] = await Promise.all([
      api.schedules(this.data.selectedDate),
      api.bookings()
    ])
    const schedules = (data.list || []).map(item => {
      const booking = bookings.find(b => b.id === item.id && b.status !== 'CANCELLED')
      return Object.assign({}, item, {
        time: fmt.hhmm(item.startTime),
        dateText: fmt.dateText(item.startTime),
        booked: !!booking,
        bookingStatus: booking ? booking.status : ''
      })
    })
    this.setData({
      schedules,
      bookings: bookings.filter(b => b.status !== 'CANCELLED').map(b => Object.assign({}, b, {
        statusText: statusText(b.status),
        canCancel: ['PENDING_COACH', 'BOOKED', 'CONFIRMED', 'WAITLIST'].includes(b.status),
        canCheckin: ['BOOKED', 'CONFIRMED'].includes(b.status),
        note: b.status === 'PENDING_COACH' ? '等待教练确认'
          : (b.status === 'REJECTED' ? (b.rejectReason || '教练已拒绝')
            + (b.alternativeTime ? '，建议改约 ' + b.alternativeTime.replace('T', ' ').slice(0, 16) : '') : '')
      }))
    })
  },
  async book(e) {
    const item = e.currentTarget.dataset.item
    if (item.booked) {
      this.setData({ tab: 1 })
      return
    }
    const res = await new Promise(resolve => {
      wx.showModal({
        title: item.remainQuota > 0 ? '确认预约' : '加入候补',
        content: item.title + '\n' + item.dateText + ' · ' + item.coachName,
        confirmText: item.remainQuota > 0 ? '预约' : '候补',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.book(item.id)
    wx.showToast({ title: '操作成功', icon: 'success' })
    this.load()
  },
  async cancel(e) {
    const item = e.currentTarget.dataset.item
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '取消预约',
        content: '确认取消「' + item.title + '」？开课前 2 小时内取消计入爽约。',
        confirmText: '取消预约',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.cancelBooking(item.bookingId, '小程序取消')
    wx.showToast({ title: '已取消', icon: 'success' })
    this.load()
  },
  goCheckin() {
    wx.navigateTo({ url: '/pages/checkin/checkin' })
  },
  goSchedule() {
    wx.switchTab({ url: '/pages/schedule/schedule' })
  }
})
