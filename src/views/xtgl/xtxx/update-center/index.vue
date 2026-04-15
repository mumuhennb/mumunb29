<template>
  <div class="update-center-page" v-loading="loading">
    <ElCard shadow="never" class="overview-card">
      <div class="overview-head">
        <div class="overview-main">
          <div class="version-badge">v{{ currentVersion }}</div>
          <div class="overview-title">更新中心</div>
          <div class="overview-subtitle">
            当前版本 {{ currentVersion }}，记录系统上线与本轮整体优化升级内容。
          </div>
        </div>
        <div class="overview-meta">
          <ElTag :type="isLatest ? 'success' : 'warning'" effect="light">
            {{ isLatest ? '已是最新版本' : '发现可用更新' }}
          </ElTag>
          <span class="meta-text">发布日期：{{ currentReleaseDate }}</span>
          <span class="meta-text">更新方式：{{ info.provider || '本地更新中心' }}</span>
        </div>
      </div>

      <div class="overview-grid">
        <div class="overview-item">
          <span class="overview-label">当前版本</span>
          <strong>{{ currentVersion }}</strong>
        </div>
        <div class="overview-item">
          <span class="overview-label">最新版本</span>
          <strong>{{ latestVersion }}</strong>
        </div>
        <div class="overview-item">
          <span class="overview-label">状态说明</span>
          <strong>{{ isLatest ? '稳定可用' : '建议更新' }}</strong>
        </div>
        <div class="overview-item">
          <span class="overview-label">更新备注</span>
          <strong>{{ info.note || '本次版本以移动端适配、布局优化和体验升级为主。' }}</strong>
        </div>
      </div>

      <div class="actions">
        <ElButton :loading="checking" @click="checkLatest">检查更新</ElButton>
        <ElButton
          type="primary"
          :loading="upgrading"
          :disabled="!info.canUpgrade"
          @click="upgradeNow"
        >
          一键更新
        </ElButton>
      </div>

      <ElAlert
        v-if="!info.canUpgrade"
        class="mt-3"
        :closable="false"
        type="info"
        title="当前环境未配置自动更新命令，暂时仅展示版本信息与更新日志。"
      />
    </ElCard>

    <div class="log-list">
      <div
        v-for="item in changelogCards"
        :key="item.version"
        class="art-card-sm rounded-lg p-6 update-log-card"
      >
        <div class="log-head">
          <span class="log-version">v{{ item.version }}</span>
          <span class="log-date">{{ item.date }}</span>
        </div>

        <h3 class="log-title">{{ item.title }}</h3>

        <ul class="log-detail-list">
          <li
            v-for="(detail, index) in item.detail"
            :key="`${item.version}-${index}`"
            class="log-detail-item"
          >
            <span class="dot">•</span>
            <span>{{ detail }}</span>
          </li>
        </ul>
      </div>
    </div>

    <ElCard shadow="never" class="output-card">
      <template #header>
        <div class="output-title">更新输出</div>
      </template>
      <ElInput
        v-model="upgradeLog"
        type="textarea"
        :rows="12"
        readonly
        placeholder="暂无更新输出"
      />
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    fetchUpdateCenterCheck,
    fetchUpdateCenterInfo,
    fetchUpdateCenterUpgrade
  } from '@/api/xtgl/xtxx/update-center'

  defineOptions({ name: 'XtglXtxxUpdateCenter' })

  const RELEASE_VERSION = '1.2.0'
  const LATEST_RELEASE_VERSION = '1.2.1'
  const RELEASE_DATE = '2026-03-20'

  const loading = ref(false)
  const checking = ref(false)
  const upgrading = ref(false)
  const upgradeLog = ref('')

  const info = reactive<Record<string, any>>({
    currentVersion: '',
    latestVersion: LATEST_RELEASE_VERSION,
    upToDate: true,
    provider: '本地更新中心',
    note: '本次版本聚焦移动端、小屏布局与页面交互体验优化。',
    canUpgrade: false
  })

  const changelogCards = [
    {
      version: '1.2.0',
      date: '2026-03-20',
      title: '系统联调、对接能力与页面体验集中迭代',
      detail: [
        '完成摆摊打卡链路联调与排障，明确「实时请求上游 + 本地落库」流程，支持按货源配置读取 url/token 并修复公告鉴权失败等对接问题。',
        '优化货源配置相关交互：按业务类型精简字段录入（接口名称、接口类型、接口地址、token），并保留原有打卡商品配置能力，避免功能回退。',
        '重构对接文档展示页样式与信息结构，统一接口卡片、参数表和折叠阅读体验，提升接口查阅效率。',
        '在线商城前端按项目 UI 体系持续升级，优化卡片布局、表单交互、查课/查单区块与移动端适配，同时保持原有接口与业务逻辑不变。',
        '统一多页面表格与分页体验，补齐搜索显隐、工具栏与组件布局一致性，降低后台日常操作成本。'
      ]
    },
    {
      version: '1.1.0',
      date: '2026-03-18',
      title: '移动端体验优化、页面排版升级',
      detail: [
        '优化个人中心多页面小屏操作体验，包含代理管理、通知设置、在线充值、质押申请、个人资料展示等页面。',
        '优化网课管理相关页面的小屏布局，调整销售下单、手机下单、订单列表等页面的搜索区与表单排版。',
        '优化在线商城相关页面排版，修复在线商城、商城记录、商品分类等页面在手机、平板、电脑上的卡片间距与搜索展示问题。',
        '优化订单反馈工单页面手机端交互，新增工单列表抽屉式查看方案，便于管理员在手机上查看工单并与用户对话。',
        '修复订单反馈工单管理员识别逻辑，支持管理员角色账号在移动端正常显示工单列表入口。',
        '优化对接文档页面小屏展示，调整顶部工具按钮、锚点导航、参数说明表格和请求测试器布局，避免文字溢出与按钮错位。',
        '优化系统配置相关页面展示，调整菜单管理操作列宽度与对齐方式，提升手机与平板查看效果。',
        '优化提现审核、在线商城等页面顶部统计卡片的行间距与排版，解决卡片贴合、错位和拥挤问题。',
        '更新个人资料卡背景展示逻辑，接入随机二次元图片展示，刷新页面即可切换背景图片。',
        '更新系统更新中心页面，统一中文展示，补充版本号与正式更新日志记录。'
      ]
    },
    {
      version: '1.0.0',
      date: '2026-03-17',
      title: '我上线了',
      detail: [
        '完成项目基础框架部署，正式提供前后台一体化系统能力。',
        '首版上线用户中心、系统配置、资金管理、网课管理、对接文档、订单反馈、在线商城等核心功能模块。'
      ]
    }
  ]

  const currentVersion = computed(() => String(info.currentVersion || RELEASE_VERSION))
  const latestVersion = computed(() => String(info.latestVersion || LATEST_RELEASE_VERSION))
  const currentReleaseDate = computed(() =>
    String(info.releaseDate || info.checkedAt || RELEASE_DATE)
  )
  const isLatest = computed(() => {
    const apiState = typeof info.upToDate === 'boolean' ? info.upToDate : true
    return apiState && currentVersion.value === latestVersion.value
  })

  onMounted(() => {
    void loadInfo()
  })

  async function loadInfo() {
    checking.value = true
    loading.value = true
    try {
      const data = await fetchUpdateCenterInfo()
      Object.assign(info, data || {})
      info.provider = String(info.provider || '本地更新中心')
      info.note = String(info.note || '本次版本聚焦移动端、小屏布局与页面交互体验优化。')
    } finally {
      checking.value = false
      loading.value = false
    }
  }

  async function checkLatest() {
    checking.value = true
    try {
      const data = await fetchUpdateCenterCheck()
      Object.assign(info, data || {})
    } finally {
      checking.value = false
    }
  }

  async function upgradeNow() {
    upgrading.value = true
    try {
      const ret = await fetchUpdateCenterUpgrade()
      upgradeLog.value = ret?.output || ''
      if (ret?.success) {
        ElMessage.success('更新命令执行成功')
      } else if (ret?.timeout) {
        ElMessage.warning('更新超时，进程已被终止')
      } else {
        ElMessage.error(`更新失败，退出码: ${ret?.exitCode ?? 'unknown'}`)
      }
      await loadInfo()
    } finally {
      upgrading.value = false
    }
  }
</script>

<style scoped lang="scss">
  .update-center-page {
    display: flex;
    flex-direction: column;
    gap: 16px;
    padding-bottom: 12px;
  }

  .overview-card,
  .output-card {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 16px;
  }

  .overview-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 18px;
  }

  .overview-main {
    min-width: 0;
  }

  .version-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 78px;
    height: 36px;
    padding: 0 16px;
    border-radius: 999px;
    background: color-mix(in srgb, var(--el-color-primary-light-9) 72%, #fff);
    color: var(--el-color-primary);
    font-size: 16px;
    font-weight: 700;
    line-height: 1;
  }

  .overview-title {
    margin-top: 18px;
    color: var(--el-text-color-primary);
    font-size: 28px;
    font-weight: 700;
    line-height: 1.2;
  }

  .overview-subtitle {
    margin-top: 10px;
    max-width: 760px;
    color: var(--el-text-color-regular);
    font-size: 15px;
    line-height: 1.8;
  }

  .overview-meta {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 10px;
    color: var(--el-text-color-secondary);
    text-align: right;
    white-space: nowrap;
  }

  .meta-text {
    font-size: 13px;
  }

  .overview-grid {
    margin-top: 18px;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
  }

  .overview-item {
    min-height: 88px;
    padding: 16px;
    border-radius: 14px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-fill-color-extra-light);
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .overview-label {
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .overview-item strong {
    color: var(--el-text-color-primary);
    font-size: 18px;
    line-height: 1.55;
    word-break: break-word;
  }

  .actions {
    margin-top: 16px;
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
  }

  .mt-3 {
    margin-top: 12px;
  }

  .log-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .update-log-card {
    position: relative;
    overflow: hidden;
    border: 1px solid var(--el-border-color-lighter);
  }

  .log-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .log-version {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 74px;
    height: 34px;
    padding: 0 14px;
    border-radius: 999px;
    background: color-mix(in srgb, var(--el-color-primary-light-9) 72%, #fff);
    color: var(--el-color-primary);
    font-size: 15px;
    font-weight: 700;
    line-height: 1;
  }

  .log-date {
    color: var(--art-text-gray-500, #98a2b3);
    font-size: 14px;
    white-space: nowrap;
  }

  .log-title {
    margin: 20px 0 0;
    color: var(--el-text-color-primary);
    font-size: 20px;
    font-weight: 700;
    line-height: 1.5;
  }

  .log-detail-list {
    margin: 18px 0 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .log-detail-item {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    color: var(--el-text-color-regular);
    font-size: 15px;
    line-height: 1.8;
  }

  .dot {
    color: var(--art-text-gray-500, #8b97b3);
    line-height: 1.8;
  }

  .output-title {
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  @media (max-width: 1200px) {
    .overview-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 768px) {
    .overview-head {
      flex-direction: column;
    }

    .overview-meta {
      align-items: flex-start;
      text-align: left;
      white-space: normal;
    }

    .overview-title {
      font-size: 22px;
    }

    .overview-grid {
      grid-template-columns: 1fr;
    }

    .log-head {
      align-items: flex-start;
      flex-direction: column;
    }

    .log-title {
      font-size: 18px;
    }

    .log-detail-item {
      font-size: 14px;
      line-height: 1.7;
    }
  }
</style>
