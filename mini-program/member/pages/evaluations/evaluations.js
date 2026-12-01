const api = require('../../utils/api')

Page({
  data: { bookings: [], evaluations: [], scheduleIndex: 0, score: 5, content: '', submitting: false },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const [bookings, evaluations] = await Promise.all([api.bookings(), api.evaluations()])
    const checkin = bookings.filter(b => b.status === 'CHECKED_IN').map(b => Object.assign({}, b, {
      label: b.title + ' · ' + (b.startTime || '').replace('T', ' ').slice(0, 16)
    }))
    this.setData({
      bookings: checkin,
      evaluations: evaluations.map(e => Object.assign({}, e, {
        timeText: (e.createdAt || '').replace('T', ' ').slice(0, 16)
      }))
    })
  },
  onPick(e) {
    this.setData({ scheduleIndex: Number(e.detail.value) })
  },
  onScore(e) {
    this.setData({ score: Number(e.currentTarget.dataset.score) })
  },
  onContent(e) {
    this.setData({ content: e.detail.value })
  },
  async submit() {
    const booking = this.data.bookings[this.data.scheduleIndex]
    if (!booking) {
      wx.showToast({ title: '暂无可评价课程', icon: 'none' })
      return
    }
    if (this.data.submitting) return
    this.setData({ submitting: true })
    try {
      await api.evaluate({ scheduleId: booking.scheduleId, score: this.data.score, content: this.data.content })
      wx.showToast({ title: '评价成功', icon: 'success' })
      this.setData({ content: '', score: 5 })
      this.load()
    } finally {
      this.setData({ submitting: false })
    }
  }
})
