const api = require('../../utils/api')

Page({
  data: { user: {}, orders: [], statements: [] },
  onShow() {
    if (!wx.getStorageSync('supplier_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: wx.getStorageSync('supplier_user') || {} })
    this.load()
  },
  async load() {
    const [orders, statements] = await Promise.all([api.orders(), api.statements()])
    this.setData({ orders: orders.records || [], statements })
  },
  logout() {
    wx.removeStorageSync('supplier_token')
    wx.removeStorageSync('supplier_user')
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
