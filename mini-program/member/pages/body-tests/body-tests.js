const api = require('../../utils/api')

Page({
  data: { tests: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const tests = await api.bodyTests()
    this.setData({ tests })
  }
})
