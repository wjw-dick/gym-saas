const api = require('../../utils/api')
const fmt = require('../../utils/format')

Page({
  data: { user: {}, date: '', schedules: [], bookings: [], pending: [], stats: { booked: 0, checkedIn: 0 } },
  onShow() {
    if (!wx.getStorageSync('staff_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: wx.getStorageSync('staff_user') || {} })
    this.load()
  },
  async load() {
    const date = fmt.localDate()
    const [scheduleData, bookingData, pendingData] = await Promise.all([
      api.schedules(date), api.bookings(date), api.pendingBookings()
    ])
    const bookings = bookingData.records || []
    const schedules = (scheduleData.records || []).map(s => Object.assign({}, s, {
      time: fmt.hhmm(s.startTime),
      checkedIn: bookings.filter(b => b.scheduleId === s.id && b.status === 'CHECKED_IN').length,
      booked: bookings.filter(b => b.scheduleId === s.id && b.status !== 'CANCELLED').length
    }))
    this.setData({
      date,
      schedules,
      bookings: bookings.slice(0, 20),
      pending: (pendingData.records || []).map(b => Object.assign({}, b, {
        timeText: (b.startTime || '').replace('T', ' ').slice(0, 16)
      })),
      stats: {
        booked: bookings.filter(b => b.status !== 'CANCELLED').length,
        checkedIn: bookings.filter(b => b.status === 'CHECKED_IN').length
      }
    })
  },
  async confirmPt(e) {
    const item = e.currentTarget.dataset.item
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '确认私教预约',
        content: item.memberName + ' · ' + item.courseTitle + '\n' + item.timeText,
        confirmText: '确认接课',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.coachConfirm(item.id)
    wx.showToast({ title: '已确认', icon: 'success' })
    this.load()
  },
  async rejectPt(e) {
    const item = e.currentTarget.dataset.item
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '拒绝私教预约',
        editable: true,
        placeholderText: '填写拒绝原因，如时间冲突',
        confirmText: '确认拒绝',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.coachReject(item.id, { reason: res.content || '教练时间冲突', alternativeTime: null })
    wx.showToast({ title: '已拒绝并释放名额', icon: 'success' })
    this.load()
  },
  scan() {
    wx.scanCode({
      success: async (res) => {
        try {
          const result = await api.checkin({ qrCode: res.result, storeId: this.data.user.storeId || undefined })
          wx.showModal({
            title: '核销成功',
            content: '签到状态：' + result.status + (result.message ? '\n' + result.message : ''),
            showCancel: false
          })
          this.load()
        } catch (e) {
          // 错误提示由 api 层处理
        }
      },
      fail: () => wx.showToast({ title: '未扫码', icon: 'none' })
    })
  },
  showRoster(e) {
    const schedule = e.currentTarget.dataset.item
    const rows = this.data.bookings.filter(b => b.scheduleId === schedule.id)
    if (!rows.length) {
      wx.showModal({ title: schedule.title, content: '暂无预约', showCancel: false })
      return
    }
    wx.showModal({
      title: schedule.title + ' 名单',
      content: rows.map(r => r.memberName + ' · ' + (r.status === 'CHECKED_IN' ? '已签到' : '待签到')).join('\n'),
      showCancel: false
    })
  },
  logout() {
    wx.removeStorageSync('staff_token')
    wx.removeStorageSync('staff_user')
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
