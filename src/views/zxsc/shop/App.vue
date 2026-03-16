<template>
  <div class="shop-page" :class="templateClass">
    <div class="shop-shell">
      <ElAlert
        v-if="statusText"
        :type="statusType"
        :title="statusText"
        show-icon
        :closable="true"
        class="status-alert"
        @close="statusText = ''"
      />

      <ElCard shadow="never" class="entry-card">
        <div class="entry-switch">
          <button type="button" class="entry-btn" :class="{ active: activePanel === 'order' }" @click="switchPanel('order')">
            <Promotion class="entry-icon" />
            <span>在线下单</span>
          </button>
          <button type="button" class="entry-btn" :class="{ active: activePanel === 'query' }" @click="switchPanel('query')">
            <Search class="entry-icon" />
            <span>查询订单</span>
          </button>
        </div>
      </ElCard>

      <ElCard v-show="activePanel === 'order'" shadow="never" class="panel-card">
        <template #header>
          <div class="panel-head">
            <span>在线下单</span>
            <ElTag size="small" effect="plain" type="info">{{ shopName }}</ElTag>
          </div>
        </template>

        <ElForm label-position="top" class="order-form">
          <ElFormItem label="商品平台">
            <ElSelect
              v-model="form.cid"
              class="goods-select"
              popper-class="shop-goods-popper"
              placeholder="请选择商品平台"
              filterable
              remote
              default-first-option
              remote-show-suffix
              reserve-keyword
              clearable
              :value-on-clear="null"
              :remote-method="handleGoodsRemoteSearch"
              :loading="loadingGoods"
              @visible-change="handleGoodsDropdownVisible"
            >
              <ElOption v-for="item in goods" :key="item.cid" :label="goodsOptionLabel(item)" :value="item.cid" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem label="账号模式" class="mode-form-item">
            <ElRadioGroup v-model="accountMode" size="small">
              <ElRadioButton value="single">单个账号</ElRadioButton>
              <ElRadioButton value="batch">批量账号</ElRadioButton>
            </ElRadioGroup>
          </ElFormItem>

          <ElFormItem label="学校">
            <ElInput
              v-model.trim="form.school"
              :placeholder="accountMode === 'single' ? '可选，不填自动识别' : '批量模式可留空，也可写在每行最前面'"
              clearable
            />
          </ElFormItem>

          <template v-if="accountMode === 'single'">
            <ElFormItem label="账号">
              <ElInput v-model.trim="form.account" placeholder="请输入账号" clearable />
            </ElFormItem>
            <ElFormItem label="密码">
              <ElInput v-model.trim="form.password" type="password" show-password placeholder="请输入密码" />
            </ElFormItem>
          </template>
          <template v-else>
            <ElFormItem label="批量账号">
              <ElInput
                v-model="batchUserinfo"
                type="textarea"
                :rows="6"
                placeholder="每行一条：学校(可选) 账号 密码&#10;示例1：账号 密码&#10;示例2：某某大学 账号 密码"
              />
              <div class="batch-hint">批量模式支持多行账号信息，查课时会逐行处理。</div>
            </ElFormItem>
          </template>

          <ElFormItem v-if="selectedGoods" label="商品说明" class="goods-content-item">
            <div class="goods-content" v-html="selectedGoodsContentHtml"></div>
          </ElFormItem>
        </ElForm>

        <div class="action-row">
          <ElButton type="primary" :icon="Search" :loading="queryingCourses" :disabled="submittingOrder" @click="handleQueryCourses">
            查课
          </ElButton>
          <ElButton type="success" :icon="Promotion" :loading="submittingOrder" :disabled="queryingCourses" @click="handleCreateOrder">
            提交支付
          </ElButton>
        </div>

        <div class="summary-row">
          <div>已选课程：<b>{{ selectedCourses.length }}</b> 门</div>
          <div>应付金额：<b>￥{{ totalPrice }}</b></div>
        </div>

        <div v-if="queryReports.length" class="query-report">
          <div v-for="report in queryReports" :key="report.key" class="query-report-item" :class="{ ok: report.ok, bad: !report.ok }">
            <span class="report-account">{{ report.label }}</span>
            <span class="report-msg">{{ report.msg }}</span>
          </div>
        </div>

        <ElTable
          ref="courseTableRef"
          class="shop-table"
          :data="courses"
          row-key="__key"
          stripe
          border
          height="330"
          @selection-change="handleCourseSelectionChange"
        >
          <ElTableColumn type="selection" width="52" />
          <ElTableColumn prop="accountLabel" label="账号" min-width="170" show-overflow-tooltip />
          <ElTableColumn prop="name" label="课程名称" min-width="220" show-overflow-tooltip />
          <ElTableColumn prop="kcjs" label="课程说明" min-width="220" show-overflow-tooltip />
        </ElTable>

        <div v-if="selectedCourseRemarks.length" class="course-desc-box">
          <div class="course-desc-title">已选课程说明</div>
          <div class="course-desc-list">
            <div v-for="item in selectedCourseRemarks" :key="item.key" class="course-desc-item">
              <div class="course-desc-name">{{ item.name }}</div>
              <div class="course-desc-text">{{ item.kcjs }}</div>
            </div>
          </div>
        </div>
      </ElCard>

      <ElCard v-show="activePanel === 'query'" shadow="never" class="panel-card">
        <template #header>
          <div class="panel-head">
            <span>订单查询</span>
          </div>
        </template>

        <div class="search-row">
          <ElInput v-model.trim="keyword" placeholder="请输入账号或订单号" clearable @keyup.enter="loadOrders(true)">
            <template #append>
              <ElButton :icon="Search" @click="loadOrders(true)">查询</ElButton>
            </template>
          </ElInput>
        </div>

        <div v-if="!queryTouched" class="empty-tip">请输入账号或订单号后再查询</div>
        <div v-else-if="loadingOrders" class="order-loading">查询中...</div>
        <div v-else-if="orders.length === 0" class="empty-tip">未找到相关订单</div>
        <div v-else class="order-list">
          <article v-for="order in orders" :key="order.id" class="order-card">
            <header class="order-head">
              <div class="order-course">{{ order.courseName || '未命名课程' }}</div>
              <ElTag :type="orderTagType(order.status)" effect="plain" size="small">{{ order.statusText || order.status }}</ElTag>
            </header>

            <div class="order-meta">
              <span>订单号：{{ order.outTradeNo }}</span>
              <span>账号：{{ order.buyerAccount }}</span>
              <span v-if="order.school">学校：{{ order.school }}</span>
              <span>金额：￥{{ money(order.payAmount) }}</span>
              <span>下单时间：{{ order.createTime || '-' }}</span>
            </div>

            <div v-if="order.linkedOrders?.length" class="linked-list">
              <div v-for="linked in order.linkedOrders" :key="`${order.id}-${linked.oid}`" class="linked-item">
                <div class="linked-head">
                  <span class="linked-account">{{ linked.account || order.buyerAccount }}</span>
                  <ElTag :type="linkedOrderTagType(linked.status)" effect="plain" size="small">{{ linked.status || '待处理' }}</ElTag>
                </div>
                <div class="linked-progress">
                  <ElProgress :percentage="progressPercent(linked.process)" :show-text="false" :stroke-width="7" />
                  <span class="linked-progress-text">{{ linked.process || '-' }}</span>
                </div>
                <div class="linked-remarks">{{ linked.remarks || '暂无日志' }}</div>
              </div>
            </div>
            <div v-else class="linked-empty">暂未生成业务订单进度，支付成功后会自动更新。</div>

            <div class="order-actions">
              <ElButton text :icon="View" @click="checkOrderStatus(order.outTradeNo)">查状态</ElButton>
              <ElButton v-if="order.status === 'pending'" text :icon="CreditCard" @click="openPayMethodDialog('repay', order.outTradeNo)">重新支付</ElButton>
              <ElButton v-if="order.status === 'completed'" text :icon="Refresh" @click="orderAction('sync', order.id)">同步</ElButton>
              <ElButton v-if="order.status === 'completed' || order.status === 'failed'" text :icon="RefreshRight" @click="orderAction('retry', order.id)">补刷</ElButton>
            </div>
          </article>
        </div>
      </ElCard>

      <ElDialog
        v-model="payDialogVisible"
        title="选择支付方式"
        width="420px"
        :close-on-click-modal="false"
        destroy-on-close
      >
        <div class="pay-method-dialog">
          <div v-if="payDialogMode === 'repay'" class="dialog-tip">订单号：{{ payDialogOutTradeNo || '-' }}</div>
          <ElRadioGroup v-model="payDialogType" class="pay-method-radio-group">
            <ElRadio v-for="item in paymentMethods" :key="item" :value="item">{{ payTypeLabel(item) }}</ElRadio>
          </ElRadioGroup>
        </div>
        <template #footer>
          <ElButton @click="payDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="payDialogLoading" @click="confirmPayMethod">确认并前往支付</ElButton>
        </template>
      </ElDialog>

      <ElDialog
        v-model="noticeDialogVisible"
        title="在线商城公告"
        width="520px"
        :close-on-click-modal="true"
      >
        <div class="notice-dialog-content" v-html="noticeDialogHtml"></div>
        <template #footer>
          <ElButton type="primary" @click="noticeDialogVisible = false">我知道了</ElButton>
        </template>
      </ElDialog>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
  import type { MessageHandler, TableInstance } from 'element-plus'
  import { ElMessage } from 'element-plus'
  import { CreditCard, Promotion, Refresh, RefreshRight, Search, View } from '@element-plus/icons-vue'

  interface ShopGoods {
    cid: number
    title: string
    price: number
    content?: string
  }

  interface ShopCourse {
    id: string
    name: string
    kcjs?: string
    __key: string
    accountKey: string
    account: string
    password: string
    school: string
    accountLabel: string
  }

  interface ShopLinkedOrder {
    oid: number
    courseName: string
    status: string
    process: string
    remarks: string
    account: string
    school: string
    platform: string
    createTime: string
    updateTime: string
  }

  interface ShopOrder {
    id: number
    outTradeNo: string
    buyerAccount: string
    school: string
    courseName: string
    payAmount: number
    status: string
    statusText: string
    createTime: string
    linkedOrders?: ShopLinkedOrder[]
  }

  interface QueryReport {
    key: string
    label: string
    ok: boolean
    msg: string
  }

  interface RespData<T> {
    code: number
    msg: string
    data: T
  }

  interface ParsedAccountLine {
    key: string
    school: string
    account: string
    password: string
    label: string
  }

  interface ShopFormState {
    cid: number | null
    school: string
    account: string
    password: string
  }

  const query = new URLSearchParams(window.location.search)
  const identity = {
    code: query.get('code') || '',
    yqm: query.get('yqm') || '',
    uid: Number.parseInt(query.get('uid') || '0', 10) || 0
  }

  const templateFromDom = Number(document.getElementById('shop-app')?.getAttribute('data-template') || 0)
  const template = ref(templateFromDom || (window.location.pathname.includes('/shop/t2/') ? 2 : 1))
  const templateClass = computed(() => `template-${template.value === 2 ? 2 : 1}`)

  const shopName = ref('在线商城')
  const shopNotice = ref('')

  const statusText = ref('')
  const statusType = ref<'success' | 'error' | 'warning' | 'info'>('info')

  const activePanel = ref<'order' | 'query'>('order')
  const accountMode = ref<'single' | 'batch'>('single')
  const batchUserinfo = ref('')

  const goods = ref<ShopGoods[]>([])
  const courses = ref<ShopCourse[]>([])
  const selectedCourses = ref<ShopCourse[]>([])
  const orders = ref<ShopOrder[]>([])
  const queryReports = ref<QueryReport[]>([])
  const loadingGoods = ref(false)
  const goodsKeyword = ref('')
  const goodsPage = ref(1)
  const goodsSize = 100
  const goodsTotal = ref(0)

  const paymentMethods = ref<string[]>([])
  const payType = ref('')
  const payDialogVisible = ref(false)
  const payDialogMode = ref<'create' | 'repay'>('create')
  const payDialogType = ref('')
  const payDialogOutTradeNo = ref('')
  const payDialogLoading = ref(false)

  const noticeDialogVisible = ref(false)

  const keyword = ref('')
  const queryTouched = ref(false)
  const queryingCourses = ref(false)
  const submittingOrder = ref(false)
  const loadingOrders = ref(false)
  const queryingNotice = ref<MessageHandler | null>(null)

  const courseTableRef = ref<TableInstance>()
  let pollingTimer: number | null = null
  let goodsDropdownWrap: HTMLElement | null = null
  let goodsScrollRaf = 0

  const form = ref<ShopFormState>({
    cid: null,
    school: '',
    account: '',
    password: ''
  })

  const selectedGoods = computed(() => goods.value.find((x) => Number(x.cid) === Number(form.value.cid)) || null)
  const totalPrice = computed(() => money((Number(selectedGoods.value?.price || 0) * selectedCourses.value.length).toFixed(2)))
  const goodsHasMore = computed(() => goods.value.length < goodsTotal.value)
  const selectedCourseRemarks = computed(() => {
    const map = new Map<string, { key: string; name: string; kcjs: string }>()
    selectedCourses.value.forEach((course) => {
      const remark = String(course.kcjs || '').trim()
      if (!remark) return
      map.set(course.__key, {
        key: course.__key,
        name: `${course.accountLabel} - ${course.name}`,
        kcjs: remark
      })
    })
    return Array.from(map.values())
  })

  const selectedGoodsContentHtml = computed(() => {
    const raw = String((selectedGoods.value as any)?.content || '').trim()
    if (!raw) return '<span class="empty-content">该商品暂无说明</span>'
    return sanitizeHtmlForView(raw)
  })

  const noticeDialogHtml = computed(() => {
    const raw = String(shopNotice.value || '').trim()
    if (!raw) return '<span class="empty-content">暂无公告</span>'
    return sanitizeHtmlForView(raw)
  })

  const outTradeNoFromQuery = query.get('outTradeNo') || ''

  function setStatus(text: string, type: 'success' | 'error' | 'warning' | 'info' = 'error') {
    statusText.value = text
    statusType.value = type
  }

  function money(value: number | string) {
    const num = Number(value || 0)
    if (!Number.isFinite(num)) return '0.00'
    return num.toFixed(2)
  }

  function ellipsis(text: string, max = 36) {
    const value = String(text || '').trim()
    if (!value) return ''
    return value.length > max ? `${value.slice(0, max)}...` : value
  }

  function goodsOptionLabel(item: ShopGoods) {
    return `${ellipsis(item.title || '', 36)} ￥${money(item.price)}`
  }

  function payTypeLabel(type: string) {
    if (type === 'wxpay') return '微信支付'
    if (type === 'alipay') return '支付宝'
    if (type === 'qqpay') return 'QQ支付'
    if (type === 'usdt') return 'USDT'
    return type
  }

  function orderTagType(status: string) {
    if (status === 'completed' || status === 'paid') return 'success'
    if (status === 'failed' || status === 'closed') return 'danger'
    if (status === 'pending') return 'warning'
    return 'info'
  }

  function linkedOrderTagType(status: string) {
    const text = String(status || '').toLowerCase()
    if (text.includes('完成') || text.includes('success')) return 'success'
    if (text.includes('异常') || text.includes('失败') || text.includes('failed')) return 'danger'
    if (text.includes('进行') || text.includes('处理中')) return 'info'
    return 'warning'
  }

  function progressPercent(str: string) {
    if (typeof str !== 'string') return 0
    const fuzzy = str.match(/(\d{1,3}(?:\.\d+)?)\s*%?/)
    if (!fuzzy) return 0
    let num = Number.parseFloat(fuzzy[1])
    if (num < 0) num = 0
    if (num > 100) num = 100
    return num
  }

  function escapeHtml(input: string) {
    return input
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;')
  }

  function decodeHtmlEntities(input: string) {
    const host = document.createElement('textarea')
    host.innerHTML = input
    return host.value
  }

  function sanitizeHtmlForView(raw: string) {
    const text = String(raw || '').replace(/\r\n?/g, '\n').trim()
    if (!text) return ''

    const decoded = decodeHtmlEntities(text)
    const normalized = /<\/?[a-z][\s\S]*>/i.test(decoded) ? decoded : text
    const hasHtml = /<\/?[a-z][\s\S]*>/i.test(normalized)
    if (!hasHtml) {
      return escapeHtml(decoded).replace(/\n/g, '<br />')
    }

    const host = document.createElement('div')
    host.innerHTML = normalized
    host.querySelectorAll('script,style,iframe,object,embed,meta,link').forEach((node) => node.remove())
    host.querySelectorAll('*').forEach((node) => {
      Array.from(node.attributes).forEach((attr) => {
        const name = attr.name.toLowerCase()
        const value = String(attr.value || '')
        if (name.startsWith('on')) {
          node.removeAttribute(attr.name)
          return
        }
        if ((name === 'href' || name === 'src') && /^\s*javascript:/i.test(value)) {
          node.removeAttribute(attr.name)
        }
      })
    })
    return host.innerHTML.replace(/\n/g, '<br />')
  }

  function normalizeAccountLabel(school: string, account: string) {
    return [school, account].filter(Boolean).join(' ')
  }

  function normalizeBatchAccountLines(input: string) {
    const lines = String(input || '')
      .replace(/\r\n/g, '\n')
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean)
    const list: ParsedAccountLine[] = []
    const seen = new Set<string>()
    let invalidCount = 0
    lines.forEach((line, index) => {
      const parts = line.split(/\s+/).filter(Boolean)
      if (parts.length < 2) {
        invalidCount += 1
        return
      }
      const account = parts[parts.length - 2]
      const password = parts[parts.length - 1]
      const school = parts.slice(0, -2).join(' ') || form.value.school.trim()
      const key = `${school}|${account}|${password}`
      if (seen.has(key)) return
      seen.add(key)
      list.push({
        key: `${key}|${index}`,
        school,
        account,
        password,
        label: normalizeAccountLabel(school, account)
      })
    })
    return { list, invalidCount }
  }
  function singleAccountLine() {
    const account = String(form.value.account || '').trim()
    const password = String(form.value.password || '').trim()
    const school = String(form.value.school || '').trim()
    if (!account || !password) return null
    return {
      key: `${school}|${account}|${password}`,
      school,
      account,
      password,
      label: normalizeAccountLabel(school, account)
    } as ParsedAccountLine
  }

  function resolveSelectedSubmitContext() {
    if (!selectedCourses.value.length) {
      throw new Error('请至少选择一门课程')
    }
    const first = selectedCourses.value[0]
    const mixed = selectedCourses.value.some((item) => item.accountKey !== first.accountKey)
    if (mixed) {
      throw new Error('暂不支持跨账号合并支付，请按账号分别提交')
    }
    return {
      school: first.school,
      account: first.account,
      password: first.password,
      courses: selectedCourses.value.map((x) => ({ id: x.id, name: x.name, kcjs: x.kcjs || '' }))
    }
  }

  function openQueryingNotice(total: number) {
    closeQueryingNotice()
    queryingNotice.value = ElMessage({
      type: 'info',
      showClose: true,
      duration: 0,
      message: total > 1 ? `查课中...（${total}条）` : '查课中...'
    })
  }

  function closeQueryingNotice() {
    if (!queryingNotice.value) return
    queryingNotice.value.close()
    queryingNotice.value = null
  }

  function buildIdentityPayload() {
    const payload: Record<string, any> = {}
    if (identity.code) payload.code = identity.code
    if (identity.yqm) payload.yqm = identity.yqm
    if (identity.uid > 0) payload.uid = identity.uid
    return payload
  }

  async function apiGet<T>(url: string, params?: Record<string, any>) {
    const search = new URLSearchParams()
    Object.entries(params || {}).forEach(([k, v]) => {
      if (v === undefined || v === null || v === '') return
      search.set(k, String(v))
    })
    const queryString = search.toString()
    const endpoint = queryString ? `${url}${url.includes('?') ? '&' : '?'}${queryString}` : url
    const resp = await fetch(endpoint, { credentials: 'include' })
    const json = (await resp.json()) as RespData<T>
    if (!resp.ok || json.code !== 200) {
      throw new Error(json?.msg || '请求失败')
    }
    return json.data
  }

  async function apiPost<T>(url: string, body?: Record<string, any>) {
    const resp = await fetch(url, {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body || {})
    })
    const json = (await resp.json()) as RespData<T>
    if (!resp.ok || json.code !== 200) {
      throw new Error(json?.msg || '请求失败')
    }
    return json.data
  }

  async function loadInfo() {
    const data: any = await apiGet('/api/zxcz/public/info', buildIdentityPayload())
    shopName.value = data?.shop?.shopName || '在线商城'
    shopNotice.value = data?.shop?.shopNotice || ''
    if (shopName.value) {
      document.title = shopName.value
    }

    goods.value = Array.isArray(data?.goods) ? data.goods : []
    goodsKeyword.value = ''
    goodsPage.value = 1
    goodsTotal.value = Number(data?.goodsTotal || goods.value.length || 0)
    paymentMethods.value = normalizeEnabledPayMethods(Array.isArray(data?.paymentMethods) ? data.paymentMethods : [])
    payType.value = String(data?.defaultPayMethod || '').trim().toLowerCase()
    if (!paymentMethods.value.includes(payType.value)) {
      payType.value = paymentMethods.value[0] || ''
    }

    courses.value = []
    selectedCourses.value = []
    queryReports.value = []

    if (String(shopNotice.value || '').trim()) {
      noticeDialogVisible.value = true
    }
  }

  async function loadGoodsPage(reset = false) {
    if (loadingGoods.value) return
    if (!reset && !goodsHasMore.value) return
    loadingGoods.value = true
    try {
      const nextPage = reset ? 1 : goodsPage.value + 1
      const data: any = await apiGet('/api/zxcz/public/goods', {
        ...buildIdentityPayload(),
        keyword: goodsKeyword.value,
        page: nextPage,
        size: goodsSize
      })
      const rows: ShopGoods[] = Array.isArray(data?.list) ? data.list : []
      goodsTotal.value = Number(data?.total || 0)
      goodsPage.value = Number(data?.page || nextPage)
      if (reset) {
        const hasSelectedCid = form.value.cid !== null
        const current = hasSelectedCid
          ? goods.value.find((item) => Number(item.cid) === Number(form.value.cid))
          : null
        const hasCurrent = hasSelectedCid
          ? rows.some((item) => Number(item.cid) === Number(form.value.cid))
          : false
        goods.value = current && !hasCurrent ? [current, ...rows] : rows
      } else if (rows.length > 0) {
        const merged = new Map<number, ShopGoods>()
        goods.value.forEach((item) => merged.set(Number(item.cid), item))
        rows.forEach((item) => merged.set(Number(item.cid), item))
        goods.value = Array.from(merged.values())
      }
    } catch (error: any) {
      setStatus(error?.message || '加载商品失败', 'error')
    } finally {
      loadingGoods.value = false
    }
  }

  function handleGoodsRemoteSearch(value: string) {
    goodsKeyword.value = String(value || '').trim()
    void loadGoodsPage(true)
  }

  function detachGoodsDropdownScroll() {
    if (!goodsDropdownWrap) return
    goodsDropdownWrap.removeEventListener('scroll', onGoodsDropdownScroll)
    goodsDropdownWrap = null
  }

  function onGoodsDropdownScroll(event: Event) {
    if (goodsScrollRaf) return
    const target = event.target as HTMLElement | null
    goodsScrollRaf = window.requestAnimationFrame(() => {
      goodsScrollRaf = 0
      if (!target || loadingGoods.value || !goodsHasMore.value) return
      const ratio = (target.scrollTop + target.clientHeight) / Math.max(target.scrollHeight, 1)
      if (ratio >= 0.9) {
        void loadGoodsPage(false)
      }
    })
  }

  function bindGoodsDropdownScroll(wrap: HTMLElement) {
    if (goodsDropdownWrap === wrap) return
    detachGoodsDropdownScroll()
    goodsDropdownWrap = wrap
    goodsDropdownWrap.addEventListener('scroll', onGoodsDropdownScroll, { passive: true })
  }

  function focusGoodsSearchInput() {
    const input = document.querySelector('.goods-select .el-select__input') as HTMLInputElement | null
    if (!input) return
    input.focus()
    input.select()
  }

  function ensureGoodsListFillViewport(wrap: HTMLElement) {
    if (goodsHasMore.value && wrap.scrollHeight <= wrap.clientHeight + 2) {
      void loadGoodsPage(false)
    }
  }

  function handleGoodsDropdownVisible(visible: boolean) {
    if (!visible) {
      detachGoodsDropdownScroll()
      return
    }
    void nextTick(() => {
      const wrap = document.querySelector('.shop-goods-popper .el-select-dropdown__wrap') as HTMLElement | null
      if (!wrap) return
      focusGoodsSearchInput()
      bindGoodsDropdownScroll(wrap)
      ensureGoodsListFillViewport(wrap)
    })
  }

  async function handleQueryCourses() {
    if (!form.value.cid) {
      setStatus('请先选择商品平台', 'warning')
      return
    }

    let accountLines: ParsedAccountLine[] = []
    if (accountMode.value === 'single') {
      const line = singleAccountLine()
      if (!line) {
        setStatus('请输入账号和密码', 'warning')
        return
      }
      accountLines = [line]
    } else {
      const parsed = normalizeBatchAccountLines(batchUserinfo.value)
      accountLines = parsed.list
      if (!accountLines.length) {
        setStatus('批量模式下请至少输入一条有效账号信息', 'warning')
        return
      }
      if (parsed.invalidCount > 0) {
        ElMessage.warning(`已忽略 ${parsed.invalidCount} 条格式不正确的账号行`)
      }
    }

    queryingCourses.value = true
    queryReports.value = []
    courses.value = []
    selectedCourses.value = []
    openQueryingNotice(accountLines.length)

    const nextCourses: ShopCourse[] = []
    const reports: QueryReport[] = []
    try {
      for (let index = 0; index < accountLines.length; index += 1) {
        const line = accountLines[index]
        try {
          const data: any = await apiPost('/api/zxcz/public/courses', {
            ...buildIdentityPayload(),
            cid: form.value.cid,
            school: line.school,
            account: line.account,
            password: line.password
          })
          const rows = Array.isArray(data?.courses) ? data.courses : []
          rows.forEach((item: any) => {
            const id = String(item?.id || '')
            const name = String(item?.name || '')
            if (!id || !name) return
            nextCourses.push({
              id,
              name,
              kcjs: item?.kcjs ? String(item.kcjs) : '',
              __key: `${line.key}|${id}|${name}|${Math.random().toString(16).slice(2, 8)}`,
              accountKey: line.key,
              account: line.account,
              password: line.password,
              school: line.school,
              accountLabel: line.label
            })
          })
          reports.push({
            key: line.key,
            label: line.label,
            ok: true,
            msg: `查课成功（${rows.length}门）`
          })
        } catch (error: any) {
          reports.push({
            key: line.key,
            label: line.label,
            ok: false,
            msg: error?.message || '查课失败'
          })
        }
      }

      courses.value = nextCourses
      queryReports.value = reports
      await nextTick()
      courseTableRef.value?.clearSelection()

      const successCount = reports.filter((item) => item.ok).length
      const failCount = reports.length - successCount
      if (nextCourses.length > 0) {
        const summary = failCount > 0 ? `，失败 ${failCount} 条` : ''
        setStatus(`查课完成，共 ${nextCourses.length} 门课程，成功 ${successCount} 条${summary}`, 'success')
      } else if (successCount > 0) {
        setStatus('查课完成，但未返回可选课程', 'warning')
      } else {
        setStatus('查课失败，请检查账号密码或稍后重试', 'error')
      }
    } finally {
      queryingCourses.value = false
      closeQueryingNotice()
    }
  }

  function handleCourseSelectionChange(rows: ShopCourse[]) {
    if (!rows.length) {
      selectedCourses.value = []
      return
    }
    const accountKey = rows[0].accountKey
    const filtered = rows.filter((item) => item.accountKey === accountKey)
    selectedCourses.value = filtered
    if (filtered.length === rows.length) return

    ElMessage.warning('一次仅支持提交同一账号的课程，请按账号分别提交')
    void nextTick(() => {
      courseTableRef.value?.clearSelection()
      filtered.forEach((item) => {
        courseTableRef.value?.toggleRowSelection(item, true)
      })
    })
  }
  async function handleCreateOrder() {
    if (!form.value.cid) {
      setStatus('请先选择商品平台', 'warning')
      return
    }
    if (!selectedCourses.value.length) {
      setStatus('请至少选择一门课程', 'warning')
      return
    }
    if (!paymentMethods.value.length) {
      setStatus('当前无可用支付方式', 'warning')
      return
    }
    try {
      resolveSelectedSubmitContext()
    } catch (error: any) {
      setStatus(error?.message || '提交参数不完整', 'warning')
      return
    }
    openPayMethodDialog('create')
  }

  async function createOrderWithPayType(selectedPayType: string) {
    submittingOrder.value = true
    try {
      const context = resolveSelectedSubmitContext()
      const data: any = await apiPost('/api/zxcz/public/order/create', {
        ...buildIdentityPayload(),
        cid: form.value.cid,
        school: context.school,
        account: context.account,
        password: context.password,
        paymentMethod: selectedPayType,
        courses: context.courses
      })
      jumpToPay(data)
    } catch (error: any) {
      setStatus(error?.message || '下单失败', 'error')
      throw error
    } finally {
      submittingOrder.value = false
    }
  }

  async function loadOrders(force = false) {
    const kw = String(keyword.value || '').trim()
    if (!kw) {
      orders.value = []
      if (force) {
        ElMessage.warning('请输入账号或订单号后再查询')
      }
      return
    }

    queryTouched.value = true
    loadingOrders.value = true
    try {
      const data: any = await apiGet('/api/zxcz/public/order/query', {
        ...buildIdentityPayload(),
        keyword: kw,
        page: 1,
        size: 20
      })
      orders.value = Array.isArray(data?.list) ? data.list : []
    } catch (error: any) {
      setStatus(error?.message || '查询订单失败', 'error')
    } finally {
      loadingOrders.value = false
    }
  }

  async function checkOrderStatus(outTradeNo: string) {
    try {
      const data: any = await apiGet('/api/zxcz/public/order/status', {
        ...buildIdentityPayload(),
        outTradeNo
      })
      const ok = data?.status === 'completed' || data?.paid
      setStatus(`订单 ${outTradeNo}：${data?.statusText || data?.status || ''} ${data?.message || ''}`.trim(), ok ? 'success' : 'warning')
      if (queryTouched.value) {
        await loadOrders(false)
      }
    } catch (error: any) {
      setStatus(error?.message || '状态查询失败', 'error')
    }
  }

  async function repayOrder(outTradeNo: string, selectedPayType: string) {
    try {
      const data: any = await apiPost('/api/zxcz/public/order/repay', {
        ...buildIdentityPayload(),
        outTradeNo,
        paymentMethod: selectedPayType
      })
      jumpToPay(data)
    } catch (error: any) {
      setStatus(error?.message || '重新支付失败', 'error')
      throw error
    }
  }

  function openPayMethodDialog(mode: 'create' | 'repay', outTradeNo = '') {
    if (!paymentMethods.value.length) {
      setStatus('当前未开启可用支付方式，请联系商家处理', 'warning')
      return
    }
    payDialogMode.value = mode
    payDialogOutTradeNo.value = outTradeNo
    payDialogType.value =
      payType.value && paymentMethods.value.includes(payType.value) ? payType.value : paymentMethods.value[0]
    payDialogVisible.value = true
  }

  async function confirmPayMethod() {
    if (!payDialogType.value) {
      ElMessage.warning('请选择支付方式')
      return
    }
    const selected = payDialogType.value
    payType.value = selected
    payDialogLoading.value = true
    try {
      if (payDialogMode.value === 'repay') {
        if (!payDialogOutTradeNo.value) {
          throw new Error('缺少订单号，无法发起支付')
        }
        await repayOrder(payDialogOutTradeNo.value, selected)
      } else {
        await createOrderWithPayType(selected)
      }
      payDialogVisible.value = false
    } catch {
      // 错误提示在具体方法里已处理
    } finally {
      payDialogLoading.value = false
    }
  }

  function jumpToPay(payload: any) {
    const submitUrl = String(payload?.submitUrl || '').trim()
    const formData =
      payload?.formData && typeof payload.formData === 'object'
        ? (payload.formData as Record<string, string | number>)
        : null
    const payUrl = String(payload?.payUrl || '').trim()
    if (submitUrl && formData && Object.keys(formData).length > 0) {
      const formNode = document.createElement('form')
      formNode.method = 'POST'
      formNode.action = submitUrl
      formNode.acceptCharset = 'utf-8'
      formNode.style.display = 'none'
      Object.entries(formData).forEach(([key, value]) => {
        const input = document.createElement('input')
        input.type = 'hidden'
        input.name = key
        input.value = String(value ?? '')
        formNode.appendChild(input)
      })
      document.body.appendChild(formNode)
      formNode.submit()
      window.setTimeout(() => {
        if (formNode.parentNode) formNode.parentNode.removeChild(formNode)
      }, 1500)
      return
    }
    if (payUrl) {
      window.location.assign(payUrl)
      return
    }
    throw new Error('支付链接生成失败')
  }

  function normalizeEnabledPayMethods(rawList: unknown[]) {
    const allowed = new Set(['alipay', 'wxpay', 'qqpay', 'usdt'])
    const picked: string[] = []
    rawList.forEach((item) => {
      const value = String(item || '')
        .trim()
        .toLowerCase()
      if (!allowed.has(value)) return
      if (!picked.includes(value)) picked.push(value)
    })
    return picked
  }

  async function orderAction(action: 'sync' | 'retry', oid: number) {
    try {
      const endpoint = action === 'sync' ? '/api/zxcz/public/order/sync' : '/api/zxcz/public/order/retry'
      const data: any = await apiPost(endpoint, { ...buildIdentityPayload(), oid })
      ElMessage.success(`${action === 'sync' ? '同步' : '补刷'}完成：${data?.successCount || 0}/${data?.total || 0}`)
      if (queryTouched.value) {
        await loadOrders(false)
      }
    } catch (error: any) {
      setStatus(error?.message || '操作失败', 'error')
    }
  }

  function switchPanel(panel: 'order' | 'query') {
    activePanel.value = panel
    if (panel === 'query') {
      orders.value = []
      queryTouched.value = false
    }
  }

  function startStatusPolling(outTradeNo: string) {
    if (!outTradeNo) return
    if (pollingTimer) {
      window.clearInterval(pollingTimer)
      pollingTimer = null
    }
    let times = 0
    pollingTimer = window.setInterval(async () => {
      times += 1
      try {
        const data: any = await apiGet('/api/zxcz/public/order/status', {
          ...buildIdentityPayload(),
          outTradeNo
        })
        if (data?.status === 'completed' || times >= 20) {
          if (pollingTimer) {
            window.clearInterval(pollingTimer)
            pollingTimer = null
          }
          if (queryTouched.value) {
            await loadOrders(false)
          }
        }
      } catch {
        if (times >= 20 && pollingTimer) {
          window.clearInterval(pollingTimer)
          pollingTimer = null
        }
      }
    }, 3000)
  }

  onMounted(async () => {
    if (!identity.code && !identity.yqm && !identity.uid) {
      setStatus('缺少 yqm 参数，链接无效', 'error')
      return
    }

    try {
      await loadInfo()

      const panel = String(query.get('panel') || query.get('tab') || '').toLowerCase()
      if (panel === 'query') {
        activePanel.value = 'query'
      }

      if (outTradeNoFromQuery) {
        activePanel.value = 'query'
        keyword.value = outTradeNoFromQuery
        queryTouched.value = true
        await checkOrderStatus(outTradeNoFromQuery)
        await loadOrders(false)
        startStatusPolling(outTradeNoFromQuery)
      } else if (query.get('paid') === '1') {
        activePanel.value = 'query'
        setStatus('支付已完成，正在同步订单状态', 'success')
      }
    } catch (error: any) {
      setStatus(error?.message || '商城加载失败', 'error')
    }
  })

  onBeforeUnmount(() => {
    closeQueryingNotice()
    detachGoodsDropdownScroll()
    if (goodsScrollRaf) {
      window.cancelAnimationFrame(goodsScrollRaf)
      goodsScrollRaf = 0
    }
    if (pollingTimer) {
      window.clearInterval(pollingTimer)
      pollingTimer = null
    }
  })
</script>
