const api = require('../../utils/api')

Page({
  data: {
    profile: {},
    cards: [],
    bookings: [],
    unread: 0,
    member: {}
  },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ member: wx.getStorageSync('gym_member') || {} })
    this.load()
  },
  async load() {
    const [profile, cards, bookings] = await Promise.all([api.profile(), api.cards(), api.bookings()])
    this.setData({
      profile,
      cards,
      bookings: bookings.filter(b => b.status !== 'CANCELLED')
    })
  },
  goCheckin() {
    wx.navigateTo({ url: '/pages/checkin/checkin' })
  },
  goCards() {
    wx.switchTab({ url: '/pages/cards/cards' })
  },
  goOrders() {
    wx.switchTab({ url: '/pages/orders/orders' })
  },
  goVenues() {
    wx.navigateTo({ url: '/pages/venues/venues' })
  },
  goCoupons() {
    wx.navigateTo({ url: '/pages/coupons/coupons' })
  },
  goBodyTests() {
    wx.navigateTo({ url: '/pages/body-tests/body-tests' })
  },
  goMessages() {
    wx.navigateTo({ url: '/pages/messages/messages' })
  },
  goEvaluations() {
    wx.navigateTo({ url: '/pages/evaluations/evaluations' })
  },
  goCoaches() {
    wx.navigateTo({ url: '/pages/coaches/coaches' })
  },
  async showBodyTests() {
    const tests = await api.bodyTests()
    if (!tests.length) {
      wx.showModal({ title: '体测记录', content: '暂无体测记录，可联系教练录入。', showCancel: false })
      return
    }
    const latest = tests[0]
    wx.showModal({
      title: '最近体测 ' + latest.testDate,
      content: '体重 ' + (latest.weight || '-') + 'kg · 体脂 ' + (latest.bodyFat || '-') + '%\n肌肉 ' + (latest.muscle || '-') + 'kg · 腰围 ' + (latest.waist || '-') + 'cm',
      showCancel: false
    })
  },
  async showMessages() {
    const messages = await api.messages()
    if (!messages.length) {
      wx.showModal({ title: '消息中心', content: '暂无消息', showCancel: false })
      return
    }
    wx.showModal({
      title: '消息中心',
      content: messages.slice(0, 3).map(m => m.title).join('\n'),
      showCancel: false
    })
  },
  logout() {
    wx.removeStorageSync('gym_token')
    wx.removeStorageSync('gym_member')
    getApp().globalData.token = ''
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
