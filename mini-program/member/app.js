App({
  globalData: {
    baseUrl: 'http://127.0.0.1:8080/api',
    tenantCode: 'demo',
    member: null
  },
  onLaunch() {
    const token = wx.getStorageSync('gym_token')
    const member = wx.getStorageSync('gym_member')
    this.globalData.token = token || ''
    this.globalData.member = member || null
    if (!token) {
      wx.reLaunch({ url: '/pages/login/login' })
    }
  }
})
