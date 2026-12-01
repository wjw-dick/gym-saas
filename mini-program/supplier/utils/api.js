const app = getApp()

function request(path, method = 'GET', data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + path,
      method,
      data,
      header: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + (wx.getStorageSync('supplier_token') || '') },
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 10001) {
          wx.removeStorageSync('supplier_token')
          wx.reLaunch({ url: '/pages/login/login' })
          reject(body)
          return
        }
        if (body.code === 0) resolve(body.data)
        else {
          wx.showToast({ title: body.message || '请求失败', icon: 'none' })
          reject(body)
        }
      },
      fail(err) { wx.showToast({ title: '网络异常', icon: 'none' }); reject(err) }
    })
  })
}

module.exports = {
  login: (data) => request('/supplier/auth/login', 'POST', data),
  orders: () => request('/supplier/orders?page=1&size=50'),
  statements: () => request('/supplier/statements')
}
