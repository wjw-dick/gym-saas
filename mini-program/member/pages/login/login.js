const api = require('../../utils/api')

Page({
  data: {
    tenantCode: 'demo',
    phone: '13800000001',
    code: '123456',
    loading: false
  },
  onInput(e) {
    this.setData({ [e.currentTarget.dataset.field]: e.detail.value })
  },
  async sendCode() {
    if (!/^1\d{10}$/.test(this.data.phone)) {
      wx.showToast({ title: '请输入 11 位手机号', icon: 'none' })
      return
    }
    const result = await api.smsCode(this.data.phone)
    this.setData({ code: result.code })
    wx.showToast({ title: '验证码 ' + result.code, icon: 'none' })
  },
  async submit() {
    if (!this.data.tenantCode || !this.data.phone || !this.data.code) {
      wx.showToast({ title: '请填写完整', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    try {
      const data = await api.login({
        tenantCode: this.data.tenantCode,
        phone: this.data.phone,
        code: this.data.code
      })
      wx.setStorageSync('gym_token', data.token)
      wx.setStorageSync('gym_member', data.member)
      getApp().globalData.token = data.token
      getApp().globalData.member = data.member
      wx.reLaunch({ url: '/pages/home/home' })
    } finally {
      this.setData({ loading: false })
    }
  },
  wxLogin() {
    wx.login({
      success: async (res) => {
        if (!res.code) {
          wx.showToast({ title: '微信登录失败', icon: 'none' })
          return
        }
        try {
          const data = await api.wxLogin({ tenantCode: this.data.tenantCode, code: res.code })
          wx.setStorageSync('gym_token', data.token)
          wx.setStorageSync('gym_member', data.member)
          getApp().globalData.token = data.token
          getApp().globalData.member = data.member
          wx.reLaunch({ url: '/pages/home/home' })
        } catch (e) {
          // 演示错误已由 api 层提示
        }
      },
      fail: () => wx.showToast({ title: '当前环境不支持微信登录', icon: 'none' })
    })
  }
})
