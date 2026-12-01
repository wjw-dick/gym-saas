<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">会员管理</h1>
        <p class="page-sub">档案、卡与权益、流水与体测；开卡即写充值流水与余额快照。</p>
      </div>
      <div style="display: flex; gap: 10px">
        <el-button :icon="Files" @click="openCardTypes">卡种管理</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增会员</el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="toolbar">
        <div class="filter-bar" style="margin: 0">
          <el-input v-model="query.keyword" placeholder="姓名 / 会员号 / 手机号" clearable style="width: 240px" @keyup.enter="load" />
          <el-select v-model="query.storeId" placeholder="全部门店" clearable style="width: 170px" @change="load">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
          <el-button :icon="Search" @click="load">查询</el-button>
        </div>
        <span class="muted" style="font-size: 12px">共 {{ total }} 位会员</span>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="memberNo" label="会员号" width="160">
          <template #default="{ row }"><span class="mono">{{ row.memberNo }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="phoneMask" label="手机号" width="130" />
        <el-table-column label="门店" width="150">
          <template #default="{ row }">{{ storeName(row.storeId) }}</template>
        </el-table-column>
        <el-table-column prop="tags" label="标签" min-width="150">
          <template #default="{ row }">
            <el-tag v-for="tag in (row.tags || '').split(',').filter(Boolean)" :key="tag" size="small" effect="plain" style="margin-right: 4px">{{ tag }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源" width="100">
          <template #default="{ row }">{{ sourceText(row.source) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><span class="pill green">{{ row.status === 'ACTIVE' ? '正常' : row.status }}</span></template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="query.size"
          :current-page="query.page" @current-change="(p: number) => { query.page = p; load() }" />
      </div>
    </div>

    <!-- 新增 / 编辑会员 -->
    <el-dialog v-model="formVisible" :title="form.member.id ? '编辑会员' : '新增会员'" width="660px" destroy-on-close>
      <el-form label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="姓名" required><el-input v-model="form.member.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="手机号"><el-input v-model="form.phone" placeholder="加密存储，不可明文检索" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="性别">
            <el-select v-model="form.member.gender" style="width: 100%">
              <el-option label="男" value="MALE" /><el-option label="女" value="FEMALE" /><el-option label="未填写" value="UNKNOWN" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="生日">
            <el-date-picker v-model="form.member.birthday" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="归属门店">
            <el-select v-model="form.member.storeId" style="width: 100%">
              <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="来源">
            <el-select v-model="form.member.source" style="width: 100%">
              <el-option label="线下到店" value="OFFLINE" /><el-option label="微信" value="WECHAT" />
              <el-option label="官网留资" value="WEBSITE" /><el-option label="渠道推荐" value="CHANNEL" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="24"><el-form-item label="会员标签">
            <el-input v-model="form.member.tags" placeholder="多个标签用英文逗号分隔，如：减脂,老会员" />
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="紧急联系人"><el-input v-model="form.member.emergencyContact" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="紧急联系电话"><el-input v-model="form.member.emergencyPhone" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.member.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitMember">保存</el-button>
      </template>
    </el-dialog>

    <!-- 会员详情 -->
    <el-drawer v-model="detailVisible" size="760px" :title="detail.member?.name ? `${detail.member.name} · 会员详情` : '会员详情'">
      <template v-if="detail.member">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="会员号">{{ detail.member.memberNo }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.member.phoneMask }}</el-descriptions-item>
          <el-descriptions-item label="门店">{{ storeName(detail.member.storeId) }}</el-descriptions-item>
          <el-descriptions-item label="来源">{{ sourceText(detail.member.source) }}</el-descriptions-item>
          <el-descriptions-item label="标签">{{ detail.member.tags || '-' }}</el-descriptions-item>
          <el-descriptions-item label="爽约次数">{{ detail.member.noShowCount || 0 }}</el-descriptions-item>
        </el-descriptions>

        <div style="display: flex; justify-content: space-between; align-items: center; margin: 22px 0 10px">
          <b>会员卡</b>
          <el-button size="small" type="primary" :icon="Plus" @click="openIssue">开卡</el-button>
        </div>
        <el-table :data="detail.cards" size="small" stripe>
          <el-table-column prop="cardNo" label="卡号" width="160" />
          <el-table-column label="类型" width="90">
            <template #default="{ row }">{{ cardTypeText(row.cardType) }}</template>
          </el-table-column>
          <el-table-column label="余额 / 次数 / 课时" min-width="170">
            <template #default="{ row }">
              <span v-if="row.cardType === 'CASH'">¥{{ row.balance }}</span>
              <span v-else-if="row.cardType === 'TIMES'">{{ row.remainTimes }} / {{ row.totalTimes }} 次</span>
              <span v-else-if="row.cardType === 'PT'">{{ row.remainLessons }} / {{ row.totalLessons }} 节</span>
              <span v-else>期限卡</span>
            </template>
          </el-table-column>
          <el-table-column label="有效期至" width="120">
            <template #default="{ row }">{{ row.expireDate }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'ACTIVE' ? 'green' : row.status === 'FROZEN' ? 'blue' : 'red'">{{ cardStatusText(row.status) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="250" fixed="right">
            <template #default="{ row }">
              <div style="display: flex; flex-wrap: wrap; gap: 2px 8px">
                <el-button v-if="row.cardType === 'CASH'" link type="primary" @click="openRecharge(row)">充值</el-button>
                <el-button link type="primary" @click="openFlows(row)">流水</el-button>
                <el-button v-if="row.status === 'ACTIVE'" link type="warning" @click="openFreeze(row)">冻结</el-button>
                <el-button v-else-if="row.status === 'FROZEN'" link type="success" @click="unfreeze(row)">解冻</el-button>
                <template v-if="row.status === 'ACTIVE'">
                  <el-button link type="primary" @click="openRenew(row)">续卡</el-button>
                  <el-button link type="primary" @click="openUpgrade(row)">升级</el-button>
                  <el-button link type="primary" @click="openTransfer(row)">转卡</el-button>
                  <el-button link type="danger" @click="openSurrender(row)">退卡</el-button>
                </template>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div style="display: flex; justify-content: space-between; align-items: center; margin: 22px 0 10px">
          <b>体测记录</b>
          <el-button size="small" :icon="Plus" @click="openBodyTest">录入体测</el-button>
        </div>
        <el-table :data="detail.bodyTests" size="small" stripe>
          <el-table-column prop="testDate" label="日期" width="110" />
          <el-table-column label="身高/体重" width="120">
            <template #default="{ row }">{{ row.height || '-' }}cm / {{ row.weight || '-' }}kg</template>
          </el-table-column>
          <el-table-column label="体脂率" width="90">
            <template #default="{ row }">{{ row.bodyFat || '-' }}%</template>
          </el-table-column>
          <el-table-column label="肌肉量" width="90">
            <template #default="{ row }">{{ row.muscle || '-' }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="140" />
        </el-table>
      </template>
    </el-drawer>

    <!-- 开卡 -->
    <el-dialog v-model="issueVisible" title="会员开卡" width="480px">
      <el-form label-width="90px">
        <el-form-item label="会员">{{ detail.member?.name }}</el-form-item>
        <el-form-item label="卡种" required>
          <el-select v-model="issueForm.cardTypeId" style="width: 100%" placeholder="选择卡种">
            <el-option v-for="c in cardTypes" :key="c.id" :label="`${c.name} · ¥${c.price}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="issueForm.payChannel" style="width: 100%">
            <el-option label="前台现金/刷卡" value="OFFLINE" /><el-option label="微信" value="WECHAT" /><el-option label="支付宝" value="ALIPAY" />
          </el-select>
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon title="开卡即生成已收款订单、会员卡与期初流水，可在订单与卡流水中追溯。" />
      </el-form>
      <template #footer>
        <el-button @click="issueVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIssue">确认开卡</el-button>
      </template>
    </el-dialog>

    <!-- 充值 -->
    <el-dialog v-model="rechargeVisible" title="储值卡充值" width="440px">
      <el-form label-width="90px">
        <el-form-item label="充值金额" required>
          <el-input-number v-model="rechargeForm.amount" :min="1" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="rechargeForm.payChannel" style="width: 100%">
            <el-option label="前台现金/刷卡" value="OFFLINE" /><el-option label="微信" value="WECHAT" /><el-option label="支付宝" value="ALIPAY" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rechargeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRecharge">确认充值</el-button>
      </template>
    </el-dialog>

    <!-- 冻结 -->
    <el-dialog v-model="freezeVisible" title="冻结会员卡" width="440px">
      <el-form label-width="90px">
        <el-form-item label="冻结天数"><el-input-number v-model="freezeForm.days" :min="1" :max="365" style="width: 100%" /></el-form-item>
        <el-form-item label="冻结原因"><el-input v-model="freezeForm.reason" type="textarea" :rows="2" /></el-form-item>
        <el-alert type="warning" :closable="false" show-icon title="冻结期间不计有效期；解冻后有效期顺延冻结天数。" />
      </el-form>
      <template #footer>
        <el-button @click="freezeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitFreeze">确认冻结</el-button>
      </template>
    </el-dialog>

    <!-- 续卡 -->
    <el-dialog v-model="renewVisible" title="会员卡续卡" width="460px">
      <el-form label-width="100px">
        <el-form-item label="卡号">{{ renewForm.cardNo }}</el-form-item>
        <el-form-item label="续卡金额"><el-input-number v-model="renewForm.amount" :min="0.01" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="renewForm.payChannel" style="width: 100%">
            <el-option label="前台现金/刷卡" value="OFFLINE" /><el-option label="微信" value="WECHAT" /><el-option label="支付宝" value="ALIPAY" />
          </el-select>
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon title="按卡种有效期顺延，次卡/课时包同步增加次数或课时，并生成收款订单与卡流水。" />
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRenew">确认续卡</el-button>
      </template>
    </el-dialog>

    <!-- 升级 -->
    <el-dialog v-model="upgradeVisible" title="会员卡升级" width="480px">
      <el-form label-width="100px">
        <el-form-item label="原卡号">{{ upgradeForm.cardNo }}</el-form-item>
        <el-form-item label="目标卡种" required>
          <el-select v-model="upgradeForm.newCardTypeId" style="width: 100%" placeholder="选择目标卡种" @change="onUpgradeTypeChange">
            <el-option v-for="c in upgradeTargets" :key="c.id" :label="`${c.name} · ¥${c.price}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="升级金额"><el-input-number v-model="upgradeForm.amount" :min="0.01" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="upgradeForm.payChannel" style="width: 100%">
            <el-option label="前台现金/刷卡" value="OFFLINE" /><el-option label="微信" value="WECHAT" /><el-option label="支付宝" value="ALIPAY" />
          </el-select>
        </el-form-item>
        <el-alert type="warning" :closable="false" show-icon title="升级后原卡置为已升级，新卡立即生效；储值卡余额自动承接。" />
      </el-form>
      <template #footer>
        <el-button @click="upgradeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitUpgrade">确认升级</el-button>
      </template>
    </el-dialog>

    <!-- 转卡 -->
    <el-dialog v-model="transferVisible" title="会员卡转卡" width="460px">
      <el-form label-width="100px">
        <el-form-item label="卡号">{{ transferForm.cardNo }}</el-form-item>
        <el-form-item label="转入会员" required>
          <el-select v-model="transferForm.targetMemberId" filterable style="width: 100%" placeholder="选择目标会员">
            <el-option v-for="m in transferTargets" :key="m.id" :label="`${m.name} · ${m.memberNo} · ${m.phoneMask || ''}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="转卡原因"><el-input v-model="transferForm.reason" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTransfer">确认转卡</el-button>
      </template>
    </el-dialog>

    <!-- 退卡 -->
    <el-dialog v-model="surrenderVisible" title="退卡结算" width="480px">
      <el-form label-width="110px">
        <el-form-item label="卡号">{{ surrenderForm.cardNo }}</el-form-item>
        <el-form-item label="可结算金额">¥{{ surrenderQuote.suggestedAmount }}</el-form-item>
        <el-form-item label="结算金额"><el-input-number v-model="surrenderForm.amount" :min="0.01" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="退卡原因"><el-input v-model="surrenderForm.reason" type="textarea" :rows="2" /></el-form-item>
        <el-alert type="warning" :closable="false" show-icon title="按剩余余额/次数/课时/有效期折算；超过退款阈值将进入审批，审批通过后清卡。" />
      </el-form>
      <template #footer>
        <el-button @click="surrenderVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="submitSurrender">确认退卡</el-button>
      </template>
    </el-dialog>

    <!-- 流水 -->
    <el-dialog v-model="flowVisible" title="卡流水（只读）" width="760px">
      <el-table :data="flows" size="small" v-loading="flowLoading">
        <el-table-column prop="bizType" label="类型" width="130" />
        <el-table-column prop="bizNo" label="业务单号" width="170">
          <template #default="{ row }"><span class="mono">{{ row.bizNo || '-' }}</span></template>
        </el-table-column>
        <el-table-column label="变动" width="150">
          <template #default="{ row }">
            <span v-if="Number(row.changeAmount) !== 0">¥{{ row.changeAmount }}</span>
            <span v-if="row.changeTimes !== 0">{{ row.changeTimes }} 次</span>
            <span v-if="row.changeLessons !== 0">{{ row.changeLessons }} 节</span>
          </template>
        </el-table-column>
        <el-table-column label="变动后" width="130">
          <template #default="{ row }">¥{{ row.afterBalance }} / {{ row.afterTimes }} 次 / {{ row.afterLessons }} 节</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column prop="remark" label="备注" min-width="150" />
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 体测录入 -->
    <el-dialog v-model="bodyTestVisible" title="录入体测" width="560px">
      <el-form label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="测试日期"><el-date-picker v-model="bodyTestForm.testDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="身高(cm)"><el-input-number v-model="bodyTestForm.height" :min="0" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="体重(kg)"><el-input-number v-model="bodyTestForm.weight" :min="0" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="体脂率(%)"><el-input-number v-model="bodyTestForm.bodyFat" :min="0" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="肌肉量(kg)"><el-input-number v-model="bodyTestForm.muscle" :min="0" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="腰围(cm)"><el-input-number v-model="bodyTestForm.waist" :min="0" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="bodyTestForm.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="bodyTestVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitBodyTest">保存</el-button>
      </template>
    </el-dialog>

    <!-- 卡种管理 -->
    <el-dialog v-model="cardTypesVisible" title="卡种管理" width="860px">
      <div style="display: flex; justify-content: flex-end; margin-bottom: 10px">
        <el-button size="small" type="primary" :icon="Plus" @click="openCardTypeForm()">新增卡种</el-button>
      </div>
      <el-table :data="cardTypes" size="small" stripe>
        <el-table-column prop="name" label="卡种" min-width="130" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">{{ cardTypeText(row.cardType) }}</template>
        </el-table-column>
        <el-table-column label="价格" width="100">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="权益" min-width="180">
          <template #default="{ row }">
            <span v-if="row.cardType === 'TIMES'">{{ row.totalTimes }} 次</span>
            <span v-else-if="row.cardType === 'PT'">{{ row.lessonCount }} 节私教</span>
            <span v-else-if="row.cardType === 'CASH'">储值 ¥{{ row.initAmount }}</span>
            <span v-else>有效 {{ row.validDays }} 天</span>
          </template>
        </el-table-column>
        <el-table-column prop="validDays" label="有效期(天)" width="110" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }"><el-button link type="primary" @click="openCardTypeForm(row)">编辑</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="cardTypeFormVisible" :title="cardTypeForm.id ? '编辑卡种' : '新增卡种'" width="560px" append-to-body>
      <el-form label-width="100px">
        <el-form-item label="卡种名称"><el-input v-model="cardTypeForm.name" /></el-form-item>
        <el-form-item label="卡类型">
          <el-radio-group v-model="cardTypeForm.cardType">
            <el-radio value="PERIOD">期限卡</el-radio><el-radio value="TIMES">次卡</el-radio>
            <el-radio value="CASH">储值卡</el-radio><el-radio value="PT">课时包</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="售价"><el-input-number v-model="cardTypeForm.price" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="有效期(天)"><el-input-number v-model="cardTypeForm.validDays" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col v-if="cardTypeForm.cardType === 'TIMES'" :span="12"><el-form-item label="总次数"><el-input-number v-model="cardTypeForm.totalTimes" :min="1" style="width: 100%" /></el-form-item></el-col>
          <el-col v-if="cardTypeForm.cardType === 'CASH'" :span="12"><el-form-item label="初始金额"><el-input-number v-model="cardTypeForm.initAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col v-if="cardTypeForm.cardType === 'PT'" :span="12"><el-form-item label="课时数"><el-input-number v-model="cardTypeForm.lessonCount" :min="1" style="width: 100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="适用课程"><el-input v-model="cardTypeForm.courseScope" placeholder="GROUP,PT" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="cardTypeForm.description" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cardTypeFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCardType">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Files, Plus, Search } from '@element-plus/icons-vue'
import {
  freezeCard, getBodyTests, getCardFlows, getCardTypes, getMemberDetail, getMembers, getStores,
  getSurrenderQuote, issueCard, rechargeCard, renewCard, saveBodyTest, saveCardType, saveMember,
  surrenderCard, transferCard, unfreezeCard, upgradeCard
} from '../../api'
import { localDate } from '../../utils/date'

const rows = ref<any[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '', storeId: undefined as number | undefined })
const stores = ref<any[]>([])
const cardTypes = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)

const formVisible = ref(false)
const form = reactive<any>({ member: { gender: 'UNKNOWN', source: 'OFFLINE' }, phone: '' })

const detailVisible = ref(false)
const detail = ref<any>({ member: null, cards: [], bodyTests: [] })

const issueVisible = ref(false)
const issueForm = reactive<any>({ cardTypeId: undefined, payChannel: 'OFFLINE' })

const rechargeVisible = ref(false)
const rechargeForm = reactive<any>({ cardId: 0, amount: 1000, payChannel: 'OFFLINE' })

const freezeVisible = ref(false)
const freezeForm = reactive<any>({ cardId: 0, days: 30, reason: '' })

const renewVisible = ref(false)
const renewForm = reactive<any>({ cardId: 0, cardNo: '', amount: 0, payChannel: 'OFFLINE' })

const upgradeVisible = ref(false)
const upgradeForm = reactive<any>({ cardId: 0, cardNo: '', cardTypeId: 0, newCardTypeId: undefined, amount: 0, payChannel: 'OFFLINE' })

const transferVisible = ref(false)
const transferForm = reactive<any>({ cardId: 0, cardNo: '', targetMemberId: undefined, reason: '' })

const surrenderVisible = ref(false)
const surrenderQuote = ref<any>({})
const surrenderForm = reactive<any>({ cardId: 0, cardNo: '', amount: 0, reason: '' })

const upgradeTargets = computed(() => cardTypes.value.filter(c => c.id !== upgradeForm.cardTypeId))
const transferTargets = computed(() => rows.value.filter(m => m.id !== detail.value.member?.id))

const flowVisible = ref(false)
const flows = ref<any[]>([])
const flowLoading = ref(false)

const bodyTestVisible = ref(false)
const bodyTestForm = reactive<any>({ testDate: new Date().toISOString().slice(0, 10) })

const cardTypesVisible = ref(false)
const cardTypeFormVisible = ref(false)
const cardTypeForm = reactive<any>({})

function storeName(id: number) {
  return stores.value.find(s => s.id === id)?.name || '-'
}
function sourceText(source: string) {
  return ({ OFFLINE: '线下到店', WECHAT: '微信', WEBSITE: '官网留资', CHANNEL: '渠道推荐' } as any)[source] || source
}
function cardTypeText(type: string) {
  return ({ PERIOD: '期限卡', TIMES: '次卡', CASH: '储值卡', PT: '课时包' } as any)[type] || type
}
function cardStatusText(status: string) {
  return ({ ACTIVE: '生效中', FROZEN: '已冻结', EXPIRED: '已过期', REFUNDED: '已退卡', UPGRADED: '已升级' } as any)[status] || status
}

async function load() {
  loading.value = true
  try {
    const data = await getMembers(query)
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.member = { gender: 'UNKNOWN', source: 'OFFLINE', storeId: stores.value[0]?.id }
  form.phone = ''
  formVisible.value = true
}

function openEdit(row: any) {
  form.member = { ...row }
  form.phone = ''
  formVisible.value = true
}

async function submitMember() {
  if (!form.member.name) { ElMessage.warning('请填写会员姓名'); return }
  saving.value = true
  try {
    await saveMember({ member: form.member, phone: form.phone })
    ElMessage.success('会员已保存')
    formVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function openDetail(row: any) {
  detail.value = await getMemberDetail(row.id)
  detailVisible.value = true
}

function openIssue() {
  issueForm.cardTypeId = cardTypes.value[0]?.id
  issueForm.payChannel = 'OFFLINE'
  issueVisible.value = true
}

async function submitIssue() {
  if (!issueForm.cardTypeId) { ElMessage.warning('请选择卡种'); return }
  saving.value = true
  try {
    await issueCard(detail.value.member.id, issueForm)
    ElMessage.success('开卡成功')
    issueVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

function openRecharge(card: any) {
  rechargeForm.cardId = card.id
  rechargeForm.amount = 1000
  rechargeForm.payChannel = 'OFFLINE'
  rechargeVisible.value = true
}

async function submitRecharge() {
  saving.value = true
  try {
    await rechargeCard(rechargeForm.cardId, rechargeForm)
    ElMessage.success('充值成功')
    rechargeVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

function openFreeze(card: any) {
  freezeForm.cardId = card.id
  freezeForm.days = 30
  freezeForm.reason = ''
  freezeVisible.value = true
}

async function submitFreeze() {
  saving.value = true
  try {
    await freezeCard(freezeForm.cardId, { days: freezeForm.days, reason: freezeForm.reason })
    ElMessage.success('已冻结')
    freezeVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

async function unfreeze(card: any) {
  await unfreezeCard(card.id)
  ElMessage.success('已解冻，有效期已顺延')
  detail.value = await getMemberDetail(detail.value.member.id)
}

function openRenew(card: any) {
  const type = cardTypes.value.find(c => c.id === card.cardTypeId)
  renewForm.cardId = card.id
  renewForm.cardNo = card.cardNo
  renewForm.amount = Number(type?.price || 0)
  renewForm.payChannel = 'OFFLINE'
  renewVisible.value = true
}

async function submitRenew() {
  saving.value = true
  try {
    await renewCard(renewForm.cardId, { amount: renewForm.amount, payChannel: renewForm.payChannel })
    ElMessage.success('续卡成功，已生成收款订单')
    renewVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

function openUpgrade(card: any) {  const oldType = cardTypes.value.find(c => c.id === card.cardTypeId)
  const target = cardTypes.value.find(c => c.id !== card.cardTypeId)
  upgradeForm.cardId = card.id
  upgradeForm.cardNo = card.cardNo
  upgradeForm.cardTypeId = card.cardTypeId
  upgradeForm.newCardTypeId = target?.id
  upgradeForm.amount = Math.max(Number(target?.price || 0) - Number(oldType?.price || 0), 0.01)
  upgradeForm.payChannel = 'OFFLINE'
  upgradeVisible.value = true
}

function onUpgradeTypeChange(id: number) {
  const oldType = cardTypes.value.find(c => c.id === upgradeForm.cardTypeId)
  const target = cardTypes.value.find(c => c.id === id)
  upgradeForm.amount = Math.max(Number(target?.price || 0) - Number(oldType?.price || 0), 0.01)
}

async function submitUpgrade() {
  if (!upgradeForm.newCardTypeId) { ElMessage.warning('请选择目标卡种'); return }
  saving.value = true
  try {
    const result = await upgradeCard(upgradeForm.cardId, {
      newCardTypeId: upgradeForm.newCardTypeId,
      amount: upgradeForm.amount,
      payChannel: upgradeForm.payChannel
    })
    ElMessage.success(`升级成功，新卡 ${result.newCard?.cardNo}`)
    upgradeVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

function openTransfer(card: any) {
  transferForm.cardId = card.id
  transferForm.cardNo = card.cardNo
  transferForm.targetMemberId = undefined
  transferForm.reason = ''
  transferVisible.value = true
}

async function submitTransfer() {
  if (!transferForm.targetMemberId) { ElMessage.warning('请选择转入会员'); return }
  saving.value = true
  try {
    await transferCard(transferForm.cardId, {
      targetMemberId: transferForm.targetMemberId,
      reason: transferForm.reason
    })
    ElMessage.success('转卡成功')
    transferVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

async function openSurrender(card: any) {
  surrenderQuote.value = await getSurrenderQuote(card.id)
  surrenderForm.cardId = card.id
  surrenderForm.cardNo = card.cardNo
  surrenderForm.amount = Number(surrenderQuote.value.suggestedAmount || 0)
  surrenderForm.reason = ''
  surrenderVisible.value = true
}

async function submitSurrender() {
  saving.value = true
  try {
    const result = await surrenderCard(surrenderForm.cardId, {
      amount: surrenderForm.amount,
      reason: surrenderForm.reason
    })
    if (result.refundStatus === 'PENDING') {
      ElMessage.warning(result.message)
    } else {
      ElMessage.success(result.message || '退卡结算完成')
    }
    surrenderVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

async function openFlows(card: any) {
  flowVisible.value = true
  flowLoading.value = true
  try {
    const data = await getCardFlows({ page: 1, size: 100, cardId: card.id })
    flows.value = data.records || []
  } finally {
    flowLoading.value = false
  }
}

function openBodyTest() {
  Object.assign(bodyTestForm, { testDate: localDate(), height: undefined, weight: undefined, bodyFat: undefined, muscle: undefined, waist: undefined, remark: '' })
  bodyTestVisible.value = true
}

async function submitBodyTest() {
  saving.value = true
  try {
    await saveBodyTest(detail.value.member.id, bodyTestForm)
    ElMessage.success('体测已录入')
    bodyTestVisible.value = false
    detail.value = await getMemberDetail(detail.value.member.id)
  } finally {
    saving.value = false
  }
}

async function openCardTypes() {
  cardTypes.value = await getCardTypes()
  cardTypesVisible.value = true
}

function openCardTypeForm(row?: any) {
  Object.assign(cardTypeForm, row || {
    name: '', cardType: 'PERIOD', price: 1999, validDays: 365, totalTimes: 20, initAmount: 0,
    lessonCount: 10, courseScope: 'GROUP', description: '', status: 'ENABLED'
  })
  cardTypeFormVisible.value = true
}

async function submitCardType() {
  if (!cardTypeForm.name) { ElMessage.warning('请填写卡种名称'); return }
  saving.value = true
  try {
    await saveCardType(cardTypeForm)
    ElMessage.success('卡种已保存')
    cardTypeFormVisible.value = false
    cardTypes.value = await getCardTypes()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  stores.value = await getStores()
  cardTypes.value = await getCardTypes()
  await load()
})
</script>
