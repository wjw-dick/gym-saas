App({
  globalData: { baseUrl: 'http://127.0.0.1:8080/api' },
  onLaunch() {
    if (!wx.getStorageSync('supplier_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
    }
  }
})
