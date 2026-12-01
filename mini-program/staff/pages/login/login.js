const api = require('../../utils/api')

Page({
  data: { tenantCode: 'demo', loginName: 'admin', password: 'Admin@123', loading: false },
  onInput(e) {
    this.setData({ [e.currentTarget.dataset.field]: e.detail.value })
  },
  async submit() {
    this.setData({ loading: true })
    try {
      const data = await api.login({
        tenantCode: this.data.tenantCode,
        loginName: this.data.loginName,
        password: this.data.password
      })
      wx.setStorageSync('staff_token', data.token)
      wx.setStorageSync('staff_user', data.user)
      getApp().globalData.storeId = data.user.storeId || 0
      wx.reLaunch({ url: '/pages/home/home' })
    } finally {
      this.setData({ loading: false })
    }
  }
})
