const BASE = 'http://127.0.0.1:8080/api';
const results = [];
function log(name, ok, detail) {
  results.push({ name, ok });
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`);
}
async function call(method, path, body, token, raw) {
  const headers = { 'Content-Type': 'application/json; charset=utf-8' };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(BASE + path, { method, headers, body: body == null ? undefined : JSON.stringify(body) });
  const json = JSON.parse(await res.text());
  if (raw) return { status: res.status, json };
  if (json.code !== 0) throw new Error(`${method} ${path} -> ${json.code} ${json.message}`);
  return json.data;
}

try {
  const app = await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: '13800000001', code: '123456' });
  const token = app.token;
  const cardTypes = await call('GET', '/app/card-types', null, token);
  const times = cardTypes.find(c => c.cardType === 'TIMES');

  // 1. 预下单 → 模拟支付 → 发卡
  const order = await call('POST', '/app/orders', { cardTypeId: times.id, clientToken: 'pay-' + Date.now() }, token);
  log('订单创建为待支付', order.status === 'PENDING', `订单=${order.orderNo}, 金额=${order.payAmount}`);
  const beforeCards = (await call('GET', '/app/cards', null, token)).length;

  const prepay = await call('POST', `/app/orders/${order.id}/prepay`, { channel: 'WECHAT' }, token);
  log('预下单返回 JSAPI 参数', prepay.mock === true && !!prepay.prepayId && !!prepay.paySign && !!prepay.timeStamp,
    `prepayId=${prepay.prepayId}`);
  const payingOrders = await call('GET', '/app/orders', null, token);
  log('预下单后订单进入支付中', payingOrders.find(o => o.id === order.id)?.status === 'PAYING',
    `状态=${payingOrders.find(o => o.id === order.id)?.status}`);

  const paid = await call('POST', `/app/orders/${order.id}/mock-pay`, null, token);
  log('模拟支付确认成功', paid.status === 'PAID', `支付单号=${paid.payNo}`);
  const afterCards = (await call('GET', '/app/cards', null, token)).length;
  log('支付成功自动发卡', afterCards === beforeCards + 1, `卡数 ${beforeCards} -> ${afterCards}`);
  const paidAgain = await call('POST', `/app/orders/${order.id}/mock-pay`, null, token);
  log('重复支付幂等', paidAgain.status === 'PAID', `状态=${paidAgain.status}`);

  // 2. 回调幂等
  const order2 = await call('POST', '/app/orders', { cardTypeId: times.id, clientToken: 'notify-' + Date.now() }, token);
  await call('POST', `/app/orders/${order2.id}/prepay`, { channel: 'WECHAT' }, token);
  const tradeNo = 'MOCKTRADE' + Date.now();
  const notifyBody = { out_trade_no: order2.orderNo, trade_no: tradeNo, amount: order2.payAmount, status: 'SUCCESS' };
  const notify1 = await call('POST', '/pay/notify/mock/demo', notifyBody, null, true);
  const order2After = (await call('GET', '/app/orders', null, token)).find(o => o.id === order2.id);
  log('支付回调确认订单', notify1.json.code === 0 && order2After.status === 'PAID', `状态=${order2After.status}`);
  const notify2 = await call('POST', '/pay/notify/mock/demo', notifyBody, null, true);
  log('重复回调幂等', notify2.json.code === 0 && String(notify2.json.data?.message).includes('重复'),
    `${notify2.json.data?.message}`);

  // 3. 金额不一致拦截
  const order3 = await call('POST', '/app/orders', { cardTypeId: times.id, clientToken: 'mismatch-' + Date.now() }, token);
  await call('POST', `/app/orders/${order3.id}/prepay`, { channel: 'WECHAT' }, token);
  const bad = await call('POST', '/pay/notify/mock/demo', {
    out_trade_no: order3.orderNo, trade_no: 'BAD' + Date.now(), amount: 1, status: 'SUCCESS'
  }, null, true);
  log('回调金额不一致拦截', bad.json.code === 40008, `code=${bad.json.code}`);

  // 4. 跨会员操作订单被拦截
  const other = await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: '13800000002', code: '123456' });
  const cross = await call('POST', `/app/orders/${order3.id}/prepay`, { channel: 'WECHAT' }, other.token, true);
  log('跨会员预下单被拦截', cross.json.code === 40001, `code=${cross.json.code}`);
} catch (e) {
  log('流程中断', false, e.message);
}

const failed = results.filter(r => !r.ok);
console.log(`\n总计 ${results.length} 项，通过 ${results.length - failed.length} 项，失败 ${failed.length} 项`);
if (failed.length) process.exitCode = 1;
