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
  if (raw) return json;
  if (json.code !== 0) throw new Error(`${method} ${path} -> ${json.code} ${json.message}`);
  return json.data;
}
function iso(date) {
  const p = n => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}T${p(date.getHours())}:${p(date.getMinutes())}:${p(date.getSeconds())}`;
}
const today = iso(new Date()).slice(0, 10);

try {
  const ptoken = (await call('POST', '/platform/auth/login', { loginName: 'admin', password: 'Admin@123' })).token;
  const ttoken = (await call('POST', '/tenant/auth/login', { tenantCode: 'demo', loginName: 'admin', password: 'Admin@123' })).token;

  // 1. 租户开通与生命周期
  const code = 'smoke' + String(Date.now()).slice(-6);
  const tenant = await call('POST', '/platform/tenants', {
    tenantCode: code, tenantName: '冒烟测试品牌', contact: '测试', phone: '13911112222',
    planId: 1, adminLoginName: 'admin', adminPassword: 'Admin@123', storeName: '测试总店'
  }, ptoken);
  log('租户开通向导', !!tenant.id && tenant.status === 'TRIAL', `id=${tenant.id}, 状态=${tenant.status}`);
  const newTenantLogin = await call('POST', '/tenant/auth/login', { tenantCode: code, loginName: 'admin', password: 'Admin@123' }, null, true);
  log('新租户开通即登录', newTenantLogin.code === 0, `角色=${newTenantLogin.data?.user?.role}`);
  const newToken = newTenantLogin.data.token;
  const newStore = await call('GET', '/tenant/stores', null, newToken);
  const newMenus = await call('GET', '/tenant/menus', null, newToken);
  const newParams = await call('GET', '/tenant/params', null, newToken);
  log('开通即初始化门店/菜单/参数', newStore.length === 1 && newMenus.length >= 10 && newParams.length >= 5,
    `门店=${newStore.length}, 菜单=${newMenus.length}, 参数=${newParams.length}`);

  await call('PUT', `/platform/tenants/${tenant.id}/status`, { status: 'DISABLED' }, ptoken);
  const disabledLogin = await call('POST', '/tenant/auth/login', { tenantCode: code, loginName: 'admin', password: 'Admin@123' }, null, true);
  log('停用租户拒绝登录', disabledLogin.code === 10101, `code=${disabledLogin.code} ${disabledLogin.message}`);
  await call('PUT', `/platform/tenants/${tenant.id}/status`, { status: 'NORMAL' }, ptoken);
  await call('DELETE', `/platform/tenants/${tenant.id}`, null, ptoken);
  const remaining = await call('GET', `/platform/tenants?page=1&size=10&keyword=${code}`, null, ptoken);
  log('归档租户从列表移除', remaining.total === 0, `剩余=${remaining.total}`);

  // 2. 超阈值退款审批
  const app1 = (await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: '13800000001', code: '123456' })).token;
  const cardTypes = await call('GET', '/tenant/card-types', null, ttoken);
  const ptType = cardTypes.find(c => c.cardType === 'PT');
  const order = await call('POST', '/app/orders', { cardTypeId: ptType.id, clientToken: 'flow-' + Date.now() }, app1);
  await call('POST', `/app/orders/${order.id}/pay`, { channel: 'WECHAT_MOCK' }, app1);
  const refund = await call('POST', `/app/orders/${order.id}/refund`, { amount: 600, reason: '超阈值退款测试' }, app1);
  log('超阈值退款进入审批', refund.status === 'PENDING', `退款单=${refund.refundNo}`);
  const approved = await call('POST', `/tenant/refunds/${refund.id}/approve`, { approved: true, remark: '财务复核通过' }, ttoken);
  log('退款审批通过并执行', approved.status === 'SUCCESS', `状态=${approved.status}`);
  const orderAfter = await call('GET', `/tenant/orders/${order.id}`, null, ttoken);
  log('退款后订单状态', orderAfter.status === 'PARTIAL_REFUND', `状态=${orderAfter.status}`);

  // 3. 候补补位 + 跨店签到拦截
  const stores = await call('GET', '/tenant/stores', null, ttoken);
  const courses = await call('GET', '/tenant/courses', null, ttoken);
  const group = courses.find(c => c.courseType === 'GROUP');
  const start = new Date(Date.now() + 10 * 60 * 1000);
  const end = new Date(Date.now() + 70 * 60 * 1000);
  const schedule = await call('POST', '/tenant/schedules', {
    storeId: stores[0].id, courseId: group.id, coachId: 1, title: group.name,
    startTime: iso(start), endTime: iso(end), quota: 1, waitlistEnabled: 1, waitlistLimit: 5,
    cancelHours: 2, room: '流程测试房', status: 'PUBLISHED'
  }, ttoken);
  const book1 = await call('POST', '/app/bookings', { scheduleId: schedule.id }, app1);
  log('第一个会员预约成功', book1.status === 'BOOKED', `预约=${book1.bookingId}`);

  const app2 = (await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: '13800000002', code: '123456' })).token;
  const book2 = await call('POST', '/app/bookings', { scheduleId: schedule.id }, app2);
  log('满员进入候补', book2.status === 'WAITLIST', `候补序号=${book2.waitlistNo}`);
  await call('POST', `/app/bookings/${book1.bookingId}/cancel`, { reason: '流程测试取消' }, app1);
  const afterCancel = await call('GET', `/tenant/bookings?page=1&size=20&scheduleId=${schedule.id}`, null, ttoken);
  const promoted = afterCancel.records.find(r => r.memberName === '李四');
  log('取消后候补自动补位', promoted && promoted.status === 'BOOKED', `李四状态=${promoted?.status}`);

  const crossStore = await call('POST', '/tenant/bookings/checkin', { qrCode: promoted.qrCode, storeId: stores[1].id }, ttoken, true);
  log('跨店签到被拦截', crossStore.code === 30005, `code=${crossStore.code} ${crossStore.message}`);
  const okCheckin = await call('POST', '/tenant/bookings/checkin', { qrCode: promoted.qrCode, storeId: stores[0].id }, ttoken, true);
  log('本店签到成功', okCheckin.code === 0 && okCheckin.data.status === 'CHECKED_IN', `状态=${okCheckin.data?.status}`);

  // 4. 自动选卡失败提示（无可用卡的新会员）
  const freshPhone = '139' + String(Date.now()).slice(-8);
  const app3 = (await call('POST', '/app/auth/login', { tenantCode: 'demo', phone: freshPhone, code: '123456', name: '无卡会员' })).token;
  const noCardBook = await call('POST', '/app/bookings', { scheduleId: schedule.id }, app3, true);
  log('无可用卡给出明确原因', noCardBook.code === 20002, `code=${noCardBook.code} ${noCardBook.message}`);

  // 5. 停用租户 token 即时失效 / 欠费限写
  const demo = (await call('GET', '/platform/tenants?page=1&size=10&keyword=demo', null, ptoken)).records[0];
  await call('PUT', `/platform/tenants/${demo.id}/status`, { status: 'DISABLED' }, ptoken);
  const blocked = await call('GET', '/tenant/dashboard', null, ttoken, true);
  log('停用后已有 token 即时失效', blocked.code === 10101, `HTTP code=${blocked.code}`);
  await call('PUT', `/platform/tenants/${demo.id}/status`, { status: 'NORMAL' }, ptoken);
  const recovered = await call('GET', '/tenant/dashboard', null, ttoken, true);
  log('恢复后 token 重新可用', recovered.code === 0, `code=${recovered.code}`);

  await call('PUT', `/platform/tenants/${demo.id}/status`, { status: 'CREDIT_HOLD' }, ptoken);
  const readOnlyGet = await call('GET', '/tenant/dashboard', null, ttoken, true);
  const readOnlyWrite = await call('POST', '/tenant/coupons', {
    name: '限写测试券', couponType: 'FULL_REDUCE', thresholdAmount: 100, discountAmount: 10, totalCount: 1
  }, ttoken, true);
  log('欠费限写：可查不可写', readOnlyGet.code === 0 && readOnlyWrite.code === 10103,
    `读=${readOnlyGet.code}, 写=${readOnlyWrite.code}`);
  await call('PUT', `/platform/tenants/${demo.id}/status`, { status: 'NORMAL' }, ptoken);
} catch (e) {
  log('流程中断', false, e.message);
}

const failed = results.filter(r => !r.ok);
console.log(`\n总计 ${results.length} 项，通过 ${results.length - failed.length} 项，失败 ${failed.length} 项`);
if (failed.length) process.exitCode = 1;
