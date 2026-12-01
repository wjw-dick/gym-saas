const api = require('../../utils/api')

Page({
  data: { coaches: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const coaches = await api.coaches()
    this.setData({
      coaches: coaches.map(c => Object.assign({}, c, { initial: (c.name || '教')[0] }))
    })
  }
})
