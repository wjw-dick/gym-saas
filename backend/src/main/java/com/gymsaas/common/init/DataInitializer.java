package com.gymsaas.common.init;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.platform.entity.PlatformAccount;
import com.gymsaas.platform.entity.PlatformPlan;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformAccountMapper;
import com.gymsaas.platform.mapper.PlatformPlanMapper;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final PlatformAccountMapper platformAccountMapper;
    private final PlatformPlanMapper platformPlanMapper;
    private final PlatformTenantMapper platformTenantMapper;
    private final com.gymsaas.payment.mapper.PlatformPayConfigMapper platformPayConfigMapper;
    private final com.gymsaas.payment.mapper.TenantPayConfigMapper tenantPayConfigMapper;
    private final TenantAccountMapper tenantAccountMapper;
    private final TenantStoreMapper storeMapper;
    private final TenantRoleMapper roleMapper;
    private final TenantMenuMapper menuMapper;
    private final TenantParamMapper paramMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantCardFlowMapper cardFlowMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final TenantCourseMapper courseMapper;
    private final TenantCoachMapper coachMapper;
    private final TenantScheduleMapper scheduleMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantCouponMapper couponMapper;
    private final TenantEquipmentMapper equipmentMapper;
    private final TenantVenueMapper venueMapper;
    private final TenantInspectionPlanMapper inspectionPlanMapper;
    private final TenantSupplierMapper supplierMapper;
    private final TenantChannelMapper channelMapper;
    private final TenantSupplyOrderMapper supplyOrderMapper;
    private final TenantSupplierStatementMapper supplierStatementMapper;
    private final TenantChannelReportMapper channelReportMapper;
    private final TenantCommissionFlowMapper commissionFlowMapper;
    private final TenantArticleMapper articleMapper;
    private final TenantBannerMapper bannerMapper;
    private final TenantWechatAccountMapper wechatAccountMapper;
    private final TenantWechatFanMapper wechatFanMapper;
    private final TenantWechatTagMapper wechatTagMapper;
    private final TenantWechatMsgMapper wechatMsgMapper;
    private final TenantWechatTemplateMapper wechatTemplateMapper;
    private final TenantWechatMenuMapper wechatMenuMapper;
    private final TenantWechatAutoreplyMapper wechatAutoreplyMapper;
    private final TenantWechatMaterialMapper wechatMaterialMapper;
    private final TenantWechatDraftMapper wechatDraftMapper;
    private final TenantWechatPublishMapper wechatPublishMapper;
    private final TenantOpenAppMapper openAppMapper;
    private final TenantMessageTemplateMapper messageTemplateMapper;
    private final TenantMessageMapper messageMapper;
    private final TenantBodyTestMapper bodyTestMapper;
    private final PasswordEncoder passwordEncoder;
    private final CryptoUtil cryptoUtil;

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedPlatformAdmin();
            seedPlatformPayConfig();
            seedDemoTenant();
        } catch (Exception e) {
            log.error("初始化演示数据失败", e);
        } finally {
            TenantContext.clear();
        }
    }

    private void seedPlatformAdmin() {
        Long count = platformAccountMapper.selectCount(
                Wrappers.<PlatformAccount>lambdaQuery().eq(PlatformAccount::getLoginName, "admin"));
        if (count == 0) {
            PlatformAccount account = new PlatformAccount();
            account.setLoginName("admin");
            account.setPassword(passwordEncoder.encode("Admin@123"));
            account.setName("平台超管");
            account.setRoleCode("PLATFORM_SUPER");
            account.setStatus("ENABLED");
            platformAccountMapper.insert(account);
            log.info("已创建平台超管账号 admin / Admin@123");
        }
    }

    private void seedPlatformPayConfig() {
        Long count = platformPayConfigMapper.selectCount(Wrappers.lambdaQuery());
        if (count == 0) {
            com.gymsaas.payment.entity.PlatformPayConfig config = new com.gymsaas.payment.entity.PlatformPayConfig();
            config.setChannel("WECHAT");
            config.setMode("PLATFORM");
            config.setAppId("wx_mock_platform");
            config.setMerchantId("1900000001");
            config.setApiKey(cryptoUtil.encrypt("mock_platform_private_key"));
            config.setApiV3Key(cryptoUtil.encrypt("mock_platform_v3_key"));
            config.setNotifyUrl("https://demo.gymsaas.local/api/pay/notify/wechat/{tenantCode}");
            config.setStatus("ENABLED");
            platformPayConfigMapper.insert(config);
            log.info("已创建平台演示支付配置");
        }
    }

    private void seedDemoTenant() {
        PlatformTenant tenant = platformTenantMapper.selectOne(
                Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getTenantCode, "demo"));
        if (tenant == null) {
            PlatformPlan plan = platformPlanMapper.selectById(2L);
            tenant = new PlatformTenant();
            tenant.setTenantCode("demo");
            tenant.setTenantName("力刻健身（演示）");
            tenant.setIndustry("健身");
            tenant.setContact("王经理");
            tenant.setPhone("13900000000");
            tenant.setPlanId(plan == null ? 2L : plan.getId());
            tenant.setStatus("NORMAL");
            tenant.setExpireAt(LocalDateTime.now().plusYears(1));
            tenant.setSeatQuota(plan == null ? 30 : plan.getSeatNum());
            tenant.setStoreQuota(plan == null ? 5 : plan.getStoreNum());
            tenant.setStorageQuota(plan == null ? 100 : plan.getStorageGb());
            tenant.setSmsQuota(plan == null ? 10000 : plan.getSmsNum());
            tenant.setApiQuota(plan == null ? 500000 : plan.getApiNum());
            tenant.setStorageUsed(BigDecimal.ZERO);
            tenant.setSmsUsed(0);
            tenant.setApiUsed(0L);
            platformTenantMapper.insert(tenant);
            log.info("已创建演示租户 demo");
        }

        TenantContext.set(tenant.getId());
        Long stores = storeMapper.selectCount(Wrappers.<TenantStore>lambdaQuery());
        if (stores == 0) {
            seedTenantData(tenant);
            log.info("已初始化租户 demo 的业务数据");
        }
    }

    private void seedTenantData(PlatformTenant tenant) {
        Long tid = tenant.getId();

        TenantStore hq = store(tid, "力刻健身·旗舰店", "HQ", "杭州市西湖区文三路 100 号", "0571-88880001",
                "06:00-23:00", new BigDecimal("120.128800"), new BigDecimal("30.278900"), 1);
        TenantStore west = store(tid, "力刻健身·城西店", "WEST", "杭州市余杭区五常大道 66 号", "0571-88880002",
                "07:00-22:00", new BigDecimal("120.071200"), new BigDecimal("30.291300"), 2);

        TenantAccount admin = new TenantAccount();
        admin.setTenantId(tid);
        admin.setLoginName("admin");
        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setName("租户管理员");
        admin.setPhone("13900000001");
        admin.setRoleCode("ADMIN");
        admin.setStatus("ENABLED");
        tenantAccountMapper.insert(admin);

        role(tid, "租户管理员", "ADMIN", "ALL", "*");
        role(tid, "店长", "MANAGER", "STORE", "dashboard,member,card,course,booking,venue,order,store,staff,equipment,marketing,report");
        role(tid, "前台/会籍", "STAFF", "STORE", "dashboard,member,card,booking,order");
        role(tid, "财务", "FINANCE", "ALL", "dashboard,order,report");
        role(tid, "教练", "COACH", "SELF", "dashboard,booking,equipment");

        String[][] menus = {
                {"工作台", "/dashboard", "dashboard"}, {"会员管理", "/member", "member"},
                {"卡与权益", "/card", "card"}, {"课程排课", "/course", "course"},
                {"约课签到", "/booking", "booking"}, {"场地预约", "/venue", "venue"},
                {"订单退款", "/order", "order"}, {"门店管理", "/store", "store"},
                {"教练员工", "/staff", "staff"}, {"门店设备", "/equipment", "equipment"},
                {"营销卡券", "/marketing", "marketing"}, {"供应商", "/supplier", "supplier"},
                {"渠道商", "/channel", "channel"}, {"CMS 官网", "/cms", "cms"},
                {"公众号运营", "/wechat", "wechat"},
                {"统计报表", "/report", "report"}, {"系统配置", "/system", "system"}
        };
        for (int i = 0; i < menus.length; i++) {
            TenantMenu menu = new TenantMenu();
            menu.setTenantId(tid);
            menu.setClient("PC");
            menu.setParentId(0L);
            menu.setName(menus[i][0]);
            menu.setPath(menus[i][1]);
            menu.setComponent(menus[i][2]);
            menu.setSort(i + 1);
            menu.setRoleCodes("ADMIN,MANAGER,STAFF,FINANCE,COACH");
            menu.setStatus("ENABLED");
            menuMapper.insert(menu);
        }

        param(tid, "siteName", "力刻健身", "站点名称");
        param(tid, "cancelHours", "2", "开课前可取消小时数");
        param(tid, "noShowLimit", "3", "爽约次数阈值");
        param(tid, "refundThreshold", "500", "退款自动审批阈值（元）");
        param(tid, "bookingRule", "权益匹配优先,到期最近优先,余额最小优先", "自动选卡规则");
        param(tid, "waitConfirmMinutes", "15", "候补补位确认时限");
        param(tid, "storageUsedLimit", "90", "存储告警阈值");
        param(tid, "channelCommissionTiers", "0:8,50000:10", "渠道阶梯佣金（金额:比例）");
        param(tid, "channelParentRate", "2", "上级渠道分佣比例(%)");

        TenantCardType yearCard = cardType(tid, "全能年卡", "PERIOD", "2999.00", "3999.00", 365, 0, "0", 0,
                "GROUP,PT", "全场馆");
        TenantCardType times20 = cardType(tid, "20 次团课卡", "TIMES", "1999.00", "2400.00", 180, 20, "0", 0,
                "GROUP", "全场馆");
        TenantCardType pt10 = cardType(tid, "私教 10 节包", "PT", "3000.00", "3600.00", 365, 0, "0", 10,
                "PT", "全场馆");
        TenantCardType cash = cardType(tid, "储值卡", "CASH", "1000.00", null, 730, 0, "1000", 0,
                "GROUP,PT", "全场馆");

        TenantCoach coach1 = coach(tid, hq.getId(), "林一", "13811110001", "搏击操 / 体能训练 / 减脂", "国家职业健身教练认证");
        TenantCoach coach2 = coach(tid, hq.getId(), "苏晴", "13811110002", "瑜伽 / 普拉提 / 体态矫正", "RYT500 瑜伽认证");
        TenantCoach coach3 = coach(tid, west.getId(), "陈默", "13811110003", "动感单车 / 力量训练", "ACE 私人教练认证");

        TenantCourse boxing = course(tid, "燃脂搏击操", "GROUP", 60, 1, "GROUP", "高强度有氧搏击，释放压力");
        TenantCourse yoga = course(tid, "流瑜伽", "GROUP", 60, 1, "GROUP", "呼吸与体式流动，舒缓身心");
        TenantCourse cycling = course(tid, "动感单车", "GROUP", 45, 1, "GROUP", "音乐节奏骑行，燃脂高效");
        TenantCourse pt = course(tid, "私教一对一", "PT", 60, 1, "PT", "专属训练计划与动作指导");

        LocalDateTime today19 = LocalDateTime.now().withHour(19).withMinute(0).withSecond(0).withNano(0);
        if (today19.isBefore(LocalDateTime.now())) {
            today19 = today19.plusDays(1);
        }
        schedule(tid, hq.getId(), boxing, coach1, today19, 60, 20, "团操房 A");
        schedule(tid, hq.getId(), yoga, coach2, today19.plusDays(1).withHour(10).withMinute(0), 60, 16, "瑜伽室");
        schedule(tid, west.getId(), cycling, coach3, today19.plusDays(1), 45, 24, "单车房");
        schedule(tid, hq.getId(), pt, coach1, today19.plusHours(2), 60, 1, "私教区");

        TenantMember zhang = member(tid, hq.getId(), "张三", "13800000001", "OFFLINE", "老会员,减脂");
        TenantMember li = member(tid, west.getId(), "李四", "13800000002", "WECHAT", "瑜伽爱好者");
        memberCard(tid, zhang.getId(), times20, "TIMES", 0, 20, 0, LocalDate.now().minusDays(10), LocalDate.now().plusDays(170), "TIMES_INIT");
        memberCard(tid, li.getId(), yearCard, "PERIOD", 0, 0, 0, LocalDate.now().minusMonths(2), LocalDate.now().plusDays(300), "PERIOD_INIT");
        memberCard(tid, zhang.getId(), pt10, "PT", 0, 0, 10, LocalDate.now(), LocalDate.now().plusDays(300), "PT_INIT");

        TenantCoupon coupon = new TenantCoupon();
        coupon.setTenantId(tid);
        coupon.setName("满 1000 减 100");
        coupon.setCouponType("FULL_REDUCE");
        coupon.setThresholdAmount(new BigDecimal("1000"));
        coupon.setDiscountAmount(new BigDecimal("100"));
        coupon.setTotalCount(500);
        coupon.setReceivedCount(0);
        coupon.setUsedCount(0);
        coupon.setValidFrom(LocalDate.now().minusDays(7));
        coupon.setValidTo(LocalDate.now().plusMonths(3));
        coupon.setStatus("ENABLED");
        couponMapper.insert(coupon);

        equipment(tid, hq.getId(), "跑步机", "Technogym", 8, "有氧区");
        equipment(tid, hq.getId(), "史密斯机", "Hammer Strength", 2, "力量区");
        equipment(tid, hq.getId(), "哑铃组", "Rogue", 1, "自由力量区");
        equipment(tid, west.getId(), "划船机", "Concept2", 4, "有氧区");

        venue(tid, hq.getId(), "羽毛球 1 号场", "BADMINTON", "120.00", "80.00", "08:00", "22:00");
        venue(tid, hq.getId(), "半场篮球", "BASKETBALL", "200.00", "150.00", "08:00", "22:00");
        venue(tid, west.getId(), "恒温泳池泳道", "SWIMMING", "150.00", "100.00", "09:00", "21:00");

        TenantInspectionPlan plan = new TenantInspectionPlan();
        plan.setTenantId(tid);
        plan.setStoreId(hq.getId());
        plan.setName("旗舰店器械日巡检");
        plan.setCycleType("DAY");
        plan.setEquipmentIds("1,2,3");
        plan.setNextDate(LocalDate.now());
        plan.setStatus("ENABLED");
        inspectionPlanMapper.insert(plan);

        TenantSupplier supplier = new TenantSupplier();
        supplier.setTenantId(tid);
        supplier.setName("杭州康体器械有限公司");
        supplier.setContact("周经理");
        supplier.setPhone("13700000001");
        supplier.setAccountTerm(30);
        supplier.setSettleType("MONTHLY");
        supplier.setQualification("营业执照、器械经营许可");
        supplier.setRating(new BigDecimal("4.80"));
        supplier.setStatus("ENABLED");
        supplierMapper.insert(supplier);

        TenantChannel channel = new TenantChannel();
        channel.setTenantId(tid);
        channel.setParentId(0L);
        channel.setName("城西企业团购渠道");
        channel.setContact("赵先生");
        channel.setPhone("13600000001");
        channel.setLevel(1);
        channel.setStoreId(west.getId());
        channel.setCommissionRate(new BigDecimal("8.00"));
        channel.setCreditLimit(new BigDecimal("50000"));
        channel.setCreditUsed(BigDecimal.ZERO);
        channel.setPromoCode("CH-West");
        channel.setStatus("ENABLED");
        channelMapper.insert(channel);

        TenantChannel subChannel = new TenantChannel();
        subChannel.setTenantId(tid);
        subChannel.setParentId(channel.getId());
        subChannel.setName("城西企业团购渠道·二部");
        subChannel.setContact("钱经理");
        subChannel.setPhone("13600000002");
        subChannel.setLevel(2);
        subChannel.setStoreId(west.getId());
        subChannel.setCommissionRate(new BigDecimal("6.00"));
        subChannel.setCreditLimit(new BigDecimal("20000"));
        subChannel.setCreditUsed(new BigDecimal("8000.00"));
        subChannel.setPromoCode("CH-West-2");
        subChannel.setStatus("ENABLED");
        channelMapper.insert(subChannel);

        TenantSupplyOrder supply1 = new TenantSupplyOrder();
        supply1.setTenantId(tid);
        supply1.setSupplierId(supplier.getId());
        supply1.setOrderNo("SO" + LocalDate.now().minusDays(20).toString().replace("-", "") + "001");
        supply1.setAmount(new BigDecimal("28600.00"));
        supply1.setStatus("RECONCILED");
        supply1.setRemark("跑步机 2 台、哑铃组 1 套");
        supply1.setCreatedAt(LocalDateTime.now().minusDays(20));
        supplyOrderMapper.insert(supply1);

        TenantSupplyOrder supply2 = new TenantSupplyOrder();
        supply2.setTenantId(tid);
        supply2.setSupplierId(supplier.getId());
        supply2.setOrderNo("SO" + LocalDate.now().minusDays(6).toString().replace("-", "") + "002");
        supply2.setAmount(new BigDecimal("9800.00"));
        supply2.setStatus("SHIPPED");
        supply2.setRemark("瑜伽垫 40 张、弹力带 20 套");
        supply2.setCreatedAt(LocalDateTime.now().minusDays(6));
        supplyOrderMapper.insert(supply2);

        TenantSupplierStatement statement = new TenantSupplierStatement();
        statement.setTenantId(tid);
        statement.setSupplierId(supplier.getId());
        statement.setPeriod(java.time.YearMonth.now().minusMonths(1).toString());
        statement.setSystemAmount(new BigDecimal("28600.00"));
        statement.setSupplierAmount(new BigDecimal("28600.00"));
        statement.setDiffAmount(BigDecimal.ZERO);
        statement.setStatus("CONFIRMED");
        statement.setConfirmRemark("数量与金额一致");
        statement.setCreatedAt(LocalDateTime.now().minusDays(5));
        supplierStatementMapper.insert(statement);

        TenantChannelReport approvedReport = new TenantChannelReport();
        approvedReport.setTenantId(tid);
        approvedReport.setChannelId(channel.getId());
        approvedReport.setReportNo("CR" + LocalDate.now().minusDays(8).toString().replace("-", "") + "001");
        approvedReport.setCustomerName("城西企业客户");
        approvedReport.setCustomerPhone(cryptoUtil.encrypt("13500000001"));
        approvedReport.setAmount(new BigDecimal("12800.00"));
        approvedReport.setStatus("APPROVED");
        approvedReport.setCommissionAmount(new BigDecimal("1024.00"));
        approvedReport.setAuditRemark("企业团购已回款");
        approvedReport.setCreatedAt(LocalDateTime.now().minusDays(8));
        channelReportMapper.insert(approvedReport);

        TenantChannelReport submittedReport = new TenantChannelReport();
        submittedReport.setTenantId(tid);
        submittedReport.setChannelId(channel.getId());
        submittedReport.setReportNo("CR" + LocalDate.now().minusDays(2).toString().replace("-", "") + "002");
        submittedReport.setCustomerName("李先生");
        submittedReport.setCustomerPhone(cryptoUtil.encrypt("13500000002"));
        submittedReport.setAmount(new BigDecimal("5600.00"));
        submittedReport.setStatus("SUBMITTED");
        submittedReport.setCommissionAmount(BigDecimal.ZERO);
        submittedReport.setCreatedAt(LocalDateTime.now().minusDays(2));
        channelReportMapper.insert(submittedReport);

        TenantCommissionFlow commission = new TenantCommissionFlow();
        commission.setTenantId(tid);
        commission.setChannelId(channel.getId());
        commission.setReportId(approvedReport.getId());
        commission.setAmount(new BigDecimal("1024.00"));
        commission.setStatus("AVAILABLE");
        commission.setRemark("报单分佣 8%");
        commission.setCreatedAt(LocalDateTime.now().minusDays(7));
        commissionFlowMapper.insert(commission);

        TenantChannelReport subReport = new TenantChannelReport();
        subReport.setTenantId(tid);
        subReport.setChannelId(subChannel.getId());
        subReport.setReportNo("CR" + LocalDate.now().minusDays(3).toString().replace("-", "") + "003");
        subReport.setCustomerName("城西企业客户二部");
        subReport.setCustomerPhone(cryptoUtil.encrypt("13500000003"));
        subReport.setAmount(new BigDecimal("8000.00"));
        subReport.setStatus("APPROVED");
        subReport.setCommissionAmount(new BigDecimal("480.00"));
        subReport.setAuditRemark("下级渠道报单已回款");
        subReport.setCreatedAt(LocalDateTime.now().minusDays(3));
        channelReportMapper.insert(subReport);

        TenantCommissionFlow subCommission = new TenantCommissionFlow();
        subCommission.setTenantId(tid);
        subCommission.setChannelId(subChannel.getId());
        subCommission.setReportId(subReport.getId());
        subCommission.setAmount(new BigDecimal("480.00"));
        subCommission.setStatus("AVAILABLE");
        subCommission.setRemark("报单分佣 6%");
        subCommission.setCreatedAt(LocalDateTime.now().minusDays(3));
        commissionFlowMapper.insert(subCommission);

        TenantCommissionFlow parentCommission = new TenantCommissionFlow();
        parentCommission.setTenantId(tid);
        parentCommission.setChannelId(channel.getId());
        parentCommission.setReportId(subReport.getId());
        parentCommission.setAmount(new BigDecimal("160.00"));
        parentCommission.setStatus("AVAILABLE");
        parentCommission.setRemark("下级「" + subChannel.getName() + "」报单分佣 2%");
        parentCommission.setCreatedAt(LocalDateTime.now().minusDays(3));
        commissionFlowMapper.insert(parentCommission);

        channel.setCreditUsed(new BigDecimal("12800.00"));
        channelMapper.updateById(channel);

        TenantArticle article = new TenantArticle();
        article.setTenantId(tid);
        article.setCategoryId(0L);
        article.setTitle("新手第一次去健身房，应该练什么？");
        article.setSummary("从热身到力量训练，一份可直接照做的新手计划。");
        article.setContent("<p>第一次进健身房，建议从全身循环训练开始，每次 45 分钟，每周 3 次。</p>");
        article.setCover("https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=modern%20gym%20interior%20with%20weights%20and%20natural%20light%2C%20clean%20minimal%20style&image_size=landscape_4_3");
        article.setStatus("PUBLISHED");
        article.setPublishedAt(LocalDateTime.now());
        articleMapper.insert(article);

        TenantBanner banner = new TenantBanner();
        banner.setTenantId(tid);
        banner.setTitle("春季焕新训练营");
        banner.setImage("https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=fitness%20studio%20banner%20with%20athletic%20people%20training%2C%20energetic%20orange%20and%20dark%20tones&image_size=landscape_16_9");
        banner.setLink("/pages/course/index");
        banner.setSort(1);
        banner.setStatus("ENABLED");
        bannerMapper.insert(banner);

        TenantWechatAccount wechat = new TenantWechatAccount();
        wechat.setTenantId(tid);
        wechat.setAppType("MP_MEMBER");
        wechat.setAppName("力刻健身会员端");
        wechat.setAppId("wx_mock_member_appid");
        wechat.setAppSecret(cryptoUtil.encrypt("mock_secret"));
        wechat.setToken(cryptoUtil.encrypt("mock_token"));
        wechat.setAesKey(cryptoUtil.encrypt("mock_aes_key"));
        wechat.setServerUrl("https://demo.gymsaas.local/api/wechat/callback");
        wechat.setStatus("ENABLED");
        wechatAccountMapper.insert(wechat);

        TenantWechatAccount oa = new TenantWechatAccount();
        oa.setTenantId(tid);
        oa.setAppType("OA");
        oa.setAppName("力刻健身服务号");
        oa.setAppId("wx_mock_oa_appid");
        oa.setAppSecret(cryptoUtil.encrypt("mock_oa_secret"));
        oa.setToken(cryptoUtil.encrypt("mock_oa_token"));
        oa.setAesKey(cryptoUtil.encrypt("mock_oa_aes"));
        oa.setServerUrl("https://demo.gymsaas.local/api/wechat/callback/oa");
        oa.setStatus("ENABLED");
        wechatAccountMapper.insert(oa);

        if (tenantPayConfigMapper.selectCount(Wrappers.lambdaQuery()) == 0) {
            com.gymsaas.payment.entity.TenantPayConfig payConfig = new com.gymsaas.payment.entity.TenantPayConfig();
            payConfig.setTenantId(tid);
            payConfig.setChannel("WECHAT");
            payConfig.setMode("SELF");
            payConfig.setAppId("wx_mock_demo_self");
            payConfig.setMerchantId("1900000002");
            payConfig.setCertSerial("MOCKCERT2026");
            payConfig.setApiKey(cryptoUtil.encrypt("mock_tenant_private_key"));
            payConfig.setApiV3Key(cryptoUtil.encrypt("mock_tenant_v3_key"));
            payConfig.setNotifyUrl("https://demo.gymsaas.local/api/pay/notify/wechat/demo");
            payConfig.setStatus("ENABLED");
            tenantPayConfigMapper.insert(payConfig);
        }

        String[][] tagSeeds = {{"老会员", "12"}, {"减脂", "8"}, {"瑜伽", "5"}};        for (String[] t : tagSeeds) {
            TenantWechatTag tag = new TenantWechatTag();
            tag.setTenantId(tid);
            tag.setTagId(System.currentTimeMillis() + tagSeeds.length);
            tag.setName(t[0]);
            tag.setFanCount(Integer.parseInt(t[1]));
            wechatTagMapper.insert(tag);
        }

        String[][] fanSeeds = {
                {"mock_openid_1", "王小明", "老会员,减脂"},
                {"mock_openid_2", "Lily", "瑜伽"},
                {"mock_openid_3", "张伟", "新客"}
        };
        for (int i = 0; i < fanSeeds.length; i++) {
            TenantWechatFan fan = new TenantWechatFan();
            fan.setTenantId(tid);
            fan.setOpenid(fanSeeds[i][0]);
            fan.setUnionid("union_" + fanSeeds[i][0]);
            fan.setNickname(fanSeeds[i][1]);
            fan.setTags(fanSeeds[i][2]);
            fan.setSubscribed(1);
            fan.setSubscribedAt(LocalDateTime.now().minusDays(i));
            fan.setRemark(i == 0 ? "旗舰店高频会员" : null);
            wechatFanMapper.insert(fan);
        }

        String[][] msgSeeds = {
                {"IN", "text", "请问今晚还有搏击操吗？", "0"},
                {"OUT", "text", "有的，19:00 燃脂搏击操还剩 12 个名额，会员中心可直接预约。", "0"},
                {"IN", "event", "用户关注了公众号", "0"},
                {"OUT", "text", "欢迎加入力刻健身，回复「营业时间」查看门店信息。", "0"}
        };
        for (int i = 0; i < msgSeeds.length; i++) {
            TenantWechatMsg msg = new TenantWechatMsg();
            msg.setTenantId(tid);
            msg.setOpenid("mock_openid_" + ((i % 3) + 1));
            msg.setDirection(msgSeeds[i][0]);
            msg.setMsgType(msgSeeds[i][1]);
            msg.setContent(msgSeeds[i][2]);
            msg.setErrCode(msgSeeds[i][3]);
            msg.setErrMsg("0".equals(msgSeeds[i][3]) ? "OK" : "演示环境");
            msg.setCreatedAt(LocalDateTime.now().minusDays(i % 3).minusHours(i));
            wechatMsgMapper.insert(msg);
        }

        String[][] templateSeeds = {
                {"tpl_booking_success", "预约成功通知", "课程名称：{{courseName}}\n上课时间：{{startTime}}\n门店：{{storeName}}"},
                {"tpl_card_expire", "会员卡到期提醒", "卡种：{{cardName}}\n到期日：{{expireDate}}\n请及时续卡"}
        };
        for (String[] t : templateSeeds) {
            TenantWechatTemplate template = new TenantWechatTemplate();
            template.setTenantId(tid);
            template.setTemplateId(t[0]);
            template.setTitle(t[1]);
            template.setContent(t[2]);
            template.setExample(t[2]);
            template.setStatus("ENABLED");
            wechatTemplateMapper.insert(template);
        }

        TenantWechatMenu menu1 = wechatMenu(tid, "门店预约", "VIEW", null,
                "https://demo.gymsaas.local/stores", null, null, 1);
        TenantWechatMenu menu2 = wechatMenu(tid, "我的会员卡", "MINIPROGRAM", null, null,
                "wx_mock_member_appid", "pages/cards/index", 2);
        TenantWechatMenu menu3 = wechatMenu(tid, "联系客服", "CLICK", "contact", null, null, null, 3);

        String[][] replySeeds = {
                {"SUBSCRIBE", null, "欢迎加入力刻健身，回复「营业时间」查看门店信息。"},
                {"KEYWORD", "营业时间", "旗舰店 06:00-23:00；城西店 07:00-22:00。"}
        };
        for (String[] r : replySeeds) {
            TenantWechatAutoreply reply = new TenantWechatAutoreply();
            reply.setTenantId(tid);
            reply.setReplyType(r[0]);
            reply.setKeyword(r[1]);
            reply.setContent(r[2]);
            reply.setStatus("ENABLED");
            wechatAutoreplyMapper.insert(reply);
        }

        String[][] materialSeeds = {
                {"IMAGE", "春季训练营主视觉", "https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=spring%20fitness%20camp%20poster%2C%20athletic%20people%20training%20in%20a%20modern%20gym%2C%20orange%20and%20dark%20tones%2C%20editorial&image_size=landscape_16_9"},
                {"IMAGE", "私教课程封面", "https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=personal%20trainer%20coaching%20a%20client%20in%20a%20dark%20premium%20gym%2C%20orange%20accent%20lighting%2C%20cinematic&image_size=landscape_4_3"}
        };
        for (String[] m : materialSeeds) {
            TenantWechatMaterial material = new TenantWechatMaterial();
            material.setTenantId(tid);
            material.setMediaType(m[0]);
            material.setName(m[1]);
            material.setUrl(m[2]);
            material.setMediaId("mock_media_" + System.currentTimeMillis());
            material.setSize(0L);
            wechatMaterialMapper.insert(material);
        }

        TenantWechatDraft draft1 = new TenantWechatDraft();
        draft1.setTenantId(tid);
        draft1.setTitle("春季训练指南：从一周三练开始");
        draft1.setAuthor("力刻编辑部");
        draft1.setDigest("给第一次进健身房的你，一份可以照做的春季计划。");
        draft1.setCover("https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=spring%20fitness%20training%20flat%20lay%2C%20sneakers%2C%20water%20bottle%20and%20towel%2C%20bright%20editorial%20photography&image_size=landscape_4_3");
        draft1.setContent("<p>每周三练，每次 45 分钟：一次下肢、一次上肢、一次全身循环。</p><p>训练前动态热身 8 分钟，训练后拉伸 10 分钟。</p>");
        draft1.setStatus("DRAFT");
        wechatDraftMapper.insert(draft1);

        TenantWechatDraft draft2 = new TenantWechatDraft();
        draft2.setTenantId(tid);
        draft2.setTitle("会员故事：从 0 到 100 次训练");
        draft2.setAuthor("力刻编辑部");
        draft2.setDigest("王小明用一年完成了 100 次训练，体脂下降 8%。");
        draft2.setCover("https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=member%20training%20with%20kettlebell%20in%20a%20premium%20gym%2C%20determined%20expression%2C%20warm%20orange%20lighting%2C%20editorial&image_size=landscape_4_3");
        draft2.setContent("<p>「最难的不是训练，是下班后走进健身房的那一步。」</p>");
        draft2.setStatus("PUBLISHED");
        wechatDraftMapper.insert(draft2);

        TenantWechatPublish publish = new TenantWechatPublish();
        publish.setTenantId(tid);
        publish.setDraftId(draft2.getId());
        publish.setStatus("SUCCESS");
        publish.setPublishedAt(LocalDateTime.now().minusDays(1));
        wechatPublishMapper.insert(publish);

        TenantOpenApp openApp = new TenantOpenApp();
        openApp.setTenantId(tid);
        openApp.setAppKey("demo-app-key");
        openApp.setAppSecret(cryptoUtil.encrypt("demo-app-secret"));
        openApp.setName("演示开放应用");
        openApp.setIpWhitelist("127.0.0.1,0:0:0:0:0:0:0:1");
        openApp.setStatus("ENABLED");
        openAppMapper.insert(openApp);

        String[][] templates = {
                {"CARD_ISSUED", "SITE", "开卡成功通知", "memberName:会员姓名"},
                {"BOOKING_SUCCESS", "SITE", "预约成功通知", "courseName:课程,startTime:时间"},
                {"CHECKIN_SUCCESS", "SITE", "签到成功通知", "courseName:课程"},
                {"CARD_EXPIRE", "SITE", "卡到期提醒", "cardName:卡种,expireDate:到期日"},
                {"REFUND_SUCCESS", "SITE", "退款成功通知", "amount:金额"}
        };
        for (String[] t : templates) {
            TenantMessageTemplate template = new TenantMessageTemplate();
            template.setTenantId(tid);
            template.setNode(t[0]);
            template.setChannel(t[1]);
            template.setTemplateId("tpl_" + t[0].toLowerCase());
            template.setFieldMapping(t[2] + "|" + t[3]);
            template.setStatus("ENABLED");
            messageTemplateMapper.insert(template);
        }

        seedOrders(tid, hq.getId(), zhang.getId(), li.getId(), yearCard, times20, cash);

        TenantMessage welcome = new TenantMessage();
        welcome.setTenantId(tid);
        welcome.setMemberId(zhang.getId());
        welcome.setTitle("欢迎加入力刻健身");
        welcome.setContent("您的会员卡已生效，可在「约课」选择团课或私教，到店出示签到码即可。");
        welcome.setMsgType("BUSINESS");
        welcome.setBizType("WELCOME");
        welcome.setReadFlag(0);
        welcome.setCreatedAt(LocalDateTime.now().minusDays(1));
        messageMapper.insert(welcome);

        TenantMessage reminder = new TenantMessage();
        reminder.setTenantId(tid);
        reminder.setMemberId(zhang.getId());
        reminder.setTitle("本周训练提醒");
        reminder.setContent("您本周已预约课程，请提前 10 分钟到店热身，开课前 2 小时内取消会计入爽约。");
        reminder.setMsgType("BUSINESS");
        reminder.setBizType("REMIND");
        reminder.setReadFlag(1);
        reminder.setCreatedAt(LocalDateTime.now().minusDays(2));
        messageMapper.insert(reminder);

        TenantBodyTest bodyTest1 = bodyTest(tid, zhang.getId(), coach1.getId(), LocalDate.now().minusDays(30),
                "178.0", "78.6", "20.4", "34.2", "88.0", "首次体测，目标减脂增肌");
        TenantBodyTest bodyTest2 = bodyTest(tid, zhang.getId(), coach1.getId(), LocalDate.now().minusDays(7),
                "178.0", "76.5", "18.2", "35.6", "84.0", "阶段复测，体脂下降 2.2%");

        // 演示数据保持上下文清晰
        log.info("租户 {} 初始化完成：门店 {} 家，会员 2 位，课程 {} 门", tenant.getTenantCode(),
                List.of(hq, west).size(), 4);
    }

    private void seedOrders(Long tid, Long storeId, Long zhangId, Long liId, TenantCardType yearCard,
                            TenantCardType times20, TenantCardType cash) {
        for (int i = 0; i < 7; i++) {
            LocalDateTime time = LocalDateTime.now().minusDays(i);
            for (int j = 0; j < 2; j++) {
                TenantOrder order = new TenantOrder();
                order.setTenantId(tid);
                order.setOrderNo("DEMO" + time.toLocalDate().toString().replace("-", "") + "00" + j);
                order.setMemberId(j == 0 ? zhangId : liId);
                order.setStoreId(storeId);
                order.setBizType(j == 0 ? "CARD" : "RECHARGE");
                order.setBizId(j == 0 ? times20.getId() : cash.getId());
                order.setTitle(j == 0 ? "20 次团课卡" : "储值卡充值");
                BigDecimal amount = BigDecimal.valueOf(j == 0 ? 1999 : 1000 + ThreadLocalRandom.current().nextInt(500));
                order.setTotalAmount(amount);
                order.setDiscountAmount(BigDecimal.ZERO);
                order.setPayAmount(amount);
                order.setStatus("PAID");
                order.setPayChannel("WECHAT");
                order.setPaidAt(time);
                order.setCreatedAt(time);
                orderMapper.insert(order);
            }
        }
    }

    private TenantStore store(Long tid, String name, String code, String address, String phone,
                              String hours, BigDecimal lng, BigDecimal lat, int sort) {
        TenantStore store = new TenantStore();
        store.setTenantId(tid);
        store.setParentId(0L);
        store.setName(name);
        store.setCode(code);
        store.setAddress(address);
        store.setPhone(phone);
        store.setBusinessHours(hours);
        store.setLongitude(lng);
        store.setLatitude(lat);
        store.setFacilities("淋浴,储物柜,停车场,私教区");
        store.setStatus("ENABLED");
        store.setSort(sort);
        storeMapper.insert(store);
        return store;
    }

    private void role(Long tid, String name, String code, String scope, String permissions) {
        TenantRole role = new TenantRole();
        role.setTenantId(tid);
        role.setName(name);
        role.setCode(code);
        role.setDataScope(scope);
        role.setPermissions(permissions);
        role.setStatus("ENABLED");
        roleMapper.insert(role);
    }

    private void param(Long tid, String key, String value, String remark) {
        TenantParam param = new TenantParam();
        param.setTenantId(tid);
        param.setParamKey(key);
        param.setParamValue(value);
        param.setRemark(remark);
        paramMapper.insert(param);
    }

    private TenantCardType cardType(Long tid, String name, String type, String price, String original,
                                    int validDays, int times, String initAmount, int lessons,
                                    String scope, String stores) {
        TenantCardType cardType = new TenantCardType();
        cardType.setTenantId(tid);
        cardType.setName(name);
        cardType.setCardType(type);
        cardType.setPrice(new BigDecimal(price));
        cardType.setOriginalPrice(original == null ? null : new BigDecimal(original));
        cardType.setValidDays(validDays);
        cardType.setTotalTimes(times);
        cardType.setInitAmount(new BigDecimal(initAmount));
        cardType.setLessonCount(lessons);
        cardType.setCourseScope(scope);
        cardType.setStoreScope(stores);
        cardType.setDescription(name + "（演示卡种）");
        cardType.setStatus("ENABLED");
        cardType.setSort(times > 0 ? 1 : 2);
        cardTypeMapper.insert(cardType);
        return cardType;
    }

    private TenantCoach coach(Long tid, Long storeId, String name, String phone, String specialties,
                              String certificates) {
        TenantCoach coach = new TenantCoach();
        coach.setTenantId(tid);
        coach.setStoreId(storeId);
        coach.setName(name);
        coach.setPhone(phone);
        coach.setSpecialties(specialties);
        coach.setCertificates(certificates);
        coach.setIntro(name + "，专注一对一训练与团课带教。");
        coach.setRating(new BigDecimal("4.90"));
        coach.setStatus("ENABLED");
        coachMapper.insert(coach);
        return coach;
    }

    private TenantCourse course(Long tid, String name, String type, int duration, int consumeTimes,
                                String scope, String description) {
        TenantCourse course = new TenantCourse();
        course.setTenantId(tid);
        course.setName(name);
        course.setCourseType(type);
        course.setDuration(duration);
        course.setDifficulty("NORMAL");
        course.setConsumeTimes(consumeTimes);
        course.setApplicableCardTypes(scope);
        course.setDescription(description);
        course.setStatus("ENABLED");
        courseMapper.insert(course);
        return course;
    }

    private void schedule(Long tid, Long storeId, TenantCourse course, TenantCoach coach,
                          LocalDateTime start, int duration, int quota, String room) {
        TenantSchedule schedule = new TenantSchedule();
        schedule.setTenantId(tid);
        schedule.setStoreId(storeId);
        schedule.setCourseId(course.getId());
        schedule.setCoachId(coach.getId());
        schedule.setTitle(course.getName());
        schedule.setStartTime(start);
        schedule.setEndTime(start.plusMinutes(duration));
        schedule.setQuota(quota);
        schedule.setBookedCount(0);
        schedule.setWaitlistEnabled(1);
        schedule.setWaitlistLimit(10);
        schedule.setWaitConfirmMinutes(15);
        schedule.setCancelHours(2);
        schedule.setRoom(room);
        schedule.setStatus("PUBLISHED");
        scheduleMapper.insert(schedule);
    }

    private TenantMember member(Long tid, Long storeId, String name, String phone, String source, String tags) {
        TenantMember member = new TenantMember();
        member.setTenantId(tid);
        member.setMemberNo("M" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        member.setName(name);
        member.setGender("UNKNOWN");
        member.setPhone(cryptoUtil.encrypt(phone));
        member.setPhoneHash(cryptoUtil.sha256(phone));
        member.setPhoneMask(cryptoUtil.maskPhone(phone));
        member.setSource(source);
        member.setTags(tags);
        member.setStoreId(storeId);
        member.setStatus("ACTIVE");
        memberMapper.insert(member);
        return member;
    }

    private void memberCard(Long tid, Long memberId, TenantCardType type, String cardType, double balance,
                            int times, int lessons, LocalDate start, LocalDate expire, String bizType) {        TenantMemberCard card = new TenantMemberCard();
        card.setTenantId(tid);
        card.setMemberId(memberId);
        card.setCardTypeId(type.getId());
        card.setCardNo("C" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        card.setCardType(cardType);
        card.setBalance(BigDecimal.valueOf(balance));
        card.setRemainTimes(times);
        card.setTotalTimes(times);
        card.setRemainLessons(lessons);
        card.setTotalLessons(lessons);
        card.setStartDate(start);
        card.setExpireDate(expire);
        card.setStatus("ACTIVE");
        card.setFrozenDays(0);
        memberCardMapper.insert(card);

        TenantCardFlow flow = new TenantCardFlow();
        flow.setTenantId(tid);
        flow.setCardId(card.getId());
        flow.setMemberId(memberId);
        flow.setBizType(bizType);
        flow.setBizNo(card.getCardNo());
        flow.setChangeAmount(BigDecimal.valueOf(balance));
        flow.setChangeTimes(times);
        flow.setChangeLessons(lessons);
        flow.setAfterBalance(card.getBalance());
        flow.setAfterTimes(times);
        flow.setAfterLessons(lessons);
        flow.setOperatorName("系统初始化");
        flow.setRemark("演示数据期初流水");
        cardFlowMapper.insert(flow);
    }

    private void equipment(Long tid, Long storeId, String name, String brand, int quantity, String location) {
        TenantEquipment equipment = new TenantEquipment();
        equipment.setTenantId(tid);
        equipment.setStoreId(storeId);
        equipment.setName(name);
        equipment.setBrand(brand);
        equipment.setQuantity(quantity);
        equipment.setPurchaseDate(LocalDate.now().minusYears(1));
        equipment.setWarrantyUntil(LocalDate.now().plusYears(2));
        equipment.setLocation(location);
        equipment.setStatus("NORMAL");
        equipmentMapper.insert(equipment);
    }

    private void venue(Long tid, Long storeId, String name, String type, String peakPrice,
                       String offpeakPrice, String open, String close) {
        TenantVenue venue = new TenantVenue();
        venue.setTenantId(tid);
        venue.setStoreId(storeId);
        venue.setName(name);
        venue.setVenueType(type);
        venue.setPeakPrice(new BigDecimal(peakPrice));
        venue.setOffpeakPrice(new BigDecimal(offpeakPrice));
        venue.setOpenTime(open);
        venue.setCloseTime(close);
        venue.setDescription(name + "（演示场地）");
        venue.setStatus("ENABLED");
        venueMapper.insert(venue);
    }

    private TenantBodyTest bodyTest(Long tid, Long memberId, Long coachId, LocalDate testDate,
                                    String height, String weight, String bodyFat, String muscle,
                                    String waist, String remark) {
        TenantBodyTest test = new TenantBodyTest();
        test.setTenantId(tid);
        test.setMemberId(memberId);
        test.setCoachId(coachId);
        test.setTestDate(testDate);
        test.setHeight(new BigDecimal(height));
        test.setWeight(new BigDecimal(weight));
        test.setBodyFat(new BigDecimal(bodyFat));
        test.setMuscle(new BigDecimal(muscle));
        test.setWaist(new BigDecimal(waist));
        test.setRemark(remark);
        bodyTestMapper.insert(test);
        return test;
    }

    private TenantWechatMenu wechatMenu(Long tid, String name, String type, String key, String url,
                                        String appId, String pagePath, int sort) {        TenantWechatMenu menu = new TenantWechatMenu();
        menu.setTenantId(tid);
        menu.setParentId(0L);
        menu.setName(name);
        menu.setMenuType(type);
        menu.setMenuKey(key);
        menu.setUrl(url);
        menu.setAppId(appId);
        menu.setPagePath(pagePath);
        menu.setSort(sort);
        menu.setStatus("PUBLISHED");
        wechatMenuMapper.insert(menu);
        return menu;
    }
}
