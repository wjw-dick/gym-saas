const api = require('../../utils/api')

Page({
  data: { tenantCode: 'demo', phone: '13700000001', code: '123456', loading: false },
  onInput(e) { this.setData({ [e.currentTarget.dataset.field]: e.detail.value }) },
  async submit() {
    this.setData({ loading: true })
    try {
      const data = await api.login({ tenantCode: this.data.tenantCode, phone: this.data.phone, code: this.data.code })
      wx.setStorageSync('supplier_token', data.token)
      wx.setStorageSync('supplier_user', data.user)
      wx.reLaunch({ url: '/pages/home/home' })
    } finally { this.setData({ loading: false }) }
  }
})
