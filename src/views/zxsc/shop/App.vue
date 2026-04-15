<template>
  <div class="shop-page" :class="[templateClass, { 'shop-dark-mode': isDarkMode }]">
    <div class="shop-shell">
      <ElAlert
        v-if="isShopClosed"
        type="warning"
        title="商城暂时未开放"
        description="商家已关闭在线商城，请稍后再试。"
        show-icon
        :closable="false"
        class="status-alert"
      />

      <ElAlert
        v-if="statusText"
        :type="statusType"
        :title="statusText"
        show-icon
        :closable="true"
        class="status-alert"
        @close="statusText = ''"
      />

      <header class="shop-header-bar">
        <div class="shop-header-left">
          <h1 class="shop-header-name">{{ shopName || '在线商城' }}</h1>
        </div>
        <div class="shop-header-right">
          <div class="shop-header-tabs">
            <button
              type="button"
              class="shop-header-tab"
              :class="{ active: activePanel === 'order' }"
              @click="switchPanel('order')"
            >
              在线下单
            </button>
            <button
              type="button"
              class="shop-header-tab"
              :class="{ active: activePanel === 'query' }"
              @click="switchPanel('query')"
            >
              查询订单
            </button>
          </div>
          <ElButton class="shop-header-btn" plain :icon="isDarkMode ? Sunny : MoonNight" @click="toggleThemeMode">
            {{ isDarkMode ? '白天' : '夜间' }}
          </ElButton>
          <ElButton class="shop-header-btn" plain :icon="User" @click="goLogin">登录</ElButton>
          <ElButton class="shop-header-btn" type="primary" :icon="UserFilled" @click="goRegister">注册</ElButton>
        </div>
      </header>

      <div v-if="activePanel === 'order'" class="shop-order-grid dnxd-grid">
        <section class="surface-card submit-panel">
          <header class="panel-head">
            <h3 class="panel-title">在线下单</h3>
          </header>
          <div class="panel-body">
            <ElForm label-position="top" class="order-form compact-form">
              <ElFormItem label="项目搜索">
                <ElInput
                  v-model.trim="goodsSearchKeyword"
                  class="legacy-search-input"
                  clearable
                  placeholder="输入关键词筛选项目"
                  :disabled="isShopClosed"
                />
              </ElFormItem>

              <ElFormItem label="项目选择">
                <ElSelect
                  v-model="form.cid"
                  class="legacy-class-select"
                  placeholder="请选择项目平台"
                  clearable
                  fit-input-width
                  :disabled="isShopClosed"
                  :loading="loadingGoods"
                  @change="handleGoodsChange"
                >
                  <ElOption
                    v-for="item in filteredGoods"
                    :key="item.cid"
                    :label="item.title"
                    :value="item.cid"
                  >
                    <div class="opt-row">
                      <span class="opt-name" :title="item.title">{{ item.title }}</span>
                      <span class="opt-meta">
                        <span class="opt-price">￥{{ money(item.price) }}</span>
                        <span v-if="Number(item.noCheck || 0) === 1" class="opt-count">免查课</span>
                      </span>
                    </div>
                  </ElOption>
                </ElSelect>
                <p class="project-tip">{{ goodsHintText }}</p>
              </ElFormItem>

              <ElFormItem>
                <div class="legacy-account-head">
                  <div class="legacy-section-tag">账号信息</div>
                  <ElRadioGroup v-model="accountMode" size="small">
                    <ElRadioButton label="single">单账号</ElRadioButton>
                    <ElRadioButton label="batch" :disabled="!requiresCourseQuery">批量账号</ElRadioButton>
                  </ElRadioGroup>
                </div>
              </ElFormItem>

              <div v-if="accountMode === 'single'" class="legacy-single-grid">
                <ElFormItem label="学校">
                  <ElInput
                    v-model.trim="form.school"
                    placeholder="可选，不填自动识别"
                    clearable
                    :disabled="isShopClosed"
                  />
                </ElFormItem>
                <ElFormItem label="账号">
                  <ElInput
                    v-model.trim="form.account"
                    placeholder="请输入账号"
                    clearable
                    :disabled="isShopClosed"
                  />
                </ElFormItem>
                <ElFormItem label="密码">
                  <ElInput
                    v-model.trim="form.password"
                    type="password"
                    show-password
                    placeholder="请输入密码"
                    :disabled="isShopClosed"
                  />
                </ElFormItem>
              </div>

              <div v-else>
                <ElFormItem label="默认学校">
                  <ElInput
                    v-model.trim="form.school"
                    placeholder="可选，也可写在每行最前面"
                    clearable
                    :disabled="isShopClosed"
                  />
                </ElFormItem>
                <ElFormItem label="批量账号">
                  <ElInput
                    v-model="batchUserinfo"
                    type="textarea"
                    :rows="6"
                    placeholder="每行一条：学校(可选) 账号 密码&#10;示例1：账号 密码&#10;示例2：某某大学 账号 密码"
                    :disabled="isShopClosed"
                  />
                  <div class="batch-hint">
                    {{
                      requiresCourseQuery
                        ? '多个账号下单时请一行一个，查课会逐条处理。'
                        : '当前项目免查课，仅支持单账号下单。'
                    }}
                  </div>
                  <div class="batch-count">当前录入：{{ batchLineCount }} 条</div>
                </ElFormItem>
              </div>
            </ElForm>

            <div class="action-row">
              <ElButton
                v-if="requiresCourseQuery"
                class="action-btn-query"
                :icon="Search"
                :loading="queryingCourses"
                :disabled="submittingOrder || isShopClosed"
                @click="handleQueryCourses"
              >
                查询课程
              </ElButton>
              <ElButton
                class="action-btn-submit"
                :icon="Promotion"
                :loading="submittingOrder"
                :disabled="queryingCourses || isShopClosed || (!requiresCourseQuery && accountMode !== 'single')"
                @click="handleCreateOrder"
              >
                {{ requiresCourseQuery ? '提交订单' : '立即提交' }}
              </ElButton>
            </div>

            <p v-if="!requiresCourseQuery" class="field-tip warning">
              当前项目为免查课模式，无需查课，可直接提交订单。
            </p>

            <div v-if="selectedGoods" class="legacy-goods-wrap">
              <div class="legacy-goods-title">项目说明</div>
              <div class="goods-content" v-html="selectedGoodsContentHtml"></div>
            </div>
          </div>
        </section>

        <section class="surface-card result-panel">
          <header class="panel-head">
            <h3 class="panel-title">查询结果</h3>
            <div class="result-actions">
              <ElButton
                size="small"
                type="primary"
                plain
                :disabled="!groupedCourses.length"
                @click="expandAllCourseGroups"
              >
                展开
              </ElButton>
              <ElButton
                size="small"
                plain
                :disabled="!groupedCourses.length"
                @click="collapseAllCourseGroups"
              >
                收起
              </ElButton>
              <ElButton
                size="small"
                plain
                :disabled="!groupedCourses.length"
                @click="handleCopyCourses"
              >
                复制
              </ElButton>
              <div class="id-switch">
                <span>ID</span>
                <ElSwitch v-model="showCourseId" size="small" />
              </div>
            </div>
          </header>

          <div class="panel-body">
            <div v-if="queryReports.length" class="query-report">
              <div
                v-for="report in queryReports"
                :key="report.key"
                class="query-report-item"
                :class="{ ok: report.ok, bad: !report.ok }"
              >
                <span class="report-account">{{ report.label }}</span>
                <span class="report-msg">{{ report.msg }}</span>
              </div>
            </div>

            <div class="summary-row">
              <div>
                {{ requiresCourseQuery ? `已选课程：${selectedCourses.length} 门` : '免查课模式：按账号直接下单' }}
              </div>
              <div v-if="selectedCourses.length">账号：{{ selectedCourses[0].accountLabel }}</div>
              <div>应付金额：<b>￥{{ previewTotalPrice }}</b></div>
            </div>

            <div v-if="!groupedCourses.length" class="empty-tip legacy-empty-tip">
              {{ requiresCourseQuery ? '请先查课' : '该项目无需查课，完善账号后可直接提交' }}
            </div>
            <div v-else class="legacy-course-scroll">
              <ElCollapse v-model="activeCourseGroups">
                <ElCollapseItem
                  v-for="group in groupedCourses"
                  :key="group.key"
                  :name="group.key"
                >
                  <template #title>
                    <div class="legacy-group-title">
                      <ElCheckbox
                        :model-value="isGroupAllChecked(group)"
                        :indeterminate="isGroupPartialChecked(group)"
                        @change="(checked) => toggleGroupSelection(group, Boolean(checked))"
                        @click.stop
                      />
                      <span class="legacy-group-label">{{ group.label }}</span>
                      <span
                        class="legacy-group-status"
                        :class="{ ok: group.report?.ok, bad: group.report && !group.report.ok }"
                      >
                        {{ group.report?.msg || `共 ${group.courses.length} 门课程` }}
                      </span>
                    </div>
                  </template>

                  <div
                    v-for="course in group.courses"
                    :key="course.__key"
                    class="legacy-course-item"
                  >
                    <ElCheckbox
                      :model-value="isCourseChecked(course)"
                      @change="(checked) => toggleCourseSelection(course, Boolean(checked))"
                    >
                      <span class="legacy-course-name">{{ course.name }}</span>
                      <span v-if="showCourseId && course.id" class="legacy-course-id"
                        >ID：{{ course.id }}</span
                      >
                    </ElCheckbox>
                    <div v-if="course.kcjs" class="legacy-course-desc">{{ course.kcjs }}</div>
                  </div>
                </ElCollapseItem>
              </ElCollapse>
            </div>

            <div v-if="selectedCourseRemarks.length" class="course-desc-box">
              <div class="course-desc-title">已选课程说明</div>
              <div class="course-desc-list">
                <div v-for="item in selectedCourseRemarks" :key="item.key" class="course-desc-item">
                  <div class="course-desc-name">{{ item.name }}</div>
                  <div class="course-desc-text">{{ item.kcjs }}</div>
                </div>
              </div>
            </div>
          </div>
        </section>
      </div>

      <section v-else class="query-pane-wrap shop-order-query">
        <header class="query-toolbar">
          <div class="query-toolbar-title">
            <h3>订单查询</h3>
            <p>输入账号或订单号后查询进度，支持继续支付。</p>
          </div>
        </header>

        <div class="query-search-row">
          <ElInput
            v-model.trim="keyword"
            class="query-search-input"
            clearable
            placeholder="请输入账号或订单号"
            @keyup.enter="loadOrders(true)"
          />
          <ElButton type="primary" :icon="Search" :loading="loadingOrders" @click="loadOrders(true)">
            查询
          </ElButton>
        </div>

        <div v-if="loadingOrders" class="order-loading">查询中...</div>
        <div v-else-if="queryTouched && !orders.length" class="empty-tip">未找到相关订单</div>
        <div v-else-if="!queryTouched" class="empty-tip">请输入关键词后查询订单</div>

        <div v-else class="order-list">
          <article v-for="order in orders" :key="`${order.outTradeNo}-${order.id}`" class="order-card">
            <div class="order-head">
              <div class="order-course">{{ order.courseName || '-' }}</div>
              <ElTag size="small" :type="orderTagType(order.status)">
                {{ order.statusText || order.status || '-' }}
              </ElTag>
            </div>

            <div class="order-meta">
              <span>订单号：{{ order.outTradeNo || '-' }}</span>
              <span>账号：{{ order.buyerAccount || '-' }}</span>
              <span>金额：￥{{ money(order.payAmount) }}</span>
              <span>创建时间：{{ order.createTime || '-' }}</span>
            </div>

            <div class="order-actions">
              <ElButton
                size="small"
                plain
                :icon="View"
                :disabled="!order.outTradeNo"
                @click="checkOrderStatus(order.outTradeNo)"
              >
                刷新状态
              </ElButton>
              <ElButton
                size="small"
                type="primary"
                plain
                :icon="CreditCard"
                :disabled="!order.outTradeNo || ['completed', 'paid'].includes(String(order.status || '').toLowerCase())"
                @click="openPayMethodDialog('repay', order.outTradeNo)"
              >
                继续支付
              </ElButton>
            </div>

            <div v-if="order.linkedOrders?.length" class="linked-list">
              <div v-for="linked in order.linkedOrders" :key="linked.oid" class="linked-item">
                <div class="linked-head">
                  <div class="linked-account">{{ linked.school || '-' }} {{ linked.account || '-' }}</div>
                  <ElTag size="small" :type="linkedOrderTagType(linked.status)">{{ linked.status || '-' }}</ElTag>
                </div>
                <div class="linked-progress">
                  <ElProgress :percentage="progressPercent(linked.process)" :stroke-width="6" :show-text="false" />
                  <span class="linked-progress-text">{{ linked.process || '-' }}</span>
                </div>
                <div v-if="linked.remarks" class="linked-remarks">{{ linked.remarks }}</div>
                <div class="order-actions">
                  <ElButton size="small" text @click="orderAction('sync', linked.oid)">同步</ElButton>
                  <ElButton size="small" text @click="orderAction('retry', linked.oid)">补刷</ElButton>
                </div>
              </div>
            </div>
            <div v-else class="linked-empty">暂无子订单信息</div>
          </article>
        </div>
      </section>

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
  import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
  import type { MessageHandler } from 'element-plus'
  import { ElMessage } from 'element-plus'
  import { CreditCard, MoonNight, Promotion, Search, Sunny, User, UserFilled, View } from '@element-plus/icons-vue'

  interface ShopGoods {
    cid: number
    title: string
    price: number
    content?: string
    noCheck?: number
    fenleiId?: number
    fenleiName?: string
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

  interface CourseGroupItem {
    key: string
    label: string
    courses: ShopCourse[]
    report: QueryReport | null
  }

  const query = new URLSearchParams(window.location.search)
  const identity = {
    code: query.get('code') || '',
    yqm: query.get('yqm') || '',
    uid: Number.parseInt(query.get('uid') || '0', 10) || 0
  }
  const shopToken = ref(String(query.get('shopToken') || '').trim())
  const queryToken = ref(String(query.get('queryToken') || '').trim())

  const templateFromDom = Number(document.getElementById('shop-app')?.getAttribute('data-template') || 0)
  const template = ref(templateFromDom || (window.location.pathname.includes('/shop/t2/') ? 2 : 1))
  const templateClass = computed(() => `template-${template.value === 2 ? 2 : 1}`)

  const shopName = ref('在线商城')
  const shopNotice = ref('')
  const shopOpenStatus = ref(1)
  const isShopClosed = computed(() => shopOpenStatus.value !== 1)

  const statusText = ref('')
  const statusType = ref<'success' | 'error' | 'warning' | 'info'>('info')

  const activePanel = ref<'order' | 'query'>('order')
  const isDarkMode = ref(false)
  const accountMode = ref<'single' | 'batch'>('single')
  const batchUserinfo = ref('')
  const goodsSearchKeyword = ref('')
  const queryElapsedSeconds = ref(0)
  const activeCourseGroups = ref<string[]>([])
  const showCourseId = ref(false)

  const goods = ref<ShopGoods[]>([])
  const courses = ref<ShopCourse[]>([])
  const selectedCourses = ref<ShopCourse[]>([])
  const orders = ref<ShopOrder[]>([])
  const queryReports = ref<QueryReport[]>([])
  const loadingGoods = ref(false)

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

  let pollingTimer: number | null = null

  const form = ref<ShopFormState>({
    cid: null,
    school: '',
    account: '',
    password: ''
  })

  const selectedGoods = computed(() => goods.value.find((x) => Number(x.cid) === Number(form.value.cid)) || null)
  const requiresCourseQuery = computed(() => Number(selectedGoods.value?.noCheck || 0) !== 1)
  const batchLineCount = computed(() =>
    String(batchUserinfo.value || '')
      .replace(/\r\n/g, '\n')
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean).length
  )
  const previewTotalPrice = computed(() => {
    const count = requiresCourseQuery.value ? selectedCourses.value.length : 1
    return money((Number(selectedGoods.value?.price || 0) * count).toFixed(2))
  })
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
  const filteredGoods = computed(() => {
    let list = [...goods.value]
    const keyword = String(goodsSearchKeyword.value || '')
      .trim()
      .toLowerCase()
    if (keyword) {
      list = list.filter((item) => {
        const title = String(item.title || '').toLowerCase()
        return title.includes(keyword) || String(item.cid).includes(keyword)
      })
    }
    if (!form.value.cid) {
      return list
    }
    const selected = goods.value.find((item) => Number(item.cid) === Number(form.value.cid))
    if (!selected || list.some((item) => Number(item.cid) === Number(form.value.cid))) {
      return list
    }
    return [selected, ...list]
  })
  const goodsHintText = computed(() => {
    if (loadingGoods.value) return '商品加载中...'
    const total = goods.value.length
    if (!total) return '暂无可用商品'
    const visible = filteredGoods.value.length
    if (String(goodsSearchKeyword.value || '').trim()) {
      return `筛选到 ${visible} / ${total} 条商品`
    }
    return `共 ${total} 条商品`
  })
  const groupedCourses = computed<CourseGroupItem[]>(() => {
    const groups = new Map<string, CourseGroupItem>()
    const reportMap = new Map<string, QueryReport>()
    queryReports.value.forEach((item) => reportMap.set(item.key, item))
    courses.value.forEach((course) => {
      const key = course.accountKey
      if (!groups.has(key)) {
        groups.set(key, {
          key,
          label: course.accountLabel || normalizeAccountLabel(course.school, course.account),
          courses: [],
          report: reportMap.get(key) || null
        })
      }
      groups.get(key)!.courses.push(course)
    })
    return Array.from(groups.values())
  })
  const selectedCourseKeySet = computed(() => new Set(selectedCourses.value.map((item) => item.__key)))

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
  const SHOP_THEME_STORAGE_KEY = 'shop-template-theme'

  function setStatus(text: string, type: 'success' | 'error' | 'warning' | 'info' = 'error') {
    statusText.value = text
    statusType.value = type
  }

  function money(value: number | string) {
    const num = Number(value || 0)
    if (!Number.isFinite(num)) return '0.00'
    return num.toFixed(2)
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

  function handleGoodsChange() {
    courses.value = []
    selectedCourses.value = []
    queryReports.value = []
    queryElapsedSeconds.value = 0
    activeCourseGroups.value = []
    if (!requiresCourseQuery.value) {
      accountMode.value = 'single'
    }
  }

  function clearCourseSelection() {
    courses.value = []
    selectedCourses.value = []
    queryReports.value = []
    queryElapsedSeconds.value = 0
    activeCourseGroups.value = []
  }

  function resetOrderForm() {
    form.value = {
      cid: null,
      school: '',
      account: '',
      password: ''
    }
    batchUserinfo.value = ''
    goodsSearchKeyword.value = ''
    accountMode.value = 'single'
    showCourseId.value = false
    clearCourseSelection()
    statusText.value = ''
  }

  async function handleCopyCourses() {
    if (!groupedCourses.value.length) {
      ElMessage.warning('没有可复制的课程信息')
      return
    }
    const lines: string[] = ['温馨提示：请选择课程，回复数字即可', '------课程列表------']
    let index = 1
    groupedCourses.value.forEach((group) => {
      lines.push(`[${group.label}]`)
      if (!group.courses.length) {
        lines.push('（无课程）')
        return
      }
      group.courses.forEach((course) => {
        const suffix = showCourseId.value && course.id ? `（ID: ${course.id}）` : ''
        lines.push(`课程${index}：${course.name}${suffix}`)
        index += 1
      })
      lines.push('')
    })
    const text = lines.join('\n').trim()
    if (navigator.clipboard?.writeText) {
      try {
        await navigator.clipboard.writeText(text)
        ElMessage.success('课程列表已复制到剪贴板')
        return
      } catch {
        // fallback below
      }
    }
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.focus()
    textarea.select()
    const copied = document.execCommand('copy')
    document.body.removeChild(textarea)
    if (copied) {
      ElMessage.success('课程列表已复制到剪贴板')
    } else {
      ElMessage.error('复制失败，请稍后重试')
    }
  }

  function expandAllCourseGroups() {
    activeCourseGroups.value = groupedCourses.value.map((item) => item.key)
  }

  function collapseAllCourseGroups() {
    activeCourseGroups.value = []
  }

  function isCourseChecked(course: ShopCourse) {
    return selectedCourseKeySet.value.has(course.__key)
  }

  function isGroupAllChecked(group: CourseGroupItem) {
    if (!group.courses.length) return false
    return group.courses.every((course) => selectedCourseKeySet.value.has(course.__key))
  }

  function isGroupPartialChecked(group: CourseGroupItem) {
    if (!group.courses.length) return false
    const checkedCount = group.courses.filter((course) => selectedCourseKeySet.value.has(course.__key)).length
    return checkedCount > 0 && checkedCount < group.courses.length
  }

  function toggleCourseSelection(course: ShopCourse, checked: boolean) {
    if (!checked) {
      selectedCourses.value = selectedCourses.value.filter((item) => item.__key !== course.__key)
      return
    }
    if (selectedCourses.value.length > 0 && selectedCourses.value[0].accountKey !== course.accountKey) {
      ElMessage.warning('一次仅支持提交同一账号的课程，请按账号分别提交')
      selectedCourses.value = [course]
      return
    }
    if (selectedCourseKeySet.value.has(course.__key)) return
    selectedCourses.value = [...selectedCourses.value, course]
  }

  function toggleGroupSelection(group: CourseGroupItem, checked: boolean) {
    if (!group.courses.length) return
    if (!checked) {
      const keySet = new Set(group.courses.map((item) => item.__key))
      selectedCourses.value = selectedCourses.value.filter((item) => !keySet.has(item.__key))
      return
    }
    if (selectedCourses.value.length > 0 && selectedCourses.value[0].accountKey !== group.key) {
      ElMessage.warning('一次仅支持提交同一账号的课程，请按账号分别提交')
    }
    selectedCourses.value = [...group.courses]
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
    if (shopToken.value) payload.shopToken = shopToken.value
    return payload
  }

  function syncTokenFromResponse(data: any) {
    const nextShopToken = String(data?.shopToken || '').trim()
    if (nextShopToken) {
      shopToken.value = nextShopToken
    }
    const nextQueryToken = String(data?.queryToken || '').trim()
    if (nextQueryToken) {
      queryToken.value = nextQueryToken
    }
  }

  function syncQueryTokenToUrl() {
    if (!queryToken.value) return
    const params = new URLSearchParams(window.location.search)
    params.set('queryToken', queryToken.value)
    const next = `${window.location.pathname}?${params.toString()}`
    window.history.replaceState(null, '', next)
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
    syncTokenFromResponse(data)
    template.value = Number(data?.shop?.template || 1) === 2 ? 2 : 1
    shopName.value = data?.shop?.shopName || '在线商城'
    shopNotice.value = data?.shop?.shopNotice || ''
    shopOpenStatus.value = Number(data?.shop?.openStatus || 1)
    if (shopName.value) {
      document.title = shopName.value
    }

    goods.value = Array.isArray(data?.goods) ? data.goods : []
    paymentMethods.value = normalizeEnabledPayMethods(Array.isArray(data?.paymentMethods) ? data.paymentMethods : [])
    payType.value = String(data?.defaultPayMethod || '').trim().toLowerCase()
    if (!paymentMethods.value.includes(payType.value)) {
      payType.value = paymentMethods.value[0] || ''
    }

    courses.value = []
    selectedCourses.value = []
    queryReports.value = []
    queryElapsedSeconds.value = 0
    activeCourseGroups.value = []

    if (isShopClosed.value) {
      setStatus('在线商城当前已关闭，请联系商家开启后再试', 'warning')
    }

    if (String(shopNotice.value || '').trim()) {
      noticeDialogVisible.value = true
    }
  }

  function resolveDirectSubmitContext() {
    if (accountMode.value !== 'single') {
      throw new Error('免查课商品暂不支持批量账号下单，请切换到单账号模式')
    }
    const line = singleAccountLine()
    if (!line) {
      throw new Error('请输入账号和密码')
    }
    const fallbackCourseName = String(selectedGoods.value?.title || '免查课直提').trim() || '免查课直提'
    return {
      school: line.school || '自动识别',
      account: line.account,
      password: line.password,
      courses: [
        {
          id: `nocheck-${form.value.cid || 0}-${line.account}`,
          name: fallbackCourseName,
          kcjs: ''
        }
      ]
    }
  }

  function resolveSubmitContext() {
    return requiresCourseQuery.value ? resolveSelectedSubmitContext() : resolveDirectSubmitContext()
  }

  function handlePanelTabChange(name: string | number) {
    const pane = String(name || '').toLowerCase()
    const nextPanel = pane === 'query' ? 'query' : 'order'
    const params = new URLSearchParams(window.location.search)
    params.set('panel', nextPanel)
    const next = `${window.location.pathname}?${params.toString()}`
    window.history.replaceState(null, '', next)
  }

  function applyThemeMode(dark: boolean, persist = true) {
    isDarkMode.value = dark
    document.documentElement.classList.toggle('dark', dark)
    if (persist) {
      localStorage.setItem(SHOP_THEME_STORAGE_KEY, dark ? 'dark' : 'light')
    }
  }

  function initThemeMode() {
    const stored = String(localStorage.getItem(SHOP_THEME_STORAGE_KEY) || '').toLowerCase()
    if (stored === 'dark') {
      applyThemeMode(true, false)
      return
    }
    if (stored === 'light') {
      applyThemeMode(false, false)
      return
    }
    isDarkMode.value = document.documentElement.classList.contains('dark')
  }

  function toggleThemeMode() {
    applyThemeMode(!isDarkMode.value, true)
  }

  function goLogin() {
    window.location.assign('/#/auth/login')
  }

  function goRegister() {
    window.location.assign('/#/auth/register')
  }

  function resetOrderSearch() {
    keyword.value = ''
    queryTouched.value = false
    orders.value = []
    statusText.value = ''
  }

  async function handleQueryCourses() {
    if (isShopClosed.value) {
      setStatus('在线商城已关闭，暂不可查课', 'warning')
      return
    }
    if (!form.value.cid) {
      setStatus('请先选择商品平台', 'warning')
      return
    }
    if (!requiresCourseQuery.value) {
      setStatus('当前商品无需查课，请直接提交订单', 'info')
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
    queryElapsedSeconds.value = 0
    queryReports.value = []
    courses.value = []
    selectedCourses.value = []
    activeCourseGroups.value = []
    openQueryingNotice(accountLines.length)

    const nextCourses: ShopCourse[] = []
    const reports: QueryReport[] = []
    const startAt = window.performance.now()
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
          syncTokenFromResponse(data)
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
      activeCourseGroups.value = Array.from(new Set(nextCourses.map((item) => item.accountKey)))

      const successCount = reports.filter((item) => item.ok).length
      const failCount = reports.length - successCount
      if (nextCourses.length > 0) {
        statusText.value = ''
        if (failCount > 0) {
          ElMessage.warning(`部分账号查课失败（${failCount} 条），请检查后重试`)
        }
      } else if (successCount > 0) {
        statusText.value = ''
        ElMessage.warning('查课完成，但未返回可选课程')
      } else {
        setStatus('查课失败，请检查账号密码或稍后重试', 'error')
      }
    } finally {
      queryElapsedSeconds.value = Number(((window.performance.now() - startAt) / 1000).toFixed(2))
      queryingCourses.value = false
      closeQueryingNotice()
    }
  }
  async function handleCreateOrder() {
    if (isShopClosed.value) {
      setStatus('在线商城已关闭，暂不可下单', 'warning')
      return
    }
    if (!form.value.cid) {
      setStatus('请先选择商品平台', 'warning')
      return
    }
    if (requiresCourseQuery.value && !selectedCourses.value.length) {
      setStatus('请至少选择一门课程', 'warning')
      return
    }
    if (!paymentMethods.value.length) {
      setStatus('当前无可用支付方式', 'warning')
      return
    }
    try {
      resolveSubmitContext()
    } catch (error: any) {
      setStatus(error?.message || '提交参数不完整', 'warning')
      return
    }
    openPayMethodDialog('create')
  }

  async function createOrderWithPayType(selectedPayType: string) {
    submittingOrder.value = true
    try {
      const context = resolveSubmitContext()
      const data: any = await apiPost('/api/zxcz/public/order/create', {
        ...buildIdentityPayload(),
        cid: form.value.cid,
        school: context.school,
        account: context.account,
        password: context.password,
        paymentMethod: selectedPayType,
        courses: context.courses
      })
      syncTokenFromResponse(data)
      syncQueryTokenToUrl()
      jumpToPay(data)
    } catch (error: any) {
      setStatus(error?.message || '下单失败', 'error')
      throw error
    } finally {
      submittingOrder.value = false
    }
  }

  async function loadOrders(force = false) {
    if (isShopClosed.value) {
      orders.value = []
      if (force) {
        setStatus('在线商城已关闭，无法查询订单', 'warning')
      }
      return
    }
    const kw = String(keyword.value || '').trim()
    if (!kw) {
      orders.value = []
      if (force) {
        ElMessage.warning('请输入账号或订单号后再查询')
      }
      return
    }
    if (kw.length < 2) {
      orders.value = []
      if (force) {
        ElMessage.warning('请输入至少 2 位关键词')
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
        queryToken: queryToken.value,
        outTradeNo
      })
      syncTokenFromResponse(data)
      syncQueryTokenToUrl()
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
      syncTokenFromResponse(data)
      syncQueryTokenToUrl()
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
    if (activePanel.value === panel) return
    activePanel.value = panel
    handlePanelTabChange(panel)
    if (panel === 'query' && String(keyword.value || '').trim().length >= 2) {
      loadOrders(false)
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
          queryToken: queryToken.value,
          outTradeNo
        })
        syncTokenFromResponse(data)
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
    initThemeMode()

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
    if (pollingTimer) {
      window.clearInterval(pollingTimer)
      pollingTimer = null
    }
  })
</script>



