
<template>
  <div class="grzx-zxcz-page" v-loading="loading">
    <div class="page-grid">
      <div class="left-col">
        <ElCard shadow="never" class="panel-card">
          <ElTabs v-model="activeTab" class="recharge-tabs">
            <ElTabPane v-if="canOnlineRecharge" label="在线充值" name="online">
              <div class="balance-box">
                <div class="balance-title">当前积分</div>
                <div class="balance-value">{{ overview?.user.money || "0.00" }}</div>
                <div class="balance-tip">最低充值 {{ minPayText }} 积分</div>
              </div>

              <div class="form-row">
                <div class="label">快捷选择</div>
                <div class="preset-row">
                  <ElButton
                    v-for="item in presetAmounts"
                    :key="item"
                    :type="Number(amount) === item ? 'primary' : 'default'"
                    @click="amount = item"
                  >
                    {{ item }}
                  </ElButton>
                </div>
              </div>

              <div class="form-row">
                <div class="label">自定义充值金额</div>
                <ElInputNumber
                  v-model="amount"
                  :min="0.01"
                  :step="0.01"
                  :precision="2"
                  controls-position="right"
                  class="amount-input"
                  placeholder="请输入充值积分"
                />
              </div>

              <div class="form-row" v-if="payMethods.length > 0">
                <div class="label">支付方式</div>
                <ElRadioGroup v-model="payType">
                  <ElRadioButton v-for="item in payMethods" :key="item.value" :label="item.value">
                    {{ item.label }}
                  </ElRadioButton>
                </ElRadioGroup>
              </div>

              <ElAlert
                v-else
                title="当前未开启可用支付方式，请联系管理员配置。"
                type="warning"
                :closable="false"
                show-icon
                class="pay-alert"
              />

              <div class="preview-box">
                <div>预计到账：<b>{{ arrivalRangeText }}</b> 积分</div>
                <div v-if="giftBlockedReason">未赠送原因：{{ giftBlockedReason }}</div>
                <div v-else>赠送比例：{{ percentHintText }}</div>
              </div>

              <ElButton
                class="pay-now-btn"
                type="primary"
                :disabled="payMethods.length === 0 || !canOnlineRecharge"
                :loading="creatingOrder || openingPayDialog"
                @click="handlePayNow"
              >
                立即充值
              </ElButton>
            </ElTabPane>

            <ElTabPane v-if="canOnlineRecharge" label="赠送规则" name="rules">
              <div class="rules-panel">
                <div class="rules-box">
                  <div class="rules-title">赠送规则</div>
                  <ul class="rules-list">
                    <li v-for="(line, idx) in percentRuleTexts" :key="idx">{{ line }}</li>
                  </ul>
                </div>
              </div>
            </ElTabPane>

            <ElTabPane v-if="canOnlineRecharge" label="充值活动" name="activity">
              <div class="activity-panel">
                <div class="card-header">
                  <span class="title">充值活动</span>
                  <ElTag :type="activity.open ? 'success' : 'info'" effect="light">
                    {{ activity.open ? "进行中" : "未开启" }}
                  </ElTag>
                </div>
                <div class="activity-grid">
                  <div class="activity-item">
                    <div class="k">活动名称</div>
                    <div class="v">{{ activity.name }}</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">活动日期</div>
                    <div class="v">{{ activityDayLabelText }}</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">单笔上限</div>
                    <div class="v">{{ formatPoint(activity.maxAmount) }} 积分</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">活动赠送</div>
                    <div class="v">{{ activity.giftRange }}</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">赠送策略</div>
                    <div class="v">{{ activityModeText }}</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">赠送封顶</div>
                    <div class="v">{{ activityBonusCapText }}</div>
                  </div>
                  <div class="activity-item">
                    <div class="k">今日参与状态</div>
                    <div class="v">{{ activity.participated ? "已参与" : "未参与" }}</div>
                  </div>
                </div>
              </div>
            </ElTabPane>

            <ElTabPane v-else label="上级信息" name="parent">
              <div class="parent-panel">
                <ElAlert
                  :title="onlineDeniedText"
                  type="warning"
                  :closable="false"
                  show-icon
                  class="parent-alert"
                />

                <ElDescriptions :column="1" border class="parent-descriptions">
                  <ElDescriptionsItem label="上级UID">
                    <div class="parent-line">
                      <span>{{ parentInfo.uid }}</span>
                      <ElButton
                        link
                        type="primary"
                        :icon="CopyDocument"
                        @click="copyText(String(parentInfo.uid), '上级UID')"
                      >
                        复制
                      </ElButton>
                    </div>
                  </ElDescriptionsItem>
                  <ElDescriptionsItem label="上级QQ">
                    <div class="parent-line">
                      <span>{{ parentInfo.qq }}</span>
                      <ElButton
                        link
                        type="primary"
                        :icon="CopyDocument"
                        :disabled="!isCopyable(parentInfo.qq)"
                        @click="copyText(parentInfo.qq, '上级QQ')"
                      >
                        复制
                      </ElButton>
                    </div>
                  </ElDescriptionsItem>
                  <ElDescriptionsItem label="上级微信">
                    <div class="parent-line">
                      <span>{{ parentInfo.wx }}</span>
                      <ElButton
                        link
                        type="primary"
                        :icon="CopyDocument"
                        :disabled="!isCopyable(parentInfo.wx)"
                        @click="copyText(parentInfo.wx, '上级微信')"
                      >
                        复制
                      </ElButton>
                    </div>
                  </ElDescriptionsItem>
                  <ElDescriptionsItem label="上级余额">
                    <span>{{ parentInfo.moneyText }}</span>
                  </ElDescriptionsItem>
                  <ElDescriptionsItem label="上级公告">
                    <span>{{ parentInfo.notice }}</span>
                  </ElDescriptionsItem>
                </ElDescriptions>
              </div>
            </ElTabPane>

            <ElTabPane label="卡密充值" name="kami">
              <ElAlert
                v-if="!canOnlineRecharge"
                title="当前账号不支持在线充值，仅支持查看上级信息与卡密充值。"
                type="info"
                :closable="false"
                show-icon
                class="kami-alert"
              />

              <div class="kami-panel">
                <ElInput v-model.trim="kamiCode" placeholder="请输入卡密" clearable />
                <ElButton type="success" :loading="kamiLoading" @click="handleKamiRecharge">
                  立即兑换
                </ElButton>
              </div>
              <div class="kami-tip">输入卡密后可直接到账积分。</div>
            </ElTabPane>
          </ElTabs>
        </ElCard>

      </div>

      <div class="right-col">
        <ElCard shadow="never" class="panel-card record-card">
          <template #header>
            <div class="card-header">
              <span class="title">充值记录</span>
              <ElSpace wrap>
                <ElButton size="small" :loading="exportingCsv" @click="handleExportCsv">导出 CSV</ElButton>
                <ElButton size="small" :loading="recordLoading" @click="handleRefresh">刷新</ElButton>
              </ElSpace>
            </div>
          </template>

          <div class="record-filters">
            <ElInput
              v-model.trim="recordKeyword"
              placeholder="订单号 / 账号"
              clearable
              class="filter-item filter-item-wide"
              @keyup.enter="handleRecordSearch"
            />
            <ElInput
              v-if="isAdmin"
              v-model.trim="recordUidKeyword"
              placeholder="筛选 UID"
              clearable
              class="filter-item"
              @keyup.enter="handleRecordSearch"
            />
            <ElSelect v-model="recordStatus" class="filter-item" placeholder="订单状态">
              <ElOption label="全部" value="all" />
              <ElOption label="待支付" value="0" />
              <ElOption label="已支付" value="1" />
              <ElOption label="已取消" value="2" />
              <ElOption label="已过期" value="3" />
            </ElSelect>
            <ElDatePicker
              v-model="recordDateRange"
              type="datetimerange"
              value-format="YYYY-MM-DD HH:mm:ss"
              range-separator="至"
              start-placeholder="开始时间"
              end-placeholder="结束时间"
              class="filter-item filter-item-date"
            />
            <div v-if="isAdmin" class="record-actions">
              <ElButton type="primary" :loading="recordLoading" @click="handleRecordSearch">
                搜索
              </ElButton>
              <ElButton @click="resetRecordFilters">重置</ElButton>
            </div>
          </div>

          <div class="record-table-wrap">
            <ElTable
              v-loading="recordLoading"
              :data="recordRows"
              border
              stripe
              :max-height="520"
              class="record-table"
            >
              <ElTableColumn
                v-if="isAdmin"
                prop="uid"
                label="UID"
                width="90"
                align="center"
                show-overflow-tooltip
              />
              <ElTableColumn prop="out_trade_no" label="订单号" min-width="220" show-overflow-tooltip />
              <ElTableColumn
                v-if="isAdmin"
                prop="user_name"
                label="账号"
                min-width="120"
                show-overflow-tooltip
              />
              <ElTableColumn prop="type" label="支付方式" width="140" align="center" show-overflow-tooltip />
              <ElTableColumn prop="money" label="充值积分" width="110" align="center" />
              <ElTableColumn prop="money2" label="到账积分" width="120" align="center">
                <template #default="{ row }">
                  <span class="money-in">{{ row.money2 || row.money }}</span>
                </template>
              </ElTableColumn>
              <ElTableColumn label="状态" width="110" align="center">
                <template #default="{ row }">
                  <ElTag :type="statusTagType(row.status)" effect="light">
                    {{ row.status_text || "待支付" }}
                  </ElTag>
                </template>
              </ElTableColumn>
              <ElTableColumn label="活动赠送" width="110" align="center">
                <template #default="{ row }">
                  <ElTag :type="Number(row.activity_hit || 0) === 1 ? 'success' : 'info'" effect="light">
                    {{ Number(row.activity_hit || 0) === 1 ? "命中" : "未命中" }}
                  </ElTag>
                </template>
              </ElTableColumn>
              <ElTableColumn
                v-if="isAdmin"
                prop="repair_uid"
                label="补单人UID"
                width="110"
                align="center"
                show-overflow-tooltip
              />
              <ElTableColumn
                v-if="isAdmin"
                prop="repair_reason"
                label="补单原因"
                min-width="160"
                show-overflow-tooltip
              />
              <ElTableColumn
                v-if="isAdmin"
                prop="repair_time"
                label="补单时间"
                min-width="180"
                show-overflow-tooltip
              />
              <ElTableColumn prop="addtime" label="创建时间" min-width="180" show-overflow-tooltip />
              <ElTableColumn prop="endtime" label="完成时间" min-width="180" show-overflow-tooltip />
              <ElTableColumn v-if="isAdmin" label="操作" width="110" align="center">
                <template #default="{ row }">
                  <ElButton
                    v-if="row.can_repair"
                    type="primary"
                    link
                    :loading="repairingOutTradeNo === row.out_trade_no"
                    @click="handleRepairOrder(row)"
                  >
                    手动补单
                  </ElButton>
                  <span v-else>-</span>
                </template>
              </ElTableColumn>
            </ElTable>
          </div>

          <div class="record-pagination custom-pagination">
            <ElPagination
              background
              :current-page="recordPage"
              :page-size="recordPageSize"
              :page-sizes="recordPageSizes"
              :total="recordTotal"
              layout="total, prev, pager, next, sizes, jumper"
              @current-change="handleRecordPageChange"
              @size-change="handleRecordSizeChange"
            />
          </div>
        </ElCard>
      </div>
    </div>

    <ElDialog
      v-model="payDialogVisible"
      title="扫码支付"
      width="420px"
      :close-on-click-modal="false"
      :destroy-on-close="true"
      @close="handlePayDialogClose"
    >
      <div v-if="payDialogLoading" class="dialog-loading">正在加载二维码...</div>

      <template v-else>
        <div v-if="payResult?.paid" class="paid-panel">
          <ElResult icon="success" title="充值成功" :sub-title="payResult.message">
            <template #extra>
              <div class="paid-lines">
                <div>充值积分：{{ payResult.amount }}</div>
                <div>赠送积分：{{ payResult.gift_amount }}</div>
                <div>到账积分：{{ payResult.credited_amount }}</div>
              </div>
            </template>
          </ElResult>
        </div>

        <div v-else class="qrcode-panel">
          <div class="qrcode-amount">{{ amountText }} 积分</div>
          <div class="qrcode-desc">请使用 {{ payTypeLabel || "支付应用" }} 扫码支付</div>

          <div class="qrcode-box">
            <img v-if="payQrcodeData" :src="payQrcodeData" alt="支付二维码" />
            <div v-else class="qrcode-empty">二维码加载失败</div>
          </div>

          <div class="qrcode-meta">
            <div>订单号：{{ outTradeNo }}</div>
            <div>剩余时间：{{ countdownText }}</div>
          </div>
          <div class="qrcode-links">
            <ElLink v-if="payQrcodeUrl" :href="payQrcodeUrl" target="_blank" type="primary">
              打开支付链接
            </ElLink>
            <ElLink v-if="paySchemeUrl" :href="paySchemeUrl" target="_self" type="success">
              手机内打开
            </ElLink>
          </div>
        </div>
      </template>

      <template #footer>
        <div class="dialog-footer">
          <ElButton @click="handlePayDialogClose">
            {{ payResult?.paid ? "关闭" : "取消" }}
          </ElButton>
          <ElButton v-if="payResult?.paid" type="primary" @click="finishPaidFlow">完成</ElButton>
          <ElButton v-else type="primary" :loading="payStatusLoading" @click="checkPayStatus(true)">
            查询状态
          </ElButton>
        </div>
      </template>
    </ElDialog>
  </div>
</template>
<script setup lang="ts">
  import { CopyDocument } from '@element-plus/icons-vue'
  import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    createZxczOrder,
    exportZxczOrders,
    fetchZxczOrders,
    fetchZxczOverview,
    fetchZxczPayQrcode,
    fetchZxczPayStatus,
    redeemZxczKami,
    repairZxczOrder,
    verifyZxczKami,
    type ZxczOrderItem,
    type ZxczOverview,
    type ZxczPayStatusResult
  } from '@/api/grzx/zxczapi'
  import { useUserStore } from '@/store/modules/user'

  defineOptions({ name: 'GrzxZxcz' })

  const userStore = useUserStore()

  const loading = ref(false)
  const recordLoading = ref(false)
  const creatingOrder = ref(false)
  const openingPayDialog = ref(false)
  const payStatusLoading = ref(false)
  const kamiLoading = ref(false)
  const exportingCsv = ref(false)
  const repairingOutTradeNo = ref('')

  const overview = ref<ZxczOverview | null>(null)
  const activeTab = ref<'online' | 'rules' | 'activity' | 'kami' | 'parent'>('online')
  const amount = ref<number | null>(10)
  const payType = ref('')
  const outTradeNo = ref('')
  const kamiCode = ref('')

  const recordRows = ref<ZxczOrderItem[]>([])
  const recordTotal = ref(0)
  const recordPage = ref(1)
  const recordPageSize = ref(10)
  const recordPageSizes = [10, 20, 50, 100]
  const recordKeyword = ref('')
  const recordStatus = ref('all')
  const recordUidKeyword = ref('')
  const recordDateRange = ref<[string, string] | []>([])
  const presetAmounts = [10, 50, 100, 200]

  const payDialogVisible = ref(false)
  const payDialogLoading = ref(false)
  const payQrcodeData = ref('')
  const payQrcodeUrl = ref('')
  const paySchemeUrl = ref('')
  const payExpireTime = ref(0)
  const nowTick = ref(Date.now())
  const payResult = ref<ZxczPayStatusResult | null>(null)
  const weekdayLabels = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const weekdayShortLabels = ['日', '一', '二', '三', '四', '五', '六']
  const activityReminderStoragePrefix = 'grzx-zxcz-activity-reminder'
  let countdownTimer: ReturnType<typeof setInterval> | null = null
  let pollTimer: ReturnType<typeof setInterval> | null = null
  let autoCloseTimer: ReturnType<typeof setTimeout> | null = null
  let activityReminderShowing = false

  const isAdmin = computed(() => {
    if (typeof overview.value?.user?.isAdmin === 'boolean') {
      return overview.value.user.isAdmin
    }
    const roles = Array.isArray(userStore.info?.roles)
      ? userStore.info.roles.map((item) => String(item || '').trim().toUpperCase())
      : []
    return (
      roles.includes('R_SUPER') ||
      roles.includes('R_ADMIN') ||
      roles.includes('SUPER') ||
      roles.includes('ADMIN')
    )
  })

  const canOnlineRecharge = computed(() => {
    if (typeof overview.value?.onlineRechargeAllowed === 'boolean') {
      return overview.value.onlineRechargeAllowed
    }
    const profile = userStore.info?.profile
    const czAuth = Number(profile?.czAuth || overview.value?.user?.czAuth || 0)
    return czAuth === 1 || isAdmin.value
  })

  const onlineDeniedText = computed(
    () =>
      overview.value?.onlineRechargeReason ||
      '当前账号不支持在线充值，请联系上级；仅支持查看上级信息与卡密充值。'
  )

  const parentInfo = computed(() => {
    const p = overview.value?.parent
    return {
      uid: Number(p?.uid || overview.value?.user?.uuid || 0),
      qq: displayText(p?.qq),
      wx: displayText(p?.wx),
      moneyText: displayText(p?.moneyText),
      notice: displayText(p?.notice)
    }
  })

  const minPay = computed(() => Number(overview.value?.minPay || 0))
  const minPayText = computed(() => formatPoint(minPay.value))

  const activity = computed(() => {
    const fallback = overview.value?.thursday || { open: false, count: 0, participated: false }
    const raw = overview.value?.activity
    if (raw) return raw
    return {
      enabled: false,
      name: '在线充值活动',
      dayOfWeek: 4,
      dayLabel: '周四',
      open: fallback.open,
      count: fallback.count,
      participated: fallback.participated,
      maxAmount: 50,
      giftRange: '20%-40%',
      minPercent: 20,
      maxPercent: 40,
      giftMode: 'random',
      fixedPercent: 20,
      bonusCap: 0,
      normalGiftEnabled: false,
      mijiaJoin: false,
      zhiyaJoin: false,
      isMijiaUser: false,
      isZhiyaUser: false,
      giftEligible: true,
      giftBlockedReason: '',
      giftBlockedReasons: [],
      normalRules: [],
      ruleTexts: []
    }
  })

  const activityDayOfWeek = computed(() =>
    resolveActivityDayOfWeek(activity.value?.dayOfWeek, activity.value?.dayLabel)
  )

  const activityDayLabelText = computed(() => {
    const label = String(activity.value?.dayLabel || '').trim()
    return label || weekdayLabels[activityDayOfWeek.value]
  })

  const giftBlockedReason = computed(() => {
    const reasons = Array.isArray(activity.value.giftBlockedReasons)
      ? activity.value.giftBlockedReasons.filter((item) => String(item || '').trim().length > 0)
      : []
    if (reasons.length > 0) return reasons.join('；')
    return String(activity.value.giftBlockedReason || '').trim()
  })

  const payMethods = computed<Array<{ label: string; value: string }>>(() => {
    const conf = overview.value
    if (!conf) return []
    const methods: Array<{ label: string; value: string }> = []
    if (conf.isAlipay) methods.push({ label: '支付宝', value: 'alipay' })
    if (conf.isWxpay) methods.push({ label: '微信支付', value: 'wxpay' })
    if (conf.isQqpay) methods.push({ label: '泰达币（波场通道）', value: 'usdt' })
    return methods
  })

  const payTypeLabel = computed(
    () => payMethods.value.find((item) => item.value === payType.value)?.label || ''
  )

  const amountText = computed(() => formatPoint(amount.value || 0))

  const currentRule = computed(() => {
    const v = Number(amount.value || 0)
    if (!Number.isFinite(v) || v <= 0) return null
    const list = activity.value.normalRules || []
    return list.find((r) => {
      const min = Number(r.min || 0)
      const max = Number(r.max || 0)
      if (max <= 0) return v >= min
      return v >= min && v <= max
    })
  })

  const activityPercentText = computed(() => {
    if (String(activity.value.giftMode || 'random') === 'fixed') {
      const fixed = Number(activity.value.fixedPercent || 0)
      return `${fixed}%`
    }
    const min = Number(activity.value.minPercent || 0)
    const max = Number(activity.value.maxPercent || min)
    if (min <= 0 && max <= 0) return '0%'
    if (min === max) return `${min}%`
    return `${min}%-${max}%`
  })

  const activityModeText = computed(() => {
    return String(activity.value.giftMode || 'random') === 'fixed' ? '固定比例' : '区间随机'
  })

  const activityBonusCapText = computed(() => {
    const cap = Number(activity.value.bonusCap || 0)
    if (!Number.isFinite(cap) || cap <= 0) return '不封顶'
    return `${formatPoint(cap)} 积分`
  })

  const percentHintText = computed(() => {
    if (giftBlockedReason.value) return '0%'
    const value = Number(amount.value || 0)
    if (
      activity.value.open &&
      !activity.value.participated &&
      value > 0 &&
      value <= Number(activity.value.maxAmount || 0)
    ) {
      return activityPercentText.value
    }
    if (currentRule.value) {
      return `${Number(currentRule.value.percent || 0)}%`
    }
    return '0%'
  })

  const arrivalRangeText = computed(() => {
    const value = Number(amount.value || 0)
    if (!Number.isFinite(value) || value <= 0) return '0'
    if (giftBlockedReason.value) return formatPoint(value)

    if (
      activity.value.open &&
      !activity.value.participated &&
      value <= Number(activity.value.maxAmount || 0)
    ) {
      const cap = Number(activity.value.bonusCap || 0)
      if (String(activity.value.giftMode || 'random') === 'fixed') {
        const fixed = Number(activity.value.fixedPercent || 0)
        let total = value * (1 + fixed / 100)
        if (cap > 0) {
          const maxTotal = value + cap
          if (total > maxTotal) total = maxTotal
        }
        return formatPoint(total)
      }
      const min = Number(activity.value.minPercent || 0)
      const max = Number(activity.value.maxPercent || min)
      let minTotal = value * (1 + min / 100)
      let maxTotal = value * (1 + max / 100)
      if (cap > 0) {
        const maxReach = value + cap
        if (minTotal > maxReach) minTotal = maxReach
        if (maxTotal > maxReach) maxTotal = maxReach
      }
      if (minTotal === maxTotal) return formatPoint(minTotal)
      return `${formatPoint(minTotal)} ~ ${formatPoint(maxTotal)}`
    }
    if (currentRule.value) {
      const percent = Number(currentRule.value.percent || 0)
      return formatPoint(value * (1 + percent / 100))
    }
    return formatPoint(value)
  })

  const percentRuleTexts = computed(() => {
    const lines: string[] = []
    lines.push(`普通赠送：${activity.value.normalGiftEnabled ? '已开启' : '未开启'}`)
    lines.push(`密价用户参与：${activity.value.mijiaJoin ? '支持' : '不支持'}`)
    lines.push(`质押用户参与：${activity.value.zhiyaJoin ? '支持' : '不支持'}`)
    if (giftBlockedReason.value) {
      lines.push(`当前账号未赠送原因：${giftBlockedReason.value}`)
    }

    if (Array.isArray(activity.value.normalRules) && activity.value.normalRules.length > 0) {
      activity.value.normalRules.forEach((item) => {
        const min = formatPoint(item.min || 0)
        const max = formatPoint(item.max || 0)
        const p = Number(item.percent || 0)
        if (Number(item.max || 0) > 0) lines.push(`普通规则：充值 ${min}-${max} 积分，赠送 ${p}%`)
        else lines.push(`普通规则：充值满 ${min} 积分，赠送 ${p}%`)
      })
    } else {
      lines.push('普通规则：暂未配置。')
    }

    if (activity.value.open || activity.value.enabled) {
      lines.push(
        `活动规则：${activityDayLabelText.value} 首笔充值不超过 ${formatPoint(activity.value.maxAmount)} 积分，${activityModeText.value}赠送 ${activityPercentText.value}`
      )
      if (Number(activity.value.bonusCap || 0) > 0) {
        lines.push(`活动封顶：单笔最高赠送 ${formatPoint(activity.value.bonusCap || 0)} 积分`)
      }
    }

    return lines
  })

  const countdownText = computed(() => {
    if (!payExpireTime.value) return '--:--'
    const left = Math.max(0, Math.floor((payExpireTime.value - nowTick.value) / 1000))
    if (left <= 0) return '已过期'
    const m = String(Math.floor(left / 60)).padStart(2, '0')
    const s = String(left % 60).padStart(2, '0')
    return `${m}:${s}`
  })

  watch(canOnlineRecharge, (allowed) => {
    if (!allowed && ['online', 'rules', 'activity'].includes(activeTab.value)) {
      activeTab.value = 'parent'
    }
    if (allowed && activeTab.value === 'parent') {
      activeTab.value = 'online'
    }
  })

  onMounted(async () => {
    await Promise.all([loadOverview(), loadOrders()])
  })

  onBeforeUnmount(() => {
    stopPayTimers()
    clearAutoCloseTimer()
  })

  async function loadOverview() {
    loading.value = true
    try {
      overview.value = await fetchZxczOverview()
      if (!payType.value && payMethods.value.length > 0) payType.value = payMethods.value[0].value
      if (!amount.value || amount.value < 0.01) amount.value = presetAmounts[0]
      if (!canOnlineRecharge.value) activeTab.value = 'parent'
      void showActivityReminderIfNeeded()
    } catch (error: any) {
      ElMessage.error(String(error?.message || '加载数据失败'))
    } finally {
      loading.value = false
    }
  }

  async function loadOrders(resetPage = false) {
    if (resetPage) recordPage.value = 1
    recordLoading.value = true
    try {
      const res = await fetchZxczOrders(buildOrderParams())
      recordRows.value = Array.isArray(res.list) ? res.list : []
      recordTotal.value = Number(res.total || 0)
      recordPage.value = Number(res.page || recordPage.value)
      recordPageSize.value = Number(res.size || recordPageSize.value)
    } catch (error: any) {
      ElMessage.error(String(error?.message || '加载充值记录失败'))
    } finally {
      recordLoading.value = false
    }
  }

  function buildOrderParams() {
    const statusValue =
      recordStatus.value === 'all' ? undefined : Number.parseInt(recordStatus.value, 10)
    const hasRange = Array.isArray(recordDateRange.value) && recordDateRange.value.length === 2
    const startAt = hasRange ? recordDateRange.value[0] : undefined
    const endAt = hasRange ? recordDateRange.value[1] : undefined

    return {
      page: recordPage.value,
      size: recordPageSize.value,
      status: Number.isNaN(statusValue as number) ? undefined : statusValue,
      keyword: recordKeyword.value || undefined,
      uidKeyword: isAdmin.value ? recordUidKeyword.value || undefined : undefined,
      startAt,
      endAt
    }
  }

  async function handleRefresh() {
    await Promise.all([loadOverview(), loadOrders()])
  }

  async function handleRecordSearch() {
    await loadOrders(true)
  }

  async function handleExportCsv() {
    if (exportingCsv.value) return
    exportingCsv.value = true
    try {
      const params = buildOrderParams()
      const data = await exportZxczOrders({
        status: params.status,
        keyword: recordKeyword.value || undefined,
        uidKeyword: isAdmin.value ? recordUidKeyword.value || undefined : undefined,
        startAt: params.startAt,
        endAt: params.endAt
      })
      const csvText = String(data?.csv || '')
      if (!csvText.trim()) {
        ElMessage.warning('暂无可导出的记录')
        return
      }
      const blob = new Blob([csvText], { type: 'text/csv;charset=utf-8;' })
      const fileName = data?.fileName || `zxcz-orders-${new Date().toISOString().slice(0, 10)}.csv`
      const link = document.createElement('a')
      link.href = URL.createObjectURL(blob)
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      URL.revokeObjectURL(link.href)
      ElMessage.success(`导出成功，共 ${Number(data?.count || 0)} 条`)
    } catch (error: any) {
      ElMessage.error(String(error?.message || '导出失败'))
    } finally {
      exportingCsv.value = false
    }
  }

  async function handleRecordPageChange(page: number) {
    recordPage.value = page
    await loadOrders()
  }

  async function handleRecordSizeChange(size: number) {
    recordPageSize.value = size
    recordPage.value = 1
    await loadOrders()
  }

  async function handlePayNow() {
    if (!canOnlineRecharge.value) {
      ElMessage.warning(onlineDeniedText.value)
      activeTab.value = 'parent'
      return
    }

    const value = Number(amount.value || 0)
    if (!Number.isFinite(value) || value < 0.01) {
      ElMessage.warning('请输入有效的充值积分')
      return
    }
    if (value < minPay.value) {
      ElMessage.warning(`最低充值 ${minPayText.value} 积分`)
      return
    }
    if (!payType.value) {
      ElMessage.warning('请选择支付方式')
      return
    }

    creatingOrder.value = true
    try {
      const res = await createZxczOrder(value)
      outTradeNo.value = res.out_trade_no
      await openPayDialog()
    } catch (error: any) {
      ElMessage.error(String(error?.message || '创建充值订单失败'))
    } finally {
      creatingOrder.value = false
    }
  }

  async function openPayDialog() {
    if (!outTradeNo.value || !payType.value) {
      ElMessage.warning('订单信息不完整，请重新提交')
      return
    }
    openingPayDialog.value = true
    try {
      resetPayDialogState()
      payDialogVisible.value = true
      payDialogLoading.value = true
      const res = await fetchZxczPayQrcode(outTradeNo.value, payType.value)
      payQrcodeData.value = res.qrcode_data || ''
      // qrcode is often an image URL, while pay_url is the real payment page.
      payQrcodeUrl.value = res.pay_url || res.redirect || res.qrcode || ''
      paySchemeUrl.value = res.scheme || ''
      payExpireTime.value =
        Number(res.expire_time || 0) > 0
          ? Number(res.expire_time) * 1000
          : Date.now() + 5 * 60 * 1000
      nowTick.value = Date.now()
      startPayTimers()
    } catch (error: any) {
      payDialogVisible.value = false
      ElMessage.error(String(error?.message || '加载二维码失败'))
    } finally {
      payDialogLoading.value = false
      openingPayDialog.value = false
    }
  }

  async function checkPayStatus(manual = false) {
    if (!outTradeNo.value || payStatusLoading.value) return
    payStatusLoading.value = true
    try {
      const status = await fetchZxczPayStatus(outTradeNo.value)
      if (status.paid) {
        payResult.value = status
        stopPayTimers()
        await Promise.all([loadOverview(), loadOrders()])
        clearAutoCloseTimer()
        autoCloseTimer = setTimeout(() => {
          if (payDialogVisible.value && payResult.value?.paid) finishPaidFlow()
        }, 1500)
        if (!manual) ElMessage.success('充值成功')
        return
      }
      if (manual) ElMessage.info('订单尚未支付，请稍后重试')
    } catch (error: any) {
      if (manual) ElMessage.error(String(error?.message || '查询状态失败'))
    } finally {
      payStatusLoading.value = false
    }
  }

  function startPayTimers() {
    stopPayTimers()
    countdownTimer = setInterval(() => {
      nowTick.value = Date.now()
      if (
        payExpireTime.value > 0 &&
        nowTick.value >= payExpireTime.value &&
        !payResult.value?.paid
      ) {
        stopPayTimers()
      }
    }, 1000)
    pollTimer = setInterval(() => {
      if (!payResult.value?.paid) checkPayStatus()
    }, 2500)
  }

  function stopPayTimers() {
    if (countdownTimer) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
    if (pollTimer) {
      clearInterval(pollTimer)
      pollTimer = null
    }
  }

  function resetPayDialogState() {
    payResult.value = null
    payQrcodeData.value = ''
    payQrcodeUrl.value = ''
    paySchemeUrl.value = ''
    payExpireTime.value = 0
    nowTick.value = Date.now()
  }

  function handlePayDialogClose() {
    payDialogVisible.value = false
    stopPayTimers()
    clearAutoCloseTimer()
  }

  function finishPaidFlow() {
    handlePayDialogClose()
    outTradeNo.value = ''
  }

  function clearAutoCloseTimer() {
    if (autoCloseTimer) {
      clearTimeout(autoCloseTimer)
      autoCloseTimer = null
    }
  }

  async function handleKamiRecharge() {
    const code = kamiCode.value.trim()
    if (!code) {
      ElMessage.warning('请输入卡密')
      return
    }

    kamiLoading.value = true
    try {
      const verify = await verifyZxczKami(code)
      await ElMessageBox.confirm(
        `卡密：${code}\n可充值积分：${verify.price}\n确认立即兑换吗？`,
        '卡密充值确认',
        { type: 'warning' }
      )
      const result = await redeemZxczKami(code)
      ElMessage.success(result.msg || '卡密充值成功')
      kamiCode.value = ''
      await Promise.all([loadOverview(), loadOrders(true)])
    } catch (error: any) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(String(error?.message || '卡密充值失败'))
    } finally {
      kamiLoading.value = false
    }
  }

  async function handleRepairOrder(row: ZxczOrderItem) {
    if (!isAdmin.value || !row?.out_trade_no) return
    try {
      const { value } = await ElMessageBox.prompt(
        `确认手动补单：${row.out_trade_no}\n请输入补单原因（将写入审计记录）`,
        '手动补单确认',
        {
          inputPlaceholder: '例如：网关回调异常，人工核验后补单',
          inputValue: '网关回调异常，人工补单',
          inputPattern: /^.{2,200}$/,
          inputErrorMessage: '补单原因需 2-200 个字符',
          confirmButtonText: '确认补单',
          cancelButtonText: '取消'
        }
      )
      repairingOutTradeNo.value = row.out_trade_no
      const res = await repairZxczOrder(row.out_trade_no, String(value || '').trim())
      ElMessage.success(res.message || '补单成功')
      await Promise.all([loadOverview(), loadOrders()])
    } catch (error: any) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(String(error?.message || '补单失败'))
    } finally {
      repairingOutTradeNo.value = ''
    }
  }

  function statusTagType(status: number) {
    if (status === 1) return 'success'
    if (status === 2) return 'info'
    if (status === 3) return 'warning'
    return 'danger'
  }

  function resetRecordFilters() {
    recordKeyword.value = ''
    recordStatus.value = 'all'
    recordUidKeyword.value = ''
    recordDateRange.value = []
    recordPage.value = 1
    void loadOrders()
  }

  function resolveActivityDayOfWeek(dayOfWeek: unknown, dayLabel: unknown) {
    const n = Number(dayOfWeek)
    if (Number.isFinite(n)) {
      if (n >= 0 && n <= 6) return Math.trunc(n)
      if (n >= 1 && n <= 7) return Math.trunc(n) % 7
    }

    const label = String(dayLabel || '').trim()
    const map: Array<[string, number]> = [
      ['周日', 0],
      ['星期日', 0],
      ['周天', 0],
      ['星期天', 0],
      ['周一', 1],
      ['星期一', 1],
      ['周二', 2],
      ['星期二', 2],
      ['周三', 3],
      ['星期三', 3],
      ['周四', 4],
      ['星期四', 4],
      ['周五', 5],
      ['星期五', 5],
      ['周六', 6],
      ['星期六', 6]
    ]
    for (const [key, value] of map) {
      if (label.includes(key)) return value
    }
    return 4
  }

  async function showActivityReminderIfNeeded() {
    if (
      activityReminderShowing ||
      !canOnlineRecharge.value ||
      typeof window === 'undefined' ||
      !overview.value?.activity
    ) {
      return
    }

    const activityEnabled = Boolean(activity.value?.enabled || activity.value?.open)
    if (!activityEnabled) return

    const eventDay = activityDayOfWeek.value
    const eventDayWord = weekdayShortLabels[eventDay]
    const now = new Date()
    const todayDay = now.getDay()
    const prevDay = (eventDay + 6) % 7

    let remindType = ''
    let reminderText = ''
    if (todayDay === prevDay) {
      remindType = 'preview'
      reminderText = `明天是疯狂星期${eventDayWord}活动，欢迎参与`
    } else if (todayDay === eventDay) {
      remindType = 'today'
      reminderText = `今天是疯狂星期${eventDayWord}活动欢迎参与`
    }
    if (!reminderText) return

    const storageKey = `${activityReminderStoragePrefix}:${eventDay}:${remindType}:${formatDateKey(now)}`
    try {
      if (window.localStorage.getItem(storageKey) === '1') return
      window.localStorage.setItem(storageKey, '1')
    } catch {
      // ignore storage errors and continue showing reminder once.
    }

    activityReminderShowing = true
    try {
      await ElMessageBox.alert(reminderText, '充值活动提醒', {
        type: 'info',
        confirmButtonText: '知道了'
      })
    } finally {
      activityReminderShowing = false
    }
  }

  function formatDateKey(date: Date) {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
  }

  async function copyText(text: string, label = '内容') {
    const value = (text || '').trim()
    if (!isCopyable(value)) {
      ElMessage.warning(`${label}为空，无法复制`)
      return
    }

    try {
      if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(value)
      } else {
        const input = document.createElement('textarea')
        input.value = value
        document.body.appendChild(input)
        input.select()
        document.execCommand('copy')
        document.body.removeChild(input)
      }
      ElMessage.success(`${label}已复制`)
    } catch {
      ElMessage.error(`${label}复制失败，请手动复制`)
    }
  }

  function isCopyable(value: string) {
    return value !== '' && value !== '-' && value !== '未设置'
  }

  function displayText(value: unknown) {
    const text = String(value ?? '').trim()
    return text || '未设置'
  }

  function formatPoint(value: number) {
    const num = Number(value || 0)
    if (!Number.isFinite(num)) return '0'
    const fixed = num.toFixed(2)
    return fixed.replace(/\.00$/, '').replace(/(\.\d)0$/, '$1')
  }
</script>
<style scoped lang="scss">
  .grzx-zxcz-page {
    width: 100%;
    min-height: 100%;
    overflow: visible;
    padding-bottom: 12px;
  }

  .page-grid {
    display: grid;
    grid-template-columns: minmax(360px, 1fr) minmax(0, 1.4fr);
    gap: 14px;
    align-items: start;
  }

  .left-col,
  .right-col {
    display: flex;
    flex-direction: column;
    gap: 14px;
    min-width: 0;
  }

  .panel-card {
    border: 1px solid var(--el-border-color-lighter);
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .title {
    font-size: 18px;
    font-weight: 700;
  }

  .balance-box {
    margin-bottom: 14px;
    border-radius: 10px;
    background: #f2f9ef;
    border: 1px solid #d8efce;
    color: #2f8a20;
    padding: 14px 16px;
  }

  .balance-title {
    font-size: 13px;
    color: #5f9f4d;
  }

  .balance-value {
    margin-top: 4px;
    font-size: 28px;
    line-height: 1.2;
    font-weight: 700;
  }

  .balance-tip {
    margin-top: 8px;
    font-size: 13px;
    color: #4a8f3a;
  }

  .form-row {
    margin-bottom: 14px;
  }

  .label {
    font-size: 14px;
    color: var(--el-text-color-regular);
    margin-bottom: 8px;
  }

  .preset-row {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  .amount-input {
    width: 100%;
  }

  .pay-alert {
    margin-bottom: 14px;
  }

  .preview-box {
    border-radius: 8px;
    background: #f5f8ff;
    border: 1px solid #dce8ff;
    color: #2d4f86;
    padding: 12px;
    margin-bottom: 12px;
    line-height: 1.8;
    font-size: 13px;
  }

  .preview-box b {
    font-size: 15px;
    font-weight: 700;
    color: #1d3f77;
  }

  .pay-now-btn {
    width: 100%;
    height: 42px;
    font-size: 16px;
    font-weight: 600;
    margin-bottom: 10px;
  }

  .rules-box {
    border-top: 1px solid var(--el-border-color-lighter);
    padding-top: 10px;
  }

  .rules-panel {
    padding-top: 2px;
  }

  .rules-panel .rules-box {
    border-top: none;
    padding-top: 0;
  }

  .rules-title {
    font-size: 14px;
    font-weight: 700;
    margin-bottom: 8px;
  }

  .rules-list {
    margin: 0;
    padding-left: 18px;
    color: var(--el-text-color-regular);
    line-height: 1.9;
    font-size: 13px;
  }

  .parent-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .parent-alert {
    margin-bottom: 2px;
  }

  .parent-descriptions {
    :deep(.el-descriptions__label) {
      width: 92px;
    }
  }

  .parent-line {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .kami-alert {
    margin-bottom: 12px;
  }

  .kami-panel {
    display: flex;
    gap: 10px;
  }

  .kami-tip {
    margin-top: 10px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .activity-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .activity-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .activity-item {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    background: var(--el-fill-color-extra-light);
    padding: 10px;
  }

  .activity-item .k {
    color: var(--el-text-color-secondary);
    font-size: 12px;
    margin-bottom: 6px;
  }

  .activity-item .v {
    font-size: 15px;
    font-weight: 600;
  }

  .record-card {
    min-height: 0;

    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-height: 0;
    }
  }

  .record-filters {
    margin-bottom: 10px;
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
  }

  .filter-item {
    width: 170px;
  }

  .filter-item-wide {
    width: 210px;
  }

  .filter-item-date {
    width: 280px;
    max-width: 100%;
  }

  .filter-item-date :deep(.el-date-editor.el-input__wrapper) {
    min-height: 32px;
    padding: 0 10px;
    font-size: 12px;
  }

  .filter-item-date :deep(.el-range-input) {
    font-size: 12px;
  }

  .record-actions {
    display: flex;
    gap: 10px;
  }

  .record-actions :deep(.el-button) {
    height: 32px;
    padding: 0 14px;
  }

  .record-table-wrap {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-height: 0;
  }

  :deep(.record-table) {
    flex: 1;
    min-height: 0;
  }

  :deep(.record-table .el-table__body .cell) {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .record-pagination {
    margin-top: auto;
    padding-top: 12px;
    display: flex;
    justify-content: center;
  }

  .record-pagination :deep(.el-select) {
    width: 102px !important;
  }

  .record-pagination.custom-pagination :deep(.el-pagination) {
    .btn-prev,
    .btn-next {
      background-color: transparent;
      border: 1px solid var(--art-gray-300);
      transition: border-color 0.15s;

      &:hover:not(.is-disabled) {
        color: var(--theme-color);
        border-color: var(--theme-color);
      }
    }

    li {
      box-sizing: border-box;
      font-weight: 400 !important;
      background-color: transparent;
      border: 1px solid var(--art-gray-300);
      transition: border-color 0.15s;

      &.is-active {
        font-weight: 400;
        color: #fff;
        background-color: var(--theme-color);
        border: 1px solid var(--theme-color);
      }

      &:hover:not(.is-disabled) {
        border-color: var(--theme-color);
      }
    }
  }

  .money-in {
    color: #1677ff;
    font-weight: 600;
  }

  .dialog-loading {
    text-align: center;
    padding: 24px 0;
    color: var(--el-text-color-secondary);
  }

  .qrcode-panel {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
  }

  .qrcode-amount {
    font-size: 26px;
    font-weight: 700;
    color: #16b777;
  }

  .qrcode-desc {
    color: var(--el-text-color-secondary);
  }

  .qrcode-box {
    width: 220px;
    height: 220px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    overflow: hidden;
  }

  .qrcode-box img {
    width: 100%;
    height: 100%;
  }

  .qrcode-empty {
    color: var(--el-text-color-secondary);
  }

  .qrcode-meta {
    width: 100%;
    background: var(--el-fill-color-extra-light);
    border-radius: 8px;
    padding: 10px;
    font-size: 13px;
    line-height: 1.8;
  }

  .qrcode-links {
    display: flex;
    gap: 16px;
  }

  .paid-lines {
    display: flex;
    flex-direction: column;
    gap: 6px;
    text-align: left;
  }

  @media (max-width: 1200px) {
    .page-grid {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 768px) {
    .filter-item {
      width: 100%;
    }

    .filter-item-wide {
      width: 100%;
    }

    .filter-item-date {
      width: 100%;
    }

    .record-actions {
      width: 100%;
    }

    .record-actions :deep(.el-button) {
      flex: 1;
    }

    .record-pagination {
      justify-content: center;
      overflow-x: auto;
    }

    .kami-panel {
      flex-direction: column;
    }
  }

  @media (width <= 640px) {
    .record-pagination :deep(.el-pagination) {
      display: flex;
      flex-wrap: wrap;
      gap: 15px 0;
      align-items: center;
      justify-content: center;
    }
  }
</style>
