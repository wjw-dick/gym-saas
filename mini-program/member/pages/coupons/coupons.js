const api = require('../../utils/api')

function couponLabel(item) {
  if (item.type === 'DISCOUNT') return '折扣券'
  if (item.type === 'EXPERIENCE') return '体验券'
  return '满减券'
}

function couponValue(item) {
  if (item.type === 'DISCOUNT') return '折扣'
  return '¥' + (item.discount || item.discountAmount || 0)
}

Page({
  data: { mine: [], available: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const data = await api.coupons()
    this.setData({
      mine: (data.mine || []).map(c => Object.assign({}, c, {
        label: couponLabel(c),
        value: couponValue(c),
        threshold: Number(c.threshold || 0) > 0 ? '满 ¥' + c.threshold + ' 可用' : '无门槛',
        statusText: c.status === 'USED' ? '已使用' : c.status === 'EXPIRED' ? '已过期' : '未使用'
      })),
      available: data.available || []
    })
  },
  async receive(e) {
    const id = Number(e.currentTarget.dataset.id)
    await api.receiveCoupon(id)
    wx.showToast({ title: '领取成功', icon: 'success' })
    this.load()
  }
})
