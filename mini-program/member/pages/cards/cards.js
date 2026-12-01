const api = require('../../utils/api')

Page({
  data: { cards: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const cards = await api.cards()
    this.setData({ cards })
  },
  async showFlows(e) {
    const card = e.currentTarget.dataset.card
    const flows = await api.cardFlows(card.id)
    const lines = (flows || []).slice(0, 5).map(f => {
      const change = Number(f.changeTimes) !== 0 ? f.changeTimes + ' 次'
        : Number(f.changeLessons) !== 0 ? f.changeLessons + ' 节'
          : '¥' + f.changeAmount
      return f.remark + '：' + change
    })
    wx.showModal({
      title: '卡流水',
      content: lines.length ? lines.join('\n') : '暂无流水',
      showCancel: false
    })
  }
})
