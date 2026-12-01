const BASE = 'http://127.0.0.1:8080/api';
const results = [];

function log(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`);
}

async function call(method, path, body, token, raw) {
  const headers = { 'Content-Type': 'application/json; charset=utf-8' };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(BASE + path, {
    method,
    headers,
    body: body == null ? undefined : JSON.stringify(body)
  });
  const text = await res.text();
  let json;
  try { json = JSON.parse(text); } catch { json = { raw: text }; }
  if (raw) return { status: res.status, json };
  if (json.code !== 0) {
    throw new Error(`${method} ${path} -> HTTP ${res.status} code=${json.code} ${json.message}`);
  }
  return json.data;
}

function isoLocal(date) {
  const p = n => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}T${p(date.getHours())}:${p(date.getMinutes())}:${p(date.getSeconds())}`;
}
function dateOnly(date) {
  const p = n => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}`;
}

try {
  const platform = await call('POST', '/platform/auth/login', { loginName: 'admin', password: 'Admin@123' });
  log('平台登录', !!platform.token, platform.user?.name);
  const ptoken = platform.token;

  const pdash = await call('GET', '/platform/dashboard', null, ptoken);
  log('平台工作台', pdash.tenantTotal >= 1, `租户数=${pdash.tenantTotal}`);
  const plans = await call('GET', '/platform/plans', null, ptoken);
  log('套餐列表', plans.length >= 3, `套餐数=${plans.length}`);
  const tenants = await call('GET', '/platform/tenants?page=1&size=10', null, ptoken);
  log('租户分页', tenants.total >= 1, `total=${tenants.total}`);

  const tenant = await call('POST', '/tenant/auth/login', { tenantCode: 'demo', loginName: 'admin', password: 'Admin@123' });
  log('租户登录', !!tenant.token, tenant.user?.tenantName);
  const ttoken = tenant.token;

  const tdash = await call('GET', '/tenant/dashboard', null, ttoken);
  log('租户工作台', tdash.trend?.length === 7, `今日预约=${tdash.todayBookings}, 7日趋势点=${tdash.trend?.length}`);

  const members = await call('GET', '/tenant/members?page=1&size=10', null, ttoken);
  log('会员列表', members.total >= 2, `total=${members.total}`);
  const zhangsan = members.records.find(m => m.name === '张三');
  log('手机号脱敏', !!zhangsan?.phoneMask && !JSON.stringify(zhangsan).includes('13800000001'), zhangsan?.phoneMask);

  const cardTypes = await call('GET', '/tenant/card-types', null, ttoken);
  log('卡种列表', cardTypes.length >= 4, `卡种数=${cardTypes.length}`);
  const timesCardType = cardTypes.find(c => c.cardType === 'TIMES');

  const stores = await call('GET', '/tenant/stores', null, ttoken);
  const storeId = stores[0].id;
  const courses = await call('GET', '/tenant/courses', null, ttoken);
  const groupCourse = courses.find(c => c.courseType === 'GROUP');

  const now = new Date();
  const start = new Date(now.getTime() + 10 * 60 * 1000);
  const end = new Date(now.getTime() + 70 * 60 * 1000);
  const schedule = await call('POST', '/tenant/schedules', {
    storeId,
    courseId: groupCourse.id,
    coachId: 1,
    title: groupCourse.name,
    startTime: isoLocal(start),
    endTime: isoLocal(end),
    quota: 20,
    waitlistEnabled: 1,
    waitlistLimit: 10,
    cancelHours: 2,
    room: '测试团操房',
    status: 'PUBLISHED'
  }, ttoken);
  log('创建并发布排课', !!schedule.id, `scheduleId=${schedule.id}`);

  const app = await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: '13800000001', code: '123456' });
  log('会员端登录', !!app.token, app.member?.name);
  const atoken = app.token;

  const home = await call('GET', '/app/home', null, atoken);
  log('会员首页', home.cards?.length >= 2, `卡数=${home.cards?.length}, 门店=${home.stores?.length}`);

  const schedules = await call('GET', `/app/schedules?date=${dateOnly(now)}&storeId=${storeId}`, null, atoken);
  const target = schedules.list.find(s => s.id === schedule.id);
  log('会员端课表', !!target, `今日课次=${schedules.list.length}`);

  const booking = await call('POST', '/app/bookings', { scheduleId: schedule.id }, atoken);
  log('会员预约', booking.status === 'BOOKED', `预约单=${booking.bookingId}, 二维码=${booking.qrCode}`);

  const bookings = await call('GET', `/tenant/bookings?page=1&size=20&date=${dateOnly(now)}`, null, ttoken);
  const adminBooking = bookings.records.find(b => b.id === booking.bookingId);
  log('后台预约列表', !!adminBooking, `状态=${adminBooking?.status}`);

  const checkin = await call('POST', '/tenant/bookings/checkin',
    { qrCode: booking.qrCode, storeId }, ttoken);
  log('扫码签到', checkin.status === 'CHECKED_IN', `时间=${checkin.checkedInAt}`);
  const checkinAgain = await call('POST', '/tenant/bookings/checkin',
    { qrCode: booking.qrCode, storeId }, ttoken);
  log('重复签到幂等', checkinAgain.status === 'CHECKED_IN' && checkinAgain.message?.includes('已签到'), checkinAgain.message);

  const myCards = await call('GET', '/app/cards', null, atoken);
  const timesCard = myCards.find(c => c.cardType === 'TIMES' && c.remainTimes < c.totalTimes)
    || myCards.find(c => c.cardType === 'TIMES');
  log('课时次数扣减', timesCard && timesCard.remainTimes < timesCard.totalTimes,
    `剩余=${timesCard?.remainTimes}/${timesCard?.totalTimes}`);

  const flows = await call('GET', `/tenant/cards/flows?page=1&size=20&memberId=${zhangsan.id}`, null, ttoken);
  log('卡流水落库', flows.records.some(f => f.bizType === 'CONSUME_TIMES'), `流水数=${flows.total}`);

  const order = await call('POST', '/app/orders', { cardTypeId: timesCardType.id, clientToken: 'smoke-' + Date.now() }, atoken);
  log('会员下单', order.status === 'PENDING', `订单=${order.orderNo}, 金额=${order.payAmount}`);
  const paid = await call('POST', `/app/orders/${order.id}/pay`, { channel: 'WECHAT_MOCK' }, atoken);
  log('支付回调处理', paid.status === 'PAID', `状态=${paid.status}`);
  const paidAgain = await call('POST', `/app/orders/${order.id}/pay`, { channel: 'WECHAT_MOCK' }, atoken);
  log('重复支付幂等', paidAgain.status === 'PAID', `状态=${paidAgain.status}`);

  const cardsAfter = await call('GET', '/app/cards', null, atoken);
  log('支付后发卡', cardsAfter.length > myCards.length, `卡数=${cardsAfter.length}`);

  const refund = await call('POST', `/app/orders/${order.id}/refund`, { amount: 100, reason: '冒烟测试部分退款' }, atoken);
  log('小额退款自动通过', refund.status === 'SUCCESS', `退款单=${refund.refundNo}, 金额=${refund.amount}`);

  const venues = await call('GET', '/tenant/venues', null, ttoken);
  let venueOk = false;
  let venueDetail = '无场地';
  if (venues.length > 0) {
    const venue = venues[0];
    const slots = await call('GET', `/tenant/venues/${venue.id}/slots?date=${dateOnly(new Date(Date.now() + 86400000))}`, null, ttoken);
    const free = slots.filter(s => s.status === 'FREE').slice(0, 2);
    if (free.length === 2) {
      const vo = await call('POST', `/app/venues/${venue.id}/book`, { slotIds: free.map(s => s.id) }, atoken);
      const vp = await call('POST', `/app/orders/${vo.orderId}/pay`, { channel: 'WECHAT_MOCK' }, atoken);
      const slots2 = await call('GET', `/tenant/venues/${venue.id}/slots?date=${dateOnly(new Date(Date.now() + 86400000))}`, null, ttoken);
      venueOk = vp.status === 'PAID' && slots2.filter(s => s.status === 'BOOKED').length >= 2;
      venueDetail = `订单=${vo.orderNo}, 已订时段=${slots2.filter(s => s.status === 'BOOKED').length}`;
    }
  }
  log('场地分时段预约', venueOk, venueDetail);

  const report = await call('GET', '/tenant/reports/overview', null, ttoken);
  log('经营报表', report.daily?.length >= 1, `收入=${report.revenue}, 订单=${report.orderCount}`);

  const billGen = await call('POST', '/platform/bills/generate', { period: '2026-11' }, ptoken);
  log('平台账单生成', billGen.created >= 0, `生成=${billGen.created} 张`);
  const bills = await call('GET', '/platform/bills?page=1&size=10&period=2026-11', null, ptoken);
  log('平台账单列表', bills.total >= 1, `total=${bills.total}`);

  const crossPlatform = await call('GET', '/tenant/dashboard', null, ptoken, true);
  log('平台 token 访问租户接口被拒', crossPlatform.status === 403, `HTTP ${crossPlatform.status}`);
  const crossTenant = await call('GET', '/platform/dashboard', null, ttoken, true);
  log('租户 token 访问平台接口被拒', crossTenant.status === 403, `HTTP ${crossTenant.status}`);

  // 开放接口签名
  const crypto = await import('node:crypto');
  const appKey = 'demo-app-key';
  const secret = 'demo-app-secret';
  const ts = String(Date.now());
  const nonce = 'n' + Math.random().toString(36).slice(2, 10);
  const uri = '/api/open/v1/members';
  const sign = crypto.createHmac('sha256', secret).update(appKey + ts + nonce + uri).digest('hex');
  const openRes = await fetch(BASE + '/open/v1/members?phone=13800000001', {
    headers: { 'X-App-Key': appKey, 'X-Timestamp': ts, 'X-Nonce': nonce, 'X-Sign': sign }
  });
  const openJson = await openRes.json();
  log('开放接口签名鉴权', openJson.code === 0 && openJson.data?.memberNo, `memberNo=${openJson.data?.memberNo}`);

  const siteRes = await fetch(BASE + '/site/demo/home');
  const siteJson = await siteRes.json();
  log('官网公开数据', siteJson.code === 0 && siteJson.data?.stores?.length >= 2,
    `门店=${siteJson.data?.stores?.length}, 文章=${siteJson.data?.articles?.length}`);
} catch (e) {
  log('执行中断', false, e.message);
}

const failed = results.filter(r => !r.ok);
console.log(`\n总计 ${results.length} 项，通过 ${results.length - failed.length} 项，失败 ${failed.length} 项`);
if (failed.length > 0) process.exitCode = 1;
