-- 平台套餐（幂等）
INSERT IGNORE INTO platform_plan
(id, plan_name, price, seat_num, store_num, storage_gb, sms_num, api_num, seat_price, storage_price, sms_price, api_price, billing_cycle, status, description)
VALUES
(1, '基础版', 999.00, 10, 1, 20, 2000, 100000, 50.00, 2.00, 0.05, 0.001, 'MONTH', 'ENABLED', '单店起步，含会员、约课、卡账'),
(2, '标准版', 2999.00, 30, 5, 100, 10000, 500000, 50.00, 2.00, 0.05, 0.001, 'MONTH', 'ENABLED', '区域连锁，含多店分账与营销'),
(3, '旗舰版', 8999.00, 100, 20, 500, 50000, 2000000, 50.00, 2.00, 0.05, 0.001, 'MONTH', 'ENABLED', '大型健身中心，含开放接口与专属支持');

-- 租户初始化模板（幂等）
INSERT IGNORE INTO platform_init_template
(id, template_name, roles_json, menus_json, params_json, status)
VALUES
(1, '默认健身品牌模板',
 '[{"name":"租户管理员","code":"ADMIN","dataScope":"ALL"},{"name":"店长","code":"MANAGER","dataScope":"STORE"},{"name":"前台/会籍","code":"STAFF","dataScope":"STORE"},{"name":"财务","code":"FINANCE","dataScope":"ALL"},{"name":"教练","code":"COACH","dataScope":"SELF"}]',
 '["dashboard","member","card","course","booking","venue","order","store","staff","equipment","marketing","supplier","channel","cms","report","system"]',
 '{"cancelHours":"2","noShowLimit":"3","refundThreshold":"500","bookingRule":"权益匹配优先,到期最近优先,余额最小优先"}',
 'ENABLED');
