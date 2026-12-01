const api = require('../../utils/api')
const fmt = require('../../utils/format')

function statusText(status) {
  return ({
    WAITLIST: '候补中',
    PENDING_COACH: '待教练确认',
    CONFIRMED: '已确认',
    CHECKED_IN: '已签到',
    REJECTED: '教练已拒绝',
    NO_SHOW: '已爽约'
  })[status] || '已预约'
}

Page({
  data: {
    home: {},
    bookings: [],
    today: '',
    quick: [
      { title: '约团课', icon: '课', url: '/pages/schedule/schedule', tab: true },
      { title: '约场地', icon: '场', url: '/pages/venues/venues' },
      { title: '签到码', icon: '码', url: '/pages/checkin/checkin' },
      { title: '卡包', icon: '卡', url: '/pages/cards/cards', tab: true },
      { title: '卡券', icon: '券', url: '/pages/coupons/coupons' },
      { title: '订单', icon: '单', url: '/pages/orders/orders', tab: true },
      { title: '消息', icon: '信', url: '/pages/messages/messages' },
      { title: '教练', icon: '教', url: '/pages/coaches/coaches' }
    ]
  },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const [home, bookings] = await Promise.all([api.home(), api.bookings()])
    home.todaySchedules = (home.todaySchedules || []).map(item => {
      const booking = bookings.find(b => b.id === item.id && b.status !== 'CANCELLED')
      return Object.assign({}, item, {
        time: fmt.hhmm(item.startTime),
        booked: !!booking,
        bookingStatus: booking ? booking.status : ''
      })
    })
    this.setData({
      home,
      bookings: bookings.filter(b => b.status !== 'CANCELLED').slice(0, 3).map(b => Object.assign({}, b, {
        statusText: statusText(b.status),
        note: b.status === 'REJECTED' && b.alternativeTime
          ? '建议改约 ' + b.alternativeTime.replace('T', ' ').slice(0, 16) : ''
      })),
      today: fmt.localDate()
    })
  },
  go(e) {
    const item = e.currentTarget.dataset.item
    if (item.tab) wx.switchTab({ url: item.url })
    else wx.navigateTo({ url: item.url })
  },
  async book(e) {
    const item = e.currentTarget.dataset.item
    if (item.booked) {
      wx.switchTab({ url: '/pages/schedule/schedule' })
      return
    }
    const res = await new Promise(resolve => {
      wx.showModal({
        title: item.remainQuota > 0 ? '确认预约' : '加入候补',
        content: item.title + '\n' + fmt.dateText(item.startTime) + ' · ' + item.coachName,
        confirmText: item.remainQuota > 0 ? '预约' : '候补',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.book(item.id)
    wx.showToast({ title: '操作成功', icon: 'success' })
    this.load()
  },
  goSchedule() {
    wx.switchTab({ url: '/pages/schedule/schedule' })
  },
  goLogin() {
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
