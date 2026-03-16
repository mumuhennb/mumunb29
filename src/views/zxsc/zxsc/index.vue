<template>
  <div class="zxcz-zxsc-page" v-loading="loading">
    <ElAlert
      v-if="!shopOpenEnabled"
      type="error"
      :closable="false"
      show-icon
      class="lock-alert"
      title="在线商城已关闭"
      description="管理员已关闭在线商城，当前不可进行商城相关操作。"
    />

    <ElAlert
      v-if="balanceLocked"
      type="warning"
      :closable="false"
      show-icon
      class="lock-alert"
      title="当前余额未达到商城解锁门槛"
      :description="`当前余额 ${formatMoney(user.money, 3)}，解锁需 >= ${formatMoney(unlockMinBalance, 2)}`"
    />

    <ElRow :gutter="12" class="stats-grid">
      <ElCol :xs="24" :sm="12" :lg="6">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="stat-title">可提现余额</div>
            <span class="stat-icon icon-success">
              <ArtSvgIcon icon="ri:wallet-3-line" />
            </span>
          </div>
          <div class="stat-value money">{{ formatMoney(stats.withdrawable, 2) }}</div>
        </div>
      </ElCol>
      <ElCol :xs="24" :sm="12" :lg="6">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="stat-title">已上架商品</div>
            <span class="stat-icon icon-primary">
              <ArtSvgIcon icon="ri:archive-line" />
            </span>
          </div>
          <div class="stat-value">{{ stats.totalProducts }}</div>
        </div>
      </ElCol>
      <ElCol :xs="24" :sm="12" :lg="6">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="stat-title">今日订单</div>
            <span class="stat-icon icon-warning">
              <ArtSvgIcon icon="ri:calendar-check-line" />
            </span>
          </div>
          <div class="stat-value">{{ stats.todayOrders }}</div>
        </div>
      </ElCol>
      <ElCol :xs="24" :sm="12" :lg="6">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="stat-title">总订单数</div>
            <span class="stat-icon icon-info">
              <ArtSvgIcon icon="ri:file-list-3-line" />
            </span>
          </div>
          <div class="stat-value">{{ stats.totalOrders }}</div>
        </div>
      </ElCol>
    </ElRow>

    <div class="content-grid">
      <ElCard shadow="never" class="panel-card">
        <template #header>
          <div class="panel-head">
            <div class="panel-title">基础设置</div>
            <ElButton
              v-if="withdrawCfg.enabled && shopOpenEnabled"
              type="primary"
              size="small"
              class="withdraw-btn"
              :disabled="actionDisabled"
              @click="openWithdrawDialog"
            >
              提现申请
            </ElButton>
          </div>
        </template>

        <ElForm label-width="92px" class="form-block">
          <ElFormItem label="收款方式">
            <ElRadioGroup v-model="merchant.isdf" :disabled="actionDisabled">
              <ElRadio value="0">平台代收</ElRadio>
              <ElRadio value="1">自行收款</ElRadio>
            </ElRadioGroup>
          </ElFormItem>

          <ElFormItem label="前台公告">
            <ElInput
              v-model.trim="merchant.shopMsg"
              :disabled="actionDisabled"
              placeholder="请输入前台公告"
              maxlength="500"
              show-word-limit
            />
          </ElFormItem>

          <template v-if="merchant.isdf === '0'">
            <ElAlert
              type="info"
              :closable="false"
              show-icon
              class="inline-alert"
              title="平台代收模式"
              description="平台统一收款，回调后金额计入商户钱包，可在提现审核中处理。"
            />
            <ElFormItem label="提现账号">
              <ElInput
                v-model.trim="merchant.txAccount"
                :disabled="actionDisabled"
                placeholder="请输入提现支付宝账号"
              />
            </ElFormItem>
          </template>

          <template v-else>
            <ElAlert
              type="info"
              :closable="false"
              show-icon
              class="inline-alert"
              title="自行收款模式"
              description="请配置你自己的支付网关参数，并选择可用支付方式。"
            />
            <ElFormItem label="支付URL">
              <ElInput
                v-model.trim="merchant.codepayUrl"
                :disabled="actionDisabled"
                placeholder="例如：https://pay.example.com/submit.php"
              />
            </ElFormItem>
            <ElFormItem label="商户ID">
              <ElInput v-model.trim="merchant.codepayId" :disabled="actionDisabled" placeholder="请输入商户ID" />
            </ElFormItem>
            <ElFormItem label="商户密钥">
              <ElInput
                v-model.trim="merchant.codepayKey"
                :disabled="actionDisabled"
                type="password"
                show-password
                placeholder="请输入商户密钥"
              />
            </ElFormItem>
            <ElFormItem label="支付方式">
              <ElCheckboxGroup v-model="paymentMethods" :disabled="actionDisabled">
                <ElCheckbox value="wxpay">微信支付</ElCheckbox>
                <ElCheckbox value="alipay">支付宝</ElCheckbox>
                <ElCheckbox value="qqpay">QQ支付</ElCheckbox>
              </ElCheckboxGroup>
            </ElFormItem>
          </template>

          <ElFormItem class="action-row">
            <ElSpace wrap>
              <ElButton
                v-if="merchant.isdf === '1'"
                type="warning"
                plain
                :icon="Connection"
                :loading="testingPay"
                :disabled="actionDisabled"
                @click="handleTestPay"
              >
                测试支付配置
              </ElButton>
              <ElButton
                type="primary"
                :icon="EditPen"
                :loading="saving"
                :disabled="actionDisabled"
                @click="handleSave"
              >
                保存设置
              </ElButton>
            </ElSpace>
          </ElFormItem>
        </ElForm>
      </ElCard>

      <ElCard shadow="never" class="panel-card">
        <template #header>
          <div class="panel-title">商城配置</div>
        </template>

        <ElForm label-width="92px" class="form-block">
          <ElFormItem label="商城模板">
            <ElRadioGroup v-model="merchant.template" :disabled="actionDisabled">
              <ElRadio value="1">模板一</ElRadio>
              <ElRadio value="2">模板二</ElRadio>
            </ElRadioGroup>
          </ElFormItem>

          <ElFormItem label="邀请码">
            <ElInput v-model="yqm" readonly>
              <template #append>
                <ElTooltip content="重置邀请码" placement="top">
                  <ElButton
                    text
                    :icon="RefreshRight"
                    :disabled="actionDisabled"
                    :loading="refreshingYqm"
                    @click="handleRefreshYqm"
                  />
                </ElTooltip>
              </template>
            </ElInput>
          </ElFormItem>

          <ElFormItem label="当前账号">
            <ElInput :model-value="`${user.user || '-'} (${user.name || '-'})`" readonly />
          </ElFormItem>

          <ElFormItem label="商城链接">
            <ElInput :model-value="shopUrl" readonly>
              <template #append>
                <ElTooltip content="复制链接" placement="top">
                  <ElButton text :icon="CopyDocument" @click="copyShopLink" />
                </ElTooltip>
              </template>
            </ElInput>
          </ElFormItem>

          <ElFormItem>
            <ElSpace wrap>
              <ElButton :icon="View" @click="previewShop">预览商城</ElButton>
              <ElButton :icon="Grid" @click="openQrcode">查看二维码</ElButton>
            </ElSpace>
          </ElFormItem>

          <ElDivider />

          <ElDescriptions :column="1" border>
            <ElDescriptionsItem label="冻结金额">
              {{ formatMoney(stats.frozen, 2) }}
            </ElDescriptionsItem>
            <ElDescriptionsItem label="累计收入">
              {{ formatMoney(stats.totalIncome, 2) }}
            </ElDescriptionsItem>
            <ElDescriptionsItem label="提现费率">
              {{ Number(withdrawCfg.feeRate || 0).toFixed(2) }}%
            </ElDescriptionsItem>
            <ElDescriptionsItem label="最低提现">
              {{ formatMoney(withdrawCfg.minAmount, 2) }}
            </ElDescriptionsItem>
          </ElDescriptions>
        </ElForm>
      </ElCard>
    </div>

    <ElDialog
      v-model="previewDialogVisible"
      title="在线商城预览"
      width="980px"
      top="4vh"
      append-to-body
    >
      <div class="preview-link-row">
        <ElInput :model-value="shopUrl" readonly>
          <template #append>
            <ElTooltip content="复制链接" placement="top">
              <ElButton text :icon="CopyDocument" @click="copyShopLink" />
            </ElTooltip>
          </template>
        </ElInput>
      </div>

      <ElTabs v-model="previewTab" class="preview-tabs">
        <ElTabPane label="页面预览" name="preview">
          <div class="preview-tools">
            <ElButton :icon="View" @click="openShopInNewTab">新窗口打开</ElButton>
          </div>
          <iframe :src="previewFrameUrl" class="shop-preview-frame" title="在线商城预览" />
        </ElTabPane>
        <ElTabPane label="二维码" name="qrcode">
          <div class="qrcode-panel">
            <img
              v-if="qrcodeImageUrl && !qrcodeErrorTips"
              :src="qrcodeImageUrl"
              alt="商城二维码"
              class="qrcode-img"
              @error="handleQrcodeError"
            />
            <ElEmpty v-else description="二维码加载失败，请复制链接在浏览器打开" />
            <div class="qrcode-desc" :class="{ 'is-error': qrcodeErrorTips }">
              {{ qrcodeErrorTips || '请使用浏览器扫码访问商城链接' }}
            </div>
          </div>
        </ElTabPane>
      </ElTabs>
    </ElDialog>

    <ElDialog
      v-model="withdrawDialogVisible"
      title="提现申请"
      width="460px"
      :close-on-click-modal="false"
    >
      <ElForm label-width="96px">
        <ElFormItem label="提现金额">
          <ElInputNumber
            v-model="withdrawForm.money"
            :min="0.01"
            :step="0.01"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </ElFormItem>
        <ElFormItem label="提现方式">
          <ElRadioGroup v-model="withdrawForm.type">
            <ElRadio value="local">站内余额</ElRadio>
            <ElRadio value="alipay">支付宝</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
        <ElFormItem v-if="withdrawForm.type === 'alipay'" label="支付宝账号">
          <ElInput v-model.trim="withdrawForm.account" placeholder="请输入支付宝账号" />
        </ElFormItem>
      </ElForm>

      <ElAlert
        type="info"
        :closable="false"
        show-icon
        class="inline-alert"
        :description="`手续费 ${feeAmountText}，预计到账 ${netAmountText}`"
      />

      <template #footer>
        <ElButton @click="withdrawDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="withdrawing" @click="handleSubmitWithdraw">提交申请</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Connection, CopyDocument, Grid, EditPen, RefreshRight, View } from '@element-plus/icons-vue'
  import {
    fetchZxscConfig,
    fetchZxscStats,
    refreshZxscYqm,
    saveZxscConfig,
    submitZxscWithdraw,
    testZxscPay,
    type ZxscConfigData
  } from '@/api/zxcz/zxscapi'

  defineOptions({ name: 'ZxczZxsc' })

  const loading = ref(false)
  const saving = ref(false)
  const refreshingYqm = ref(false)
  const testingPay = ref(false)
  const withdrawing = ref(false)

  const balanceLocked = ref(false)
  const shopOpenEnabled = ref(true)
  const actionDisabled = computed(() => balanceLocked.value || !shopOpenEnabled.value)
  const unlockMinBalance = ref<number | string>(10)
  const yqm = ref('')
  const previewDialogVisible = ref(false)
  const previewTab = ref<'preview' | 'qrcode'>('preview')
  const qrcodeIndex = ref(0)
  const qrcodeErrorTips = ref('')

  const paymentMethods = ref<string[]>(['wxpay', 'alipay'])

  const user = reactive({
    uid: 0,
    user: '',
    name: '',
    yqm: '',
    money: 0
  })

  const merchant = reactive({
    shopMsg: '',
    isdf: '1' as '0' | '1',
    txAccount: '',
    codepayUrl: '',
    codepayId: '',
    codepayKey: '',
    template: '1' as '1' | '2' | string
  })

  const stats = reactive({
    withdrawable: 0,
    frozen: 0,
    totalIncome: 0,
    totalProducts: 0,
    todayOrders: 0,
    totalOrders: 0
  })

  const withdrawCfg = reactive({
    feeRate: 0,
    minAmount: 0,
    maxAmount: 0,
    enabled: true
  })

  const withdrawDialogVisible = ref(false)
  const withdrawForm = reactive({
    money: 0,
    type: 'local' as 'local' | 'alipay',
    account: ''
  })

  const withdrawMoney = computed(() => Number(withdrawForm.money || 0))
  const feeAmount = computed(() => {
    const rate = Number(withdrawCfg.feeRate || 0)
    const money = withdrawMoney.value
    if (money <= 0 || rate <= 0) return 0
    return Math.max(0, Number(((money * rate) / 100).toFixed(2)))
  })
  const netAmount = computed(() => Math.max(0, Number((withdrawMoney.value - feeAmount.value).toFixed(2))))
  const feeAmountText = computed(() => `${feeAmount.value.toFixed(2)} 元`)
  const netAmountText = computed(() => `${netAmount.value.toFixed(2)} 元`)

  const shopUrl = computed(() => {
    const code = String(yqm.value || '').trim()
    const template = String(merchant.template || '1')
    const host = window.location.host
    const protocol = window.location.protocol
    if (!code) return ''
    if (template === '2') {
      return `${protocol}//${host}/shop/t2/?yqm=${encodeURIComponent(code)}`
    }
    return `${protocol}//${host}/shop/?yqm=${encodeURIComponent(code)}`
  })

  const qrcodeCandidates = computed(() => {
    if (!shopUrl.value) return [] as string[]
    const text = encodeURIComponent(shopUrl.value)
    return [
      `https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=${text}`,
      `https://quickchart.io/qr?size=300&text=${text}`
    ]
  })

  const qrcodeImageUrl = computed(() => qrcodeCandidates.value[qrcodeIndex.value] || '')

  const previewFrameUrl = computed(() => shopUrl.value || 'about:blank')

  onMounted(async () => {
    await loadConfig()
  })

  async function loadConfig() {
    loading.value = true
    try {
      const data = await fetchZxscConfig()
      applyConfig(data)
    } catch (error: any) {
      ElMessage.error(error?.message || '加载商城配置失败')
    } finally {
      loading.value = false
    }
  }

  function applyConfig(data: ZxscConfigData) {
    user.uid = Number(data?.user?.uid || 0)
    user.user = String(data?.user?.user || '')
    user.name = String(data?.user?.name || '')
    user.yqm = String(data?.user?.yqm || '')
    user.money = Number(data?.user?.money || 0)

    yqm.value = user.yqm || String(data?.yqm || '')
    merchant.shopMsg = String(data?.merchant?.shopMsg || '')
    merchant.isdf = String(data?.merchant?.isdf || '1') === '0' ? '0' : '1'
    merchant.txAccount = String(data?.merchant?.txAccount || '')
    merchant.codepayUrl = String(data?.merchant?.codepayUrl || '')
    merchant.codepayId = String(data?.merchant?.codepayId || '')
    merchant.codepayKey = String(data?.merchant?.codepayKey || '')
    merchant.template = String(data?.merchant?.template || '1') === '2' ? '2' : '1'

    paymentMethods.value = String(data?.merchant?.paymentMethods || 'wxpay,alipay')
      .split(',')
      .map((x) => x.trim())
      .filter((x) => ['wxpay', 'alipay', 'qqpay'].includes(x))
    if (paymentMethods.value.length === 0) {
      paymentMethods.value = ['wxpay', 'alipay']
    }

    applyStats(data?.stats)
    withdrawCfg.feeRate = Number(data?.withdrawCfg?.feeRate || 0)
    withdrawCfg.minAmount = Number(data?.withdrawCfg?.minAmount || 0)
    withdrawCfg.maxAmount = Number(data?.withdrawCfg?.maxAmount || 0)
    withdrawCfg.enabled = Boolean(data?.withdrawCfg?.enabled ?? true)

    unlockMinBalance.value = Number(data?.unlockMinBalance || 10)
    shopOpenEnabled.value = Boolean(data?.shopOpenEnabled ?? true)
    balanceLocked.value = Boolean(data?.locked) && shopOpenEnabled.value
  }

  function applyStats(payload?: ZxscConfigData['stats']) {
    stats.withdrawable = Number(payload?.withdrawable || 0)
    stats.frozen = Number(payload?.frozen || 0)
    stats.totalIncome = Number(payload?.totalIncome || 0)
    stats.totalProducts = Number(payload?.totalProducts || 0)
    stats.todayOrders = Number(payload?.todayOrders || 0)
    stats.totalOrders = Number(payload?.totalOrders || 0)
  }

  async function refreshStats() {
    try {
      const data = await fetchZxscStats()
      applyStats(data as any)
      ElMessage.success('统计已刷新')
    } catch (error: any) {
      ElMessage.error(error?.message || '刷新失败')
    }
  }

  async function handleSave() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭，暂不可操作')
      return
    }
    if (balanceLocked.value) {
      ElMessage.warning('当前余额未达解锁门槛，暂不可操作')
      return
    }
    if (merchant.isdf === '0' && !merchant.txAccount.trim()) {
      ElMessage.warning('平台代收模式请填写提现账号')
      return
    }
    if (merchant.isdf === '1') {
      if (!merchant.codepayUrl.trim() || !merchant.codepayId.trim() || !merchant.codepayKey.trim()) {
        ElMessage.warning('自行收款模式请填写完整支付配置')
        return
      }
      if (paymentMethods.value.length === 0) {
        ElMessage.warning('请至少选择一种支付方式')
        return
      }
    }

    saving.value = true
    try {
      const res = await saveZxscConfig({
        shopMsg: merchant.shopMsg,
        isdf: merchant.isdf,
        txAccount: merchant.txAccount,
        codepayUrl: merchant.codepayUrl,
        codepayId: merchant.codepayId,
        codepayKey: merchant.codepayKey,
        paymentMethods: paymentMethods.value.join(','),
        template: merchant.template
      })
      if (res?.yqm) {
        yqm.value = String(res.yqm)
      }
      ElMessage.success(res?.msg || '保存成功')
      await refreshStats()
    } catch (error: any) {
      ElMessage.error(error?.message || '保存失败')
    } finally {
      saving.value = false
    }
  }

  async function handleRefreshYqm() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭，暂不可操作')
      return
    }
    if (balanceLocked.value) {
      ElMessage.warning('当前余额未达解锁门槛，暂不可操作')
      return
    }
    await ElMessageBox.confirm('重置后旧商城链接会失效，确认继续吗？', '重置邀请码', {
      type: 'warning'
    })
    refreshingYqm.value = true
    try {
      const res = await refreshZxscYqm()
      yqm.value = String(res?.yqm || '')
      ElMessage.success(res?.msg || '邀请码已重置')
    } catch (error: any) {
      ElMessage.error(error?.message || '重置失败')
    } finally {
      refreshingYqm.value = false
    }
  }

  async function handleTestPay() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭，暂不可操作')
      return
    }
    if (balanceLocked.value) {
      ElMessage.warning('当前余额未达解锁门槛，暂不可操作')
      return
    }
    if (merchant.isdf !== '1') {
      ElMessage.warning('平台代收模式无需测试自收支付配置')
      return
    }
    const type = (paymentMethods.value[0] || 'wxpay') as 'wxpay' | 'alipay' | 'qqpay'
    testingPay.value = true
    try {
      const res = await testZxscPay({
        codepayUrl: merchant.codepayUrl,
        codepayId: merchant.codepayId,
        codepayKey: merchant.codepayKey,
        type
      })
      ElMessage.success(`${res?.msg || '测试成功'}（${res?.status ?? '-'}）`)
    } catch (error: any) {
      ElMessage.error(error?.message || '测试失败')
    } finally {
      testingPay.value = false
    }
  }

  function openWithdrawDialog() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭，暂不可操作')
      return
    }
    if (balanceLocked.value) {
      ElMessage.warning('当前余额未达解锁门槛，暂不可操作')
      return
    }
    if (!withdrawCfg.enabled) {
      ElMessage.warning('提现功能已关闭')
      return
    }
    withdrawForm.money = Number(stats.withdrawable || 0)
    withdrawForm.type = 'local'
    withdrawForm.account = merchant.txAccount || ''
    withdrawDialogVisible.value = true
  }

  async function handleSubmitWithdraw() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭，暂不可操作')
      return
    }
    if (balanceLocked.value) {
      ElMessage.warning('当前余额未达解锁门槛，暂不可操作')
      return
    }
    if (!withdrawCfg.enabled) {
      ElMessage.warning('提现功能已关闭')
      return
    }
    if (withdrawMoney.value <= 0) {
      ElMessage.warning('请输入正确的提现金额')
      return
    }
    if (withdrawMoney.value > Number(stats.withdrawable || 0)) {
      ElMessage.warning('提现金额不能超过可提现余额')
      return
    }
    if (Number(withdrawCfg.minAmount || 0) > 0 && withdrawMoney.value < Number(withdrawCfg.minAmount || 0)) {
      ElMessage.warning(`提现金额不能低于 ${formatMoney(withdrawCfg.minAmount, 2)}`)
      return
    }
    if (Number(withdrawCfg.maxAmount || 0) > 0 && withdrawMoney.value > Number(withdrawCfg.maxAmount || 0)) {
      ElMessage.warning(`提现金额不能超过 ${formatMoney(withdrawCfg.maxAmount, 2)}`)
      return
    }
    if (withdrawForm.type === 'alipay' && !withdrawForm.account.trim()) {
      ElMessage.warning('请输入支付宝账号')
      return
    }

    withdrawing.value = true
    try {
      const res = await submitZxscWithdraw({
        money: Number(withdrawMoney.value.toFixed(2)),
        type: withdrawForm.type,
        account: withdrawForm.type === 'alipay' ? withdrawForm.account : ''
      })
      ElMessage.success(res?.msg || '提现申请提交成功')
      withdrawDialogVisible.value = false
      await refreshStats()
    } catch (error: any) {
      ElMessage.error(error?.message || '提现申请失败')
    } finally {
      withdrawing.value = false
    }
  }

  function openPreviewDialog(tab: 'preview' | 'qrcode') {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭')
      return
    }
    if (!shopUrl.value) {
      ElMessage.warning('商城链接为空')
      return
    }
    previewTab.value = tab
    if (tab === 'qrcode') {
      resetQrcodeState()
    }
    previewDialogVisible.value = true
  }

  function previewShop() {
    openPreviewDialog('preview')
  }

  function openQrcode() {
    openPreviewDialog('qrcode')
  }

  function resetQrcodeState() {
    qrcodeIndex.value = 0
    qrcodeErrorTips.value = ''
  }

  function handleQrcodeError() {
    if (qrcodeIndex.value < qrcodeCandidates.value.length - 1) {
      qrcodeIndex.value += 1
      return
    }
    qrcodeErrorTips.value = '二维码加载失败，请复制链接在浏览器中打开'
  }

  function openShopInNewTab() {
    if (!shopOpenEnabled.value) {
      ElMessage.warning('在线商城已关闭')
      return
    }
    if (!shopUrl.value) {
      ElMessage.warning('商城链接为空')
      return
    }
    window.open(shopUrl.value, '_blank')
  }

  async function copyShopLink() {
    if (!shopUrl.value) {
      ElMessage.warning('商城链接为空')
      return
    }
    try {
      await navigator.clipboard.writeText(shopUrl.value)
      ElMessage.success('链接已复制')
    } catch {
      const input = document.createElement('input')
      input.value = shopUrl.value
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
      ElMessage.success('链接已复制')
    }
  }

  function formatMoney(val: string | number, scale = 2) {
    const num = Number(val || 0)
    return Number.isFinite(num) ? num.toFixed(scale) : (0).toFixed(scale)
  }
</script>

<style scoped lang="scss">
  .zxcz-zxsc-page {
    padding-inline: clamp(4px, 1.2vw, 10px);
    padding-bottom: 8px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .lock-alert {
    margin-bottom: 0;
  }

  .stats-grid {
    margin-top: 0;
  }

  .stat-item {
    min-height: 132px;
    padding: 14px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--el-color-primary) 8%, var(--el-bg-color-overlay) 92%) 0%,
      var(--el-bg-color-overlay) 100%
    );
    box-shadow: var(--el-box-shadow-lighter);
    display: flex;
    flex-direction: column;

    .stat-meta {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 10px;
    }

    .stat-title {
      color: var(--el-text-color-secondary);
      font-size: 13px;
    }

    .stat-icon {
      width: 28px;
      height: 28px;
      border-radius: 8px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 16px;
    }

    .icon-primary {
      color: var(--el-color-primary);
      background: color-mix(in srgb, var(--el-color-primary) 14%, var(--el-bg-color-overlay) 86%);
    }

    .icon-warning {
      color: var(--el-color-warning);
      background: color-mix(in srgb, var(--el-color-warning) 16%, var(--el-bg-color-overlay) 84%);
    }

    .icon-success {
      color: var(--el-color-success);
      background: color-mix(in srgb, var(--el-color-success) 16%, var(--el-bg-color-overlay) 84%);
    }

    .icon-info {
      color: var(--el-color-info);
      background: color-mix(in srgb, var(--el-color-info) 16%, var(--el-bg-color-overlay) 84%);
    }

    .stat-value {
      margin-bottom: 8px;
      color: var(--el-text-color-primary);
      font-size: 28px;
      font-weight: 700;
      line-height: 1;

      &.money {
        color: var(--el-color-success);
      }
    }

  }

  .content-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
  }

  .panel-card {
    min-height: 540px;
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
  }

  .panel-title {
    color: var(--el-text-color-primary);
    font-size: 15px;
    font-weight: 700;
  }

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;

    .withdraw-btn {
      height: 32px;
      padding: 0 12px;
      font-size: 13px;
      border-radius: 8px;
    }
  }

  .form-block {
    .inline-alert {
      margin-bottom: 12px;
    }

    .action-row :deep(.el-form-item__content) {
      justify-content: flex-start;
    }
  }

  .preview-link-row {
    margin-bottom: 10px;
  }

  .preview-tabs {
    :deep(.el-tabs__content) {
      min-height: 520px;
    }
  }

  .preview-tools {
    margin-bottom: 10px;
    display: flex;
    justify-content: flex-end;
  }

  .shop-preview-frame {
    width: 100%;
    height: 460px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-bg-color-overlay);
  }

  .qrcode-panel {
    height: 500px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 12px;
  }

  .qrcode-img {
    width: 240px;
    height: 240px;
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-overlay);
    object-fit: contain;
  }

  .qrcode-desc {
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .qrcode-desc.is-error {
    color: var(--el-color-danger);
  }

  @media (max-width: 1200px) {
    .content-grid {
      grid-template-columns: 1fr;
    }

    .panel-card {
      min-height: auto;
    }
  }

  @media (max-width: 768px) {
    .shop-preview-frame {
      height: 58vh;
    }

    .preview-tools {
      justify-content: flex-start;
    }

    .qrcode-panel {
      height: auto;
      padding: 20px 0;
    }
  }
</style>
