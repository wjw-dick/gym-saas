const app = getApp()

function request(path, method = 'GET', data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + path,
      method,
      data,
      header: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + (wx.getStorageSync('channel_token') || '') },
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 10001) {
          wx.removeStorageSync('channel_token')
          wx.reLaunch({ url: '/pages/login/login' })
          reject(body)
          return
        }
        if (body.code === 0) resolve(body.data)
        else { wx.showToast({ title: body.message || '请求失败', icon: 'none' }); reject(body) }
      },
      fail(err) { wx.showToast({ title: '网络异常', icon: 'none' }); reject(err) }
    })
  })
}

module.exports = {
  login: (data) => request('/channel/auth/login', 'POST', data),
  reports: () => request('/channel/reports?page=1&size=50'),
  summary: () => request('/channel/summary'),
  commissions: () => request('/channel/commissions'),
  withdrawals: () => request('/channel/withdrawals'),
  applyWithdrawal: (data) => request('/channel/withdrawals', 'POST', data),
  subChannels: () => request('/channel/sub-channels'),
  submit: (data) => request('/channel/reports', 'POST', data)
}
