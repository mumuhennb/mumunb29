<template>
  <div class="xhz-page" v-loading="pageLoading">
    <ElRow :gutter="gridGutter" class="section-row">
      <ElCol :xs="24" :lg="16">
        <div class="art-card panel-card ai-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">AI 运营诊断</h3>
              <p class="panel-note">基于统计数据自动分析风险与增长建议</p>
            </div>
            <ElTag :type="overviewPayload.ai.ok ? 'success' : 'info'" effect="plain">
              {{ overviewPayload.ai.ok ? '可用' : '不可用' }}
            </ElTag>
          </div>

          <div v-if="overviewPayload.ai.ok && overviewPayload.ai.data" class="ai-content">
            <div class="ai-score">{{ overviewPayload.ai.data.score }}</div>
            <p class="ai-summary">{{ overviewPayload.ai.data.summary || '暂无总结' }}</p>

            <ElRow :gutter="10" class="mt-2">
              <ElCol :xs="24" :md="12">
                <div class="insight-card insight-card-danger">
                  <div class="insight-title">风险预警</div>
                  <ul class="insight-list">
                    <li
                      v-for="(riskAlert, index) in overviewPayload.ai.data.risk_alerts"
                      :key="`risk-alert-${index}`"
                      class="insight-item"
                    >
                      <div class="insight-item-top">
                        <span>{{ riskAlert.title || '未命名风险' }}</span>
                        <ElTag size="small" type="danger" effect="plain">{{ riskAlert.level || '中' }}</ElTag>
                      </div>
                      <p class="insight-item-desc">{{ riskAlert.desc || '' }}</p>
                    </li>
                    <li v-if="!overviewPayload.ai.data.risk_alerts?.length" class="insight-empty">暂无风险预警</li>
                  </ul>
                </div>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <div class="insight-card insight-card-primary">
                  <div class="insight-title">增长建议</div>
                  <ul class="insight-list">
                    <li
                      v-for="(growthPoint, index) in overviewPayload.ai.data.growth_points"
                      :key="`growth-point-${index}`"
                      class="insight-item"
                    >
                      <div class="insight-item-top">
                        <span>{{ growthPoint.title || '未命名建议' }}</span>
                      </div>
                      <p class="insight-item-desc">{{ growthPoint.desc || '' }}</p>
                    </li>
                    <li v-if="!overviewPayload.ai.data.growth_points?.length" class="insight-empty">暂无增长建议</li>
                  </ul>
                </div>
              </ElCol>
            </ElRow>

            <div v-if="overviewPayload.ai.data.abnormal_users_comment" class="ai-comment">
              <strong>异常用户点评：</strong>
              <span>{{ overviewPayload.ai.data.abnormal_users_comment }}</span>
            </div>

            <p v-if="overviewPayload.ai.warning" class="ai-warning">{{ overviewPayload.ai.warning }}</p>
          </div>

          <ElEmpty v-else description="AI 诊断暂不可用">
            <template #default>
              <p class="empty-hint">{{ overviewPayload.ai.error || '请先配置 ai_deepseek 后重试。' }}</p>
            </template>
          </ElEmpty>
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="8">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">风控扫描摘要</h3>
              <p class="panel-note">规则引擎识别异常资金账号</p>
            </div>
          </div>
          <div class="risk-summary-grid">
            <div class="summary-tile">
              <div class="summary-label">扫描用户</div>
              <div class="summary-value">{{ formatInteger(overviewPayload.risk.scanned_user_count) }}</div>
            </div>
            <div class="summary-tile warning">
              <div class="summary-label">异常用户</div>
              <div class="summary-value">{{ formatInteger(overviewPayload.risk.abnormal_user_count) }}</div>
            </div>
            <div class="summary-tile">
              <div class="summary-label">邀请注册</div>
              <div class="summary-value">{{ formatInteger(overviewPayload.conversion.invite_register_count) }}</div>
            </div>
            <div class="summary-tile">
              <div class="summary-label">资金敞口</div>
              <div class="summary-value">¥{{ formatAmount(overviewPayload.finance.net_exposure) }}</div>
            </div>
          </div>

          <div class="mt-3">
            <div class="mini-title">异常占比</div>
            <ElProgress
              :percentage="riskRatioPercent"
              :show-text="true"
              color="var(--el-color-danger)"
              :stroke-width="10"
            />
          </div>
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :lg="12">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">查询到下单转化漏斗</h3>
              <p class="panel-note">回溯 {{ overviewPayload.conversion.log_days }} 天（API / 网页双轨）</p>
            </div>
          </div>
          <div class="funnel-grid">
            <div class="funnel-track api-track">
              <div class="track-title">API 接口</div>
              <div class="funnel-step">
                <div class="step-box step-box-light">API查询 {{ formatInteger(overviewPayload.conversion.api.check_count) }}</div>
                <div class="step-arrow">→</div>
                <div class="step-box step-box-solid">API任务 {{ formatInteger(overviewPayload.conversion.api.order_count) }}</div>
              </div>
              <div class="track-rate">{{ formatRate(overviewPayload.conversion.api.conversion_rate) }}%</div>
            </div>

            <div class="funnel-track web-track">
              <div class="track-title">网页端</div>
              <div class="funnel-step">
                <div class="step-box step-box-light">网页查询 {{ formatInteger(overviewPayload.conversion.web.check_count) }}</div>
                <div class="step-arrow">→</div>
                <div class="step-box step-box-solid">网页任务 {{ formatInteger(overviewPayload.conversion.web.order_count) }}</div>
              </div>
              <div class="track-rate">{{ formatRate(overviewPayload.conversion.web.conversion_rate) }}%</div>
            </div>
          </div>
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="12">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">近 30 天分类销售 Top 5</h3>
              <p class="panel-note">按 GMV 排序</p>
            </div>
          </div>
          <ArtBarChart
            :height="chartHeight"
            :data="categoryAmountSeries"
            :xAxisData="categoryNameSeries"
            :showLegend="false"
            barWidth="30%"
            :showAxisLabel="true"
          />
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :lg="10">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">用户等级资产分布</h3>
              <p class="panel-note">按等级统计人数和总余额</p>
            </div>
          </div>
          <ElTable :data="overviewPayload.level_distribution" size="small" border>
            <ElTableColumn prop="level_name" label="等级" min-width="120" />
            <ElTableColumn prop="user_count" label="人数" min-width="90" align="center">
              <template #default="{ row }">{{ formatInteger(row.user_count) }}</template>
            </ElTableColumn>
            <ElTableColumn prop="total_balance" label="总余额" min-width="130" align="right">
              <template #default="{ row }">¥{{ formatAmount(row.total_balance) }}</template>
            </ElTableColumn>
          </ElTable>
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="14">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">异常资金与行为监控</h3>
              <p class="panel-note">共 {{ formatInteger(overviewPayload.risk.abnormal_user_count) }} 个异常账号</p>
            </div>
          </div>

          <div v-if="!overviewPayload.risk.users.length" class="empty-wrap">当前未发现明显异常账号</div>

          <template v-else>
            <div v-if="isMobile" class="risk-mobile-list">
              <div v-for="riskUser in overviewPayload.risk.users" :key="riskUser.uid" class="risk-mobile-item">
                <div class="risk-mobile-head">
                  <div class="risk-user-name">{{ riskUser.account || `UID:${riskUser.uid}` }}</div>
                  <ElTag size="small" effect="plain">UID {{ riskUser.uid }}</ElTag>
                </div>
                <div class="risk-mobile-metrics">
                  <span>余额 ¥{{ formatAmount(riskUser.balance) }}</span>
                  <span>充值 ¥{{ formatAmount(riskUser.recharge) }}</span>
                  <span>消费 ¥{{ formatAmount(riskUser.consumption) }}</span>
                </div>
                <div class="risk-warning-wrap">
                  <ElTag
                    v-for="(warning, index) in riskUser.warnings"
                    :key="`risk-user-${riskUser.uid}-warning-${index}`"
                    :type="warning.level === 'high' ? 'danger' : 'warning'"
                    effect="light"
                  >
                    {{ warning.message }}
                  </ElTag>
                </div>
              </div>
            </div>

            <ElTable v-else :data="overviewPayload.risk.users" size="small" border>
              <ElTableColumn label="UID/账号" min-width="130">
                <template #default="{ row }">
                  <div class="risk-user-cell">
                    <ElTag size="small" effect="plain">UID {{ row.uid }}</ElTag>
                    <span>{{ row.account }}</span>
                  </div>
                </template>
              </ElTableColumn>
              <ElTableColumn label="当前余额" min-width="110" align="right">
                <template #default="{ row }">¥{{ formatAmount(row.balance) }}</template>
              </ElTableColumn>
              <ElTableColumn label="总充值" min-width="110" align="right">
                <template #default="{ row }">¥{{ formatAmount(row.recharge) }}</template>
              </ElTableColumn>
              <ElTableColumn label="真实消费" min-width="110" align="right">
                <template #default="{ row }">¥{{ formatAmount(row.consumption) }}</template>
              </ElTableColumn>
              <ElTableColumn label="异常原因" min-width="240">
                <template #default="{ row }">
                  <div class="risk-warning-wrap">
                    <ElTag
                      v-for="(warning, index) in row.warnings"
                      :key="`risk-user-warning-${row.uid}-${index}`"
                      :type="warning.level === 'high' ? 'danger' : 'warning'"
                      effect="light"
                    >
                      {{ warning.message }}
                    </ElTag>
                  </div>
                </template>
              </ElTableColumn>
            </ElTable>
          </template>
        </div>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import { fetchXhzOverview, type XhzOverviewPayload } from '@/api/xtgl/sjtj/xhz'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglSjtjXhzPage' })

  const emptyPayload: XhzOverviewPayload = {
    finance: {
      total_liability: 0,
      total_recharge: 0,
      total_consumption: 0,
      total_users: 0,
      net_exposure: 0
    },
    conversion: {
      api: {
        check_count: 0,
        order_count: 0,
        conversion_rate: 0
      },
      web: {
        check_count: 0,
        order_count: 0,
        conversion_rate: 0
      },
      invite_register_count: 0,
      start_time: '',
      log_days: 7
    },
    level_distribution: [],
    top_categories: [],
    risk: {
      scanned_user_count: 0,
      abnormal_user_count: 0,
      users: [],
      top_samples: []
    },
    ai: {
      ok: false,
      error: ''
    },
    meta: {
      generated_at: '',
      log_days: 7
    }
  }

  const pageLoading = ref(false)
  const overviewPayload = ref<XhzOverviewPayload>(emptyPayload)
  const viewportWidth = ref(typeof window === 'undefined' ? 1440 : window.innerWidth)

  const isMobile = computed(() => viewportWidth.value < 768)
  const isTablet = computed(() => viewportWidth.value >= 768 && viewportWidth.value < 1200)
  const gridGutter = computed(() => (isMobile.value ? 8 : isTablet.value ? 10 : 12))
  const chartHeight = computed(() => (isMobile.value ? '16rem' : '20rem'))

  const categoryNameSeries = computed(() =>
    overviewPayload.value.top_categories.map((categoryItem) => categoryItem.category_name || '未分类')
  )
  const categoryAmountSeries = computed(() =>
    overviewPayload.value.top_categories.map((categoryItem) => Number(categoryItem.total_amount || 0))
  )

  const riskRatioPercent = computed(() => {
    const scannedUserCount = Number(overviewPayload.value.risk.scanned_user_count || 0)
    const abnormalUserCount = Number(overviewPayload.value.risk.abnormal_user_count || 0)
    if (scannedUserCount <= 0) {
      return 0
    }
    return Number(((abnormalUserCount / scannedUserCount) * 100).toFixed(1))
  })

  onMounted(async () => {
    updateViewportWidth()
    window.addEventListener('resize', updateViewportWidth, { passive: true })
    await loadOverview()
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', updateViewportWidth)
  })

  async function loadOverview() {
    pageLoading.value = true
    try {
      const payload = await fetchXhzOverview({ refreshAi: false })
      overviewPayload.value = payload
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '数据加载失败，请稍后重试'))
    } finally {
      pageLoading.value = false
    }
  }

  function updateViewportWidth() {
    if (typeof window !== 'undefined') {
      viewportWidth.value = window.innerWidth
    }
  }

  function formatAmount(value: number) {
    return Number(value || 0).toLocaleString('zh-CN', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    })
  }

  function formatInteger(value: number) {
    return Number(value || 0).toLocaleString('zh-CN')
  }

  function formatRate(value: number) {
    return Number(value || 0).toFixed(2)
  }

  function resolveRequestErrorMessage(error: unknown, fallbackMessage: string) {
    if (!isHttpError(error)) {
      return fallbackMessage
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '仅超级管理员（R_SUPER）可访问该页面'
    }
    if (error.code === 404) {
      return '接口不存在，请确认后端已部署 xtgl/sjtj/xhz 模块'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallbackMessage
  }
</script>

<style scoped lang="scss">
  .xhz-page {
    padding-inline: clamp(4px, 1.2vw, 12px);
    padding-bottom: clamp(8px, 1vw, 16px);
    overflow-x: hidden;
  }

  .section-row {
    row-gap: clamp(8px, 1.2vw, 14px);
  }

  .panel-card {
    padding: clamp(12px, 1.4vw, 16px);
    border-radius: 12px;
  }

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
    flex-wrap: wrap;
  }

  .panel-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
  }

  .panel-note {
    margin: 4px 0 0;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .ai-card {
    border: 1px solid color-mix(in srgb, var(--el-color-success) 35%, var(--el-border-color) 65%);
    background: linear-gradient(180deg, rgb(34 197 94 / 5%) 0%, transparent 38%);
  }

  .ai-content {
    position: relative;
    border-radius: 10px;
    padding: 12px;
    background: color-mix(in srgb, var(--el-color-success-light-9) 74%, var(--el-bg-color) 26%);
    overflow: hidden;
  }

  .ai-score {
    position: absolute;
    top: 12px;
    right: 12px;
    width: 56px;
    height: 56px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    font-weight: 700;
    color: var(--el-color-success);
    background: rgb(255 255 255 / 78%);
    border: 1px solid color-mix(in srgb, var(--el-color-success) 40%, #fff 60%);
  }

  .ai-summary {
    margin: 0;
    padding-right: 70px;
    line-height: 1.7;
    font-size: 14px;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .ai-comment {
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px dashed var(--el-border-color);
    font-size: 13px;
    line-height: 1.55;
    color: var(--el-text-color-secondary);
  }

  .ai-warning {
    margin: 10px 0 0;
    color: var(--el-color-warning-dark-2);
    font-size: 12px;
  }

  .insight-card {
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    padding: 10px;
    background: #fff;
    height: 100%;
  }

  .insight-card-danger {
    border-color: color-mix(in srgb, var(--el-color-danger) 32%, var(--el-border-color) 68%);
  }

  .insight-card-primary {
    border-color: color-mix(in srgb, var(--el-color-primary) 32%, var(--el-border-color) 68%);
  }

  .insight-title {
    font-size: 13px;
    font-weight: 700;
    margin-bottom: 8px;
  }

  .insight-list {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .insight-item {
    border-radius: 8px;
    border: 1px solid var(--el-border-color-lighter);
    padding: 8px 10px;
    background: var(--el-fill-color-extra-light);
  }

  .insight-item-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-size: 13px;
    font-weight: 600;
  }

  .insight-item-desc {
    margin: 6px 0 0;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.55;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .insight-empty {
    padding: 4px 0;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .risk-summary-grid {
    display: grid;
    gap: 10px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .summary-tile {
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    background: color-mix(in srgb, var(--el-bg-color) 94%, var(--el-color-primary) 6%);
    padding: 10px;
  }

  .summary-tile.warning {
    background: color-mix(in srgb, var(--el-bg-color) 92%, var(--el-color-danger) 8%);
    border-color: color-mix(in srgb, var(--el-color-danger) 24%, var(--el-border-color) 76%);
  }

  .summary-label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .summary-value {
    margin-top: 4px;
    font-size: 20px;
    font-weight: 700;
    line-height: 1.2;
    overflow-wrap: anywhere;
  }

  .mini-title {
    margin-bottom: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    font-weight: 600;
  }

  .funnel-grid {
    display: grid;
    gap: 12px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .funnel-track {
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    padding: 10px;
    background: var(--el-fill-color-extra-light);
  }

  .api-track {
    border-color: color-mix(in srgb, var(--el-color-primary) 26%, var(--el-border-color) 74%);
  }

  .web-track {
    border-color: color-mix(in srgb, var(--el-color-success) 26%, var(--el-border-color) 74%);
  }

  .track-title {
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 700;
  }

  .funnel-step {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
  }

  .step-box {
    width: 100%;
    border-radius: 8px;
    padding: 8px;
    text-align: center;
    font-size: 12px;
    font-weight: 600;
  }

  .step-box-light {
    border: 1px dashed var(--el-border-color);
    color: var(--el-text-color-secondary);
    background: #fff;
  }

  .step-box-solid {
    color: #fff;
    background: linear-gradient(145deg, #2897ff 0%, #1c66f5 100%);
  }

  .web-track .step-box-solid {
    background: linear-gradient(145deg, #34c759 0%, #17a14a 100%);
  }

  .step-arrow {
    color: var(--el-text-color-secondary);
  }

  .track-rate {
    margin-top: 8px;
    text-align: center;
    font-size: 20px;
    font-weight: 700;
  }

  .empty-wrap {
    min-height: 180px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .risk-user-cell {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;

    span {
      overflow-wrap: anywhere;
      word-break: break-word;
    }
  }

  .risk-warning-wrap {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }

  .risk-mobile-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .risk-mobile-item {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    padding: 10px;
    background: color-mix(in srgb, var(--el-bg-color) 94%, var(--el-color-danger) 6%);
  }

  .risk-mobile-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .risk-user-name {
    font-size: 13px;
    font-weight: 700;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .risk-mobile-metrics {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 6px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .empty-hint {
    margin: 10px 0 0;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    overflow-wrap: anywhere;
  }

  @media (max-width: 992px) {
    .panel-card {
      padding: 14px;
    }
  }

  @media (max-width: 768px) {
    .xhz-page {
      padding-inline: 4px;
    }

    .ai-score {
      width: 48px;
      height: 48px;
      font-size: 18px;
      top: 10px;
      right: 10px;
    }

    .ai-summary {
      padding-right: 58px;
      font-size: 13px;
    }

    .funnel-grid {
      grid-template-columns: 1fr;
    }

    .risk-summary-grid {
      grid-template-columns: 1fr 1fr;
    }

    .track-rate {
      font-size: 18px;
    }
  }

  @media (max-width: 420px) {
    .risk-summary-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
