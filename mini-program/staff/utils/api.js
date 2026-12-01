const app = getApp()

function request(path, method = 'GET', data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + path,
      method,
      data,
      header: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + (wx.getStorageSync('staff_token') || '') },
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 10001) {
          wx.removeStorageSync('staff_token')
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
      fail(err) {
        wx.showToast({ title: '网络异常', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = {
  login: (data) => request('/tenant/auth/login', 'POST', data),
  schedules: (date) => request('/tenant/schedules?page=1&size=50&date=' + date),
  bookings: (date) => request('/tenant/bookings?page=1&size=100&date=' + date),
  pendingBookings: () => request('/tenant/bookings?page=1&size=50&status=PENDING_COACH'),
  coachConfirm: (id) => request('/tenant/bookings/' + id + '/coach-confirm', 'POST'),
  coachReject: (id, data) => request('/tenant/bookings/' + id + '/coach-reject', 'POST', data),
  checkin: (data) => request('/tenant/bookings/checkin', 'POST', data)
}
