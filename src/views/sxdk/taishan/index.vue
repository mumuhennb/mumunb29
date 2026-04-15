<template>
  <div class="taishan-page flex flex-col gap-4 pb-5" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="art-card-xs search-card">
      <ElForm inline class="query-form">
        <ElFormItem label="查询字段">
          <ElSelect v-model="query.search" class="w-140">
            <ElOption label="账号" value="phone" />
            <ElOption label="密码" value="password" />
            <ElOption label="UID" value="uid" />
            <ElOption label="平台" value="platform" />
            <ElOption label="姓名" value="name" />
            <ElOption label="地址" value="address" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElInput v-model.trim="query.keyword" placeholder="输入关键词" class="w-260" clearable />
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
            <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="art-table-card taishan-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">泰山打卡订单</h3>
          <ElSpace>
            <ElTag type="success" effect="light">总计 {{ pagination.total }} 条</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="taishan-table-card"
        @refresh="fetchList"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增订单</ElButton>
            <ElButton type="warning" plain :loading="syncLoading" @click="handleSyncOrders">同步源台</ElButton>
            <ElButton type="warning" plain @click="openGlobalCommentDialog">问题反馈</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无订单数据"
        empty-height="340px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #platform="{ row }">
          <ElTag type="info" effect="plain">{{ platformLabel(row.platform) }}</ElTag>
        </template>

        <template #week="{ row }">
          <span>{{ formatWeek(row.check_week || row.checkWeekList) }}</span>
        </template>

        <template #runType="{ row }">
          <ElTag
            v-if="String(row.platform || '').toLowerCase() === 'xyb'"
            :type="Number(row.runType || 1) === 3 ? 'warning' : Number(row.runType || 1) === 2 ? 'primary' : 'success'"
            effect="light"
          >
            {{ Number(row.runType || 1) === 3 ? '绑微1号' : Number(row.runType || 1) === 2 ? '账密1号' : '抓包' }}
          </ElTag>
          <span v-else>-</span>
        </template>

        <template #status="{ row }">
          <ElTag :type="Number(row.code || 0) === 1 ? 'success' : 'danger'">
            {{ Number(row.code || 0) === 1 ? '运行中' : '已暂停' }}
          </ElTag>
        </template>

        <template #wxpush="{ row }">
          <ElTag :type="row.wxpush ? 'success' : 'info'" effect="light">
            {{ row.wxpush ? '已绑定' : '未绑定' }}
          </ElTag>
        </template>

        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable icon="ri:file-list-3-line" icon-class="bg-primary/12 text-primary" @click="handleViewLog(row)" />
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ElDropdown trigger="click" @command="(cmd) => handleRowCommand(cmd, row)">
              <span class="more-action">更多</span>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem v-if="String(row.platform || '').toLowerCase() === 'xyb' && Number(row.runType || 1) === 2" command="bindWx">
                    升级绑微
                  </ElDropdownItem>
                  <ElDropdownItem command="source">源台详情</ElDropdownItem>
                  <ElDropdownItem command="nowCheck">立即打卡</ElDropdownItem>
                  <ElDropdownItem command="buPapers">补报告</ElDropdownItem>
                  <ElDropdownItem command="asyncTask">补报进度</ElDropdownItem>
                  <ElDropdownItem command="comment">问题反馈</ElDropdownItem>
                  <ElDropdownItem command="wxQr">微信推送二维码</ElDropdownItem>
                  <ElDropdownItem command="showDoc">绑定 ShowDoc</ElDropdownItem>
                  <ElDropdownItem command="toggleStatus">切换启停</ElDropdownItem>
                  <ElDropdownItem command="holiday">法定假日开关</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑订单' : '新增订单'"
      width="680px"
      top="4vh"
      class="order-dialog"
      destroy-on-close
    >
      <div class="order-dialog-body">
        <ElForm ref="formRef" :model="form" :rules="rules" label-width="120px">
          <ElFormItem label="平台" prop="platform">
            <ElSelect v-model="form.platform" class="w-full" :disabled="isEdit" filterable>
              <ElOption v-for="item in platformDisplayOptions" :key="item.value" :label="item.displayLabel" :value="item.value" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem v-if="form.platform === 'xxt'" label="登录方式">
            <ElSwitch
              v-model="xxtUsePhoneLogin"
              active-text="手机号"
              inactive-text="学号+学校"
              inline-prompt
              active-color="#13ce66"
              inactive-color="#13ce66"
            />
          </ElFormItem>

          <ElFormItem v-if="form.platform === 'xyb'" label="运行方式" prop="runType">
            <ElRadioGroup v-model="form.runType">
              <ElRadio :label="1">抓包</ElRadio>
              <ElRadio :label="2">账密1号</ElRadio>
              <ElRadio :label="3">绑微1号</ElRadio>
            </ElRadioGroup>
          </ElFormItem>

          <ElFormItem v-if="form.platform === 'xxt' && !xxtUsePhoneLogin" label="学校" prop="schoolId">
            <ElSelect
              v-model="form.schoolId"
              class="w-full"
              filterable
              remote
              reserve-keyword
              :remote-method="loadXxtSchoolOptions"
              :loading="xxtSchoolLoading"
              placeholder="请输入学校关键字搜索"
              @change="handleXxtSchoolChange"
            >
              <ElOption v-for="item in xxtSchoolList" :key="item.value" :label="item.label" :value="item.value" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem v-if="form.platform === 'xxy'" label="学校" prop="schoolId">
            <ElSelect v-model="form.schoolId" class="w-full" filterable :loading="xxySchoolLoading" @change="handleXxySchoolChange">
              <ElOption v-for="item in xxySchoolList" :key="item.value" :label="item.label" :value="item.value" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem v-if="form.platform === 'hzj'" label="学校" prop="schoolId">
            <ElSelect v-model="form.schoolId" class="w-full" filterable :loading="hzjSchoolLoading" @change="handleHzjSchoolChange">
              <ElOption v-for="item in hzjSchoolList" :key="item.value" :label="item.label" :value="item.value" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem label="账号" prop="phone">
            <ElInput v-model.trim="form.phone" :disabled="isEdit" />
          </ElFormItem>

          <ElFormItem label="密码" prop="password">
            <ElInput v-model.trim="form.password" show-password />
          </ElFormItem>

          <ElFormItem v-if="['xyb', 'gxy', 'xxt', 'gxzy', 'jxzhjy'].includes(form.platform)" label="项目关键词">
            <ElInput v-model.trim="form.projectName" />
          </ElFormItem>

          <ElFormItem label="快捷填充">
            <ElButton :loading="phoneInfoLoading" :disabled="!form.phone || !form.password" @click="handleSearchPhoneInfo">
              获取账号信息
            </ElButton>
            <span class="hint">输入账号密码后可自动回填大量字段</span>
          </ElFormItem>

          <ElCollapse v-model="advancedPanels" class="middle-collapse">
            <ElCollapseItem name="middle">
              <template #title>中间详细信息（默认折叠）</template>

              <ElFormItem label="姓名">
                <ElInput v-model.trim="form.name" />
              </ElFormItem>

              <ElFormItem v-if="form.platform !== 'zxjy'" label="岗位名称">
                <ElInput v-model.trim="form.gwName" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'zxjy'" label="岗位名称">
                <ElInput v-model.trim="form.customizedGwName" />
              </ElFormItem>

              <ElFormItem v-if="['gxy', 'xyb'].includes(form.platform)" label="国家">
                <ElInput v-model.trim="form.country" />
              </ElFormItem>

              <ElFormItem v-if="['gxy', 'xyb', 'xxy'].includes(form.platform)" label="省">
                <ElInput v-model.trim="form.province" />
              </ElFormItem>

              <ElFormItem v-if="['gxy', 'xyb', 'xxy'].includes(form.platform)" label="市">
                <ElInput v-model.trim="form.city" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'gxy'" label="区/县">
                <ElInput v-model.trim="form.area" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'xyb'" label="地区编码">
                <ElInput v-model.trim="form.adcode" />
              </ElFormItem>

              <ElFormItem v-if="['zxjy', 'xyb', 'xxy', 'xxt', 'hzj', 'gxzy', 'jxzhjy'].includes(form.platform)" label="公司地址">
                <ElInput v-model.trim="form.addressOld" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'qzt'" label="公司地址">
                <ElInput v-model.trim="form.officialAddress" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'gxy'" label="公司地址">
                <ElInput v-model.trim="form.jobAddress" />
              </ElFormItem>

              <ElFormItem v-if="form.platform !== 'xxy'" label="打卡地址" prop="address">
                <ElInput v-model.trim="form.address" />
              </ElFormItem>

              <ElFormItem v-if="form.platform === 'xxy'" label="打卡地址" prop="address">
                <ElSelect
                  v-model="form.address"
                  class="w-full"
                  filterable
                  :remote="xxyRemote.status"
                  :remote-method="handleXxyAddressSearch"
                  :loading="xxyRemote.loading"
                  @change="handleXxyAddressChange"
                >
                  <ElOption v-for="item in xxyAddressPois" :key="item.textValue" :label="item.textValue" :value="item.value" />
                </ElSelect>
                <div class="mt-6">
                  <ElSwitch v-model="xxyRemote.status" active-text="在线搜索" inactive-text="离线搜索" inline-prompt />
                </div>
              </ElFormItem>

              <ElFormItem label="经度" prop="lng">
                <ElInput v-model.trim="form.lng" />
              </ElFormItem>

              <ElFormItem label="纬度" prop="lat">
                <ElInput v-model.trim="form.lat" />
              </ElFormItem>
            </ElCollapseItem>
          </ElCollapse>

          <ElFormItem v-if="form.platform === 'zxjy'" label="打卡时间" prop="check_time">
            <ElTimePicker v-model="form.check_time" value-format="HH:mm:ss" class="w-full" />
          </ElFormItem>

          <ElFormItem v-else label="上班打卡时间" prop="up_check_time">
            <ElTimePicker v-model="form.up_check_time" value-format="HH:mm:ss" class="w-full" />
          </ElFormItem>

          <ElFormItem v-if="showDownCheckToggle" label="下班打卡">
            <ElSwitch v-model="downCheckEnabled" />
          </ElFormItem>

          <ElFormItem v-if="needDownCheckTime && form.platform !== 'zxjy'" label="下班打卡时间" prop="down_check_time">
            <ElTimePicker v-model="form.down_check_time" value-format="HH:mm:ss" class="w-full" />
          </ElFormItem>

          <ElFormItem label="打卡周期" prop="check_week">
            <ElCheckboxGroup v-model="form.check_week">
              <ElCheckbox :label="0">周一</ElCheckbox>
              <ElCheckbox :label="1">周二</ElCheckbox>
              <ElCheckbox :label="2">周三</ElCheckbox>
              <ElCheckbox :label="3">周四</ElCheckbox>
              <ElCheckbox :label="4">周五</ElCheckbox>
              <ElCheckbox :label="5">周六</ElCheckbox>
              <ElCheckbox :label="6">周日</ElCheckbox>
            </ElCheckboxGroup>
          </ElFormItem>

          <ElFormItem label="结束日期" prop="end_time">
            <ElDatePicker v-model="form.end_time" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </ElFormItem>

          <ElFormItem label="日报/周报/月报">
            <ElSpace>
              <ElSwitch v-model="form.day_paper" active-text="日报" />
              <ElSwitch v-model="form.week_paper" active-text="周报" />
              <ElSwitch v-model="form.month_paper" active-text="月报" />
            </ElSpace>
          </ElFormItem>

          <ElFormItem label="遵循法定节假日">
            <ElSwitch v-model="form.holiday" />
          </ElFormItem>

          <ElFormItem label="ShowDoc 推送">
            <ElInput v-model.trim="form.wxpush" placeholder="可留空，格式：https://push.showdoc.com.cn/server/api/push/..." />
          </ElFormItem>

          <ElFormItem label="预估费用">
            <div class="fee-line">
              <span>单价 {{ unitPriceText }} / 天，天数 {{ estimateDays }}，预估 {{ totalFeeText }}</span>
            </div>
          </ElFormItem>
        </ElForm>
      </div>
      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitting" @click="handleSubmit">{{ isEdit ? '保存修改' : '提交订单' }}</ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="logDialogVisible" title="执行日志" width="780px" top="5vh" destroy-on-close>
      <ElTable :data="logs" border stripe max-height="520">
        <ElTableColumn type="index" label="#" width="56" />
        <ElTableColumn prop="logTime" label="时间" min-width="180" />
        <ElTableColumn prop="logType" label="类型" min-width="120" />
        <ElTableColumn prop="logText" label="内容" min-width="360" show-overflow-tooltip />
      </ElTable>
    </ElDialog>

    <ElDialog v-model="buDialogVisible" title="补报告" width="480px" top="7vh" destroy-on-close>
      <ElForm :model="buForm" label-width="100px">
        <ElFormItem label="报告类型">
          <ElSelect v-model="buForm.levelName" class="w-full">
            <ElOption v-if="buForm.platform !== 'qzt'" label="日报" value="日报" />
            <ElOption label="周报" value="周报" />
            <ElOption label="月报" value="月报" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="开始日期">
          <ElDatePicker v-model="buForm.startTime" type="date" value-format="YYYY-MM-DD" class="w-full" />
        </ElFormItem>
        <ElFormItem label="结束日期">
          <ElDatePicker v-model="buForm.endTime" type="date" value-format="YYYY-MM-DD" class="w-full" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElSpace>
          <ElButton @click="buDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="buSubmitting" @click="submitBuPapers">提交</ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="commentDialogVisible" title="问题反馈" width="640px" top="6vh" destroy-on-close>
      <ElInput v-model="commentQuestion" type="textarea" :rows="3" placeholder="请输入问题" />
      <div class="comment-actions">
        <ElButton type="primary" size="small" :loading="commentSubmitting" @click="submitComment">提交反馈</ElButton>
      </div>
      <ElTable :data="commentList" border stripe max-height="420" empty-text="暂无反馈记录">
        <ElTableColumn type="index" label="#" width="56" />
        <ElTableColumn prop="question" label="问题" min-width="280" show-overflow-tooltip />
        <ElTableColumn prop="answer" label="回复" min-width="280" show-overflow-tooltip />
        <ElTableColumn prop="createTime" label="时间" min-width="170" />
      </ElTable>
    </ElDialog>

    <ElDialog v-model="noticeDialogVisible" title="公告" width="460px" top="7vh" destroy-on-close class="notice-dialog">
      <div class="notice-dialog-content" v-html="noticeHtml"></div>
      <template #footer>
        <ElButton type="primary" @click="noticeDialogVisible = false">我知道了</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, h, onMounted, reactive, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
  import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
  import type { ColumnOption } from '@/types/component'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import {
    createTaishanOrder,
    deleteTaishanOrder,
    fetchTaishanDetail,
    fetchTaishanList,
    fetchTaishanLogs,
    fetchTaishanNotice,
    fetchTaishanPrice,
    fetchTaishanSourceOrder,
    searchTaishanPhoneInfo,
    taishanAddComment,
    taishanBuPapers,
    taishanChangeCheckCode,
    taishanChangeHolidayCode,
    taishanGetAsyncTask,
    taishanGetCommentList,
    taishanGetWxPush,
    taishanHzjGetSchoolList,
    taishanNowCheck,
    taishanSyncOrders,
    taishanUseShowDoc,
    taishanXxtGetSchoolList,
    taishanXxyAddressSearchPoi,
    taishanXxyGetSchoolList,
    taishanXybBindWx,
    updateTaishanOrder,
    type TaishanOrderItem
  } from '@/api/sxdk/taishanapi'

  defineOptions({ name: 'SxdkTaishan' })

  interface SchoolOption {
    label: string
    value: string
    url?: string
  }

  interface AddressOption {
    label: string
    value: string
    addressName?: string
    lat?: string
    lng?: string
    textValue: string
  }

  interface TaishanForm {
    id?: number
    platform: string
    runType: number
    school: string
    schoolName: string
    schoolId: string
    url: string
    addressName: string
    phone: string
    password: string
    name: string
    gwName: string
    customizedGwName: string
    country: string
    province: string
    city: string
    area: string
    adcode: string
    addressOld: string
    officialAddress: string
    jobAddress: string
    address: string
    lat: string
    lng: string
    projectName: string
    check_time: string
    up_check_time: string
    down_check_time: string
    check_week: number[]
    end_time: string
    day_paper: boolean
    week_paper: boolean
    month_paper: boolean
    holiday: boolean
    wxpush: string
  }

  interface BuForm {
    id?: number
    platform: string
    levelName: string
    startTime: string
    endTime: string
  }

  const platformOptions = [
    { value: 'zxjy', label: '职校家园' },
    { value: 'qzt', label: '青职通' },
    { value: 'gxy', label: '工学云' },
    { value: 'xyb', label: '校友帮' },
    { value: 'xxy', label: '习讯云' },
    { value: 'xxt', label: '学习通' },
    { value: 'hzj', label: '慧职教' },
    { value: 'gxzy', label: '广西职院' },
    { value: 'jxzhjy', label: '江西智慧教育' }
  ]

  const showSearchBar = ref(true)
  const loading = ref(false)
  const syncLoading = ref(false)
  const submitting = ref(false)
  const phoneInfoLoading = ref(false)
  const list = ref<TaishanOrderItem[]>([])
  const noticeText = ref('')
  const noticeDialogVisible = ref(false)
  const noticeHtml = computed(() => sanitizeNoticeHtml(noticeText.value) || '暂无公告')

  const NOTICE_ALLOWED_TAGS = new Set(['div', 'p', 'br', 'b', 'strong', 'i', 'em', 'u', 'span', 'a', 'ul', 'ol', 'li'])
  const NOTICE_ALLOWED_STYLES = new Set(['text-align', 'color', 'font-weight', 'text-decoration'])

  function escapeHtml(input: string) {
    return input
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;')
  }

  function normalizeNoticeText(raw: unknown) {
    return String(raw ?? '')
      .replace(/\\r\\n/gi, '\n')
      .replace(/\\n/gi, '\n')
      .replace(/\\r/gi, '\n')
      .replace(/\/n/gi, '\n')
      .replace(/<\s*a\s*\/\s*>/gi, '</a>')
      .trim()
  }

  function sanitizeInlineStyle(styleText: string) {
    if (!styleText) return ''
    const safeRules: string[] = []
    styleText.split(';').forEach((rule) => {
      const [rawProp, ...rawValueParts] = rule.split(':')
      if (!rawProp || rawValueParts.length === 0) return
      const prop = rawProp.trim().toLowerCase()
      const value = rawValueParts.join(':').trim()
      if (!prop || !value || !NOTICE_ALLOWED_STYLES.has(prop)) return
      if (/expression|javascript:|url\s*\(/i.test(value)) return
      safeRules.push(`${prop}: ${value}`)
    })
    return safeRules.join('; ')
  }

  function sanitizeNoticeHtml(raw: unknown) {
    const normalized = normalizeNoticeText(raw)
    if (!normalized) return ''
    if (typeof window === 'undefined' || typeof DOMParser === 'undefined') {
      return escapeHtml(normalized).replace(/\r\n|\r|\n/g, '<br>')
    }

    const parser = new DOMParser()
    const doc = parser.parseFromString(`<div>${normalized}</div>`, 'text/html')
    const sourceRoot = doc.body.firstElementChild
    if (!sourceRoot) {
      return escapeHtml(normalized).replace(/\r\n|\r|\n/g, '<br>')
    }

    const targetRoot = doc.createElement('div')

    const sanitizeNode = (node: Node): Node | null => {
      if (node.nodeType === Node.TEXT_NODE) {
        return doc.createTextNode(node.textContent || '')
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return null

      const element = node as HTMLElement
      const tag = element.tagName.toLowerCase()

      if (!NOTICE_ALLOWED_TAGS.has(tag)) {
        const fragment = doc.createDocumentFragment()
        Array.from(element.childNodes).forEach((child) => {
          const safeChild = sanitizeNode(child)
          if (safeChild) fragment.appendChild(safeChild)
        })
        return fragment
      }

      const safeElement = doc.createElement(tag)
      const safeStyle = sanitizeInlineStyle(String(element.getAttribute('style') || ''))
      if (safeStyle) {
        safeElement.setAttribute('style', safeStyle)
      }

      if (tag === 'a') {
        const href = String(element.getAttribute('href') || '').trim()
        if (/^(https?:\/\/|mailto:|tel:)/i.test(href)) {
          safeElement.setAttribute('href', href)
        }
        if (String(element.getAttribute('target') || '').trim().toLowerCase() === '_blank') {
          safeElement.setAttribute('target', '_blank')
          safeElement.setAttribute('rel', 'noopener noreferrer')
        }
      }

      Array.from(element.childNodes).forEach((child) => {
        const safeChild = sanitizeNode(child)
        if (safeChild) safeElement.appendChild(safeChild)
      })
      return safeElement
    }

    Array.from(sourceRoot.childNodes).forEach((child) => {
      const safeChild = sanitizeNode(child)
      if (safeChild) targetRoot.appendChild(safeChild)
    })

    return targetRoot.innerHTML || escapeHtml(normalized).replace(/\r\n|\r|\n/g, '<br>')
  }

  const query = reactive({
    keyword: '',
    search: 'phone'
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const paginationOptions = {
    pageSizes: [10, 20, 50, 100, 200],
    align: 'center' as const,
    layout: 'sizes, prev, pager, next, jumper',
    background: true,
    pagerCount: 7
  }

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const formRef = ref<FormInstance>()
  const platformPriceLoading = ref(false)
  const platformUnitPriceMap = ref<Record<string, number>>({})
  const unitPrice = ref(0)
  const totalFee = ref(0)

  const xxtUsePhoneLogin = ref(true)
  const downCheckEnabled = ref(false)
  const xxtSchoolLoading = ref(false)
  const xxySchoolLoading = ref(false)
  const hzjSchoolLoading = ref(false)
  const xxtSchoolList = ref<SchoolOption[]>([])
  const xxySchoolList = ref<SchoolOption[]>([])
  const hzjSchoolList = ref<SchoolOption[]>([])
  const xxyAddressPois = ref<AddressOption[]>([])
  const xxyRemote = reactive({ status: false, loading: false })

  const logDialogVisible = ref(false)
  const logs = ref<Record<string, any>[]>([])

  const buDialogVisible = ref(false)
  const buSubmitting = ref(false)
  const buForm = reactive<BuForm>({
    platform: '',
    levelName: '日报',
    startTime: '',
    endTime: ''
  })

  const commentDialogVisible = ref(false)
  const commentSubmitting = ref(false)
  const commentOrderId = ref<number | undefined>(undefined)
  const commentQuestion = ref('')
  const commentList = ref<Record<string, any>[]>([])
  const advancedPanels = ref<string[]>([])

  function createEmptyForm(): TaishanForm {
    return {
      platform: 'zxjy',
      runType: 1,
      school: '',
      schoolName: '',
      schoolId: '',
      url: '',
      addressName: '',
      phone: '',
      password: '',
      name: '',
      gwName: '',
      customizedGwName: '',
      country: '中国',
      province: '',
      city: '',
      area: '',
      adcode: '',
      addressOld: '',
      officialAddress: '',
      jobAddress: '',
      address: '',
      lat: '',
      lng: '',
      projectName: '',
      check_time: '',
      up_check_time: '',
      down_check_time: '',
      check_week: [0, 1, 2, 3, 4],
      end_time: '',
      day_paper: false,
      week_paper: false,
      month_paper: false,
      holiday: false,
      wxpush: ''
    }
  }

  const form = reactive<TaishanForm>(createEmptyForm())

  const showDownCheckToggle = computed(() => ['xxy', 'hzj', 'gxzy', 'jxzhjy'].includes(form.platform))
  const needDownCheckTime = computed(
    () => form.platform === 'qzt' || form.platform === 'gxy' || (showDownCheckToggle.value && downCheckEnabled.value)
  )
  const estimateDays = computed(() => calcChargeDays(form.end_time, form.check_week))
  const unitPriceText = computed(() => Number(unitPrice.value || 0).toFixed(2))
  const totalFeeText = computed(() => Number(totalFee.value || 0).toFixed(2))
  const platformDisplayOptions = computed(() =>
    platformOptions.map((item) => {
      const price = Number(platformUnitPriceMap.value[item.value] ?? 0)
      const unit = Number.isFinite(price) && price > 0 ? price : 0
      return {
        ...item,
        displayLabel: `${item.label}（${formatPoints(unit)}积分/天）`
      }
    })
  )

  const rules: FormRules<TaishanForm> = {
    platform: [{ required: true, message: '请选择平台', trigger: 'change' }],
    schoolId: [
      {
        validator: (_rule, value, callback) => {
          const text = String(value || '').trim()
          const schoolRequired =
            (form.platform === 'xxt' && !xxtUsePhoneLogin.value) || form.platform === 'xxy' || form.platform === 'hzj'
          if (schoolRequired && !text) {
            callback(new Error('请选择学校'))
            return
          }
          callback()
        },
        trigger: 'change'
      }
    ],
    phone: [{ required: true, message: '请输入账号', trigger: 'blur' }],
    password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
    address: [{ required: true, message: '请输入打卡地址', trigger: 'blur' }],
    lng: [{ required: true, message: '请输入经度', trigger: 'blur' }],
    lat: [{ required: true, message: '请输入纬度', trigger: 'blur' }],
    check_week: [{ type: 'array', required: true, message: '请选择打卡周期', trigger: 'change' }],
    end_time: [{ required: true, message: '请选择结束日期', trigger: 'change' }]
  }

  const columnChecks = ref<ColumnOption<TaishanOrderItem>[]>([
    { prop: 'operation', label: '操作', width: 230, useSlot: true, align: 'center', disabled: true },
    { type: 'globalIndex', label: '#', width: 64, align: 'center', disabled: true },
    { prop: 'platform', label: '平台', minWidth: 140, useSlot: true, align: 'center' },
    { prop: 'phone', label: '账号', minWidth: 150, showOverflowTooltip: true },
    { prop: 'name', label: '姓名', minWidth: 110, showOverflowTooltip: true },
    { prop: 'address', label: '地址', minWidth: 220, showOverflowTooltip: true },
    { prop: 'week', label: '打卡周期', minWidth: 130, useSlot: true, align: 'center' },
    { prop: 'runType', label: '运行模式', minWidth: 120, useSlot: true, align: 'center' },
    { prop: 'end_time', label: '结束日期', minWidth: 120, align: 'center' },
    { prop: 'status', label: '状态', width: 90, useSlot: true, align: 'center' },
    { prop: 'wxpush', label: '推送', width: 90, useSlot: true, align: 'center' },
    { prop: 'createTime', label: '创建时间', minWidth: 170, align: 'center' },
    { prop: 'updateTime', label: '更新时间', minWidth: 170, align: 'center' }
  ])

  const tableColumns = computed(() => columnChecks.value.filter((col) => (col.visible ?? col.checked) !== false))

  function unwrapData(source: any) {
    return source?.data ?? source
  }

  function toNumber(value: unknown, fallback = Number.NaN) {
    const num = Number(value)
    return Number.isFinite(num) ? num : fallback
  }

  function formatPoints(value: number) {
    const normalized = Number.isFinite(value) ? value : 0
    return Number.isInteger(normalized) ? String(normalized) : normalized.toFixed(2).replace(/\.?0+$/, '')
  }

  function platformLabel(value: string) {
    return platformOptions.find((item) => item.value === String(value || '').toLowerCase())?.label || value || '-'
  }

  function formatWeek(raw: unknown) {
    const map: Record<number, string> = {
      0: '周一',
      1: '周二',
      2: '周三',
      3: '周四',
      4: '周五',
      5: '周六',
      6: '周日'
    }
    const arr = Array.isArray(raw)
      ? raw.map((n) => Number(n))
      : String(raw || '')
          .split(',')
          .map((n) => Number(String(n).trim()))
          .filter((n) => Number.isFinite(n))
    const labels = Array.from(new Set(arr)).filter((n) => n >= 0 && n <= 6).map((n) => map[n])
    return labels.length ? labels.join('、') : '-'
  }

  function parseCheckWeekList(raw: unknown) {
    const arr = Array.isArray(raw)
      ? raw
      : String(raw || '')
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean)
    const set = new Set<number>()
    arr.forEach((one) => {
      const n = Number(one)
      if (!Number.isFinite(n)) return
      if (n >= 0 && n <= 6) set.add(n)
      else if (n >= 1 && n <= 7) set.add(n - 1)
    })
    return Array.from(set).sort((a, b) => a - b)
  }

  function calcChargeDays(endDate: string, checkWeek: number[]) {
    if (!endDate || !checkWeek?.length) return 0
    const end = new Date(endDate + 'T23:59:59').getTime()
    if (!Number.isFinite(end)) return 0
    const now = Date.now()
    if (end < now) return 0

    const weekSet = new Set(checkWeek.map((n) => Number(n)).filter((n) => n >= 0 && n <= 6))
    if (weekSet.size === 0) return 0

    let count = 0
    const cursor = new Date()
    cursor.setHours(0, 0, 0, 0)
    while (cursor.getTime() <= end) {
      const jsDay = cursor.getDay()
      const day = jsDay === 0 ? 6 : jsDay - 1
      if (weekSet.has(day)) count += 1
      cursor.setDate(cursor.getDate() + 1)
    }
    return count
  }

  function extractPricePayload(source: any) {
    if (source && typeof source === 'object' && source.data && typeof source.data === 'object') {
      return source.data
    }
    return source || {}
  }

  function parseUnitPrice(source: any, days = 1) {
    const payload = extractPricePayload(source)
    const direct = toNumber(payload?.unitPrice ?? payload?.dayPrice ?? payload?.pricePerDay, Number.NaN)
    if (Number.isFinite(direct) && direct >= 0) return direct
    const total = toNumber(payload?.totalPrice ?? payload?.total ?? payload?.price ?? payload?.amount, Number.NaN)
    if (Number.isFinite(total) && total >= 0) {
      return days > 0 ? total / days : total
    }
    return 0
  }

  function parseTotalPrice(source: any, days: number) {
    const payload = extractPricePayload(source)
    const total = toNumber(payload?.totalPrice ?? payload?.total ?? payload?.price ?? payload?.amount, Number.NaN)
    if (Number.isFinite(total) && total >= 0) return total
    return parseUnitPrice(source, days) * Math.max(days, 0)
  }

  function resetForm() {
    Object.assign(form, createEmptyForm())
    xxtUsePhoneLogin.value = true
    downCheckEnabled.value = false
    xxyAddressPois.value = []
    advancedPanels.value = []
    formRef.value?.clearValidate()
  }

  function toFormModel(source: Record<string, any>) {
    form.id = Number(source.id || form.id || 0) || undefined
    form.platform = String(source.platform || form.platform || 'zxjy').toLowerCase()
    form.runType = Number(source.runType || form.runType || 1) || 1
    form.school = String(source.school || '')
    form.schoolName = String(source.schoolName || '')
    form.schoolId = String(source.schoolId || '')
    form.url = String(source.url || '')
    form.addressName = String(source.addressName || '')
    form.phone = String(source.phone || '')
    form.password = String(source.password || '')
    form.name = String(source.name || '')
    form.gwName = String(source.gwName || source.jobName || '')
    form.customizedGwName = String(source.customizedGwName || form.gwName || '')
    form.country = String(source.country || form.country || '中国')
    form.province = String(source.province || '')
    form.city = String(source.city || '')
    form.area = String(source.area || '')
    form.adcode = String(source.adcode || '')
    form.addressOld = String(source.addressOld || '')
    form.officialAddress = String(source.officialAddress || '')
    form.jobAddress = String(source.jobAddress || '')
    form.address = String(source.address || '')
    form.lat = String(source.lat || source.latitude || '')
    form.lng = String(source.lng || source.longitude || '')
    form.projectName = String(source.projectName || source.planName || '')
    form.check_time = String(source.check_time || '')
    form.up_check_time = String(source.up_check_time || source.checkInTime || '')
    form.down_check_time = String(source.down_check_time || source.checkOutTime || '')
    form.check_week = parseCheckWeekList(source.check_week || source.weekList || form.check_week)
    form.end_time = String(source.end_time || source.endTime || form.end_time || '').slice(0, 10)
    form.day_paper = Number(source.day_paper || 2) === 1 || source.day_paper === true
    form.week_paper = Number(source.week_paper || 2) === 1 || source.week_paper === true
    form.month_paper = Number(source.month_paper || 2) === 1 || source.month_paper === true
    form.holiday = Number(source.holiday || 2) === 1 || source.holiday === true
    form.wxpush = String(source.wxpush || '')

    xxtUsePhoneLogin.value = !(form.platform === 'xxt' && form.schoolId)
    downCheckEnabled.value = form.platform === 'qzt' || form.platform === 'gxy' || !!form.down_check_time
  }

  function buildSubmitPayload() {
    const payload: Record<string, any> = {
      ...form,
      check_week: form.check_week.join(','),
      day_paper: form.day_paper ? 1 : 2,
      week_paper: form.week_paper ? 1 : 2,
      month_paper: form.month_paper ? 1 : 2,
      holiday: form.holiday ? 1 : 2
    }
    payload.up_check_time = form.platform === 'zxjy' ? form.check_time : form.up_check_time
    payload.down_check_time = needDownCheckTime.value ? form.down_check_time : ''
    if (form.platform === 'xxt' && xxtUsePhoneLogin.value) {
      payload.school = ''
      payload.schoolId = ''
    }
    if (form.platform !== 'xyb') payload.runType = 1
    if (form.platform !== 'xxy') payload.addressName = ''
    return payload
  }

  async function loadPlatformUnitPrices(force = false) {
    if (platformPriceLoading.value) return
    if (
      !force &&
      platformOptions.length > 0 &&
      platformOptions.every((item) => platformUnitPriceMap.value[item.value] != null)
    ) {
      return
    }

    platformPriceLoading.value = true
    try {
      const results = await Promise.allSettled(
        platformOptions.map(async (item) => {
          const ret = await fetchTaishanPrice(item.value, 1, 1)
          return {
            value: item.value,
            unitPrice: parseUnitPrice(ret, 1)
          }
        })
      )

      const next = { ...platformUnitPriceMap.value }
      results.forEach((result, index) => {
        const type = platformOptions[index]?.value
        if (!type) return
        if (result.status === 'fulfilled') {
          next[type] = result.value.unitPrice
        } else if (next[type] == null) {
          next[type] = 0
        }
      })
      platformUnitPriceMap.value = next
    } finally {
      platformPriceLoading.value = false
    }
  }

  async function ensureXxySchoolList() {
    if (xxySchoolLoading.value || xxySchoolList.value.length > 0) return
    xxySchoolLoading.value = true
    try {
      const ret = await taishanXxyGetSchoolList()
      const payload = unwrapData(ret)
      const upstream = payload?.data ?? payload
      const groups = Array.isArray(upstream?.data) ? upstream.data : Array.isArray(upstream) ? upstream : []
      const next: SchoolOption[] = []
      groups.forEach((group: any) => {
        const schools = Array.isArray(group?.schools) ? group.schools : []
        schools.forEach((school: any) => {
          next.push({
            label: String(school?.school_name || school?.schoolName || ''),
            value: String(school?.school_id || school?.schoolId || ''),
            url: String(school?.differ_api || '')
          })
        })
      })
      xxySchoolList.value = next.filter((item) => item.label && item.value)
    } catch {
      xxySchoolList.value = []
    } finally {
      xxySchoolLoading.value = false
    }
  }

  async function ensureHzjSchoolList() {
    if (hzjSchoolLoading.value || hzjSchoolList.value.length > 0) return
    hzjSchoolLoading.value = true
    try {
      const ret = await taishanHzjGetSchoolList()
      const payload = unwrapData(ret)
      const upstream = payload?.data ?? payload
      const data = upstream?.data && typeof upstream.data === 'object' ? upstream.data : upstream
      const next: SchoolOption[] = []
      Object.values(data || {}).forEach((group: any) => {
        if (!Array.isArray(group)) return
        group.forEach((school: any) => {
          next.push({
            label: String(school?.schoolName || school?.name || ''),
            value: String(school?.schoolId || school?.id || '')
          })
        })
      })
      hzjSchoolList.value = next.filter((item) => item.label && item.value)
    } catch {
      hzjSchoolList.value = []
    } finally {
      hzjSchoolLoading.value = false
    }
  }

  async function loadXxtSchoolOptions(keyword: string) {
    xxtSchoolLoading.value = true
    try {
      const ret = await taishanXxtGetSchoolList(keyword || '')
      const payload = unwrapData(ret)
      const upstream = payload?.data ?? payload
      const froms = Array.isArray(upstream?.froms)
        ? upstream.froms
        : Array.isArray(upstream?.data?.froms)
          ? upstream.data.froms
          : []
      xxtSchoolList.value = froms
        .map((item: any) => ({
          label: String(item?.name || ''),
          value: String(item?.schoolid || item?.schoolId || '')
        }))
        .filter((item: SchoolOption) => item.label && item.value)
    } catch {
      xxtSchoolList.value = []
    } finally {
      xxtSchoolLoading.value = false
    }
  }

  function handleXxtSchoolChange(value: string) {
    const hit = xxtSchoolList.value.find((item) => item.value === value)
    if (!hit) return
    form.school = hit.label
    form.schoolId = hit.value
  }

  function handleXxySchoolChange(value: string) {
    const hit = xxySchoolList.value.find((item) => item.value === value)
    if (!hit) return
    form.school = hit.label
    form.schoolId = hit.value
    form.url = String(hit.url || '')
  }

  function handleHzjSchoolChange(value: string) {
    const hit = hzjSchoolList.value.find((item) => item.value === value)
    if (!hit) return
    form.schoolName = hit.label
    form.schoolId = hit.value
  }

  async function handleXxyAddressSearch(keyword: string) {
    if (!keyword) {
      xxyAddressPois.value = []
      return
    }
    if (!xxyRemote.status) {
      const text = keyword.toLowerCase()
      xxyAddressPois.value = xxyAddressPois.value.filter((item) => item.textValue.toLowerCase().includes(text))
      return
    }
    xxyRemote.loading = true
    try {
      const ret = await taishanXxyAddressSearchPoi({
        text: keyword,
        lat: form.lat || undefined,
        lng: form.lng || undefined
      })
      const payload = unwrapData(ret)
      const upstream = payload?.data ?? payload
      const addressPois = Array.isArray(upstream?.data?.addressPois)
        ? upstream.data.addressPois
        : Array.isArray(upstream?.addressPois)
          ? upstream.addressPois
          : []
      xxyAddressPois.value = addressPois.map((item: any) => ({
        label: String(item?.value || ''),
        value: String(item?.value || ''),
        addressName: String(item?.addressName || ''),
        lat: String(item?.lat || ''),
        lng: String(item?.lng || ''),
        textValue: `${String(item?.value || '')}${String(item?.text || '')}`
      }))
    } catch {
      xxyAddressPois.value = []
    } finally {
      xxyRemote.loading = false
    }
  }

  function handleXxyAddressChange(value: string) {
    const hit = xxyAddressPois.value.find((item) => item.value === value)
    if (!hit) return
    form.address = hit.value
    form.addressName = hit.addressName || ''
    form.lat = hit.lat || form.lat
    form.lng = hit.lng || form.lng
  }

  async function fetchList() {
    loading.value = true
    try {
      const res = await fetchTaishanList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        search: query.search
      })
      list.value = res.list || []
      pagination.total = Number(res.total || 0)
      pagination.current = Number(res.page || pagination.current)
      pagination.size = Number(res.size || pagination.size)
    } catch (err: any) {
      ElMessage.error(err?.message || '列表加载失败')
    } finally {
      loading.value = false
    }
  }

  async function fetchNotice() {
    try {
      const res = await fetchTaishanNotice()
      const data = res?.data ?? res
      if (Array.isArray(data)) {
        noticeText.value = data
          .map((item: any) => String(item?.content || item?.msg || '').trim())
          .filter(Boolean)
          .join('<br/>')
      } else if (typeof data === 'object') {
        noticeText.value = String((data as any)?.content || (data as any)?.msg || '').trim()
      } else {
        noticeText.value = String(data || '').trim()
      }
      if (noticeText.value) {
        noticeDialogVisible.value = true
      }
    } catch {
      noticeText.value = ''
    }
  }

  function handleSearch() {
    pagination.current = 1
    fetchList()
  }

  function handleReset() {
    query.keyword = ''
    query.search = 'phone'
    pagination.current = 1
    fetchList()
  }

  function handleCurrentChange(current: number) {
    pagination.current = current
    fetchList()
  }

  function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    fetchList()
  }

  function openCreateDialog() {
    isEdit.value = false
    resetForm()
    loadPlatformUnitPrices()
    dialogVisible.value = true
  }

  async function openEditDialog(row: TaishanOrderItem) {
    isEdit.value = true
    resetForm()
    try {
      const detail = (await fetchTaishanDetail(Number(row.id))) as Record<string, any>
      toFormModel(detail)
      try {
        const sourceRet = await fetchTaishanSourceOrder(Number(row.id))
        const payload = unwrapData(sourceRet)
        const source = Array.isArray(payload?.data) ? payload.data[0] : payload?.data || payload
        if (source && typeof source === 'object') {
          toFormModel({ ...(source as Record<string, any>), id: detail.id, platform: detail.platform, phone: detail.phone, runType: detail.runType, wxpush: detail.wxpush })
        }
      } catch {
        // ignore source merge failure
      }
      loadPlatformUnitPrices()
      dialogVisible.value = true
    } catch (err: any) {
      ElMessage.error(err?.message || '读取详情失败')
    }
  }

  async function handleSearchPhoneInfo() {
    phoneInfoLoading.value = true
    try {
      const ret = await searchTaishanPhoneInfo({
        platform: form.platform,
        phone: form.phone,
        password: form.password,
        schoolId: form.schoolId || undefined
      })
      const payload = unwrapData(ret)
      const source = Array.isArray(payload?.data) ? payload.data[0] : payload?.data || payload
      if (source && typeof source === 'object') {
        toFormModel(source as Record<string, any>)
      }
      ElMessage.success('拉取成功')
    } catch (err: any) {
      ElMessage.error(err?.message || '拉取失败')
    } finally {
      phoneInfoLoading.value = false
    }
  }

  async function handleSubmit() {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return

    submitting.value = true
    try {
      const payload = buildSubmitPayload()
      if (isEdit.value) {
        await updateTaishanOrder(payload)
        ElMessage.success('修改成功')
      } else {
        await createTaishanOrder(payload)
        ElMessage.success('添加成功')
      }
      dialogVisible.value = false
      fetchList()
    } catch (err: any) {
      ElMessage.error(err?.message || (isEdit.value ? '修改失败' : '添加失败'))
    } finally {
      submitting.value = false
    }
  }

  async function handleDelete(row: TaishanOrderItem) {
    try {
      await ElMessageBox.confirm(`确认删除账号 ${row.phone} 吗？`, '删除确认', { type: 'warning' })
      await deleteTaishanOrder(Number(row.id))
      ElMessage.success('删除成功')
      fetchList()
    } catch (err: any) {
      if (err === 'cancel' || err === 'close') return
      ElMessage.error(err?.message || '删除失败')
    }
  }

  async function handleViewLog(row: TaishanOrderItem) {
    try {
      const res = await fetchTaishanLogs(Number(row.id))
      logs.value = Array.isArray(res?.rows) ? res.rows : []
      logDialogVisible.value = true
    } catch (err: any) {
      ElMessage.error(err?.message || '读取日志失败')
    }
  }

  function openBuDialog(row: TaishanOrderItem) {
    buForm.id = Number(row.id)
    buForm.platform = String(row.platform || '').toLowerCase()
    buForm.levelName = buForm.platform === 'qzt' ? '周报' : '日报'
    buForm.startTime = ''
    buForm.endTime = ''
    buDialogVisible.value = true
  }

  async function submitBuPapers() {
    if (!buForm.id || !buForm.startTime || !buForm.endTime || !buForm.levelName) {
      ElMessage.warning('请完整填写补报告信息')
      return
    }
    buSubmitting.value = true
    try {
      await taishanBuPapers({
        id: buForm.id,
        startTime: buForm.startTime,
        endTime: buForm.endTime,
        levelName: buForm.levelName
      })
      ElMessage.success('补报告提交成功')
      buDialogVisible.value = false
    } catch (err: any) {
      ElMessage.error(err?.message || '补报告失败')
    } finally {
      buSubmitting.value = false
    }
  }

  async function openCommentDialog(row: TaishanOrderItem) {
    commentOrderId.value = Number(row.id)
    commentQuestion.value = ''
    commentDialogVisible.value = true
    await refreshCommentList()
  }

  async function openGlobalCommentDialog() {
    commentOrderId.value = undefined
    commentQuestion.value = ''
    commentDialogVisible.value = true
    await refreshCommentList()
  }

  async function refreshCommentList() {
    try {
      const ret = await taishanGetCommentList(commentOrderId.value)
      const data = ret?.data || []
      commentList.value = Array.isArray(data) ? data : []
    } catch {
      commentList.value = []
    }
  }

  async function submitComment() {
    const question = commentQuestion.value.trim()
    if (!question) {
      ElMessage.warning('请输入问题内容')
      return
    }
    commentSubmitting.value = true
    try {
      await taishanAddComment(commentOrderId.value, question)
      ElMessage.success('提交成功')
      commentQuestion.value = ''
      await refreshCommentList()
    } catch (err: any) {
      ElMessage.error(err?.message || '提交失败')
    } finally {
      commentSubmitting.value = false
    }
  }

  async function showWxQr(id: number) {
    const ret = await taishanGetWxPush(id)
    const payload = unwrapData(ret)
    const source = payload?.data ?? payload
    const url = String(source?.url || source?.qrUrl || source?.qrcode || '').trim()
    if (!url) throw new Error('未返回二维码地址')
    await ElMessageBox.alert(
      h('div', { style: 'text-align:center' }, [
        h('img', { src: url, style: 'max-width:260px;max-height:260px' })
      ]),
      '微信推送二维码'
    )
  }

  async function handleRowCommand(cmd: string, row: TaishanOrderItem) {
    const id = Number(row.id)
    if (!id) return

    try {
      if (cmd === 'bindWx') {
        await ElMessageBox.confirm('升级绑微会扣除绑定费与剩余天数补差费用，是否继续？', '升级绑微', { type: 'warning' })
        const ret = await taishanXybBindWx(id)
        const fee = Number(ret?.fee || 0).toFixed(2)
        ElMessage.success(`升级成功，扣费 ${fee}`)
        fetchList()
        return
      }

      if (cmd === 'source') {
        const ret = await fetchTaishanSourceOrder(id)
        const text = JSON.stringify(ret?.data || {}, null, 2)
        await ElMessageBox.alert(text, '源台详情', {
          customClass: 'source-order-dialog'
        })
        return
      }

      if (cmd === 'nowCheck') {
        await ElMessageBox.confirm('立即打卡会按 1 天扣费，是否继续？', '立即打卡', { type: 'warning' })
        await taishanNowCheck(id, row.platform)
        ElMessage.success('已提交立即打卡')
        fetchList()
        return
      }

      if (cmd === 'buPapers') {
        openBuDialog(row)
        return
      }

      if (cmd === 'asyncTask') {
        const ret = await taishanGetAsyncTask(id)
        const rows = Array.isArray(ret?.data) ? ret.data : []
        const text = rows.length ? JSON.stringify(rows, null, 2) : '暂无任务记录'
        await ElMessageBox.alert(text, '补报进度', {
          customClass: 'source-order-dialog'
        })
        return
      }

      if (cmd === 'comment') {
        await openCommentDialog(row)
        return
      }

      if (cmd === 'wxQr') {
        await showWxQr(id)
        return
      }

      if (cmd === 'showDoc') {
        const { value } = await ElMessageBox.prompt('输入 ShowDoc 推送地址', '绑定 ShowDoc', {
          inputValue: String(row.wxpush || ''),
          inputPlaceholder: 'https://push.showdoc.com.cn/server/api/push/...'
        })
        await taishanUseShowDoc(id, String(value || '').trim())
        ElMessage.success('绑定成功')
        fetchList()
        return
      }

      if (cmd === 'toggleStatus') {
        const nextCode = Number(row.code || 0) === 1 ? 2 : 1
        await taishanChangeCheckCode(id, nextCode)
        ElMessage.success(nextCode === 1 ? '已启动' : '已暂停')
        fetchList()
        return
      }

      if (cmd === 'holiday') {
        const { value } = await ElMessageBox.prompt('输入 1 开启 / 2 关闭', '法定假日开关', {
          inputValue: '1',
          inputPattern: /^[12]$/,
          inputErrorMessage: '只能输入 1 或 2'
        })
        await taishanChangeHolidayCode(id, Number(value))
        ElMessage.success('法定假日开关已更新')
        return
      }
    } catch (err: any) {
      if (err === 'cancel' || err === 'close') return
      ElMessage.error(err?.message || '操作失败')
    }
  }

  async function handleSyncOrders() {
    try {
      await ElMessageBox.confirm('同步会拉取源台订单并修复本地映射，是否继续？', '同步确认', { type: 'warning' })
      syncLoading.value = true
      const ret = await taishanSyncOrders()
      ElMessage.success(ret?.msg || '同步成功')
      fetchList()
    } catch (err: any) {
      if (err === 'cancel' || err === 'close') return
      ElMessage.error(err?.message || '同步失败')
    } finally {
      syncLoading.value = false
    }
  }

  watch(
    () => form.platform,
    async (platform) => {
      if (platform !== 'xyb') form.runType = 1
      if (platform === 'qzt' || platform === 'gxy') {
        downCheckEnabled.value = true
      } else if (!showDownCheckToggle.value) {
        downCheckEnabled.value = false
        form.down_check_time = ''
      }
      if (platform === 'xxy') await ensureXxySchoolList()
      if (platform === 'hzj') await ensureHzjSchoolList()
      if (platform === 'xxt' && !xxtUsePhoneLogin.value) {
        await loadXxtSchoolOptions('')
      }
    },
    { immediate: true }
  )

  watch(
    () => xxtUsePhoneLogin.value,
    (value) => {
      if (form.platform !== 'xxt') return
      if (value) {
        form.school = ''
        form.schoolId = ''
      }
    }
  )

  watch(
    () => [form.platform, form.runType, form.end_time, form.check_week.slice().join(',')],
    async () => {
      const days = estimateDays.value
      if (!form.platform) {
        unitPrice.value = 0
        totalFee.value = 0
        return
      }
      try {
        const safeDays = Math.max(days, 1)
        const ret = await fetchTaishanPrice(form.platform, safeDays, form.runType)
        const currentUnitPrice = parseUnitPrice(ret, safeDays)
        unitPrice.value = currentUnitPrice
        totalFee.value = parseTotalPrice(ret, safeDays)
        platformUnitPriceMap.value = {
          ...platformUnitPriceMap.value,
          [form.platform]: currentUnitPrice
        }
      } catch {
        unitPrice.value = 0
        totalFee.value = 0
      }
    },
    { immediate: true }
  )

  onMounted(async () => {
    loadPlatformUnitPrices()
    await Promise.allSettled([fetchList(), fetchNotice()])
  })
</script>

<style scoped lang="scss">
  .taishan-page {
    padding: 8px;
  }

  .search-card :deep(.el-card__body) {
    padding: 12px 14px 4px;
  }

  .query-form :deep(.el-form-item) {
    margin-right: 12px;
    margin-bottom: 10px;
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .table-title {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
  }

  .more-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 44px;
    height: 28px;
    border-radius: 8px;
    font-size: 12px;
    color: var(--el-color-primary);
    background: color-mix(in srgb, var(--el-color-primary-light-9) 72%, var(--el-bg-color));
    cursor: pointer;
    user-select: none;
    padding: 0 8px;
  }

  .w-140 {
    width: 140px;
  }

  .w-260 {
    width: 260px;
  }

  .w-full {
    width: 100%;
  }

  .mt-6 {
    margin-top: 6px;
  }

  .order-dialog :deep(.el-dialog) {
    width: min(94vw, 680px) !important;
    max-width: 680px;
  }

  .order-dialog-body {
    max-height: 66vh;
    overflow-y: auto;
    padding-right: 6px;
  }

  .middle-collapse {
    margin-bottom: 10px;
  }

  .middle-collapse :deep(.el-collapse-item__header) {
    font-size: 13px;
    color: var(--el-color-primary);
  }

  .middle-collapse :deep(.el-collapse-item__content) {
    padding-bottom: 2px;
  }

  .fee-line {
    color: var(--el-text-color-primary);
    font-weight: 500;
  }

  .hint {
    margin-left: 10px;
    font-size: 12px;
    color: var(--el-color-primary);
  }

  .comment-actions {
    margin: 10px 0;
    display: flex;
    justify-content: flex-end;
  }

  .notice-dialog-content {
    max-height: 52vh;
    overflow: auto;
    line-height: 1.68;
    white-space: pre-wrap;
    word-break: break-word;
    color: var(--el-text-color-regular);
  }

  @media (max-width: 768px) {
    .w-140,
    .w-260 {
      width: 100%;
    }

    .query-form :deep(.el-form-item) {
      width: 100%;
      margin-right: 0;
    }

    .query-form :deep(.el-form-item__content) {
      width: 100%;
    }

    .order-dialog :deep(.el-form-item__label) {
      width: 100% !important;
      text-align: left;
      justify-content: flex-start;
      font-size: 11px;
      line-height: 1.1;
      height: auto;
      padding: 0 0 3px 2px;
      color: var(--el-text-color-secondary);
    }

    .order-dialog :deep(.el-form-item__content) {
      margin-left: 0 !important;
      width: 100%;
    }

    .taishan-page :deep(.el-dialog) {
      margin-top: 2vh !important;
    }
  }
</style>
