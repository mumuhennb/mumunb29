<template>
  <div class="dnxd-page pb-5">
    <div class="dnxd-grid">
      <section class="surface-card submit-panel">
        <header class="panel-head">
          <h3 class="panel-title">常用补习</h3>
        </header>
        <div class="panel-body">
          <ElForm label-width="96px" class="compact-form">
            <ElFormItem label="项目选择" class="project-mobile-item">
              <ElSelect
                v-model="cid"
                filterable
                clearable
                fit-input-width
                style="width: 100%"
                popper-class="dnxd-project-select-popper"
                :loading="projectLoading"
                :disabled="projectLoading || projectOptions.length === 0"
                placeholder="请选择常用补习项目"
                @change="onChooseProject"
              >
                <ElOption
                  v-for="item in projectOptions"
                  :key="item.cid"
                  :label="item.name"
                  :value="item.cid"
                >
                  <div class="opt-row">
                    <span class="opt-name" :title="item.name">{{ item.name }}</span>
                    <span class="opt-meta">
                      <span class="opt-price">{{ format2(item.price) }} 积分</span>
                      <span class="opt-count">{{ item.orderCount || 0 }}单</span>
                    </span>
                  </div>
                </ElOption>
              </ElSelect>
              <p class="project-tip">{{ projectHint }}</p>
            </ElFormItem>

            <ElFormItem v-if="safeClassContent" label="项目说明">
              <div class="desc-box" v-html="safeClassContent" />
            </ElFormItem>

            <ElFormItem label="账号信息">
              <ElInput
                v-model="userinfo"
                type="textarea"
                :rows="6"
                placeholder="每行一条：账号 密码 或 学校 账号 密码（空格分隔）"
              />
            </ElFormItem>

            <div class="action-row">
              <ElButton
                class="action-btn-query"
                :icon="Search"
                :loading="loading"
                :disabled="!cid || isNoCheckClass || projectOptions.length === 0"
                @click="doQuery"
              >
                查询课程
              </ElButton>
              <ElButton
                class="action-btn-submit"
                :icon="Upload"
                :loading="submitting"
                :disabled="!cid || projectOptions.length === 0"
                @click="submitOrder"
              >
                提交订单
              </ElButton>
            </div>
            <p v-if="isNoCheckClass" class="field-tip warning">
              当前项目为无查课模式，无需查询课程，可直接提交。
            </p>
          </ElForm>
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
              :disabled="row.length === 0"
              @click="toggleSelectAllCourses"
            >
              {{ allCoursesSelected ? '取消全选' : '全选' }}
            </ElButton>
            <ElButton size="small" plain :disabled="row.length === 0" @click="copyCourses">
              复制
            </ElButton>
            <div class="id-switch">
              <span>显示ID</span>
              <ElSwitch v-model="showCourseId" size="small" />
            </div>
          </div>
        </header>
        <div class="panel-body">
          <ElEmpty
            v-if="row.length === 0"
            :description="queryTouched ? '未查询到课程信息' : '请先输入账号并查询课程'"
          />
          <div v-else>
            <article v-for="(rs, idx) in row" :key="rs.rowKey" class="result-item">
              <div class="result-head">
                <div class="result-title">
                  <ElCheckbox
                    class="row-check"
                    :model-value="isRowAllChecked(rs)"
                    :indeterminate="isRowPartChecked(rs)"
                    @change="(v) => onToggleRowAll(idx, v)"
                  />
                  <b>{{ rs.userName || '未识别姓名' }}</b>
                  <span>{{ rs.userinfo }}</span>
                  <ElTag v-if="rs.msg === '查询成功'" size="small" type="success">查询成功</ElTag>
                  <ElTag v-else size="small" type="danger">{{ rs.msg || '查询失败' }}</ElTag>
                </div>
                <ElTag size="small" type="info">已选 {{ rowCheckedCount(rs) }}</ElTag>
              </div>
              <div class="result-body">
                <div class="course-tree">
                  <div class="tree-head">课程列表（{{ rs.data.length }}）</div>
                  <ElCheckboxGroup v-model="rs.selectedCourses" @change="onCourseSelectChange(idx)">
                    <div v-for="course in rs.data" :key="course.value" class="tree-child">
                      <ElCheckbox :label="course.value">
                        <div class="course-line">
                          <span class="course-name">{{ course.name }}</span>
                          <span v-if="showCourseId && course.id" class="course-id">
                            ID: {{ course.id }}
                          </span>
                        </div>
                      </ElCheckbox>
                    </div>
                  </ElCheckboxGroup>
                  <div v-if="rs.data.length === 0" class="field-tip">该账号暂无可选课程</div>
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
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Upload } from '@element-plus/icons-vue'
import {
  type LjxdApiResult,
  type LjxdBatchQueryPayload,
  type LjxdClassItem,
  type LjxdCourseItem,
  type LjxdQueryPayload,
  type LjxdSubmitPayload,
  fetchLjxdCommonClassList,
  fetchLjxdQuery,
  fetchLjxdQueryBatch,
  fetchLjxdSubmit
} from '@/api/wkgl/ljxd'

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
}

interface SelectedCourse {
  userinfo: string
  userName: string
  course: CourseViewItem
}

const cid = ref<number>()
const userinfo = ref('')
const content = ref('')
const projectOptions = ref<LjxdClassItem[]>([])
const projectLoading = ref(false)
const loading = ref(false)
const submitting = ref(false)
const queryTouched = ref(false)
const showCourseId = ref(false)
const row = ref<QueryRow[]>([])

const currentProject = computed(
  () => projectOptions.value.find((item) => Number(item.cid) === Number(cid.value)) ?? null
)

const isNoCheckClass = computed(() => Number(currentProject.value?.nocheck || 0) === 1)

const safeClassContent = computed(() =>
  String(content.value || '').replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '').trim()
)

const selectedCount = computed(() => {
  if (isNoCheckClass.value) return collectAccountLines().length
  return row.value.reduce((sum, item) => sum + rowCheckedCount(item), 0)
})

const totalCost = computed(() => round2(selectedCount.value * toNumber(currentProject.value?.price)))

const projectHint = computed(() => {
  if (projectLoading.value) return '常用项目加载中...'
  if (projectOptions.value.length === 0) return '暂无常用项目（你还没有下单记录）'
  return `共 ${projectOptions.value.length} 个常用项目`
})

const allCoursesSelected = computed(() => {
  if (row.value.length === 0) return false
  let total = 0
  let selected = 0
  row.value.forEach((item) => {
    total += item.data.length
    selected += rowCheckedCount(item)
  })
  return total > 0 && selected === total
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
        orderCount: toNumber(item.orderCount)
      } as LjxdClassItem
    })
    .filter(Boolean) as LjxdClassItem[]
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
    out.push({
      id,
      value: `${id}__${index}`,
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

function buildQueryRow(result: LjxdApiResult<unknown>, line: string, index: number): QueryRow {
  const meta = extractQueryMeta(result.data, line)
  return {
    rowKey: `${Date.now()}_${index}_${Math.random().toString(16).slice(2, 8)}`,
    userinfo: meta.account,
    userName: meta.userName,
    school: meta.school,
    msg: result.msg || (result.code === 1 ? '查询成功' : '查询失败'),
    data: extractCourseList(result.data),
    selectedCourses: []
  }
}

function collectAccountLines() {
  return normalizeAccountLines(userinfo.value)
}

function rowCheckedCount(item: QueryRow) {
  const validValues = new Set(item.data.map((course) => course.value))
  return Array.from(new Set(item.selectedCourses)).filter((value) => validValues.has(value)).length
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
}

function onCourseSelectChange(index: number) {
  const current = row.value[index]
  if (!current) return
  const validValues = new Set(current.data.map((course) => course.value))
  current.selectedCourses = Array.from(new Set(current.selectedCourses)).filter((v) =>
    validValues.has(v)
  )
}

function toggleSelectAllCourses() {
  if (row.value.length === 0) {
    ElMessage.warning('请先查询课程')
    return
  }
  const nextChecked = !allCoursesSelected.value
  row.value.forEach((item) => {
    item.selectedCourses = nextChecked ? item.data.map((course) => course.value) : []
  })
}

function collectSelectedCourses(): SelectedCourse[] {
  const out: SelectedCourse[] = []
  row.value.forEach((item) => {
    item.selectedCourses.forEach((value) => {
      const course = item.data.find((courseItem) => courseItem.value === value)
      if (!course) return
      out.push({
        userinfo: item.userinfo,
        userName: item.userName,
        course
      })
    })
  })
  return out
}

function copyCourses() {
  if (!row.value.length) {
    ElMessage.warning('请先查询课程')
    return
  }

  const selected = collectSelectedCourses()
  let message = '温馨提示：请选择安排课程，回复数字即可\n'
  if (selected.length > 0) {
    message += '--------------你当前选中的课程列表--------------\n'
    selected.forEach((item, index) => {
      message += `【${index + 1}】${item.course.name}\n`
    })
    message += '------------------------------------------'
  } else {
    message += '--------------你当前的课程列表--------------\n'
    let index = 1
    row.value.forEach((item) => {
      item.data.forEach((course) => {
        message += `课程${index}：${course.name}\n`
        index += 1
      })
    })
    message += '------------------------------------------'
  }

  if (navigator.clipboard?.writeText) {
    navigator.clipboard
      .writeText(message)
      .then(() => ElMessage.success('课程列表已复制到剪贴板'))
      .catch(() => ElMessage.error('复制失败，请稍后重试'))
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = message
  document.body.appendChild(textarea)
  textarea.select()
  document.execCommand('copy')
  document.body.removeChild(textarea)
  ElMessage.success('课程列表已复制到剪贴板')
}

async function queryWithPool(lines: string[], targetCid: number, concurrency = 5) {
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
  if (!cid.value) {
    ElMessage.warning('请先选择项目')
    return
  }
  if (isNoCheckClass.value) {
    ElMessage.warning('当前项目为无查课模式，无需查询课程')
    return
  }
  const lines = collectAccountLines()
  if (lines.length === 0) {
    ElMessage.warning('请先填写账号信息')
    return
  }

  loading.value = true
  queryTouched.value = true
  row.value = []
  try {
    const results = await queryByBatch(lines, cid.value)
    row.value = results.map((result, index) => buildQueryRow(result, lines[index], index))
    if (row.value.length > 0) {
      ElMessage.success('查询完成')
    } else {
      ElMessage.warning('未查询到课程信息')
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('查询失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function submitOrder() {
  if (!cid.value) {
    ElMessage.warning('请先选择项目')
    return
  }

  const accountLines = collectAccountLines()
  if (accountLines.length === 0) {
    ElMessage.warning('请先填写账号信息')
    return
  }

  let submitRows: Array<{ userinfo: string; userName: string; data: { id: string; name: string; kcjs?: string } }> = []
  if (isNoCheckClass.value) {
    const projectName = currentProject.value?.name || `CID-${cid.value}`
    const projectId = toTrim(currentProject.value?.noun) || String(cid.value)
    submitRows = accountLines.map((line) => ({
      userinfo: line,
      userName: '',
      data: {
        id: projectId,
        name: projectName,
        kcjs: ''
      }
    }))
  } else {
    const selected = collectSelectedCourses()
    if (selected.length === 0) {
      ElMessage.warning('请先选择课程')
      return
    }
    submitRows = selected.map((item) => ({
      userinfo: item.userinfo,
      userName: item.userName || '',
      data: {
        id: item.course.id || item.course.name,
        name: item.course.name,
        kcjs: item.course.kcjs
      }
    }))
  }

  try {
    await ElMessageBox.confirm(
      `共 ${submitRows.length} 条，按单价 ${format2(currentProject.value?.price)} 积分，预计合计 ${format2(totalCost.value)} 积分，确认提交？`,
      '下单确认',
      {
        type: 'warning',
        confirmButtonText: '确认提交',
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
      shichang: '',
      score: '',
      data: submitRows,
      nochake: isNoCheckClass.value ? '1' : '0',
      userinfo: isNoCheckClass.value ? accountLines.join('\n') : ''
    }
    const result = await fetchLjxdSubmit(payload)
    if (result.code === 1) {
      ElMessage.success(result.msg || '提交成功')
      row.value = []
      queryTouched.value = false
      return
    }
    ElMessage.error(result.msg || '提交失败')
  } catch (error) {
    console.error(error)
    ElMessage.error('提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

async function loadCommonProjects() {
  projectLoading.value = true
  try {
    const result = await fetchLjxdCommonClassList({ limit: 100 })
    if (result.code !== 1 && result.code !== 0) {
      projectOptions.value = []
      ElMessage.error(result.msg || '加载常用项目失败')
      return
    }
    projectOptions.value = normalizeClassList(result.data)
    if (cid.value && !projectOptions.value.some((item) => Number(item.cid) === Number(cid.value))) {
      cid.value = undefined
      content.value = ''
      row.value = []
    }
  } catch (error) {
    console.error(error)
    projectOptions.value = []
    ElMessage.error('加载常用项目失败')
  } finally {
    projectLoading.value = false
  }
}

function onChooseProject(value: number | undefined) {
  const selected = projectOptions.value.find((item) => Number(item.cid) === Number(value))
  content.value = selected?.content ? String(selected.content) : ''
  row.value = []
  queryTouched.value = false
}

onMounted(() => {
  void loadCommonProjects()
})
</script>

<style scoped lang="scss">
.dnxd-page {
  --panel-bg: var(--el-bg-color);
  --panel-line: var(--el-border-color-lighter);
  --panel-head-bg: transparent;
  --result-head-bg: var(--el-fill-color-light);
  --desc-bg: var(--el-fill-color-lighter);
  --desc-border: var(--el-border-color-lighter);
  --muted-text: var(--el-text-color-secondary);
  --strong-text: var(--el-text-color-primary);
  --warning-text: var(--el-color-warning);
}

.dnxd-grid {
  display: grid;
  grid-template-columns: minmax(420px, 1.05fr) minmax(420px, 1fr);
  gap: 14px;
}

.surface-card {
  border: 1px solid var(--panel-line);
  border-radius: 14px;
  background: var(--panel-bg);
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px 16px 10px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  background: var(--panel-head-bg);
}

.panel-title {
  margin: 0;
  font-size: 18px;
  font-weight: 500;
  color: var(--strong-text);
}

.panel-body {
  padding: 16px;
}

.project-tip {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--muted-text);
}

.desc-box {
  width: 100%;
  padding: 10px 12px;
  border-radius: 8px;
  border: 1px solid var(--desc-border);
  background: var(--desc-bg);
  color: var(--muted-text);
  line-height: 1.6;
  font-size: 13px;
}

.action-row {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 10px;
}

.action-row :deep(.el-button) {
  min-width: 108px;
  border-radius: 8px;
  border-width: 1px;
  font-weight: 500;
}

.action-row :deep(.action-btn-query) {
  background: #0f766e;
  border-color: #0f766e;
  color: #fff;
}

.action-row :deep(.action-btn-submit) {
  background: #1d4ed8;
  border-color: #1d4ed8;
  color: #fff;
}

.action-row :deep(.action-btn-query:not(.is-disabled):hover) {
  background: #0f5f59;
  border-color: #0f5f59;
  color: #fff;
}

.action-row :deep(.action-btn-submit:not(.is-disabled):hover) {
  background: #1e40af;
  border-color: #1e40af;
  color: #fff;
}

.field-tip {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--muted-text);
}

.field-tip.warning {
  color: var(--warning-text);
}

.result-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.id-switch {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--muted-text);
  font-size: 12px;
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
  padding: 11px 12px;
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
  background: var(--el-fill-color-blank);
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
  gap: 8px;
}

.opt-meta {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.opt-name {
  flex: 1 1 0;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: left;
}

.opt-price {
  flex: 0 0 auto;
  font-size: 12px;
  color: var(--muted-text);
  white-space: nowrap;
}

.opt-count {
  flex: 0 0 auto;
  font-size: 12px;
  color: var(--el-color-primary);
  white-space: nowrap;
}

:deep(.project-mobile-item .el-select .el-select__selected-item) {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:global(.dnxd-project-select-popper.el-select__popper) {
  min-width: 0 !important;
}

:global(.dnxd-project-select-popper .el-select-dropdown__item) {
  overflow: hidden;
}

@media (max-width: 1200px) {
  .dnxd-grid {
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

  .action-row {
    justify-content: flex-end;
  }

  .action-row :deep(.el-button) {
    flex: 0 0 auto;
    min-width: 96px;
  }
}

@media (max-width: 768px) {
  .panel-head {
    padding: 10px 12px;
  }

  .panel-body {
    padding: 12px;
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

