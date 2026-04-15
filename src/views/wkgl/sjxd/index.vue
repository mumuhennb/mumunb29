<template>
  <div class="sjxd-page pb-5">
    <div class="sjxd-grid">
      <section class="surface-card submit-panel">
        <header class="panel-head">
          <h3 class="panel-title">手机下单</h3>
        </header>
        <div class="panel-body">
          <ElForm label-width="98px" class="compact-form">
            <ElFormItem label="项目分类" class="project-mobile-item">
              <ElSelect
                v-model="selectedFenlei"
                clearable
                filterable
                placeholder="全部分类"
                style="width: 100%"
                @change="onFenleiChange"
              >
                <ElOption label="全部分类" value="" />
                <ElOption
                  v-for="item in fenleiOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="项目搜索" class="project-mobile-item">
              <ElInput
                v-model="keyword"
                clearable
                placeholder="输入关键词搜索（苹果双击粘贴）"
                @input="onSearchInput"
              />
            </ElFormItem>

            <ElFormItem label="项目选择" class="project-mobile-item">
              <ElSelect
                ref="projectSelectRef"
                v-model="cid"
                style="width: 100%"
                popper-class="lioverhide"
                :loading="projectLoading"
                placeholder="选择所需的商品"
                @change="onChooseProject"
                @visible-change="onProjectVisibleChange"
              >
                <ElOption
                  v-for="item in projectOptions"
                  :key="item.cid"
                  :label="`${item.name} → ${format2(item.price)} 积分`"
                  :value="item.cid"
                >
                  <div class="opt-row">
                    <span class="opt-name">{{ item.name }}</span>
                    <span class="opt-price">{{ format2(item.price) }} 积分</span>
                  </div>
                </ElOption>
              </ElSelect>
              <p class="project-tip">{{ projectHint }}</p>
            </ElFormItem>

            <ElFormItem v-if="safeClassContent" label="网课说明" class="desc-form-item">
              <div class="desc-box" v-html="safeClassContent" />
            </ElFormItem>

            <ElFormItem v-if="showScore" label="分数设置">
              <div class="slider-row">
                <ElSlider v-model="score" :min="70" :max="100" />
                <span class="slider-value">{{ score }}</span>
              </div>
              <p class="field-tip">分数设置存在 1-2 分浮动范围</p>
            </ElFormItem>

            <ElFormItem v-if="showShichang" label="时长设置">
              <div class="slider-row">
                <ElSlider v-model="shichang" :min="1" :max="50" />
                <span class="slider-value">{{ shichang }}</span>
              </div>
              <p class="field-tip">时长设置存在 1-2 小时浮动范围</p>
            </ElFormItem>

            <ElFormItem label="填写模式">
              <ElRadioGroup v-model="accountMode" size="small" @change="onChangeAccountMode">
                <ElRadioButton label="single">单账号</ElRadioButton>
                <ElRadioButton label="multi">多账号</ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>

            <template v-if="isSingleMode">
              <ElFormItem label="学校（选填）">
                <ElInput v-model="school" placeholder="学校（可留空）" />
              </ElFormItem>
              <ElFormItem label="账号（必填）">
                <ElInput v-model="newaccount" placeholder="手机号 / 学号 / 用户名" />
              </ElFormItem>
              <ElFormItem label="密码（必填）">
                <ElInput v-model="newpassword" show-password placeholder="登录密码" />
              </ElFormItem>
            </template>
            <template v-else>
              <ElFormItem label="账号信息">
                <ElInput
                  v-model="userinfo"
                  type="textarea"
                  :rows="5"
                  placeholder="每行一条：账号 密码 或 学校 账号 密码（空格分隔）"
                />
              </ElFormItem>
            </template>

            <div class="action-row">
              <ElButton
                type="success"
                plain
                :loading="loading"
                :disabled="!cid || isNoCheckClass"
                @click="doQuery"
              >
                查询课程
              </ElButton>
              <ElButton type="primary" :loading="submitting" :disabled="!cid" @click="submitOrder">
                提交下单
              </ElButton>
            </div>

            <p v-if="isNoCheckClass" class="field-tip warning">
              当前商品为无查课模式，无需查询课程，可直接提交。
            </p>
          </ElForm>
        </div>
      </section>

      <section class="surface-card result-panel">
        <header class="panel-head">
          <h3 class="panel-title">查询结果</h3>
          <ElButton
            size="small"
            type="primary"
            plain
            :disabled="row.length === 0"
            @click="copyCourses"
          >
            复制结果
          </ElButton>
        </header>
        <div class="panel-body">
          <ElEmpty
            v-if="row.length === 0"
            :description="queryTouched ? '未查询到课程信息' : '请先查询课程'"
          />
          <div v-else>
            <article v-for="(rs, idx) in row" :key="rs.rowKey" class="result-item">
              <div class="result-head">
                <div class="result-title">
                  <ElCheckbox class="row-check" :model-value="isRowAllChecked(rs)" :indeterminate="isRowPartChecked(rs)" @change="(v) => onToggleRowAll(idx, v)" />
                  <b>{{ rs.userName || '未识别姓名' }}</b>
                  <span>{{ rs.userinfo }}</span>
                  <ElTag v-if="rs.msg === '查询成功'" size="small" type="success">查询成功</ElTag>
                  <ElTag v-else size="small" type="danger">{{ rs.msg || '查询失败' }}</ElTag>
                </div>
                <ElCheckbox v-model="rs.syncSelection" @change="handleSyncSelection(idx)">
                  同步选择
                </ElCheckbox>
              </div>
              <div class="result-body">
                <div class="course-tree">
                  <div class="tree-head">课程列表（{{ rs.data.length }}）</div>
                  <ElCheckboxGroup v-model="rs.selectedCourses" @change="onCourseSelectChange(idx)">
                    <div v-for="course in rs.data" :key="course.value" class="tree-child">
                      <ElCheckbox :label="course.value">
                        <div class="course-line">
                          <span class="course-name">{{ course.name }}</span>
                          <span v-if="course.id" class="course-id">ID: {{ course.id }}</span>
                        </div>
                      </ElCheckbox>
                    </div>
                  </ElCheckboxGroup>
                  <div v-if="rs.data.length===0" class="field-tip">该账号暂无可选课程</div>
                </div>
              </div>
            </article>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  type LjxdApiResult,
  type LjxdBatchQueryPayload,
  type LjxdClassItem,
  type LjxdCourseItem,
  type LjxdFenleiItem,
  type LjxdQueryPayload,
  type LjxdSubmitPayload,
  fetchLjxdClassList,
  fetchLjxdFenleiList,
  fetchLjxdQuery,
  fetchLjxdQueryBatch,
  fetchLjxdSubmit
} from '@/api/wkgl/ljxd'

interface FenleiOption {
  id: string
  name: string
}

interface CourseViewItem {
  id: string
  value: string
  name: string
  kcjs?: string
  raw: LjxdCourseItem
}

interface QueryRow {
  rowKey: string
  userinfo: string
  userName: string
  school: string
  msg: string
  data: CourseViewItem[]
  selectedCourses: string[]
  syncSelection: boolean
}

const PROJECT_PAGE_SIZE = 100
const PROJECT_SCROLL_OFFSET = 20
const PROJECT_ITEM_HEIGHT = 34
const KEYWORD_DEBOUNCE_MS = 280
const SCORE_FALLBACK_CIDS = new Set([1144, 4448, 4482, 4497])

const selectedFenlei = ref('')
const keyword = ref('')
const cid = ref<number>()
const content = ref('')
const fenleiOptions = ref<FenleiOption[]>([])
const projectOptions = ref<LjxdClassItem[]>([])
const projectLoading = ref(false)
const projectLoadingMore = ref(false)
const projectPage = ref(1)
const projectHasMore = ref(true)
const queryTouched = ref(false)

const accountMode = ref<'single' | 'multi'>('multi')
const school = ref('')
const newaccount = ref('')
const newpassword = ref('')
const userinfo = ref('')

const row = ref<QueryRow[]>([])
const loading = ref(false)
const submitting = ref(false)
const score = ref(99)
const shichang = ref(25)

let keywordTimer: ReturnType<typeof setTimeout> | null = null
let projectRequestSeq = 0
const projectSelectRef = ref<unknown>(null)
let projectScrollWrap: HTMLElement | null = null
let projectPopper: HTMLElement | null = null
let projectDropdownVisible = false

const isSingleMode = computed(() => accountMode.value === 'single')
const currentProject = computed(
  () => projectOptions.value.find((item) => Number(item.cid) === Number(cid.value)) ?? null
)
const currentPrice = computed(() => toNumber(currentProject.value?.price))
const isNoCheckClass = computed(() => Number(currentProject.value?.nocheck || 0) === 1)
const safeClassContent = computed(() =>
  String(content.value || '').replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '').trim()
)
const selectedCount = computed(() =>
  isNoCheckClass.value
    ? normalizeAccountLines(userinfo.value).length
    : row.value.reduce((n, item) => n + item.selectedCourses.length, 0)
)
const totalCost = computed(() => round2(selectedCount.value * currentPrice.value))
const showScore = computed(() => {
  const cidNum = Number(cid.value || 0)
  return Number(currentProject.value?.zdyfskg || 0) === 1 || SCORE_FALLBACK_CIDS.has(cidNum)
})
const showShichang = computed(() => {
  const cidNum = Number(cid.value || 0)
  return Number(currentProject.value?.zdysckg || 0) === 1 || SCORE_FALLBACK_CIDS.has(cidNum)
})
const projectHint = computed(() => {
  if (projectLoading.value) return '加载商品中...'
  if (projectLoadingMore.value) return '正在加载更多商品...'
  if (projectHasMore.value) return `已加载 ${projectOptions.value.length} 条，继续下滑可加载更多`
  return `共 ${projectOptions.value.length} 条商品`
})

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

function toText(value: unknown) {
  return value == null ? '' : String(value)
}

function toTrim(value: unknown) {
  return toText(value).trim()
}

function toNumber(value: unknown) {
  const num = Number(value)
  return Number.isFinite(num) ? num : 0
}

function round2(value: number) {
  return Math.round((value + Number.EPSILON) * 100) / 100
}

function format2(value: unknown) {
  return round2(toNumber(value)).toFixed(2)
}

function normalizeClassList(data: unknown): LjxdClassItem[] {
  if (!Array.isArray(data)) return []
  return data
    .map((item) => {
      if (!isRecord(item)) return null
      const cidVal = toNumber(item.cid || item.id)
      const nameVal = toText(item.name || item.title)
      if (!cidVal || !nameVal) return null
      return {
        cid: cidVal,
        sort: toNumber(item.sort),
        name: nameVal,
        noun: toText(item.noun),
        price: item.price as number | string,
        content: toText(item.content),
        nocheck: toNumber(item.nocheck),
        zdyfskg: toNumber(item.zdyfskg),
        zdysckg: toNumber(item.zdysckg)
      } as LjxdClassItem
    })
    .filter(Boolean) as LjxdClassItem[]
}

function normalizeFenleiList(data: unknown): FenleiOption[] {
  if (!Array.isArray(data)) return []
  return data
    .map((item) => {
      if (!isRecord(item)) return null
      const id = toTrim(item.id)
      if (!id) return null
      return {
        id,
        name: toTrim(item.name) || id
      } as FenleiOption
    })
    .filter(Boolean) as FenleiOption[]
}

function normalizeAccountLines(text: string) {
  return Array.from(
    new Set(
      String(text || '')
        .replace(/\r\n|\r/g, '\n')
        .split('\n')
        .map((line) => line.trim().replace(/\s+/g, ' '))
        .filter(Boolean)
    )
  )
}

function pickFirst(source: Record<string, unknown> | null, keys: string[]) {
  if (!source) return ''
  for (const key of keys) {
    const value = toTrim(source[key])
    if (value) return value
  }
  return ''
}

function extractCourseList(raw: unknown): CourseViewItem[] {
  const source = isRecord(raw) && Array.isArray(raw.data) ? raw.data : raw
  if (!Array.isArray(source)) return []
  const out: CourseViewItem[] = []
  source.forEach((item, index) => {
    if (!isRecord(item)) return
    const name = toTrim(item.name || item.title || item.kcname)
    if (!name) return
    const id = toTrim(item.id || item.kcid || item.cid) || String(index + 1)
    const value = toTrim(item.id || item.kcid || item.cid) || name
    out.push({
      id,
      value,
      name,
      kcjs: toTrim(item.kcjs || item.courseEndTime) || undefined,
      raw: item as LjxdCourseItem
    })
  })
  return out
}

function extractQueryMeta(raw: unknown, fallback: string) {
  const root = isRecord(raw) ? raw : null
  const nested = root && isRecord(root.data) ? (root.data as Record<string, unknown>) : null
  return {
    userName:
      pickFirst(root, ['userName', 'username', 'realName', 'studentName', 'name']) ||
      pickFirst(nested, ['userName', 'username', 'realName', 'studentName', 'name']),
    school:
      pickFirst(root, ['school', 'schoolName']) || pickFirst(nested, ['school', 'schoolName']),
    account:
      pickFirst(root, ['userinfo', 'accountInfo', 'account']) ||
      pickFirst(nested, ['userinfo', 'accountInfo', 'account']) ||
      fallback
  }
}

function normalizeQueryResult(raw: unknown): LjxdApiResult<unknown> {
  if (!isRecord(raw)) return { code: -1, msg: '查询失败', data: null }
  return {
    code: toNumber(raw.code),
    msg: toText(raw.msg || raw.message),
    data: (raw.data ?? null) as unknown
  }
}

function buildQueryRow(result: LjxdApiResult<unknown>, line: string, idx: number): QueryRow {
  const meta = extractQueryMeta(result.data, line)
  return {
    rowKey: `${Date.now()}_${idx}_${Math.random().toString(16).slice(2, 8)}`,
    userinfo: meta.account,
    userName: meta.userName,
    school: meta.school,
    msg: result.msg || (result.code === 1 ? '查询成功' : '查询失败'),
    data: extractCourseList(result.data),
    selectedCourses: [],
    syncSelection: false
  }
}

function clearKeywordTimer() {
  if (keywordTimer !== null) {
    clearTimeout(keywordTimer)
    keywordTimer = null
  }
}

function resetRows() {
  row.value = []
  queryTouched.value = false
}

async function loadFenlei() {
  const res = await fetchLjxdFenleiList()
  if (res.code !== 1 && res.code !== 0) {
    fenleiOptions.value = []
    ElMessage.error(res.msg || '加载分类失败')
    return
  }
  fenleiOptions.value = normalizeFenleiList(res.data as LjxdFenleiItem[])
}

async function loadProjects(reset = true) {
  if (reset) {
    projectRequestSeq += 1
    projectPage.value = 1
    projectHasMore.value = true
  }
  if (!reset && (!projectHasMore.value || projectLoading.value || projectLoadingMore.value)) return

  const seq = projectRequestSeq
  const page = reset ? 1 : projectPage.value + 1
  if (reset) projectLoading.value = true
  else projectLoadingMore.value = true

  try {
    const payload: { id?: string; keyword?: string; page: number; size: number } = {
      page,
      size: PROJECT_PAGE_SIZE
    }
    if (selectedFenlei.value) payload.id = selectedFenlei.value
    if (keyword.value.trim()) payload.keyword = keyword.value.trim()

    const res = await fetchLjxdClassList(payload)
    if (seq !== projectRequestSeq) return
    if (res.code !== 1 && res.code !== 0) {
      if (reset) projectOptions.value = []
      projectHasMore.value = false
      ElMessage.error(res.msg || '加载商品失败')
      return
    }

    const list = normalizeClassList(res.data)
    if (reset) projectOptions.value = list
    else if (list.length) {
      const existed = new Set(projectOptions.value.map((item) => Number(item.cid)))
      const appendList = list.filter((item) => !existed.has(Number(item.cid)))
      if (appendList.length) projectOptions.value.push(...appendList)
    }

    projectPage.value = page
    projectHasMore.value = list.length >= PROJECT_PAGE_SIZE

    if (cid.value && !projectOptions.value.some((item) => Number(item.cid) === Number(cid.value))) {
      cid.value = undefined
      content.value = ''
      resetRows()
    }
  } finally {
    if (seq === projectRequestSeq) {
      projectLoading.value = false
      projectLoadingMore.value = false
    }
  }
}

function onFenleiChange() {
  clearKeywordTimer()
  keyword.value = ''
  cid.value = undefined
  content.value = ''
  resetRows()
  void loadProjects(true)
}

function onSearchInput() {
  clearKeywordTimer()
  keywordTimer = setTimeout(() => {
    keywordTimer = null
    cid.value = undefined
    content.value = ''
    resetRows()
    void loadProjects(true)
  }, KEYWORD_DEBOUNCE_MS)
}

function onChooseProject(value: number | undefined) {
  const one = projectOptions.value.find((item) => Number(item.cid) === Number(value))
  content.value = one?.content ? String(one.content) : ''
  resetRows()
}

function tryLoadMoreByScroll(el: HTMLElement | null) {
  if (!el || !projectHasMore.value || projectLoading.value || projectLoadingMore.value) return
  const preloadDistance = PROJECT_ITEM_HEIGHT * PROJECT_SCROLL_OFFSET
  const threshold = Math.max(0, el.scrollHeight - el.clientHeight - preloadDistance)
  if (el.scrollTop >= threshold) void loadProjects(false)
}

function onProjectScroll(event: Event) {
  const el = event.target as HTMLElement | null
  tryLoadMoreByScroll(el)
}

function detachProjectScroll() {
  if (projectScrollWrap) {
    projectScrollWrap.removeEventListener('scroll', onProjectScroll)
    projectScrollWrap = null
  }
  projectPopper = null
}

function resolveProjectScrollWrap() {
  const vm = projectSelectRef.value as { scrollbarRef?: { wrapRef?: HTMLElement } } | null
  const wrapFromVm = vm?.scrollbarRef?.wrapRef
  if (wrapFromVm) return wrapFromVm
  const wraps = Array.from(
    document.querySelectorAll('.el-select-dropdown .el-select-dropdown__wrap')
  ) as HTMLElement[]
  for (let i = wraps.length - 1; i >= 0; i -= 1) {
    const item = wraps[i]
    if (item.offsetParent !== null) return item
  }
  return null
}

function resolveProjectPopper() {
  const vm = projectSelectRef.value as { popperRef?: { contentRef?: HTMLElement } } | null
  const popperFromVm = vm?.popperRef?.contentRef
  if (popperFromVm) return popperFromVm
  const poppers = Array.from(document.querySelectorAll('.el-select__popper.lioverhide')) as HTMLElement[]
  for (let i = poppers.length - 1; i >= 0; i -= 1) {
    const item = poppers[i]
    if (item.offsetParent !== null) return item
  }
  return null
}

function syncProjectPopperWidth() {
  const vm = projectSelectRef.value as { $el?: HTMLElement } | null
  const root = vm?.$el
  if (!root) return
  projectPopper = resolveProjectPopper()
  if (!projectPopper) return
  const width = root.getBoundingClientRect().width
  if (!width) return
  const fixed = `${Math.ceil(width)}px`
  projectPopper.style.width = fixed
  projectPopper.style.minWidth = fixed
  projectPopper.style.maxWidth = fixed
}

function onWindowResize() {
  if (!projectDropdownVisible) return
  syncProjectPopperWidth()
}

function attachProjectScroll() {
  nextTick(() => {
    detachProjectScroll()
    syncProjectPopperWidth()
    projectScrollWrap = resolveProjectScrollWrap()
    if (!projectScrollWrap) return
    projectScrollWrap.addEventListener('scroll', onProjectScroll, { passive: true })
    tryLoadMoreByScroll(projectScrollWrap)
  })
}

function onProjectVisibleChange(visible: boolean) {
  projectDropdownVisible = visible
  if (visible) {
    attachProjectScroll()
    return
  }
  detachProjectScroll()
}

function onChangeAccountMode(mode: string | number | boolean | undefined) {
  const nextMode = mode === 'single' ? 'single' : 'multi'
  if (nextMode === 'single' && accountMode.value === 'multi') {
    const first = normalizeAccountLines(userinfo.value)[0] || ''
    if (first) {
      const parts = first.split(' ')
      if (parts.length >= 3) {
        school.value = parts[0]
        newaccount.value = parts[1]
        newpassword.value = parts.slice(2).join(' ')
      } else if (parts.length === 2) {
        school.value = ''
        newaccount.value = parts[0]
        newpassword.value = parts[1]
      }
    }
    accountMode.value = 'single'
    return
  }

  if (nextMode === 'multi' && accountMode.value === 'single') {
    const line = `${school.value.trim()} ${newaccount.value.trim()} ${newpassword.value.trim()}`
      .replace(/\s+/g, ' ')
      .trim()
    if (line) {
      const lines = normalizeAccountLines(userinfo.value)
      if (!lines.includes(line)) lines.push(line)
      userinfo.value = lines.join('\n')
    }
    accountMode.value = 'multi'
  }
}

function collectAccountLines() {
  if (isSingleMode.value) {
    const account = newaccount.value.trim()
    const password = newpassword.value.trim()
    const schoolText = school.value.trim()
    if (!account || !password) return []
    return [schoolText ? `${schoolText} ${account} ${password}` : `${account} ${password}`]
  }
  return normalizeAccountLines(userinfo.value)
}

async function queryWithPool(lines: string[], targetCid: number, concurrency = 4) {
  const workers = Math.max(1, Math.min(concurrency, lines.length))
  const out = new Array<LjxdApiResult<unknown>>(lines.length)
  let cursor = 0
  async function worker() {
    while (true) {
      const idx = cursor
      cursor += 1
      if (idx >= lines.length) return
      const payload: LjxdQueryPayload = { cid: targetCid, userinfo: lines[idx] }
      out[idx] = await fetchLjxdQuery(payload)
    }
  }
  await Promise.all(Array.from({ length: workers }, () => worker()))
  return out
}

async function queryByBatch(lines: string[], targetCid: number) {
  const payload: LjxdBatchQueryPayload = { cid: targetCid, userinfos: lines }
  const batch = await fetchLjxdQueryBatch(payload)
  if (batch.code === 1 && Array.isArray(batch.data)) {
    const normalized = batch.data.map((item) => normalizeQueryResult(item))
    if (normalized.length === lines.length) return normalized
  }
  return queryWithPool(lines, targetCid, 5)
}

async function doQuery() {
  if (!cid.value) return ElMessage.warning('请先选择商品')
  if (isNoCheckClass.value) {
    queryTouched.value = true
    row.value = []
    ElMessage.info('当前商品为无查课模式，可直接提交下单')
    return
  }

  const lines = collectAccountLines()
  if (!lines.length) return ElMessage.warning('请先填写账号信息')

  loading.value = true
  queryTouched.value = true
  row.value = []
  try {
    const results = await queryByBatch(lines, cid.value)
    row.value = results.map((item, index) => buildQueryRow(item, lines[index], index))
    if (row.value.length) ElMessage.success('查询完成')
    else ElMessage.error('未查询到课程，请检查账号信息')
  } catch (error) {
    console.error(error)
    ElMessage.error('查询失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function mapSelectionToOther(source: QueryRow, target: QueryRow) {
  const out: string[] = []
  source.selectedCourses.forEach((value) => {
    const src = source.data.find((course) => course.value === value)
    if (!src) return
    const match = target.data.find(
      (course) => (src.id && course.id && src.id === course.id) || src.name === course.name
    )
    if (match) out.push(match.value)
  })
  return Array.from(new Set(out))
}

function rowCheckedCount(item: QueryRow) {
  const values = new Set(item.data.map((course) => course.value))
  return Array.from(new Set(item.selectedCourses)).filter((value) => values.has(value)).length
}

function isRowAllChecked(item: QueryRow) {
  const total = item.data.length
  if (!total) return false
  return rowCheckedCount(item) === total
}

function isRowPartChecked(item: QueryRow) {
  const total = item.data.length
  if (!total) return false
  const checked = rowCheckedCount(item)
  return checked > 0 && checked < total
}

function onToggleRowAll(index: number, checked: string | number | boolean) {
  const current = row.value[index]
  if (!current) return
  current.selectedCourses = Boolean(checked) ? current.data.map((course) => course.value) : []
  syncSelectionFrom(index)
}

function syncSelectionFrom(index: number) {
  const current = row.value[index]
  if (!current || !current.syncSelection) return
  row.value.forEach((item, idx) => {
    if (idx === index) return
    item.selectedCourses = mapSelectionToOther(current, item)
  })
}

function handleSyncSelection(index: number) {
  syncSelectionFrom(index)
}

function onCourseSelectChange(index: number) {
  const current = row.value[index]
  if (current) {
    const validValues = new Set(current.data.map((course) => course.value))
    current.selectedCourses = Array.from(new Set(current.selectedCourses)).filter((value) =>
      validValues.has(value)
    )
  }
  syncSelectionFrom(index)
}

function copyCourses() {
  if (!row.value.length) return ElMessage.warning('没有可复制的课程信息')
  let text = '温馨提示：请选择你的课程-回复数字即可\n-----你当前的课程列表-----\n'
  let index = 1
  row.value.forEach((item) => {
    item.data.forEach((course) => {
      text += `课程${index}：${course.name}\n`
      index += 1
    })
  })
  text += '--------------------------------'

  if (navigator.clipboard?.writeText) {
    navigator.clipboard
      .writeText(text)
      .then(() => ElMessage.success('课程列表已复制到剪贴板'))
      .catch(() => ElMessage.error('复制失败，请稍后重试'))
    return
  }
  const ta = document.createElement('textarea')
  ta.value = text
  document.body.appendChild(ta)
  ta.select()
  document.execCommand('copy')
  document.body.removeChild(ta)
  ElMessage.success('课程列表已复制到剪贴板')
}

async function submitOrder() {
  if (!cid.value) return ElMessage.warning('请先选择商品')

  let submitRows: Array<{
    userinfo: string
    userName: string
    data: { id: string; name: string; kcjs?: string }
  }> = []

  if (isNoCheckClass.value) {
    const lines = collectAccountLines()
    if (!lines.length) return ElMessage.warning('请先填写账号信息')
    const pname = currentProject.value?.name || `CID-${cid.value}`
    const pid = toTrim(currentProject.value?.noun) || String(cid.value)
    submitRows = lines.map((line) => ({
      userinfo: line,
      userName: '',
      data: { id: pid, name: pname, kcjs: '' }
    }))
  } else {
    row.value.forEach((item) => {
      item.selectedCourses.forEach((value) => {
        const match = item.data.find((course) => course.value === value)
        if (!match) return
        submitRows.push({
          userinfo: item.userinfo,
          userName: item.userName || '',
          data: {
            id: match.id || match.name,
            name: match.name,
            kcjs: match.kcjs
          }
        })
      })
    })
    if (!submitRows.length) return ElMessage.warning('请先选择课程')
  }

  try {
    await ElMessageBox.confirm(
      `共 ${submitRows.length} 条，单价 ${format2(currentPrice.value)} 积分，预计合计 ${format2(totalCost.value)} 积分。是否确认提交？`,
      '下单确认',
      {
        type: 'warning',
        confirmButtonText: '确定提交',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    const payload: LjxdSubmitPayload = {
      cid: cid.value,
      shichang: showShichang.value ? String(shichang.value) : '',
      score: showScore.value ? String(score.value) : '',
      data: submitRows,
      nochake: isNoCheckClass.value ? '1' : '0',
      userinfo: isNoCheckClass.value ? collectAccountLines().join('\n') : ''
    }
    const res = await fetchLjxdSubmit(payload)
    if (res.code === 1) {
      ElMessage.success(res.msg || '提交成功')
      row.value = []
      queryTouched.value = false
      return
    }
    ElMessage.error(res.msg || '提交失败')
  } catch (error) {
    console.error(error)
    ElMessage.error('提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  window.addEventListener('resize', onWindowResize, { passive: true })
  await loadFenlei()
  await loadProjects(true)
})

onBeforeUnmount(() => {
  clearKeywordTimer()
  detachProjectScroll()
  window.removeEventListener('resize', onWindowResize)
})
</script>

<style scoped lang="scss">
.sjxd-page {
  --panel-bg: var(--el-bg-color);
  --panel-border: var(--el-border-color-lighter);
  --panel-line: var(--el-border-color-extra-light);
  --panel-head-bg: color-mix(in srgb, var(--el-fill-color-light) 62%, var(--el-bg-color));
  --desc-bg: color-mix(in srgb, var(--el-color-warning-light-9) 74%, var(--el-bg-color));
  --desc-border: color-mix(in srgb, var(--el-color-warning-light-6) 72%, var(--el-border-color-lighter));
  --result-head-bg: color-mix(in srgb, var(--el-fill-color-extra-light) 78%, var(--el-bg-color));
  --muted-text: var(--el-text-color-secondary);
  --strong-text: var(--el-text-color-primary);
  --danger-text: var(--el-color-danger);
  --warning-text: var(--el-color-warning);
  padding: 0 0 24px;
  background: transparent;
}

:global(html.dark) .sjxd-page {
  --panel-head-bg: color-mix(in srgb, var(--el-fill-color-darker) 44%, var(--el-bg-color));
  --desc-bg: color-mix(in srgb, var(--el-color-warning) 14%, transparent);
  --result-head-bg: color-mix(in srgb, var(--el-fill-color-darker) 28%, var(--el-bg-color));
}

.sjxd-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.surface-card {
  border: 1px solid var(--panel-border);
  border-radius: 14px;
  background: var(--panel-bg);
  box-shadow: 0 1px 2px rgb(15 23 42 / 4%);
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 16px;
  border-bottom: 1px solid var(--panel-line);
  background: var(--panel-head-bg);
}

.panel-title {
  margin: 0;
  font-size: 16px;
  color: var(--strong-text);
  font-weight: 700;
}

.panel-body {
  padding: 16px;
}

.compact-form :deep(.el-form-item) {
  margin-bottom: 12px;
}

.desc-form-item :deep(.el-form-item__content) {
  width: 100%;
  display: flex;
  align-items: stretch;
}

.desc-box {
  border: 1px dashed var(--desc-border);
  border-radius: 10px;
  background: var(--desc-bg);
  color: var(--strong-text);
  line-height: 1.6;
  padding: 12px 14px;
  min-height: 88px;
  max-height: 220px;
  width: 100%;
  display: block;
  flex: 1 1 auto;
  box-sizing: border-box;
  word-break: break-word;
  overflow: auto;
}

.project-tip {
  margin: 6px 0 0;
  color: var(--muted-text);
  font-size: 12px;
}

.slider-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.slider-row :deep(.el-slider) {
  flex: 1;
}

.slider-value {
  width: 40px;
  text-align: right;
  font-size: 13px;
  color: var(--strong-text);
  font-weight: 600;
}

.field-tip {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--muted-text);
}

.field-tip.warning {
  color: var(--warning-text);
}

.action-row {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

.action-row :deep(.el-button) {
  min-height: 32px;
  border-radius: 7px;
  padding: 0 12px;
}

.result-item {
  border: 1px solid var(--panel-line);
  border-radius: 10px;
  overflow: hidden;
  margin-bottom: 10px;
}

.result-item:last-child {
  margin-bottom: 0;
}

.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 12px;
  background: var(--result-head-bg);
  border-bottom: 1px solid var(--panel-line);
}

.result-title {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--strong-text);
}

.result-body {
  padding: 10px 12px 12px;
}

.row-check {
  flex: 0 0 auto;
}

.course-tree {
  border: 1px solid var(--panel-line);
  border-radius: 8px;
  background: color-mix(in srgb, var(--panel-bg) 94%, var(--el-fill-color-extra-light));
  padding: 8px 10px;
}

.tree-head {
  color: var(--muted-text);
  font-size: 12px;
  margin-bottom: 6px;
}

.tree-child {
  padding: 4px 0 4px 16px;
}

.course-line {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 8px;
}

.course-name {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-id {
  flex: 0 0 auto;
  color: var(--muted-text);
  font-size: 12px;
  white-space: nowrap;
}

.opt-row {
  display: flex;
  align-items: center;
  width: 100%;
  min-width: 0;
  overflow: hidden;
}

.opt-name {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.opt-price {
  flex: 0 0 auto;
  margin-left: auto;
  padding-left: 10px;
  font-size: 12px;
  color: var(--muted-text);
  white-space: nowrap;
  text-align: right;
  min-width: 86px;
  font-variant-numeric: tabular-nums;
}

:deep(.el-select .el-input__inner) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.lioverhide .el-select-dropdown__item) {
  display: flex;
  align-items: center;
  overflow: hidden;
}

:deep(.lioverhide.el-select__popper) {
  min-width: 0 !important;
}

@media (max-width: 1200px) {
  .sjxd-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 992px) {
  :deep(.el-form-item) {
    display: block;
  }

  :deep(.el-form-item__label-wrap) {
    width: 100% !important;
    margin: 0 !important;
    float: none !important;
  }

  :deep(.el-form-item__label) {
    display: block;
    float: none;
    text-align: left;
    width: 100% !important;
    margin-bottom: 4px;
    padding: 0;
    line-height: 1.25;
    font-size: 13px;
    font-weight: 600;
    white-space: normal;
  }

  :deep(.el-form-item__content) {
    margin-left: 0 !important;
    width: 100%;
    min-width: 0;
    display: block;
  }

  :deep(.el-input),
  :deep(.el-select),
  :deep(.el-textarea) {
    width: 100%;
  }

  .project-mobile-item :deep(.el-form-item__label-wrap) {
    width: 100% !important;
    margin: 0 !important;
    float: none !important;
  }

  .project-mobile-item :deep(.el-form-item__label) {
    width: 100% !important;
    margin-bottom: 3px;
    font-size: 12px;
    font-weight: 500;
    line-height: 1.2;
    color: var(--muted-text);
  }

  .project-mobile-item :deep(.el-form-item__content) {
    margin-left: 0 !important;
    width: 100%;
    min-width: 0;
    display: block;
  }

  .project-mobile-item :deep(.el-input__wrapper),
  .project-mobile-item :deep(.el-select),
  .project-mobile-item :deep(.el-select .el-input) {
    width: 100%;
  }

  .project-mobile-item .project-tip {
    font-size: 11px;
    line-height: 1.35;
  }

  .action-row {
    gap: 8px;
    justify-content: stretch;
  }

  .action-row :deep(.el-button) {
    flex: 1 1 0;
    min-width: 0;
    height: 32px;
    padding: 0 10px;
    font-size: 12px;
  }
}

@media (max-width: 768px) {
  .panel-head {
    padding: 10px 12px;
  }

  .panel-body {
    padding: 12px;
  }

  .panel-title {
    font-size: 16px;
  }

  :deep(.el-form-item__label) {
    display: block;
    float: none;
    text-align: left;
    width: 100% !important;
    margin-bottom: 4px;
    padding: 0 0 2px;
    line-height: 1.35;
  }

  :deep(.el-form-item__content) {
    margin-left: 0 !important;
    width: 100%;
  }

  .result-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .result-title {
    width: 100%;
    white-space: normal;
  }
}
</style>
