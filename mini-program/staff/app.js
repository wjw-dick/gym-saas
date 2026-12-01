App({
  globalData: { baseUrl: 'http://127.0.0.1:8080/api', storeId: null },
  onLaunch() {
    if (!wx.getStorageSync('staff_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
    }
  }
})
