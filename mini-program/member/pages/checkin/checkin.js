const api = require('../../utils/api')

Page({
  data: { bookings: [], active: null, index: 0 },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const all = await api.bookings()
    const bookings = all.filter(b => b.status === 'BOOKED' || b.status === 'CONFIRMED')
    this.setData({
      bookings,
      active: bookings[this.data.index] || bookings[0] || null,
      index: 0
    })
  },
  select(e) {
    const index = Number(e.currentTarget.dataset.index)
    this.setData({ index, active: this.data.bookings[index] })
  },
  copy() {
    if (!this.data.active) return
    wx.setClipboardData({ data: this.data.active.qrCode })
  },
  scan() {
    wx.scanCode({
      success: async (res) => {
        try {
          await api.checkin(res.result)
          wx.showToast({ title: '签到成功', icon: 'success' })
          this.load()
        } catch (e) {
          // 错误提示由 api 层处理
        }
      },
      fail: () => wx.showToast({ title: '未扫码', icon: 'none' })
    })
  },
  goSchedule() {
    wx.switchTab({ url: '/pages/schedule/schedule' })
  }
})
