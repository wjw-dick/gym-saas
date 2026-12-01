<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">公众号运营</h1>
        <p class="page-sub">账号、粉丝、消息、菜单、素材、草稿与发表；凭证只在本系统维护一处。</p>
      </div>
      <el-tag effect="plain" type="info">演示环境：消息/发表仅落库，不调用微信接口</el-tag>
    </div>

    <el-tabs v-model="tab" class="card" style="padding: 8px 18px 18px" @tab-change="onTabChange">
      <!-- 1 账号管理 -->
      <el-tab-pane label="账号管理" name="account">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">AppID / AppSecret / Token / EncodingAESKey 唯一入口；密钥加密存储。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openAccount()">新增账号</el-button>
        </div>
        <el-table :data="accounts" v-loading="loading" stripe>
          <el-table-column label="端" width="140">
            <template #default="{ row }">{{ appTypeText(row.appType) }}</template>
          </el-table-column>
          <el-table-column prop="appName" label="名称" min-width="150" />
          <el-table-column prop="appId" label="AppID" min-width="190">
            <template #default="{ row }"><span class="mono">{{ row.appId }}</span></template>
          </el-table-column>
          <el-table-column prop="serverUrl" label="服务器 URL" min-width="230" />
          <el-table-column label="密钥" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.secretConfigured ? 'green' : 'red'">{{ row.secretConfigured ? '已配置' : '未配置' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }"><el-button link type="primary" @click="openAccount(row)">编辑</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 2 粉丝管理 -->
      <el-tab-pane label="粉丝管理" name="fans">
        <div class="filter-bar" style="margin-top: 14px">
          <el-input v-model="fanQuery.keyword" placeholder="昵称 / OpenID" clearable style="width: 220px" @keyup.enter="loadFans" />
          <el-select v-model="fanQuery.subscribed" placeholder="全部状态" clearable style="width: 130px" @change="loadFans">
            <el-option label="已关注" :value="1" /><el-option label="已取关" :value="0" />
          </el-select>
          <el-button :icon="Search" @click="loadFans">查询</el-button>
          <div class="grow"></div>
          <span class="muted" style="font-size: 12px">共 {{ fanTotal }} 位粉丝</span>
        </div>
        <el-table :data="fans" v-loading="loading" stripe>
          <el-table-column prop="nickname" label="昵称" width="140" />
          <el-table-column prop="openid" label="OpenID" min-width="190">
            <template #default="{ row }"><span class="mono">{{ row.openid }}</span></template>
          </el-table-column>
          <el-table-column prop="tags" label="标签" min-width="150" />
          <el-table-column label="关注状态" width="110">
            <template #default="{ row }">
              <span class="pill" :class="row.subscribed ? 'green' : 'red'">{{ row.subscribed ? '已关注' : '已取关' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="关注时间" width="160">
            <template #default="{ row }">{{ (row.subscribedAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="160" />
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openFan(row)">编辑</el-button>
              <el-button link type="primary" @click="openSend(row.openid)">发消息</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="display: flex; justify-content: flex-end; margin-top: 12px">
          <el-pagination background layout="total, prev, pager, next" :total="fanTotal" :page-size="10"
            :current-page="fanQuery.page" @current-change="(p: number) => { fanQuery.page = p; loadFans() }" />
        </div>
      </el-tab-pane>

      <!-- 3 标签管理 -->
      <el-tab-pane label="标签管理" name="tags">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">标签用于粉丝分组与群发筛选；粉丝数与微信侧同步。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openTag()">新增标签</el-button>
        </div>
        <el-table :data="tags" v-loading="loading" stripe>
          <el-table-column prop="name" label="标签名称" min-width="180" />
          <el-table-column prop="fanCount" label="粉丝数" width="120" />
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button link type="primary" @click="openTag(row)">编辑</el-button>
              <el-button link type="danger" @click="removeTag(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 4 消息管理 -->
      <el-tab-pane label="消息管理" name="messages">
        <div class="filter-bar" style="margin-top: 14px">
          <el-select v-model="msgQuery.direction" placeholder="全部方向" clearable style="width: 130px" @change="loadMessages">
            <el-option label="粉丝发来" value="IN" /><el-option label="公众号发出" value="OUT" />
          </el-select>
          <el-button :icon="Search" @click="loadMessages">查询</el-button>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="ChatDotRound" @click="openSend()">发送消息</el-button>
        </div>
        <el-table :data="messages" v-loading="loading" stripe>
          <el-table-column label="方向" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.direction === 'IN' ? 'blue' : 'green'">{{ row.direction === 'IN' ? '粉丝' : '公众号' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="openid" label="OpenID" min-width="170">
            <template #default="{ row }"><span class="mono">{{ row.openid }}</span></template>
          </el-table-column>
          <el-table-column prop="msgType" label="类型" width="100" />
          <el-table-column prop="content" label="内容" min-width="260" />
          <el-table-column prop="errMsg" label="结果" min-width="160" />
          <el-table-column label="时间" width="160">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template #default="{ row }"><el-button link type="primary" @click="openSend(row.openid)">回复</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 5 模板消息 -->
      <el-tab-pane label="模板消息" name="templates">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">节点模板用于预约成功、开卡、到期提醒与退款通知。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openTemplate()">新增模板</el-button>
        </div>
        <el-table :data="templates" v-loading="loading" stripe>
          <el-table-column prop="title" label="模板标题" min-width="180" />
          <el-table-column prop="templateId" label="模板 ID" min-width="200">
            <template #default="{ row }"><span class="mono">{{ row.templateId }}</span></template>
          </el-table-column>
          <el-table-column prop="content" label="内容" min-width="280" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openTemplate(row)">编辑</el-button>
              <el-button link type="danger" @click="removeTemplate(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 6 菜单管理 -->
      <el-tab-pane label="菜单管理" name="menus">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">一级菜单 1-3 个；支持跳链接、小程序与关键词点击。</span>
          <div class="grow"></div>
          <el-button size="small" :icon="Plus" @click="openMenu()">新增菜单</el-button>
          <el-button size="small" type="primary" @click="publishMenus">发布菜单</el-button>
        </div>
        <el-table :data="menus" v-loading="loading" stripe>
          <el-table-column label="层级" width="90">
            <template #default="{ row }">{{ row.parentId === 0 ? '一级' : '二级' }}</template>
          </el-table-column>
          <el-table-column prop="name" label="菜单名称" width="150" />
          <el-table-column label="类型" width="130">
            <template #default="{ row }">{{ menuTypeText(row.menuType) }}</template>
          </el-table-column>
          <el-table-column prop="url" label="链接" min-width="200" />
          <el-table-column prop="appId" label="小程序 AppID" min-width="160" />
          <el-table-column prop="pagePath" label="页面路径" min-width="160" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'PUBLISHED' ? 'green' : 'orange'">{{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openMenu(row)">编辑</el-button>
              <el-button link type="danger" @click="removeMenu(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 7 自动回复 -->
      <el-tab-pane label="自动回复" name="autoreplies">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">关注回复与关键词回复；同一关键词只保留一条启用规则。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openReply()">新增规则</el-button>
        </div>
        <el-table :data="autoreplies" v-loading="loading" stripe>
          <el-table-column label="类型" width="130">
            <template #default="{ row }">{{ row.replyType === 'SUBSCRIBE' ? '关注回复' : '关键词回复' }}</template>
          </el-table-column>
          <el-table-column prop="keyword" label="关键词" width="160" />
          <el-table-column prop="content" label="回复内容" min-width="320" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><span class="pill green">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <el-button link type="primary" @click="openReply(row)">编辑</el-button>
              <el-button link type="danger" @click="removeReply(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 8 素材管理 -->
      <el-tab-pane label="素材管理" name="materials">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">图片素材用于图文封面与正文；单文件 ≤ 50MB。</span>
          <div class="grow"></div>
          <el-upload :show-file-list="false" :http-request="uploadMaterial" accept="image/*">
            <el-button size="small" type="primary" :icon="Upload" :loading="uploading">上传图片</el-button>
          </el-upload>
        </div>
        <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 14px; padding: 6px 2px">
          <div v-for="item in materials" :key="item.id" class="card" style="padding: 12px">
            <el-image :src="item.url" fit="cover" style="width: 100%; height: 130px; border-radius: 8px" />
            <div style="margin-top: 10px; font-size: 13px; font-weight: 600">{{ item.name }}</div>
            <div class="muted" style="font-size: 11px; margin-top: 4px">{{ item.mediaType }} · {{ item.mediaId }}</div>
            <el-button link type="danger" size="small" style="margin-top: 6px" @click="removeMaterial(item)">删除</el-button>
          </div>
        </div>
        <el-empty v-if="!materials.length" description="暂无素材" :image-size="80" />
      </el-tab-pane>

      <!-- 9 草稿箱 -->
      <el-tab-pane label="草稿箱" name="drafts">
        <div class="filter-bar" style="margin-top: 14px">
          <span class="muted" style="font-size: 12px">图文草稿支持富文本；发表后进入发表记录。</span>
          <div class="grow"></div>
          <el-button size="small" type="primary" :icon="Plus" @click="openDraft()">新增草稿</el-button>
        </div>
        <el-table :data="drafts" v-loading="loading" stripe>
          <el-table-column prop="title" label="标题" min-width="240" />
          <el-table-column prop="author" label="作者" width="130" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'PUBLISHED' ? 'green' : ''">{{ row.status === 'PUBLISHED' ? '已发表' : '草稿' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="160">
            <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDraft(row)">编辑</el-button>
              <el-button v-if="row.status !== 'PUBLISHED'" link type="success" @click="publishDraftRow(row)">发表</el-button>
              <el-button link type="danger" @click="removeDraft(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 10 发表记录 -->
      <el-tab-pane label="发表记录" name="publishes">
        <el-table :data="publishes" v-loading="loading" stripe style="margin-top: 14px">
          <el-table-column label="草稿 ID" width="120">
            <template #default="{ row }">#{{ row.draftId }}</template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 'SUCCESS' ? 'green' : 'red'">{{ row.status === 'SUCCESS' ? '发表成功' : '失败' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="failReason" label="失败原因" min-width="240" />
          <el-table-column label="发表时间" width="180">
            <template #default="{ row }">{{ (row.publishedAt || '-').replace('T', ' ').slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button v-if="row.status !== 'SUCCESS'" link type="primary" @click="retryPublishRow(row)">重试</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 11 数据统计 -->
      <el-tab-pane label="数据统计" name="stats">
        <div class="stat-grid" style="margin-top: 14px">
          <div class="stat-card"><div class="stat-label">粉丝总数</div><div class="stat-value">{{ stats.fansTotal || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">已关注</div><div class="stat-value">{{ stats.subscribed || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">近 7 天新增</div><div class="stat-value">{{ stats.newFans || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">消息总数</div><div class="stat-value">{{ stats.messages || 0 }}</div></div>
        </div>
        <div class="card card-pad" style="margin-top: 14px">
          <b>近 7 天消息趋势</b>
          <div ref="chartRef" class="chart-box" style="height: 300px"></div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 账号弹窗 -->
    <el-dialog v-model="accountVisible" :title="accountForm.id ? '编辑微信账号' : '新增微信账号'" width="560px">
      <el-form label-width="120px">
        <el-form-item label="端类型">
          <el-select v-model="accountForm.appType" style="width: 100%" :disabled="!!accountForm.id">
            <el-option label="会员端小程序" value="MP_MEMBER" /><el-option label="教练/员工端小程序" value="MP_COACH" />
            <el-option label="供应商端小程序" value="MP_SUPPLIER" /><el-option label="渠道商端小程序" value="MP_CHANNEL" />
            <el-option label="服务号" value="OA" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="accountForm.appName" /></el-form-item>
        <el-form-item label="AppID"><el-input v-model="accountForm.appId" /></el-form-item>
        <el-form-item label="AppSecret"><el-input v-model="accountForm.appSecret" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="服务器 URL"><el-input v-model="accountForm.serverUrl" /></el-form-item>
        <el-form-item label="Token"><el-input v-model="accountForm.token" show-password placeholder="留空表示不修改" /></el-form-item>
        <el-form-item label="EncodingAESKey"><el-input v-model="accountForm.aesKey" show-password placeholder="留空表示不修改" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="accountVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAccount">保存</el-button>
      </template>
    </el-dialog>

    <!-- 粉丝弹窗 -->
    <el-dialog v-model="fanVisible" title="编辑粉丝" width="480px">
      <el-form label-width="90px">
        <el-form-item label="昵称">{{ fanForm.nickname }}</el-form-item>
        <el-form-item label="标签"><el-input v-model="fanForm.tags" placeholder="多个标签用逗号分隔" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="fanForm.remark" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="关注状态">
          <el-switch v-model="fanForm.subscribed" :active-value="1" :inactive-value="0" active-text="已关注" inactive-text="已取关" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="fanVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitFan">保存</el-button>
      </template>
    </el-dialog>

    <!-- 标签弹窗 -->
    <el-dialog v-model="tagVisible" :title="tagForm.id ? '编辑标签' : '新增标签'" width="420px">
      <el-form label-width="90px">
        <el-form-item label="标签名称"><el-input v-model="tagForm.name" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tagVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTag">保存</el-button>
      </template>
    </el-dialog>

    <!-- 发消息 -->
    <el-dialog v-model="sendVisible" title="发送客服消息" width="520px">
      <el-form label-width="90px">
        <el-form-item label="粉丝">
          <el-select v-model="sendForm.openid" filterable style="width: 100%">
            <el-option v-for="fan in fansAll" :key="fan.id" :label="`${fan.nickname} · ${fan.openid}`" :value="fan.openid" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容"><el-input v-model="sendForm.content" type="textarea" :rows="4" /></el-form-item>
        <el-alert type="info" :closable="false" show-icon title="演示环境只落库，不调用微信客服接口；接入后同一入口发送。" />
      </el-form>
      <template #footer>
        <el-button @click="sendVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSend">发送</el-button>
      </template>
    </el-dialog>

    <!-- 模板弹窗 -->
    <el-dialog v-model="templateVisible" :title="templateForm.id ? '编辑模板' : '新增模板'" width="560px">
      <el-form label-width="100px">
        <el-form-item label="模板标题"><el-input v-model="templateForm.title" /></el-form-item>
        <el-form-item label="模板 ID"><el-input v-model="templateForm.templateId" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="templateForm.content" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="示例"><el-input v-model="templateForm.example" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTemplate">保存</el-button>
      </template>
    </el-dialog>

    <!-- 菜单弹窗 -->
    <el-dialog v-model="menuVisible" :title="menuForm.id ? '编辑菜单' : '新增菜单'" width="560px">
      <el-form label-width="110px">
        <el-form-item label="父菜单">
          <el-select v-model="menuForm.parentId" style="width: 100%">
            <el-option label="一级菜单" :value="0" />
            <el-option v-for="m in menus.filter(x => x.parentId === 0 && x.id !== menuForm.id)" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称"><el-input v-model="menuForm.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="menuForm.menuType" style="width: 100%">
            <el-option label="跳转网页" value="VIEW" /><el-option label="小程序" value="MINIPROGRAM" />
            <el-option label="点击事件" value="CLICK" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="menuForm.menuType === 'VIEW'" label="网页链接"><el-input v-model="menuForm.url" /></el-form-item>
        <el-form-item v-if="menuForm.menuType === 'MINIPROGRAM'" label="小程序 AppID"><el-input v-model="menuForm.appId" /></el-form-item>
        <el-form-item v-if="menuForm.menuType === 'MINIPROGRAM'" label="页面路径"><el-input v-model="menuForm.pagePath" /></el-form-item>
        <el-form-item v-if="menuForm.menuType === 'CLICK'" label="事件 Key"><el-input v-model="menuForm.menuKey" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="menuForm.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="menuVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitMenu">保存</el-button>
      </template>
    </el-dialog>

    <!-- 自动回复弹窗 -->
    <el-dialog v-model="replyVisible" :title="replyForm.id ? '编辑自动回复' : '新增自动回复'" width="520px">
      <el-form label-width="100px">
        <el-form-item label="类型">
          <el-select v-model="replyForm.replyType" style="width: 100%">
            <el-option label="关注回复" value="SUBSCRIBE" /><el-option label="关键词回复" value="KEYWORD" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="replyForm.replyType === 'KEYWORD'" label="关键词"><el-input v-model="replyForm.keyword" /></el-form-item>
        <el-form-item label="回复内容"><el-input v-model="replyForm.content" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReply">保存</el-button>
      </template>
    </el-dialog>

    <!-- 草稿弹窗 -->
    <el-dialog v-model="draftVisible" :title="draftForm.id ? '编辑草稿' : '新增草稿'" width="820px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="标题"><el-input v-model="draftForm.title" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="作者"><el-input v-model="draftForm.author" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="封面 URL"><el-input v-model="draftForm.cover" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="摘要"><el-input v-model="draftForm.digest" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="正文"><RichEditor v-model="draftForm.content" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="draftVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitDraft">保存草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, Plus, Search, Upload } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import RichEditor from '../../components/RichEditor.vue'
import {
  deleteWechatAutoreply, deleteWechatDraft, deleteWechatMaterial, deleteWechatMenu, deleteWechatTag,
  deleteWechatTemplate, getWechatAccounts, getWechatAutoreplies, getWechatDrafts, getWechatFans,
  getWechatMaterials, getWechatMenus, getWechatMessages, getWechatPublishes, getWechatStats,
  getWechatTags, getWechatTemplates, publishWechatDraft, publishWechatMenu, retryWechatPublish,
  saveWechatAccount, saveWechatAutoreply, saveWechatDraft, saveWechatMaterial, saveWechatMenu,
  saveWechatTag, saveWechatTemplate, sendWechatMessage, updateWechatFan, uploadFile
} from '../../api'

const tab = ref('account')
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const accounts = ref<any[]>([])
const fans = ref<any[]>([])
const fansAll = ref<any[]>([])
const fanTotal = ref(0)
const tags = ref<any[]>([])
const messages = ref<any[]>([])
const templates = ref<any[]>([])
const menus = ref<any[]>([])
const autoreplies = ref<any[]>([])
const materials = ref<any[]>([])
const drafts = ref<any[]>([])
const publishes = ref<any[]>([])
const stats = ref<any>({})
const fanQuery = reactive({ page: 1, keyword: '', subscribed: undefined as number | undefined })
const msgQuery = reactive({ direction: '' })
const chartRef = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

const accountVisible = ref(false)
const accountForm = reactive<any>({})
const fanVisible = ref(false)
const fanForm = reactive<any>({})
const tagVisible = ref(false)
const tagForm = reactive<any>({})
const sendVisible = ref(false)
const sendForm = reactive<any>({ openid: '', content: '' })
const templateVisible = ref(false)
const templateForm = reactive<any>({})
const menuVisible = ref(false)
const menuForm = reactive<any>({ parentId: 0, menuType: 'VIEW', sort: 0 })
const replyVisible = ref(false)
const replyForm = reactive<any>({ replyType: 'SUBSCRIBE' })
const draftVisible = ref(false)
const draftForm = reactive<any>({})

function appTypeText(type: string) {
  return ({ MP_MEMBER: '会员端小程序', MP_COACH: '教练/员工端', MP_SUPPLIER: '供应商端', MP_CHANNEL: '渠道商端', OA: '服务号' } as any)[type] || type
}
function menuTypeText(type: string) {
  return ({ VIEW: '跳转网页', MINIPROGRAM: '小程序', CLICK: '点击事件' } as any)[type] || type
}

async function loadAccounts() {
  accounts.value = await getWechatAccounts()
}
async function loadFans() {
  loading.value = true
  try {
    const data = await getWechatFans({ page: fanQuery.page, size: 10, keyword: fanQuery.keyword, subscribed: fanQuery.subscribed })
    fans.value = data.records || []
    fanTotal.value = data.total || 0
    const all = await getWechatFans({ page: 1, size: 100 })
    fansAll.value = all.records || []
  } finally { loading.value = false }
}
async function loadTags() { tags.value = await getWechatTags() }
async function loadMessages() {
  loading.value = true
  try {
    const data = await getWechatMessages({ page: 1, size: 100, direction: msgQuery.direction })
    messages.value = data.records || []
  } finally { loading.value = false }
}
async function loadTemplates() {
  const data = await getWechatTemplates({ page: 1, size: 100 })
  templates.value = data.records || []
}
async function loadMenus() { menus.value = await getWechatMenus() }
async function loadReplies() { autoreplies.value = await getWechatAutoreplies() }
async function loadMaterials() {
  const data = await getWechatMaterials({ page: 1, size: 100 })
  materials.value = data.records || []
}
async function loadDrafts() {
  const data = await getWechatDrafts({ page: 1, size: 100 })
  drafts.value = data.records || []
}
async function loadPublishes() {
  const data = await getWechatPublishes({ page: 1, size: 100 })
  publishes.value = data.records || []
}
async function loadStats() {
  stats.value = await getWechatStats()
  await nextTick()
  if (chartRef.value) {
    if (!chart) chart = echarts.init(chartRef.value)
    chart.resize()
    const trend = stats.value.trend || []
    chart.setOption({
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      tooltip: { trigger: 'axis' },
      legend: { data: ['粉丝消息', '公众号消息'], right: 10 },
      xAxis: { type: 'category', data: trend.map((t: any) => t.date) },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f2f5' } } },
      series: [
        { name: '粉丝消息', type: 'bar', barWidth: 14, itemStyle: { color: '#1a73e8', borderRadius: [5, 5, 0, 0] }, data: trend.map((t: any) => t.in) },
        { name: '公众号消息', type: 'bar', barWidth: 14, itemStyle: { color: '#ff6b35', borderRadius: [5, 5, 0, 0] }, data: trend.map((t: any) => t.out) }
      ]
    })
  }
}

async function loadAll() {
  await Promise.all([loadAccounts(), loadFans(), loadTags(), loadMessages(), loadTemplates(),
    loadMenus(), loadReplies(), loadMaterials(), loadDrafts(), loadPublishes(), loadStats()])
}

function onTabChange(name: string) {
  if (name === 'stats') loadStats()
}

function openAccount(row?: any) {
  Object.assign(accountForm, row || { appType: 'OA', appName: '', appId: '', appSecret: '', serverUrl: '', token: '', aesKey: '', status: 'ENABLED' })
  accountForm.appSecret = ''
  accountForm.token = ''
  accountForm.aesKey = ''
  accountVisible.value = true
}
async function submitAccount() {
  if (!accountForm.appId) { ElMessage.warning('请填写 AppID'); return }
  saving.value = true
  try {
    await saveWechatAccount(accountForm)
    ElMessage.success('账号已加密保存')
    accountVisible.value = false
    await loadAccounts()
  } finally { saving.value = false }
}

function openFan(row: any) {
  Object.assign(fanForm, row)
  fanVisible.value = true
}
async function submitFan() {
  saving.value = true
  try {
    await updateWechatFan(fanForm.id, { tags: fanForm.tags, remark: fanForm.remark, subscribed: fanForm.subscribed })
    ElMessage.success('粉丝已更新')
    fanVisible.value = false
    await loadFans()
  } finally { saving.value = false }
}

function openTag(row?: any) {
  Object.assign(tagForm, row || { name: '' })
  tagVisible.value = true
}
async function submitTag() {
  if (!tagForm.name) { ElMessage.warning('请填写标签名称'); return }
  saving.value = true
  try {
    await saveWechatTag(tagForm)
    ElMessage.success('标签已保存')
    tagVisible.value = false
    await loadTags()
  } finally { saving.value = false }
}
async function removeTag(row: any) {
  await ElMessageBox.confirm(`删除标签「${row.name}」？`, '删除标签', { type: 'warning' })
  await deleteWechatTag(row.id)
  ElMessage.success('已删除')
  await loadTags()
}

function openSend(openid = '') {
  sendForm.openid = openid || fansAll.value[0]?.openid || ''
  sendForm.content = ''
  sendVisible.value = true
}
async function submitSend() {
  if (!sendForm.openid || !sendForm.content) { ElMessage.warning('请选择粉丝并填写内容'); return }
  saving.value = true
  try {
    await sendWechatMessage(sendForm)
    ElMessage.success('消息已落库')
    sendVisible.value = false
    await Promise.all([loadMessages(), loadStats()])
  } finally { saving.value = false }
}

function openTemplate(row?: any) {
  Object.assign(templateForm, row || { title: '', templateId: '', content: '', example: '', status: 'ENABLED' })
  templateVisible.value = true
}
async function submitTemplate() {
  if (!templateForm.title) { ElMessage.warning('请填写模板标题'); return }
  saving.value = true
  try {
    await saveWechatTemplate(templateForm)
    ElMessage.success('模板已保存')
    templateVisible.value = false
    await loadTemplates()
  } finally { saving.value = false }
}
async function removeTemplate(row: any) {
  await ElMessageBox.confirm(`删除模板「${row.title}」？`, '删除模板', { type: 'warning' })
  await deleteWechatTemplate(row.id)
  ElMessage.success('已删除')
  await loadTemplates()
}

function openMenu(row?: any) {
  Object.assign(menuForm, row || { parentId: 0, name: '', menuType: 'VIEW', url: '', appId: '', pagePath: '', menuKey: '', sort: 0 })
  menuVisible.value = true
}
async function submitMenu() {
  if (!menuForm.name) { ElMessage.warning('请填写菜单名称'); return }
  saving.value = true
  try {
    await saveWechatMenu(menuForm)
    ElMessage.success('菜单已保存')
    menuVisible.value = false
    await loadMenus()
  } finally { saving.value = false }
}
async function removeMenu(row: any) {
  await ElMessageBox.confirm(`删除菜单「${row.name}」？`, '删除菜单', { type: 'warning' })
  await deleteWechatMenu(row.id)
  ElMessage.success('已删除')
  await loadMenus()
}
async function publishMenus() {
  const result = await publishWechatMenu()
  ElMessage.success(result.message || '已发布')
  await loadMenus()
}

function openReply(row?: any) {
  Object.assign(replyForm, row || { replyType: 'SUBSCRIBE', keyword: '', content: '', status: 'ENABLED' })
  replyVisible.value = true
}
async function submitReply() {
  if (!replyForm.content) { ElMessage.warning('请填写回复内容'); return }
  saving.value = true
  try {
    await saveWechatAutoreply(replyForm)
    ElMessage.success('自动回复已保存')
    replyVisible.value = false
    await loadReplies()
  } finally { saving.value = false }
}
async function removeReply(row: any) {
  await ElMessageBox.confirm('删除该自动回复规则？', '删除规则', { type: 'warning' })
  await deleteWechatAutoreply(row.id)
  ElMessage.success('已删除')
  await loadReplies()
}

async function uploadMaterial(options: any) {
  uploading.value = true
  try {
    const uploaded = await uploadFile(options.file, 'wechat')
    await saveWechatMaterial({ mediaType: 'IMAGE', name: options.file.name, url: uploaded.url, size: uploaded.size })
    ElMessage.success('素材已上传')
    await loadMaterials()
  } finally { uploading.value = false }
}
async function removeMaterial(row: any) {
  await ElMessageBox.confirm('删除该素材？', '删除素材', { type: 'warning' })
  await deleteWechatMaterial(row.id)
  ElMessage.success('已删除')
  await loadMaterials()
}

function openDraft(row?: any) {
  Object.assign(draftForm, row || { title: '', author: '力刻编辑部', digest: '', cover: '', content: '', status: 'DRAFT' })
  draftVisible.value = true
}
async function submitDraft() {
  if (!draftForm.title) { ElMessage.warning('请填写标题'); return }
  saving.value = true
  try {
    await saveWechatDraft(draftForm)
    ElMessage.success('草稿已保存')
    draftVisible.value = false
    await loadDrafts()
  } finally { saving.value = false }
}
async function publishDraftRow(row: any) {
  await ElMessageBox.confirm(`发表「${row.title}」？演示环境只记录发表结果。`, '发表图文')
  await publishWechatDraft(row.id)
  ElMessage.success('已发表')
  await Promise.all([loadDrafts(), loadPublishes(), loadStats()])
}
async function removeDraft(row: any) {
  await ElMessageBox.confirm(`删除草稿「${row.title}」？`, '删除草稿', { type: 'warning' })
  await deleteWechatDraft(row.id)
  ElMessage.success('已删除')
  await loadDrafts()
}
async function retryPublishRow(row: any) {
  await retryWechatPublish(row.id)
  ElMessage.success('已重试')
  await loadPublishes()
}

onMounted(loadAll)
</script>
