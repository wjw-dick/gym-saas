const api = require('../../utils/api')
const fmt = require('../../utils/format')

Page({
  data: { venues: [], venueId: null, date: '', slots: [], selectedIds: [], amount: 0, submitting: false },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const venues = await api.venues()
    this.setData({ venues, date: fmt.localDate() })
    if (!venues.length) return
    const keep = this.data.venueId && venues.some(v => v.id === this.data.venueId)
    const id = keep ? this.data.venueId : venues[0].id
    await this.pickById(id)
  },
  pick(e) {
    this.pickById(Number(e.currentTarget.dataset.id))
  },
  async pickById(id) {
    this.setData({ venueId: id, selectedIds: [], amount: 0 })
    const slots = await api.venueSlots(id, this.data.date)
    this.setData({ slots: slots.map(s => Object.assign({}, s, { selected: false })) })
  },
  toggle(e) {
    const id = Number(e.currentTarget.dataset.id)
    const slots = this.data.slots.map(s => {
      if (s.id !== id) return s
      if (s.status !== 'FREE') {
        wx.showToast({ title: '该时段已被占用', icon: 'none' })
        return s
      }
      return Object.assign({}, s, { selected: !s.selected })
    })
    const selectedIds = slots.filter(s => s.selected).map(s => s.id)
    const amount = slots.filter(s => s.selected).reduce((sum, s) => sum + Number(s.price), 0)
    this.setData({ slots, selectedIds, amount })
  },
  async submit() {
    if (!this.data.selectedIds.length) {
      wx.showToast({ title: '请选择时段', icon: 'none' })
      return
    }
    if (this.data.submitting) return
    this.setData({ submitting: true })
    try {
      const res = await api.bookVenue(this.data.venueId, this.data.selectedIds)
      const modal = await new Promise(resolve => {
        wx.showModal({
          title: '时段已锁定',
          content: '订单 ' + res.orderNo + '\n金额 ¥' + res.amount + '，15 分钟内未支付将自动释放',
          confirmText: '立即支付',
          cancelText: '稍后支付',
          success: resolve
        })
      })
      if (modal.confirm) {
        await api.mockPay(res.orderId)
        wx.showToast({ title: '支付成功', icon: 'success' })
      }
      this.load()
    } finally {
      this.setData({ submitting: false })
    }
  }
})
