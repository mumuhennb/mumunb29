<template>
  <div class="page">
    <div class="card surface-card">
      <div class="card-hd">
        <div class="flex items-center gap-12">
          <strong>新手下单</strong>
        </div>
      </div>
      <div class="card-bd">
        <ElSteps :active="activeStep" finish-status="success" class="steps-bar">
          <ElStep title="选择项目" />
          <ElStep title="填写账号" />
          <ElStep title="查询课程" />
          <ElStep title="选择下单" />
        </ElSteps>

        <div class="mt-16" v-show="activeStep===0">
          <ElForm label-width="100px">
            <ElFormItem label="项目搜索" class="project-mobile-item">
              <ElInput v-model="keyword" clearable placeholder="输入关键词搜索" @input="onSearchInput" />
            </ElFormItem>
            <ElFormItem label="项目选择" class="project-mobile-item">
              <ElSelect ref="projectSelectRef" v-model="cid" style="width:100%" popper-class="lioverhide" :loading="projectLoading" @change="onChooseProject" @visible-change="onProjectVisibleChange">
                <ElOption v-for="p in projectOptions" :key="p.cid" :label="`${p.name} → ${format2(p.price)} 积分`" :value="p.cid">
                  <div class="opt-row"><span class="opt-name">{{ p.name }}</span><span class="opt-price">{{ format2(p.price) }} 积分</span></div>
                </ElOption>
              </ElSelect>
              <div class="project-loading-tip">{{ projectHint }}</div>
            </ElFormItem>
            <ElAlert v-if="safeClassContent" title="网课说明" type="warning" :closable="false" show-icon class="mb-16" />
            <div v-if="safeClassContent" class="desc-block" v-html="safeClassContent" />
            <div class="action-bar"><ElButton class="btn-sm" type="primary" :disabled="!cid" @click="goNextStep">下一步</ElButton></div>
          </ElForm>
        </div>

        <div class="mt-16" v-show="activeStep===1">
          <ElForm label-width="100px">
            <ElFormItem label="填写模式">
              <ElRadioGroup v-model="accountMode" size="small" @change="onChangeAccountMode">
                <ElRadioButton label="single">单账号</ElRadioButton>
                <ElRadioButton label="multi">多账号</ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>
            <template v-if="isSingleMode">
              <ElFormItem label="学校（选填）"><ElInput v-model="school" /></ElFormItem>
              <ElFormItem label="账号（必填）"><ElInput v-model="newaccount" /></ElFormItem>
              <ElFormItem label="密码（必填）"><ElInput v-model="newpassword" show-password /></ElFormItem>
            </template>
            <template v-else>
              <ElFormItem label="账号信息"><ElInput v-model="userinfo" type="textarea" :autosize="{minRows:5}" placeholder="每行一条：账号 密码 或 学校 账号 密码" /></ElFormItem>
            </template>
            <div class="action-bar"><ElButton class="btn-sm" @click="goPrevStep">上一步</ElButton><ElButton class="btn-sm" type="primary" @click="goNextStep">下一步</ElButton></div>
          </ElForm>
        </div>

        <div class="mt-16" v-show="activeStep===2">
          <ElAlert type="info" title="将按第2步填写的信息进行查询。" :closable="false" show-icon />
          <div class="action-bar">
            <ElButton class="btn-sm" @click="goPrevStep">上一步</ElButton>
            <ElButton v-if="!isNoCheckClass" class="btn-sm" type="primary" :loading="loading" @click="doQuery">开始查询</ElButton>
            <ElButton class="btn-sm" type="success" :disabled="!canGoStep4" @click="goNextStep">下一步</ElButton>
          </div>
          <div class="mt-16">
            <div v-if="isNoCheckClass" class="empty-text">当前商品为无查课模式，可直接下一步提交下单。</div>
            <div v-else-if="row.length===0" class="empty-text">暂无结果，请点击“开始查询”。</div>
            <div v-else>
              <div v-for="(rs,idx) in row" :key="rs.rowKey" class="result-item">
                <div class="result-hd">
                  <div class="result-title">
                    <ElCheckbox class="row-check" :model-value="isRowAllChecked(rs)" :indeterminate="isRowPartChecked(rs)" @change="(v) => onToggleRowAll(idx, v)" />
                    <b>{{ rs.userName||'未识别姓名' }}</b>
                    <span>{{ rs.userinfo }}</span>
                    <ElTag v-if="rs.msg==='查询成功'" type="success" size="small">查询成功</ElTag>
                    <ElTag v-else type="danger" size="small">{{ rs.msg }}</ElTag>
                  </div>
                </div>
                <div class="result-bd">
                  <div class="course-tree">
                    <div class="tree-head">课程列表（{{ rs.data.length }}）</div>
                    <ElCheckboxGroup v-model="rs.selectedCourses" @change="onCourseSelectChange(idx)">
                      <div v-for="c in rs.data" :key="c.value" class="tree-child">
                        <ElCheckbox :label="c.value">
                          <div class="course-line">
                            <span class="course-name">{{ c.name }}</span>
                            <span v-if="c.id" class="course-id">ID: {{ c.id }}</span>
                          </div>
                        </ElCheckbox>
                      </div>
                    </ElCheckboxGroup>
                    <div v-if="rs.data.length===0" class="empty-text">该账号暂无可选课程</div>
                  </div>
                  <div class="mt-12"><ElCheckbox v-model="rs.syncSelection" @change="handleSyncSelection(idx)">同步选择到其它账号</ElCheckbox></div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="mt-16" v-show="activeStep===3">
          <div class="grid">
            <div>
              <div class="summary-bar"><span class="item">已选择 <span class="num">{{ selectedCourseCount }}</span> {{ isNoCheckClass ? '个账号' : '门课程' }}</span><span class="item">单价 <span class="num">{{ format2(currentPrice) }}</span> 积分</span><span class="item">预计合计 <span class="num">{{ format2(totalCost) }}</span> 积分</span></div>
              <div v-if="isNoCheckClass" class="empty-text">无查课模式：将按账号条数直接提交。</div>
              <div v-else-if="row.length===0" class="empty-text">没有可选课程，请返回第3步查询。</div>
              <div v-else>
                <div v-for="(rs,idx) in row" :key="rs.rowKey + '_4'" class="result-item">
                  <div class="result-hd">
                    <div class="result-title">
                      <ElCheckbox class="row-check" :model-value="isRowAllChecked(rs)" :indeterminate="isRowPartChecked(rs)" @change="(v) => onToggleRowAll(idx, v)" />
                      <b>{{ rs.userName||'未识别姓名' }}</b>
                      <span>{{ rs.userinfo }}</span>
                    </div>
                    <ElTag size="small" type="info">已选 {{ rs.selectedCourses.length }}</ElTag>
                  </div>
                  <div class="result-bd">
                    <div class="course-tree">
                      <div class="tree-head">课程列表（{{ rs.data.length }}）</div>
                      <ElCheckboxGroup v-model="rs.selectedCourses" @change="onCourseSelectChange(idx)">
                        <div v-for="c in rs.data" :key="c.value + '_4'" class="tree-child">
                          <ElCheckbox :label="c.value">
                            <div class="course-line">
                              <span class="course-name">{{ c.name }}</span>
                              <span v-if="c.id" class="course-id">ID: {{ c.id }}</span>
                            </div>
                          </ElCheckbox>
                        </div>
                      </ElCheckboxGroup>
                      <div v-if="rs.data.length===0" class="empty-text">该账号暂无可选课程</div>
                    </div>
                    <div class="mt-12"><ElCheckbox v-model="rs.syncSelection" @change="handleSyncSelection(idx)">同步选择到其它账号</ElCheckbox></div>
                  </div>
                </div>
              </div>
              <div class="fixed-submit-bar"><ElButton class="btn-sm" @click="goPrevStep">上一步</ElButton><ElButton class="btn-sm" type="primary" :loading="submitting" @click="submitOrder">提交订单</ElButton></div>
            </div>
            <div><ElCard class="quick-card" shadow="never"><template #header><div class="flex items-center justify-between"><span>快速操作</span><ElButton type="primary" size="small" :disabled="row.length===0" @click="copyCourses">复制课程列表</ElButton></div></template><div><div>账号数量：<b>{{ accountCount }}</b></div><div class="mt-12">已选课程总数：<b>{{ selectedCourseCount }}</b></div><div class="mt-12">预计合计：<b class="stat">{{ format2(totalCost) }}</b> 积分</div></div></ElCard></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { type LjxdApiResult, type LjxdBatchQueryPayload, type LjxdClassItem, type LjxdCourseItem, type LjxdQueryPayload, type LjxdSubmitPayload, fetchLjxdClassList, fetchLjxdQuery, fetchLjxdQueryBatch, fetchLjxdSubmit } from '@/api/wkgl/ljxd'

interface CourseViewItem { id: string; value: string; name: string; kcjs?: string; raw: LjxdCourseItem }
interface QueryRow { rowKey: string; userinfo: string; userName: string; school: string; msg: string; data: CourseViewItem[]; selectedCourses: string[]; syncSelection: boolean }

const activeStep = ref(0)
const keyword = ref('')
const cid = ref<number>()
const content = ref('')
const projectOptions = ref<LjxdClassItem[]>([])
const projectLoading = ref(false)
const projectLoadingMore = ref(false)
const projectPage = ref(1)
const projectHasMore = ref(true)
const accountMode = ref<'single'|'multi'>('single')
const school = ref('')
const newaccount = ref('')
const newpassword = ref('')
const userinfo = ref('')
const row = ref<QueryRow[]>([])
const loading = ref(false)
const submitting = ref(false)

const PROJECT_PAGE_SIZE = 100
const PROJECT_SCROLL_OFFSET = 20
const PROJECT_ITEM_HEIGHT = 34
const KEYWORD_DEBOUNCE_MS = 280
let keywordTimer: ReturnType<typeof setTimeout> | null = null
let projectRequestSeq = 0
const projectSelectRef = ref<unknown>(null)
let projectScrollWrap: HTMLElement | null = null
let projectPopper: HTMLElement | null = null
let projectDropdownVisible = false

const isSingleMode = computed(() => accountMode.value === 'single')
const currentProject = computed(() => projectOptions.value.find(p => Number(p.cid) === Number(cid.value)) ?? null)
const currentPrice = computed(() => toNumber(currentProject.value?.price))
const isNoCheckClass = computed(() => Number(currentProject.value?.nocheck || 0) === 1)
const accountCount = computed(() => row.value.length)
const selectedCourseCount = computed(() => isNoCheckClass.value ? normalizeAccountLines(userinfo.value).length : row.value.reduce((n, r) => n + r.selectedCourses.length, 0))
const totalCost = computed(() => round2(selectedCourseCount.value * currentPrice.value))
const canGoStep4 = computed(() => isNoCheckClass.value ? normalizeAccountLines(userinfo.value).length > 0 : row.value.length > 0)
const safeClassContent = computed(() => String(content.value || '').replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '').trim())
const projectHint = computed(() => projectLoading.value ? '加载商品中...' : projectLoadingMore.value ? '正在加载更多商品...' : projectHasMore.value ? `已加载 ${projectOptions.value.length} 条，继续下滑可加载更多` : `共 ${projectOptions.value.length} 条商品`)

function isRecord(v: unknown): v is Record<string, unknown> { return typeof v === 'object' && v !== null && !Array.isArray(v) }
function toText(v: unknown) { return v == null ? '' : String(v) }
function toTrim(v: unknown) { return toText(v).trim() }
function toNumber(v: unknown) { const n = Number(v); return Number.isFinite(n) ? n : 0 }
function round2(v: number) { return Math.round((v + Number.EPSILON) * 100) / 100 }
function format2(v: unknown) { return round2(toNumber(v)).toFixed(2) }
function normalizeClassList(data: unknown): LjxdClassItem[] { if (!Array.isArray(data)) return []; return data.map((it) => { if (!isRecord(it)) return null; const cidVal = toNumber(it.cid || it.id); const nameVal = toText(it.name || it.title); if (!cidVal || !nameVal) return null; return { cid: cidVal, sort: toNumber(it.sort), name: nameVal, noun: toText(it.noun), price: it.price as number | string, content: toText(it.content), nocheck: toNumber(it.nocheck) } as LjxdClassItem }).filter(Boolean) as LjxdClassItem[] }
function normalizeAccountLines(text: string) { return Array.from(new Set(String(text || '').replace(/\r\n|\r/g, '\n').split('\n').map((l) => l.trim().replace(/\s+/g, ' ')).filter(Boolean))) }
function pickFirst(src: Record<string, unknown> | null, keys: string[]) { if (!src) return ''; for (const k of keys) { const v = toTrim(src[k]); if (v) return v } return '' }
function extractCourseList(raw: unknown): CourseViewItem[] { const source = isRecord(raw) && Array.isArray(raw.data) ? raw.data : raw; if (!Array.isArray(source)) return []; const list: CourseViewItem[] = []; source.forEach((it, i) => { if (!isRecord(it)) return; const name = toTrim(it.name || it.title || it.kcname); if (!name) return; const id = toTrim(it.id || it.kcid || it.cid) || String(i + 1); const value = toTrim(it.id || it.kcid || it.cid) || name; list.push({ id, value, name, kcjs: toTrim(it.kcjs || it.courseEndTime) || undefined, raw: it as LjxdCourseItem }) }); return list }
function extractQueryMeta(raw: unknown, fallback: string) { const root = isRecord(raw) ? raw : null; const nested = root && isRecord(root.data) ? (root.data as Record<string, unknown>) : null; return { userName: pickFirst(root, ['userName', 'username', 'realName', 'studentName', 'name']) || pickFirst(nested, ['userName', 'username', 'realName', 'studentName', 'name']), school: pickFirst(root, ['school', 'schoolName']) || pickFirst(nested, ['school', 'schoolName']), account: pickFirst(root, ['userinfo', 'accountInfo', 'account']) || pickFirst(nested, ['userinfo', 'accountInfo', 'account']) || fallback } }
function normalizeQueryResult(raw: unknown): LjxdApiResult<unknown> { if (!isRecord(raw)) return { code: -1, msg: '查询失败', data: null }; return { code: toNumber(raw.code), msg: toText(raw.msg || raw.message), data: (raw.data ?? null) as unknown } }
function buildQueryRow(result: LjxdApiResult<unknown>, line: string, idx: number): QueryRow { const meta = extractQueryMeta(result.data, line); return { rowKey: `${Date.now()}_${idx}_${Math.random().toString(16).slice(2, 8)}`, userinfo: meta.account, userName: meta.userName, school: meta.school, msg: result.msg || (result.code === 1 ? '查询成功' : '查询失败'), data: extractCourseList(result.data), selectedCourses: [], syncSelection: false } }
function clearKeywordTimer() { if (keywordTimer !== null) { clearTimeout(keywordTimer); keywordTimer = null } }
function resetRows() { row.value = [] }

async function loadProjects(reset = true) {
  if (reset) { projectRequestSeq += 1; projectPage.value = 1; projectHasMore.value = true }
  if (!reset && (!projectHasMore.value || projectLoading.value || projectLoadingMore.value)) return
  const seq = projectRequestSeq
  const page = reset ? 1 : projectPage.value + 1
  if (reset) projectLoading.value = true; else projectLoadingMore.value = true
  try {
    const payload: { keyword?: string; page: number; size: number } = { page, size: PROJECT_PAGE_SIZE }
    if (keyword.value.trim()) payload.keyword = keyword.value.trim()
    const res = await fetchLjxdClassList(payload)
    if (seq !== projectRequestSeq) return
    if (res.code !== 1 && res.code !== 0) { ElMessage.error(res.msg || '加载商品失败'); if (reset) projectOptions.value = []; projectHasMore.value = false; return }
    const list = normalizeClassList(res.data)
    if (reset) projectOptions.value = list
    else if (list.length) {
      const existed = new Set(projectOptions.value.map((it) => Number(it.cid)))
      const appendList = list.filter((it) => !existed.has(Number(it.cid)))
      if (appendList.length) projectOptions.value.push(...appendList)
    }
    projectPage.value = page
    projectHasMore.value = list.length >= PROJECT_PAGE_SIZE
    if (cid.value && !projectOptions.value.some((it) => Number(it.cid) === Number(cid.value))) { cid.value = undefined; content.value = ''; resetRows() }
  } finally {
    if (seq === projectRequestSeq) { projectLoading.value = false; projectLoadingMore.value = false }
  }
}

function onSearchInput() { clearKeywordTimer(); keywordTimer = setTimeout(() => { keywordTimer = null; cid.value = undefined; content.value = ''; resetRows(); void loadProjects(true) }, KEYWORD_DEBOUNCE_MS) }
function onChooseProject(v: number | undefined) { const one = projectOptions.value.find((it) => Number(it.cid) === Number(v)); content.value = one?.content ? String(one.content) : ''; resetRows() }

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
  const wraps = Array.from(document.querySelectorAll('.el-select-dropdown .el-select-dropdown__wrap')) as HTMLElement[]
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
  const nextMode = mode === 'multi' ? 'multi' : 'single'
  if (nextMode === 'multi' && isSingleMode.value) {
    const line = `${school.value.trim()} ${newaccount.value.trim()} ${newpassword.value.trim()}`.replace(/\s+/g, ' ').trim()
    if (line) {
      const lines = userinfo.value.split('\n').map((s) => s.trim().replace(/\s+/g, ' ')).filter(Boolean)
      if (!lines.includes(line)) lines.push(line)
      userinfo.value = Array.from(new Set(lines)).join('\n')
    }
    accountMode.value = 'multi'; return
  }
  if (nextMode === 'single' && !isSingleMode.value) {
    const first = userinfo.value.split('\n').map((s) => s.trim().replace(/\s+/g, ' ')).filter(Boolean)[0]
    if (first) {
      const parts = first.split(' ')
      if (parts.length >= 3) { school.value = parts[0]; newaccount.value = parts[1]; newpassword.value = parts.slice(2).join(' ') }
      else if (parts.length === 2) { school.value = ''; newaccount.value = parts[0]; newpassword.value = parts[1] }
    }
    accountMode.value = 'single'
  }
}

function collectAccountLines() {
  if (isSingleMode.value) {
    const a = newaccount.value.trim(); const p = newpassword.value.trim(); const s = school.value.trim()
    if (!a || !p) return []
    return [s ? `${s} ${a} ${p}` : `${a} ${p}`]
  }
  return normalizeAccountLines(userinfo.value)
}

function goNextStep() {
  if (activeStep.value === 0) { if (!cid.value) return ElMessage.warning('请先选择项目'); activeStep.value += 1; return }
  if (activeStep.value === 1) {
    if (isSingleMode.value) {
      if (!newaccount.value.trim() || !newpassword.value.trim()) return ElMessage.warning('账号和密码不能为空')
      const s = school.value.trim(); userinfo.value = s ? `${s} ${newaccount.value.trim()} ${newpassword.value.trim()}` : `${newaccount.value.trim()} ${newpassword.value.trim()}`
    } else {
      const lines = normalizeAccountLines(userinfo.value)
      if (!lines.length) return ElMessage.warning('请填写账号信息（多账号模式，每行一条）')
      if (!lines.some((l) => l.split(/\s+/).length >= 2)) return ElMessage.warning('每行至少包含：账号 密码（或 学校 账号 密码）')
    }
    activeStep.value += 1; return
  }
  if (activeStep.value === 2) { if (!canGoStep4.value) return ElMessage.warning('请先查询课程，或确认账号信息已填写'); activeStep.value += 1 }
}
function goPrevStep() { if (activeStep.value > 0) activeStep.value -= 1 }

async function queryWithPool(lines: string[], targetCid: number, concurrency = 4) {
  const workers = Math.max(1, Math.min(concurrency, lines.length))
  const out = new Array<LjxdApiResult<unknown>>(lines.length)
  let cursor = 0
  async function worker() {
    while (true) {
      const idx = cursor; cursor += 1; if (idx >= lines.length) return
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
    const normalized = batch.data.map((it) => normalizeQueryResult(it))
    if (normalized.length === lines.length) return normalized
  }
  return queryWithPool(lines, targetCid, 5)
}

async function doQuery() {
  if (!cid.value) return ElMessage.warning('请先在第1步选择项目')
  const lines = collectAccountLines(); if (!lines.length) return ElMessage.warning('没有可查询的账号')
  loading.value = true; row.value = []
  try {
    const results = await queryByBatch(lines, cid.value)
    row.value = results.map((r, i) => buildQueryRow(r, lines[i], i))
    if (row.value.length) ElMessage.success('查询完成'); else ElMessage.error('未获取到任何结果，请检查账号信息')
  } catch (e) { console.error(e); ElMessage.error('查询失败，请稍后重试') }
  finally { loading.value = false }
}
function mapSelectionToOther(source: QueryRow, target: QueryRow) {
  const result: string[] = []
  source.selectedCourses.forEach((val) => {
    const src = source.data.find((c) => c.value === val); if (!src) return
    const match = target.data.find((c) => (src.id && c.id && src.id === c.id) || src.name === c.name)
    if (match) result.push(match.value)
  })
  return Array.from(new Set(result))
}
function rowCheckedCount(item: QueryRow) {
  const values = new Set(item.data.map((c) => c.value))
  return Array.from(new Set(item.selectedCourses)).filter((v) => values.has(v)).length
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
  current.selectedCourses = Boolean(checked) ? current.data.map((c) => c.value) : []
  syncSelectionFrom(index)
}
function syncSelectionFrom(index: number) {
  const cur = row.value[index]; if (!cur || !cur.syncSelection) return
  row.value.forEach((item, i) => { if (i === index) return; item.selectedCourses = mapSelectionToOther(cur, item) })
}
function handleSyncSelection(index: number) { syncSelectionFrom(index) }
function onCourseSelectChange(index: number) {
  const current = row.value[index]
  if (current) {
    const validValues = new Set(current.data.map((c) => c.value))
    current.selectedCourses = Array.from(new Set(current.selectedCourses)).filter((v) => validValues.has(v))
  }
  syncSelectionFrom(index)
}

function copyCourses() {
  if (!row.value.length) return ElMessage.warning('没有可复制的课程信息')
  let msg = '温馨提示：请选择你的课程-回复数字即可\n----- 你当前的课程列表 -----\n'; let i = 1
  row.value.forEach((r) => r.data.forEach((c) => { msg += `课程${i}：${c.name}\n`; i += 1 }))
  msg += '----------------------------------------------'
  if (navigator.clipboard?.writeText) {
    navigator.clipboard.writeText(msg).then(() => ElMessage.success('课程列表已复制到剪贴板')).catch(() => ElMessage.error('复制失败，请稍后重试'))
    return
  }
  const ta = document.createElement('textarea'); ta.value = msg; document.body.appendChild(ta); ta.select(); document.execCommand('copy'); document.body.removeChild(ta)
  ElMessage.success('课程列表已复制到剪贴板')
}

async function submitOrder() {
  if (!cid.value) return ElMessage.warning('请先选择项目')
  let submitRows: Array<{ userinfo: string; userName: string; data: { id: string; name: string; kcjs?: string } }> = []
  if (isNoCheckClass.value) {
    const lines = collectAccountLines(); if (!lines.length) return ElMessage.warning('请先填写账号信息')
    const pname = currentProject.value?.name || `CID-${cid.value}`
    const pid = toTrim(currentProject.value?.noun) || String(cid.value)
    submitRows = lines.map((line) => ({ userinfo: line, userName: '', data: { id: pid, name: pname, kcjs: '' } }))
  } else {
    row.value.forEach((r) => r.selectedCourses.forEach((val) => { const c = r.data.find((x) => x.value === val); if (!c) return; submitRows.push({ userinfo: r.userinfo, userName: r.userName || '', data: { id: c.id || c.name, name: c.name, kcjs: c.kcjs } }) }))
    if (!submitRows.length) return ElMessage.warning('请先选择课程')
  }
  try {
    await ElMessageBox.confirm(`共检测到 ${submitRows.length} 条，按单价 ${format2(currentPrice.value)} 积分，预计合计 ${format2(totalCost.value)} 积分。是否确认提交？`, '下单确认', { type: 'warning', confirmButtonText: '确定提交', cancelButtonText: '取消' })
  } catch { return }
  submitting.value = true
  try {
    const payload: LjxdSubmitPayload = { cid: cid.value, shichang: '', score: '', data: submitRows, nochake: isNoCheckClass.value ? '1' : '0', userinfo: isNoCheckClass.value ? collectAccountLines().join('\n') : '' }
    const res = await fetchLjxdSubmit(payload)
    if (res.code === 1) { ElMessage.success(res.msg || '提交成功'); row.value = []; activeStep.value = 0; return }
    ElMessage.error(res.msg || '提交失败')
  } catch (e) { console.error(e); ElMessage.error('提交失败，请稍后重试') }
  finally { submitting.value = false }
}

onMounted(async () => {
  window.addEventListener('resize', onWindowResize, { passive: true })
  await loadProjects(true)
})
onBeforeUnmount(() => {
  clearKeywordTimer()
  detachProjectScroll()
  window.removeEventListener('resize', onWindowResize)
})
</script>

<style scoped lang="scss">
.page {
  --panel-bg: var(--el-bg-color);
  --panel-border: var(--el-border-color);
  --panel-line: var(--el-border-color-light);
  --panel-head-bg: color-mix(in srgb, var(--el-fill-color-extra-light) 38%, var(--el-bg-color));
  --result-head-bg: color-mix(in srgb, var(--el-color-primary-light-9) 60%, var(--el-bg-color));
  --desc-bg: color-mix(in srgb, var(--el-color-warning-light-9) 72%, var(--el-bg-color));
  --desc-border: var(--el-color-warning-light-5);
  --summary-bg: color-mix(in srgb, var(--el-color-primary-light-9) 68%, var(--el-bg-color));
  --summary-border: var(--el-color-primary-light-6);
  --submit-bg: color-mix(in srgb, var(--el-bg-color) 84%, transparent);
  --muted-text: var(--el-text-color-secondary);
  --strong-text: var(--el-text-color-primary);
  --danger-text: var(--el-color-danger);
  --quick-card-bg: color-mix(in srgb, var(--el-fill-color-extra-light) 60%, var(--el-bg-color));
  padding: 0 0 24px;
  background: transparent;
}

:global(html.dark) .page {
  --panel-head-bg: color-mix(in srgb, var(--el-fill-color-darker) 56%, var(--el-bg-color));
  --result-head-bg: color-mix(in srgb, var(--el-color-primary) 16%, transparent);
  --desc-bg: color-mix(in srgb, var(--el-color-warning) 14%, transparent);
  --summary-bg: color-mix(in srgb, var(--el-color-primary) 16%, transparent);
  --summary-border: color-mix(in srgb, var(--el-color-primary-light-5) 70%, var(--el-border-color));
  --submit-bg: color-mix(in srgb, var(--el-bg-color) 76%, transparent);
  --quick-card-bg: color-mix(in srgb, var(--el-fill-color-dark) 56%, var(--el-bg-color));
}

.surface-card {
  border: 1px solid var(--panel-border);
  border-radius: 12px;
  background: var(--panel-bg);
  box-shadow: none;
  overflow: hidden;
}

.card-hd {
  padding: 14px 18px;
  border-bottom: 1px solid var(--panel-line);
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 12px;
  flex-wrap: wrap;
  background: var(--panel-head-bg);
}

.card-bd {
  padding: 18px;
}

.steps-bar {
  margin-bottom: 4px;
}

.flex { display: flex; }
.items-center { align-items: center; }
.justify-between { justify-content: space-between; }
.gap-12 { gap: 12px; }
.mt-8 { margin-top: 8px; }
.mt-12 { margin-top: 12px; }
.mt-16 { margin-top: 16px; }
.mb-16 { margin-bottom: 16px; }

.grid {
  display: grid;
  grid-template-columns: minmax(0, 1.8fr) minmax(280px, 1fr);
  gap: 16px;
  align-items: start;
}

.action-bar {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 14px;
}

.btn-sm {
  height: 32px;
  padding: 0 12px;
  border-radius: 7px;
  font-size: 13px;
}

.result-item {
  border: 1px solid var(--panel-line);
  border-radius: 10px;
  margin-bottom: 12px;
  overflow: visible;
  background: var(--panel-bg);
}

.result-hd {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--result-head-bg);
  border-bottom: 1px solid var(--panel-line);
  gap: 8px;
}

.result-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: var(--strong-text);
}

.result-bd {
  padding: 12px;
}

.row-check {
  flex: 0 0 auto;
}

.course-tree {
  border: 1px solid var(--panel-line);
  border-radius: 8px;
  background: color-mix(in srgb, var(--panel-bg) 92%, var(--el-fill-color-extra-light));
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
  white-space: nowrap;
  text-overflow: ellipsis;
}

.opt-price {
  flex: 0 0 auto;
  margin-left: auto;
  padding-left: 16px;
  white-space: nowrap;
  text-align: right;
  font-size: 12px;
  color: var(--muted-text);
  min-width: 86px;
  font-variant-numeric: tabular-nums;
}

.project-loading-tip {
  color: var(--muted-text);
  font-size: 12px;
}

.desc-block {
  color: var(--strong-text);
  font-size: 13px;
  background: var(--desc-bg);
  border: 1px dashed var(--desc-border);
  border-radius: 8px;
  padding: 10px 12px;
  line-height: 1.65;
}

.summary-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px dashed var(--summary-border);
  background: var(--summary-bg);
  border-radius: 8px;
  color: var(--strong-text);
  margin-bottom: 14px;
}

.summary-bar .item {
  white-space: nowrap;
}

.summary-bar .num,
.stat {
  color: var(--danger-text);
  font-weight: 600;
}

.fixed-submit-bar {
  position: sticky;
  bottom: 0;
  z-index: 8;
  background: var(--submit-bg);
  backdrop-filter: blur(6px);
  padding-top: 12px;
  margin-top: 12px;
  border-top: 1px solid var(--panel-line);
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.empty-text {
  color: var(--muted-text);
  font-size: 13px;
}

.quick-card {
  border: 1px solid var(--panel-line);
  border-radius: 10px;
  background: var(--quick-card-bg);
}

.quick-card :deep(.el-card__header) {
  padding: 12px 14px;
  border-bottom: 1px solid var(--panel-line);
  background: transparent;
}

.quick-card :deep(.el-card__body) {
  padding: 14px;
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

@media (max-width: 1280px) {
  .grid {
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

  .project-mobile-item .project-loading-tip {
    font-size: 11px;
  }

  .action-bar,
  .fixed-submit-bar {
    flex-wrap: wrap;
    gap: 6px;
  }

  .action-bar .btn-sm,
  .fixed-submit-bar .btn-sm {
    height: 30px;
    padding: 0 10px;
    font-size: 12px;
  }
}

@media (max-width: 768px) {
  .page {
    padding: 0 0 18px;
  }

  .card-hd,
  .card-bd {
    padding: 12px;
  }

  :deep(.el-form-item__label) {
    display: block;
    float: none;
    text-align: left;
    width: 100%;
    margin-bottom: 4px;
    font-weight: 500;
    font-size: 12px;
    padding: 0 0 2px;
    white-space: normal;
  }

  :deep(.el-form-item__content) {
    margin-left: 0;
    width: 100%;
    min-width: 0;
    display: block;
  }

  .result-title {
    white-space: normal;
  }
}
</style>
