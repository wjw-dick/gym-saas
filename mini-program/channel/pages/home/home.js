const api = require('../../utils/api')

Page({
  data: {
    user: {}, summary: {}, reports: [], commissions: [], withdrawals: [], subChannels: [],
    form: { customerName: '', customerPhone: '', amount: '' },
    withdrawForm: { amount: '', accountName: '', accountNo: '', bankName: '' }
  },
  onShow() {
    if (!wx.getStorageSync('channel_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user: wx.getStorageSync('channel_user') || {} })
    this.load()
  },
  async load() {
    const [summary, reports, commissions, withdrawals, subChannels] = await Promise.all([
      api.summary(), api.reports(), api.commissions(), api.withdrawals(), api.subChannels()
    ])
    this.setData({
      summary,
      reports: reports.records || [],
      commissions,
      withdrawals: withdrawals.map(w => Object.assign({}, w, {
        timeText: (w.createdAt || '').replace('T', ' ').slice(0, 16),
        statusText: w.status === 'PAID' ? '已打款' : w.status === 'REJECTED' ? '已驳回' : '审核中'
      })),
      subChannels
    })
  },
  onForm(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['form.' + field]: e.detail.value })
  },
  async submit() {
    const { customerName, customerPhone, amount } = this.data.form
    if (!customerName || !customerPhone || !amount) {
      wx.showToast({ title: '请填写完整', icon: 'none' })
      return
    }
    await api.submit({ customerName, customerPhone, amount: Number(amount) })
    wx.showToast({ title: '报单已提交', icon: 'success' })
    this.setData({ form: { customerName: '', customerPhone: '', amount: '' } })
    this.load()
  },
  onWithdrawForm(e) {
    this.setData({ ['withdrawForm.' + e.currentTarget.dataset.field]: e.detail.value })
  },
  async applyWithdraw() {
    const { amount, accountName, accountNo, bankName } = this.data.withdrawForm
    if (!amount || !accountName || !accountNo) {
      wx.showToast({ title: '请填写金额与收款账户', icon: 'none' })
      return
    }
    await api.applyWithdrawal({ amount: Number(amount), accountName, accountNo, bankName })
    wx.showToast({ title: '提现申请已提交', icon: 'success' })
    this.setData({ withdrawForm: { amount: '', accountName: '', accountNo: '', bankName: '' } })
    this.load()
  },
  logout() {
    wx.removeStorageSync('channel_token')
    wx.removeStorageSync('channel_user')
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
