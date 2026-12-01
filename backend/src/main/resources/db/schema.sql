-- =============================================================
-- 健身房运动 SaaS 平台 · 数据库结构（MySQL 8 / utf8mb4）
-- 约定：业务表全部含 tenant_id；平台表使用 platform_ 前缀；
--       唯一约束含租户维度；金额 DECIMAL(12,2)。
-- =============================================================

-- ---------------- 平台域 ----------------
CREATE TABLE IF NOT EXISTS platform_plan (
  id BIGINT NOT NULL AUTO_INCREMENT,
  plan_name VARCHAR(64) NOT NULL,
  price DECIMAL(12,2) NOT NULL DEFAULT 0,
  seat_num INT NOT NULL DEFAULT 10,
  store_num INT NOT NULL DEFAULT 1,
  storage_gb INT NOT NULL DEFAULT 10,
  sms_num INT NOT NULL DEFAULT 1000,
  api_num INT NOT NULL DEFAULT 100000,
  seat_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  storage_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  sms_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  api_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  billing_cycle VARCHAR(16) NOT NULL DEFAULT 'MONTH',
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  description VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套餐与配额模板';

CREATE TABLE IF NOT EXISTS platform_tenant (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_code VARCHAR(64) NOT NULL,
  tenant_name VARCHAR(128) NOT NULL,
  industry VARCHAR(64) DEFAULT '健身',
  contact VARCHAR(64) DEFAULT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  plan_id BIGINT DEFAULT NULL,
  status VARCHAR(24) NOT NULL DEFAULT 'TRIAL',
  expire_at DATETIME DEFAULT NULL,
  seat_quota INT NOT NULL DEFAULT 10,
  store_quota INT NOT NULL DEFAULT 1,
  storage_quota INT NOT NULL DEFAULT 10,
  sms_quota INT NOT NULL DEFAULT 1000,
  api_quota INT NOT NULL DEFAULT 100000,
  storage_used DECIMAL(12,2) NOT NULL DEFAULT 0,
  sms_used INT NOT NULL DEFAULT 0,
  api_used BIGINT NOT NULL DEFAULT 0,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tenant_code (tenant_code),
  KEY idx_status (status),
  KEY idx_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户主数据';

CREATE TABLE IF NOT EXISTS platform_account (
  id BIGINT NOT NULL AUTO_INCREMENT,
  login_name VARCHAR(64) NOT NULL,
  password VARCHAR(128) NOT NULL,
  name VARCHAR(64) NOT NULL,
  role_code VARCHAR(32) NOT NULL DEFAULT 'PLATFORM_OPS',
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  mfa_secret VARCHAR(64) DEFAULT NULL,
  last_login_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_login_name (login_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台账号';

CREATE TABLE IF NOT EXISTS platform_bill (
  id BIGINT NOT NULL AUTO_INCREMENT,
  bill_no VARCHAR(64) NOT NULL,
  tenant_id BIGINT NOT NULL,
  period VARCHAR(16) NOT NULL,
  items_json TEXT,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
  paid_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_bill_no (bill_no),
  UNIQUE KEY uk_tenant_period (tenant_id, period),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户账单';

CREATE TABLE IF NOT EXISTS platform_announcement (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(128) NOT NULL,
  content TEXT,
  target_type VARCHAR(16) NOT NULL DEFAULT 'ALL',
  target_tenant_ids VARCHAR(512) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  published_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台公告';

CREATE TABLE IF NOT EXISTS platform_announcement_read (
  id BIGINT NOT NULL AUTO_INCREMENT,
  announcement_id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  account_id BIGINT NOT NULL,
  read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_ann_tenant_account (announcement_id, tenant_id, account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告已读';

CREATE TABLE IF NOT EXISTS platform_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT DEFAULT NULL,
  operator_type VARCHAR(16) NOT NULL DEFAULT 'PLATFORM',
  operator_id BIGINT DEFAULT NULL,
  operator_name VARCHAR(64) DEFAULT NULL,
  action VARCHAR(128) NOT NULL,
  target VARCHAR(255) DEFAULT NULL,
  ip VARCHAR(64) DEFAULT NULL,
  detail TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_time (tenant_id, created_at),
  KEY idx_operator (operator_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台审计（只增不改）';

CREATE TABLE IF NOT EXISTS platform_init_template (
  id BIGINT NOT NULL AUTO_INCREMENT,
  template_name VARCHAR(64) NOT NULL,
  roles_json TEXT,
  menus_json TEXT,
  params_json TEXT,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户初始化模板';

CREATE TABLE IF NOT EXISTS platform_pay_config (
  id BIGINT NOT NULL AUTO_INCREMENT,
  channel VARCHAR(16) NOT NULL,
  mode VARCHAR(16) NOT NULL DEFAULT 'PLATFORM',
  app_id VARCHAR(64) DEFAULT NULL,
  merchant_id VARCHAR(64) DEFAULT NULL,
  api_key VARCHAR(512) DEFAULT NULL,
  api_v3_key VARCHAR(512) DEFAULT NULL,
  notify_url VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DISABLED',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_channel (channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台支付配置（统一商户）';

CREATE TABLE IF NOT EXISTS tenant_pay_config (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  channel VARCHAR(16) NOT NULL,
  mode VARCHAR(16) NOT NULL DEFAULT 'PLATFORM',
  app_id VARCHAR(64) DEFAULT NULL,
  merchant_id VARCHAR(64) DEFAULT NULL,
  api_key VARCHAR(512) DEFAULT NULL,
  api_v3_key VARCHAR(512) DEFAULT NULL,
  cert_serial VARCHAR(128) DEFAULT NULL,
  notify_url VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DISABLED',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tenant_channel (tenant_id, channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户支付配置（平台统一/租户独立）';

-- ---------------- 租户组织与系统 ----------------
CREATE TABLE IF NOT EXISTS tenant_store (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(128) NOT NULL,
  code VARCHAR(64) NOT NULL,
  address VARCHAR(255) DEFAULT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  business_hours VARCHAR(64) DEFAULT '06:00-23:00',
  longitude DECIMAL(10,6) DEFAULT NULL,
  latitude DECIMAL(10,6) DEFAULT NULL,
  facilities VARCHAR(512) DEFAULT NULL,
  images VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  sort INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_store_code (tenant_id, code),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店/组织节点';

CREATE TABLE IF NOT EXISTS tenant_account (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  login_name VARCHAR(64) NOT NULL,
  password VARCHAR(128) NOT NULL,
  name VARCHAR(64) NOT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  role_code VARCHAR(32) NOT NULL DEFAULT 'STAFF',
  store_id BIGINT DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  last_login_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_login (tenant_id, login_name),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户员工账号';

CREATE TABLE IF NOT EXISTS tenant_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  code VARCHAR(32) NOT NULL,
  permissions TEXT,
  data_scope VARCHAR(16) NOT NULL DEFAULT 'STORE',
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户角色';

CREATE TABLE IF NOT EXISTS tenant_menu (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  client VARCHAR(24) NOT NULL DEFAULT 'PC',
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(64) NOT NULL,
  path VARCHAR(128) DEFAULT NULL,
  component VARCHAR(128) DEFAULT NULL,
  icon VARCHAR(64) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  role_codes VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_client (tenant_id, client)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户菜单';

CREATE TABLE IF NOT EXISTS tenant_param (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  param_key VARCHAR(64) NOT NULL,
  param_value VARCHAR(1024) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_param_key (tenant_id, param_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户参数';

CREATE TABLE IF NOT EXISTS tenant_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT DEFAULT NULL,
  account_id BIGINT DEFAULT NULL,
  account_name VARCHAR(64) DEFAULT NULL,
  action VARCHAR(128) NOT NULL,
  target VARCHAR(255) DEFAULT NULL,
  ip VARCHAR(64) DEFAULT NULL,
  detail TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_time (tenant_id, created_at),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户审计（只增不改）';

CREATE TABLE IF NOT EXISTS tenant_menu_layout (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  client VARCHAR(24) NOT NULL,
  tree_json MEDIUMTEXT,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_layout (tenant_id, client)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单可视化配置';

CREATE TABLE IF NOT EXISTS tenant_export_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  task_type VARCHAR(32) NOT NULL,
  params_json TEXT,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  file_url VARCHAR(512) DEFAULT NULL,
  row_count INT DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_tenant_time (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步导出任务';

CREATE TABLE IF NOT EXISTS tenant_file (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  biz_type VARCHAR(32) NOT NULL DEFAULT 'COMMON',
  file_name VARCHAR(255) NOT NULL,
  file_url VARCHAR(512) NOT NULL,
  file_size BIGINT NOT NULL DEFAULT 0,
  mime_type VARCHAR(128) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id, biz_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件';

-- ---------------- 会员与卡 ----------------
CREATE TABLE IF NOT EXISTS tenant_member (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_no VARCHAR(32) NOT NULL,
  unionid VARCHAR(64) DEFAULT NULL,
  openid VARCHAR(64) DEFAULT NULL,
  name VARCHAR(64) NOT NULL,
  gender VARCHAR(8) DEFAULT 'UNKNOWN',
  phone VARCHAR(255) DEFAULT NULL,
  phone_hash CHAR(64) DEFAULT NULL,
  phone_mask VARCHAR(24) DEFAULT NULL,
  birthday DATE DEFAULT NULL,
  avatar VARCHAR(512) DEFAULT NULL,
  source VARCHAR(32) DEFAULT 'OFFLINE',
  tags VARCHAR(255) DEFAULT NULL,
  store_id BIGINT DEFAULT NULL,
  emergency_contact VARCHAR(64) DEFAULT NULL,
  emergency_phone VARCHAR(32) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  no_show_count INT NOT NULL DEFAULT 0,
  booking_limit_until DATETIME DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_no (tenant_id, member_no),
  UNIQUE KEY uk_member_union (tenant_id, unionid),
  KEY idx_phone_hash (tenant_id, phone_hash),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员档案';

CREATE TABLE IF NOT EXISTS tenant_card_type (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  card_type VARCHAR(16) NOT NULL,
  price DECIMAL(12,2) NOT NULL DEFAULT 0,
  original_price DECIMAL(12,2) DEFAULT NULL,
  valid_days INT NOT NULL DEFAULT 365,
  total_times INT NOT NULL DEFAULT 0,
  init_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  lesson_count INT NOT NULL DEFAULT 0,
  course_scope VARCHAR(512) DEFAULT NULL,
  store_scope VARCHAR(255) DEFAULT NULL,
  description VARCHAR(512) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  sort INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡种（储值/次卡/期限/课时包）';

CREATE TABLE IF NOT EXISTS tenant_member_card (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  card_type_id BIGINT NOT NULL,
  card_no VARCHAR(32) NOT NULL,
  card_type VARCHAR(16) NOT NULL,
  balance DECIMAL(12,2) NOT NULL DEFAULT 0,
  remain_times INT NOT NULL DEFAULT 0,
  total_times INT NOT NULL DEFAULT 0,
  remain_lessons INT NOT NULL DEFAULT 0,
  total_lessons INT NOT NULL DEFAULT 0,
  start_date DATE DEFAULT NULL,
  expire_date DATE DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  frozen_days INT NOT NULL DEFAULT 0,
  source_card_id BIGINT DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_card_no (tenant_id, card_no),
  KEY idx_member (tenant_id, member_id),
  KEY idx_expire (tenant_id, expire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员卡';

CREATE TABLE IF NOT EXISTS tenant_card_flow (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  card_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  biz_type VARCHAR(24) NOT NULL,
  biz_no VARCHAR(64) DEFAULT NULL,
  change_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  change_times INT NOT NULL DEFAULT 0,
  change_lessons INT NOT NULL DEFAULT 0,
  after_balance DECIMAL(12,2) NOT NULL DEFAULT 0,
  after_times INT NOT NULL DEFAULT 0,
  after_lessons INT NOT NULL DEFAULT 0,
  operator_id BIGINT DEFAULT NULL,
  operator_name VARCHAR(64) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_card_time (tenant_id, card_id, created_at),
  KEY idx_biz_no (tenant_id, biz_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡流水（不可变）';

-- ---------------- 课程与约课 ----------------
CREATE TABLE IF NOT EXISTS tenant_course (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  course_type VARCHAR(16) NOT NULL DEFAULT 'GROUP',
  duration INT NOT NULL DEFAULT 60,
  difficulty VARCHAR(16) DEFAULT 'EASY',
  consume_times INT NOT NULL DEFAULT 1,
  applicable_card_types VARCHAR(255) DEFAULT NULL,
  cover VARCHAR(512) DEFAULT NULL,
  description VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程档案';

CREATE TABLE IF NOT EXISTS tenant_schedule (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  coach_id BIGINT DEFAULT NULL,
  title VARCHAR(128) NOT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  quota INT NOT NULL DEFAULT 20,
  booked_count INT NOT NULL DEFAULT 0,
  waitlist_enabled TINYINT NOT NULL DEFAULT 1,
  waitlist_limit INT NOT NULL DEFAULT 10,
  wait_confirm_minutes INT NOT NULL DEFAULT 15,
  cancel_hours INT NOT NULL DEFAULT 2,
  room VARCHAR(64) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_store_time (tenant_id, store_id, start_time),
  KEY idx_course_time (tenant_id, course_id, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排课';

CREATE TABLE IF NOT EXISTS tenant_booking (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  schedule_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  member_card_id BIGINT DEFAULT NULL,
  booking_type VARCHAR(16) NOT NULL DEFAULT 'COURSE',
  status VARCHAR(16) NOT NULL DEFAULT 'BOOKED',
  waitlist_no INT DEFAULT NULL,
  qr_code VARCHAR(64) DEFAULT NULL,
  checked_in_at DATETIME DEFAULT NULL,
  cancel_reason VARCHAR(255) DEFAULT NULL,
  reject_reason VARCHAR(255) DEFAULT NULL,
  alternative_time DATETIME DEFAULT NULL,
  confirmed_at DATETIME DEFAULT NULL,
  create_type VARCHAR(16) NOT NULL DEFAULT 'MEMBER',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  active_member_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING_COACH','BOOKED','WAITLIST','CONFIRMED','CHECKED_IN') THEN member_id ELSE NULL END) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uk_booking_active (tenant_id, schedule_id, active_member_id),
  KEY idx_member_time (tenant_id, member_id, created_at),
  KEY idx_schedule_status (tenant_id, schedule_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约单（唯一约束防重复）';

CREATE TABLE IF NOT EXISTS tenant_access_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT DEFAULT NULL,
  card_id BIGINT DEFAULT NULL,
  store_id BIGINT DEFAULT NULL,
  device_no VARCHAR(64) DEFAULT NULL,
  direction VARCHAR(8) NOT NULL DEFAULT 'IN',
  result VARCHAR(16) NOT NULL DEFAULT 'DENY',
  reason VARCHAR(255) DEFAULT NULL,
  occurred_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_member_time (tenant_id, member_id, occurred_at),
  KEY idx_store_time (tenant_id, store_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门禁通行记录';

CREATE TABLE IF NOT EXISTS tenant_evaluation (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  schedule_id BIGINT NOT NULL,
  coach_id BIGINT DEFAULT NULL,
  score INT NOT NULL DEFAULT 5,
  content VARCHAR(512) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_eval (tenant_id, schedule_id, member_id),
  KEY idx_coach (tenant_id, coach_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程评价';

CREATE TABLE IF NOT EXISTS tenant_body_test (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  coach_id BIGINT DEFAULT NULL,
  test_date DATE NOT NULL,
  height DECIMAL(6,2) DEFAULT NULL,
  weight DECIMAL(6,2) DEFAULT NULL,
  body_fat DECIMAL(6,2) DEFAULT NULL,
  muscle DECIMAL(6,2) DEFAULT NULL,
  waist DECIMAL(6,2) DEFAULT NULL,
  hip DECIMAL(6,2) DEFAULT NULL,
  photos VARCHAR(1024) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_member_date (tenant_id, member_id, test_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体测记录';

-- ---------------- 私教与场地 ----------------
CREATE TABLE IF NOT EXISTS tenant_pt_appointment (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  coach_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  member_card_id BIGINT DEFAULT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  reject_reason VARCHAR(255) DEFAULT NULL,
  alternative_time DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_coach_time (tenant_id, coach_id, start_time),
  KEY idx_member (tenant_id, member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私教预约（双向确认）';

CREATE TABLE IF NOT EXISTS tenant_pt_record (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  appointment_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  coach_id BIGINT NOT NULL,
  content TEXT,
  body_test_json TEXT,
  photos VARCHAR(1024) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_appointment (tenant_id, appointment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='上课记录';

CREATE TABLE IF NOT EXISTS tenant_venue (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  venue_type VARCHAR(32) DEFAULT 'BADMINTON',
  peak_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  offpeak_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  open_time VARCHAR(8) DEFAULT '08:00',
  close_time VARCHAR(8) DEFAULT '22:00',
  description VARCHAR(512) DEFAULT NULL,
  images VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地档案';

CREATE TABLE IF NOT EXISTS tenant_venue_slot (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  venue_id BIGINT NOT NULL,
  slot_date DATE NOT NULL,
  start_time VARCHAR(8) NOT NULL,
  end_time VARCHAR(8) NOT NULL,
  price DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'FREE',
  order_id BIGINT DEFAULT NULL,
  member_id BIGINT DEFAULT NULL,
  hold_expire_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_slot (tenant_id, venue_id, slot_date, start_time),
  KEY idx_status (tenant_id, status, hold_expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地时段';

-- ---------------- 营销 ----------------
CREATE TABLE IF NOT EXISTS tenant_coupon (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  coupon_type VARCHAR(24) NOT NULL DEFAULT 'FULL_REDUCE',
  threshold_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  discount_rate DECIMAL(4,2) DEFAULT NULL,
  total_count INT NOT NULL DEFAULT 0,
  received_count INT NOT NULL DEFAULT 0,
  used_count INT NOT NULL DEFAULT 0,
  valid_from DATE DEFAULT NULL,
  valid_to DATE DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券';

CREATE TABLE IF NOT EXISTS tenant_member_coupon (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  coupon_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'UNUSED',
  order_id BIGINT DEFAULT NULL,
  received_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  used_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_coupon_member (tenant_id, coupon_id, member_id),
  KEY idx_member (tenant_id, member_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员领券';

-- ---------------- 订单支付 ----------------
CREATE TABLE IF NOT EXISTS tenant_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  member_id BIGINT NOT NULL,
  store_id BIGINT DEFAULT NULL,
  biz_type VARCHAR(24) NOT NULL,
  biz_id BIGINT DEFAULT NULL,
  title VARCHAR(128) NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  pay_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  coupon_id BIGINT DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  pay_channel VARCHAR(16) DEFAULT NULL,
  pay_no VARCHAR(64) DEFAULT NULL,
  paid_at DATETIME DEFAULT NULL,
  client_token VARCHAR(64) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (tenant_id, order_no),
  UNIQUE KEY uk_client_token (tenant_id, client_token),
  KEY idx_member_time (tenant_id, member_id, created_at),
  KEY idx_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单';

CREATE TABLE IF NOT EXISTS tenant_refund (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  refund_no VARCHAR(64) NOT NULL,
  order_id BIGINT NOT NULL,
  member_id BIGINT NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  reason VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  channel_refund_no VARCHAR(64) DEFAULT NULL,
  fail_reason VARCHAR(255) DEFAULT NULL,
  approver_id BIGINT DEFAULT NULL,
  approver_name VARCHAR(64) DEFAULT NULL,
  approved_at DATETIME DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_refund_no (tenant_id, refund_no),
  KEY idx_order (tenant_id, order_id),
  KEY idx_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款单';

CREATE TABLE IF NOT EXISTS tenant_payment_notify (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  channel VARCHAR(16) NOT NULL,
  out_trade_no VARCHAR(64) NOT NULL,
  trade_no VARCHAR(64) NOT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'RECEIVED',
  raw_json TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  processed_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_notify_trade (tenant_id, channel, trade_no),
  KEY idx_out_trade_no (tenant_id, out_trade_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付回调幂等表';

CREATE TABLE IF NOT EXISTS tenant_pay_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  order_id BIGINT DEFAULT NULL,
  channel VARCHAR(16) NOT NULL,
  trade_no VARCHAR(64) DEFAULT NULL,
  amount DECIMAL(12,2) DEFAULT 0,
  status VARCHAR(16) NOT NULL,
  raw_json TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_order (tenant_id, order_id),
  KEY idx_trade (tenant_id, trade_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水/回调日志';

-- ---------------- 教练、门店设备 ----------------
CREATE TABLE IF NOT EXISTS tenant_coach (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT DEFAULT NULL,
  name VARCHAR(64) NOT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  avatar VARCHAR(512) DEFAULT NULL,
  specialties VARCHAR(255) DEFAULT NULL,
  certificates VARCHAR(512) DEFAULT NULL,
  intro VARCHAR(1024) DEFAULT NULL,
  rating DECIMAL(3,2) NOT NULL DEFAULT 5.00,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教练档案';

CREATE TABLE IF NOT EXISTS tenant_equipment (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  brand VARCHAR(64) DEFAULT NULL,
  quantity INT NOT NULL DEFAULT 1,
  purchase_date DATE DEFAULT NULL,
  warranty_until DATE DEFAULT NULL,
  location VARCHAR(64) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='器械台账';

CREATE TABLE IF NOT EXISTS tenant_inspection_plan (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  cycle_type VARCHAR(16) NOT NULL DEFAULT 'DAY',
  equipment_ids VARCHAR(512) DEFAULT NULL,
  next_date DATE DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡检计划';

CREATE TABLE IF NOT EXISTS tenant_inspection_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  plan_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  due_date DATE NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  inspector_id BIGINT DEFAULT NULL,
  inspector_name VARCHAR(64) DEFAULT NULL,
  photos VARCHAR(1024) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  done_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_due (tenant_id, plan_id, due_date),
  KEY idx_store_status (tenant_id, store_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡检任务';

CREATE TABLE IF NOT EXISTS tenant_repair_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT NOT NULL,
  equipment_id BIGINT DEFAULT NULL,
  title VARCHAR(128) NOT NULL,
  description VARCHAR(1024) DEFAULT NULL,
  photos VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED',
  assignee_id BIGINT DEFAULT NULL,
  assignee_name VARCHAR(64) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_store_status (tenant_id, store_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报修工单';

-- ---------------- 供应商 ----------------
CREATE TABLE IF NOT EXISTS tenant_supplier (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  contact VARCHAR(64) DEFAULT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  account_term INT NOT NULL DEFAULT 30,
  settle_type VARCHAR(24) DEFAULT 'MONTHLY',
  qualification VARCHAR(512) DEFAULT NULL,
  rating DECIMAL(3,2) NOT NULL DEFAULT 5.00,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商档案';

CREATE TABLE IF NOT EXISTS tenant_purchase_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  supplier_id BIGINT NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_purchase_no (tenant_id, order_no),
  KEY idx_supplier (tenant_id, supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单';

CREATE TABLE IF NOT EXISTS tenant_supply_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  supplier_id BIGINT NOT NULL,
  purchase_order_id BIGINT DEFAULT NULL,
  order_no VARCHAR(64) NOT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_supply_no (tenant_id, order_no),
  KEY idx_supplier (tenant_id, supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供货单';

CREATE TABLE IF NOT EXISTS tenant_supplier_statement (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  supplier_id BIGINT NOT NULL,
  period VARCHAR(16) NOT NULL,
  system_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  supplier_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  diff_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  confirm_remark VARCHAR(255) DEFAULT NULL,
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  payment_no VARCHAR(64) DEFAULT NULL,
  payment_remark VARCHAR(255) DEFAULT NULL,
  paid_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_statement (tenant_id, supplier_id, period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商对账单';

-- ---------------- 渠道商 ----------------
CREATE TABLE IF NOT EXISTS tenant_channel (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(128) NOT NULL,
  contact VARCHAR(64) DEFAULT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  level INT NOT NULL DEFAULT 1,
  store_id BIGINT DEFAULT NULL,
  commission_rate DECIMAL(6,2) NOT NULL DEFAULT 0,
  credit_limit DECIMAL(12,2) NOT NULL DEFAULT 0,
  credit_used DECIMAL(12,2) NOT NULL DEFAULT 0,
  promo_code VARCHAR(32) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_promo (tenant_id, promo_code),
  KEY idx_parent (tenant_id, parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道商';

CREATE TABLE IF NOT EXISTS tenant_channel_report (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  channel_id BIGINT NOT NULL,
  report_no VARCHAR(64) NOT NULL,
  customer_name VARCHAR(64) NOT NULL,
  customer_phone VARCHAR(255) DEFAULT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED',
  commission_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  audit_remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_no (tenant_id, report_no),
  KEY idx_channel (tenant_id, channel_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道报单';

CREATE TABLE IF NOT EXISTS tenant_commission_flow (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  channel_id BIGINT NOT NULL,
  report_id BIGINT DEFAULT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_channel (tenant_id, channel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='佣金流水';

CREATE TABLE IF NOT EXISTS tenant_channel_withdrawal (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  channel_id BIGINT NOT NULL,
  withdraw_no VARCHAR(64) NOT NULL,
  amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  account_name VARCHAR(64) DEFAULT NULL,
  account_no VARCHAR(64) DEFAULT NULL,
  bank_name VARCHAR(64) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  paid_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_withdraw_no (tenant_id, withdraw_no),
  KEY idx_channel_status (tenant_id, channel_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道商提现';

-- ---------------- CMS / 官网 ----------------
CREATE TABLE IF NOT EXISTS tenant_article_category (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  name_en VARCHAR(64) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CMS 栏目';

CREATE TABLE IF NOT EXISTS tenant_article (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  category_id BIGINT DEFAULT NULL,
  title VARCHAR(128) NOT NULL,
  title_en VARCHAR(128) DEFAULT NULL,
  summary VARCHAR(512) DEFAULT NULL,
  content MEDIUMTEXT,
  content_en MEDIUMTEXT,
  cover VARCHAR(512) DEFAULT NULL,
  seo_title VARCHAR(128) DEFAULT NULL,
  seo_keywords VARCHAR(255) DEFAULT NULL,
  seo_description VARCHAR(512) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  published_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CMS 文章';

CREATE TABLE IF NOT EXISTS tenant_banner (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  title VARCHAR(128) DEFAULT NULL,
  image VARCHAR(512) NOT NULL,
  link VARCHAR(512) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Banner';

CREATE TABLE IF NOT EXISTS tenant_lead (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT DEFAULT NULL,
  name VARCHAR(64) NOT NULL,
  phone VARCHAR(32) NOT NULL,
  source VARCHAR(32) DEFAULT 'WEBSITE',
  remark VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'NEW',
  assignee_id BIGINT DEFAULT NULL,
  assignee_name VARCHAR(64) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='官网留资线索';

-- ---------------- 消息、待办、评价 ----------------
CREATE TABLE IF NOT EXISTS tenant_message (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  member_id BIGINT DEFAULT NULL,
  title VARCHAR(128) NOT NULL,
  content VARCHAR(1024) DEFAULT NULL,
  msg_type VARCHAR(24) NOT NULL DEFAULT 'SYSTEM',
  biz_type VARCHAR(24) DEFAULT NULL,
  read_flag TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_member_time (tenant_id, member_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

CREATE TABLE IF NOT EXISTS tenant_message_template (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  node VARCHAR(32) NOT NULL,
  channel VARCHAR(24) NOT NULL,
  template_id VARCHAR(128) DEFAULT NULL,
  field_mapping VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_node_channel (tenant_id, node, channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息模板';

CREATE TABLE IF NOT EXISTS tenant_todo (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  store_id BIGINT DEFAULT NULL,
  todo_type VARCHAR(24) NOT NULL,
  title VARCHAR(128) NOT NULL,
  ref_id BIGINT DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  assignee_id BIGINT DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_store_status (tenant_id, store_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一待办';

-- ---------------- 公众号 ----------------
CREATE TABLE IF NOT EXISTS tenant_wechat_account (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_type VARCHAR(24) NOT NULL,
  app_name VARCHAR(64) DEFAULT NULL,
  app_id VARCHAR(64) NOT NULL,
  app_secret VARCHAR(512) DEFAULT NULL,
  token VARCHAR(128) DEFAULT NULL,
  aes_key VARCHAR(128) DEFAULT NULL,
  server_url VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_type (tenant_id, app_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号/小程序凭证（唯一入口）';

CREATE TABLE IF NOT EXISTS tenant_wechat_fan (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  openid VARCHAR(64) NOT NULL,
  unionid VARCHAR(64) DEFAULT NULL,
  nickname VARCHAR(128) DEFAULT NULL,
  avatar VARCHAR(512) DEFAULT NULL,
  tags VARCHAR(255) DEFAULT NULL,
  subscribed TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(255) DEFAULT NULL,
  subscribed_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_openid (tenant_id, openid),
  KEY idx_unionid (tenant_id, unionid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号粉丝';

CREATE TABLE IF NOT EXISTS tenant_wechat_tag (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  tag_id BIGINT DEFAULT NULL,
  name VARCHAR(64) NOT NULL,
  fan_count INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号标签';

CREATE TABLE IF NOT EXISTS tenant_wechat_msg (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  openid VARCHAR(64) DEFAULT NULL,
  direction VARCHAR(8) NOT NULL DEFAULT 'IN',
  msg_type VARCHAR(24) DEFAULT NULL,
  content VARCHAR(2048) DEFAULT NULL,
  err_code VARCHAR(32) DEFAULT NULL,
  err_msg VARCHAR(255) DEFAULT NULL,
  raw_json TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant_time (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号消息流水';

CREATE TABLE IF NOT EXISTS tenant_wechat_material (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  media_type VARCHAR(16) NOT NULL,
  name VARCHAR(128) NOT NULL,
  url VARCHAR(512) DEFAULT NULL,
  media_id VARCHAR(128) DEFAULT NULL,
  size BIGINT DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_type (tenant_id, media_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号素材';

CREATE TABLE IF NOT EXISTS tenant_wechat_draft (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  title VARCHAR(128) NOT NULL,
  author VARCHAR(64) DEFAULT NULL,
  digest VARCHAR(255) DEFAULT NULL,
  cover VARCHAR(512) DEFAULT NULL,
  content MEDIUMTEXT,
  source_url VARCHAR(512) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图文草稿';

CREATE TABLE IF NOT EXISTS tenant_wechat_publish (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  draft_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
  fail_reason VARCHAR(512) DEFAULT NULL,
  published_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图文发表记录';

CREATE TABLE IF NOT EXISTS tenant_wechat_autoreply (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  reply_type VARCHAR(16) NOT NULL DEFAULT 'SUBSCRIBE',
  keyword VARCHAR(64) DEFAULT NULL,
  content VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自动回复';

CREATE TABLE IF NOT EXISTS tenant_wechat_template (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  template_id VARCHAR(128) NOT NULL,
  title VARCHAR(128) NOT NULL,
  content VARCHAR(1024) DEFAULT NULL,
  example VARCHAR(1024) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号模板消息';

CREATE TABLE IF NOT EXISTS tenant_wechat_menu (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(64) NOT NULL,
  menu_type VARCHAR(24) NOT NULL DEFAULT 'VIEW',
  menu_key VARCHAR(64) DEFAULT NULL,
  url VARCHAR(512) DEFAULT NULL,
  app_id VARCHAR(64) DEFAULT NULL,
  page_path VARCHAR(255) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tenant (tenant_id, parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号自定义菜单';

-- ---------------- 开放接口 ----------------
CREATE TABLE IF NOT EXISTS tenant_open_app (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_key VARCHAR(64) NOT NULL,
  app_secret VARCHAR(128) NOT NULL,
  name VARCHAR(64) DEFAULT NULL,
  ip_whitelist VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_key (app_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台应用';
