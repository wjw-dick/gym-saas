const api = require('../../utils/api')

Page({
  data: { messages: [] },
  onShow() {
    if (!wx.getStorageSync('gym_token')) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.load()
  },
  async load() {
    const messages = await api.messages()
    this.setData({
      messages: messages.map(m => Object.assign({}, m, {
        timeText: (m.createdAt || '').replace('T', ' ').slice(0, 16),
        unread: m.readFlag === 0
      }))
    })
  },
  async read(e) {
    const item = e.currentTarget.dataset.item
    if (item.readFlag === 0) {
      await api.readMessage(item.id)
    }
    wx.showModal({ title: item.title, content: item.content || '', showCancel: false })
    this.load()
  }
})
