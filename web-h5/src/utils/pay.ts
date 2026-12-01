import { showConfirmDialog, showToast } from 'vant'
import { mockPayOrder, prepayOrder } from '../api'

/**
 * 统一支付流程：预下单 → 微信 JSAPI 或模拟支付 → 服务端确认。
 * 真实微信支付依赖服务端回调把订单置为 PAID，前端不直接改状态。
 */
export async function payOrder(order: { id: number; payAmount: number | string; title?: string }) {
  const prepay = await prepayOrder(order.id, 'WECHAT')
  if (prepay.mock) {
    try {
      await showConfirmDialog({
        title: '微信支付（演示）',
        message: `${order.title || '订单支付'}\n支付金额 ¥${order.payAmount}`,
        confirmButtonText: '确认支付',
        cancelButtonText: '取消'
      })
    } catch {
      return null
    }
    const paid = await mockPayOrder(order.id)
    showToast({ message: '支付成功', position: 'bottom' })
    return paid
  }

  const bridge = (window as any).WeixinJSBridge
  if (!bridge) {
    showToast({ message: '请在微信内打开以完成支付', position: 'bottom' })
    return null
  }
  const ok = await new Promise<boolean>((resolve) => {
    bridge.invoke('getBrandWCPayRequest', {
      appId: prepay.appId,
      timeStamp: prepay.timeStamp,
      nonceStr: prepay.nonceStr,
      package: prepay.package,
      signType: prepay.signType,
      paySign: prepay.paySign
    }, (res: any) => resolve(res?.err_msg === 'get_brand_wcpay_request:ok'))
  })
  if (ok) {
    showToast({ message: '支付成功，正在确认订单', position: 'bottom' })
  } else {
    showToast({ message: '支付未完成', position: 'bottom' })
  }
  return ok ? { status: 'PAID' } : null
}
