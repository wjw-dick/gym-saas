const api = require('../../utils/api')

Page({
  data: { tenantCode: 'demo', phone: '13600000001', code: '123456', loading: false },
  onInput(e) { this.setData({ [e.currentTarget.dataset.field]: e.detail.value }) },
  async submit() {
    this.setData({ loading: true })
    try {
      const data = await api.login({ tenantCode: this.data.tenantCode, phone: this.data.phone, code: this.data.code })
      wx.setStorageSync('channel_token', data.token)
      wx.setStorageSync('channel_user', data.user)
      wx.reLaunch({ url: '/pages/home/home' })
    } finally { this.setData({ loading: false }) }
  }
})
