const api = require('../../utils/api')
const fmt = require('../../utils/format')

Page({
  data: { orders: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const orders = await api.orders()
    this.setData({
      orders: orders.map(o => Object.assign({}, o, {
        time: fmt.dateText(o.createdAt),
        statusText: this.statusText(o.status)
      }))
    })
  },
  statusText(status) {
    return ({
      PENDING: '待支付', PAYING: '支付中', PAID: '已支付', PARTIAL_REFUND: '部分退款',
      REFUNDED: '已退款', CLOSED: '已关闭'
    })[status] || status
  },
  async pay(e) {
    const order = e.currentTarget.dataset.order
    const prepay = await api.prepay(order.id)
    if (!prepay.mock) {
      wx.showToast({ title: '请在微信内完成支付', icon: 'none' })
      return
    }
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '微信支付（演示）',
        content: order.title + '\n支付金额 ¥' + order.payAmount,
        confirmText: '确认支付',
        success: resolve
      })
    })
    if (!res.confirm) return
    await api.mockPay(order.id)
    wx.showToast({ title: '支付成功', icon: 'success' })
    this.load()
  },
  async refund(e) {
    const order = e.currentTarget.dataset.order
    const res = await new Promise(resolve => {
      wx.showModal({
        title: '申请退款',
        content: '退款金额 ¥' + order.payAmount + '，超过 500 元需门店审批。',
        confirmText: '提交退款',
        success: resolve
      })
    })
    if (!res.confirm) return
    const refund = await api.refund(order.id, order.payAmount, '小程序申请退款')
    wx.showToast({ title: refund.status === 'SUCCESS' ? '退款已原路退回' : '已提交审批', icon: 'none' })
    this.load()
  }
})
