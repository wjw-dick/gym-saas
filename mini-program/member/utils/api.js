const app = getApp()

function request(path, method = 'GET', data) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + path,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        Authorization: 'Bearer ' + (wx.getStorageSync('gym_token') || '')
      },
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 10001) {
          wx.removeStorageSync('gym_token')
          wx.removeStorageSync('gym_member')
          wx.reLaunch({ url: '/pages/login/login' })
          reject(body)
          return
        }
        if (body.code === 0) {
          resolve(body.data)
        } else {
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
  login: (data) => request('/app/auth/login', 'POST', data),
  wxLogin: (data) => request('/app/auth/wx-login', 'POST', data),
  smsCode: (phone) => request('/app/auth/sms-code?phone=' + phone),
  home: () => request('/app/home'),
  schedules: (date, storeId) => request('/app/schedules?date=' + date + (storeId ? '&storeId=' + storeId : '')),
  bookings: () => request('/app/bookings'),
  book: (scheduleId) => request('/app/bookings', 'POST', { scheduleId }),
  cancelBooking: (id, reason) => request('/app/bookings/' + id + '/cancel', 'POST', { reason }),
  checkin: (qrCode, storeId) => request('/app/checkin', 'POST', { qrCode, storeId }),
  cards: () => request('/app/cards'),
  cardFlows: (cardId) => request('/app/cards/flows?cardId=' + cardId),
  orders: () => request('/app/orders'),
  prepay: (id) => request('/app/orders/' + id + '/prepay', 'POST', { channel: 'WECHAT' }),
  mockPay: (id) => request('/app/orders/' + id + '/mock-pay', 'POST'),
  refund: (id, amount, reason) => request('/app/orders/' + id + '/refund', 'POST', { amount, reason }),
  coupons: () => request('/app/coupons'),
  receiveCoupon: (id) => request('/app/coupons/' + id + '/receive', 'POST'),
  messages: () => request('/app/messages'),
  readMessage: (id) => request('/app/messages/' + id + '/read', 'PUT'),
  bodyTests: () => request('/app/body-tests'),
  evaluations: () => request('/app/evaluations'),
  evaluate: (data) => request('/app/evaluations', 'POST', data),
  coaches: () => request('/app/coaches'),
  venues: () => request('/app/venues'),
  venueSlots: (id, date) => request('/app/venues/' + id + '/slots?date=' + date),
  bookVenue: (id, slotIds) => request('/app/venues/' + id + '/book', 'POST', { slotIds }),
  profile: () => request('/app/profile')
}
