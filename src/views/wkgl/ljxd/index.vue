<template>
  <div class="order-add-page pb-5">
    <section class="surface-card order-panel">
      <header class="panel-head">
        <h3 class="panel-title">订单提交</h3>
        <div class="detail-switch">
          <span>网课详情</span>
          <ElSwitch v-model="showDetail" />
        </div>
      </header>

      <div class="panel-body">
        <section class="section-block">
          <div class="section-tag">渠道分类</div>
          <div class="fenlei-chips" v-loading="fenleiLoading">
            <button
              type="button"
              class="chip-btn"
              :class="{ active: selectedFenlei === 'all' }"
              @click="selectedFenlei = 'all'"
            >
              全部项目
            </button>
            <button
              type="button"
              class="chip-btn"
              :class="{ active: selectedFenlei === FAVORITE_FENLEI_KEY }"
              @click="selectedFenlei = FAVORITE_FENLEI_KEY"
            >
              <span class="chip-label">收藏项目</span>
            </button>
            <button
              v-for="item in fenleiOptions"
              :key="item.value"
              type="button"
              class="chip-btn"
              :class="{ active: selectedFenlei === item.value }"
              @click="selectedFenlei = item.value"
            >
              <span class="chip-label">{{ item.label }}</span>
              <span v-if="item.tagText" class="chip-corner-text">{{ item.tagText }}</span>
            </button>
          </div>
        </section>

        <section class="section-block">
          <div class="section-tag">商品选择</div>
          <div class="class-select-row">
            <ElSelectV2
              v-model="queryForm.cid"
              class="class-select"
              placeholder="输入关键词搜索并选择商品"
              filterable
              clearable
              :loading="classLoading"
              :options="classSelectOptions"
              :height="320"
              :item-height="40"
              @change="handleClassChange"
            >
              <template #default="{ item }">
                <div class="class-option-row">
                  <span class="class-option-name">{{ item.name }}</span>
                  <span class="class-option-price">{{ item.priceText }}</span>
                </div>
              </template>
            </ElSelectV2>
            <ElButton
              class="favorite-toggle-btn"
              plain
              :class="{ active: selectedClassFavorite }"
              :disabled="!queryForm.cid || classLoading"
              :loading="favoriteSubmitting"
              @click="toggleCurrentClassFavorite"
            >
              <span class="favorite-star">{{ selectedClassFavorite ? '⭐' : '☆' }}</span>
              <span>收藏</span>
            </ElButton>
          </div>
        </section>

        <section v-if="showScore" class="section-block">
          <div class="section-tag">分数设置</div>
          <ElSlider v-model="queryForm.score" :min="60" :max="100" />
          <p class="hint-text">当前分数：{{ queryForm.score }}</p>
        </section>

        <section v-if="showShichang" class="section-block">
          <div class="section-tag">时长设置</div>
          <ElSlider v-model="queryForm.shichang" :min="1" :max="50" />
          <p class="hint-text">当前时长：{{ queryForm.shichang }} 小时</p>
        </section>

        <section v-if="showXiuxi" class="section-block">
          <div class="section-tag">课间休息</div>
          <ElSlider v-model="queryForm.xiuxi" :min="10" :max="300" :step="10" show-stops />
          <p class="hint-text">当前课间休息：{{ queryForm.xiuxi }} 分钟</p>
        </section>

        <section v-if="showJiaojuan || showAnquan" class="section-block inline-fields">
          <div v-if="showJiaojuan" class="inline-field">
            <span class="field-label">手动交卷</span>
            <ElSwitch v-model="queryForm.jiaojuan" />
          </div>
          <div v-if="showAnquan" class="inline-field">
            <span class="field-label">安全模式</span>
            <ElSwitch v-model="queryForm.anquan" />
          </div>
        </section>

        <section class="section-block">
          <div class="section-tag">网课说明</div>
          <div class="desc-box" v-html="safeClassContent"></div>
        </section>

        <section v-if="showDetail" class="section-block">
          <div class="section-tag">网课详情</div>
          <div class="detail-box">
            <div class="detail-card wide">
              <span class="detail-label">当前商品</span>
              <strong class="detail-value">{{ selectedClass?.name || '-' }}</strong>
            </div>
            <div class="detail-card">
              <span class="detail-label">单价</span>
              <strong class="detail-value">{{ toFixed2(selectedClass?.price) }} 积分</strong>
            </div>
            <div class="detail-card">
              <span class="detail-label">CID</span>
              <strong class="detail-value">{{ queryForm.cid || '-' }}</strong>
            </div>
            <div class="detail-card">
              <span class="detail-label">{{ selectionCountLabel }}</span>
              <strong class="detail-value">{{ submitCount }} {{ isNoCheckClass ? '条' : '门' }}</strong>
            </div>
            <div class="detail-card accent">
              <span class="detail-label">预计扣费</span>
              <strong class="detail-value">{{ estimatedCostText }} 积分</strong>
            </div>
          </div>
        </section>

        <section class="section-block">
          <div class="account-head">
            <div class="section-tag">账号信息</div>
            <div class="account-extra">
              <span>AI校准</span>
              <ElSwitch v-model="aiRevise" />
              <span class="split">|</span>
              <span>智能校准</span>
              <ElSwitch v-model="smartRevise" />
            </div>
          </div>
          <ElInput
            v-model="queryForm.userinfo"
            type="textarea"
            :rows="6"
            placeholder="学校可选：账号 密码"
          />
        </section>

        <section class="action-row">
          <ElButton
            v-if="!isNoCheckClass"
            :icon="Search"
            :disabled="querying || submitting"
            type="success"
            plain
            @click="handleQueryCourses"
          >
            查询课程
          </ElButton>
          <ElButton
            :icon="UploadFilled"
            :loading="submitting"
            :disabled="querying"
            type="primary"
            @click="handleSubmitLjxd"
          >
            {{ isNoCheckClass ? '立即提交' : '提交下单' }}
          </ElButton>
          <ElButton :icon="Delete" :disabled="querying || submitting" @click="clearLjxdForm">
            清空输入
          </ElButton>
        </section>

        <p v-if="isNoCheckClass" class="hint-text warning">
          当前商品为无查课模式，填写账号后可直接提交，不需要先查询课程。
        </p>
      </div>
    </section>

    <section class="surface-card result-panel mt-4">
      <header class="panel-head">
        <h3 class="panel-title">查询结果</h3>
        <div class="result-actions">
          <ElButton
            :icon="Select"
            plain
            size="small"
            type="primary"
            @click="toggleSelectAllCourses"
          >
            {{ allCoursesSelected ? '取消全选' : '全选' }}
          </ElButton>
          <ElButton :icon="CopyDocument" plain size="small" @click="handleCopyResults"
            >复制</ElButton
          >
          <div class="result-id-switch">
            <span>课程ID</span>
            <ElSwitch v-model="showCourseId" size="small" />
          </div>
        </div>
      </header>

      <div class="panel-body">
        <ElEmpty v-if="!queryRows.length" description="暂无查询数据" />
        <ElTree
          v-else
          ref="queryTreeRef"
          class="query-tree"
          node-key="key"
          show-checkbox
          default-expand-all
          :data="queryTreeData"
          :props="treeProps"
          @check="handleTreeCheck"
        >
          <template #default="{ data }">
            <div class="tree-node" :class="`tree-node-${data.nodeType}`">
              <template v-if="data.nodeType === 'account'">
                <span v-if="data.userName" class="tree-student-name">{{ data.userName }}</span>
                <span v-if="data.school" class="tree-account-school">{{ data.school }}</span>
                <span class="tree-account-name">{{ data.userinfo }}</span>
                <ElTag
                  :type="data.code === 1 ? 'success' : data.code === 0 ? 'warning' : 'danger'"
                  effect="plain"
                  size="small"
                >
                  {{ data.msg || (data.code === 1 ? '查询成功' : '查询失败') }}
                </ElTag>
                <span class="tree-count">课程 {{ data.children?.length || 0 }}</span>
              </template>
              <template v-else>
                <span class="tree-course-name">
                  {{ data.label }}
                  <span v-if="showCourseId" class="tree-course-id">（ID: {{ data.courseId }}）</span>
                </span>
              </template>
            </div>
          </template>
        </ElTree>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
  import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
  import { ElMessage, type MessageHandler, type TreeInstance } from 'element-plus'
  import { Search, UploadFilled, Delete, Select, CopyDocument } from '@element-plus/icons-vue'
  import {
    type LjxdApiResult,
    type LjxdBatchQueryPayload,
    type LjxdClassItem,
    type LjxdCourseItem,
    type LjxdFenleiItem,
    type LjxdFavoriteTogglePayload,
    type LjxdQueryPayload,
    type LjxdSubmitPayload,
    fetchLjxdAiRevise,
    fetchLjxdClassList,
    fetchLjxdFavoriteCidList,
    fetchLjxdFavoriteToggle,
    fetchLjxdFenleiList,
    fetchLjxdQuery,
    fetchLjxdQueryBatch,
    fetchLjxdSubmit
  } from '@/api/wkgl/ljxd'
  import { aiReviseMultiline } from '@/utils/wkgl-ljxd-ai-revise'

  interface FenleiOption {
    label: string
    value: string
    tagText: string
  }

  interface CourseViewItem {
    id: string
    idKey: string
    name: string
    kcjs?: string
    raw: LjxdCourseItem
  }

  interface QueryResultRow {
    rowKey: string
    userinfo: string
    userName: string
    school: string
    msg: string
    code: number
    data: CourseViewItem[]
  }

  interface SelectedCourseItem {
    key: string
    rowKey: string
    userinfo: string
    userName: string
    data: {
      id: string
      name: string
      kcjs?: string
    }
  }

  interface QueryTreeNode {
    key: string
    nodeType: 'account' | 'course'
    label: string
    rowKey: string
    userinfo: string
    userName: string
    school: string
    code?: number
    msg?: string
    courseId?: string
    children?: QueryTreeNode[]
  }

  type RecordValue = Record<string, unknown>

  const classLoading = ref(false)
  const fenleiLoading = ref(false)
  const querying = ref(false)
  const submitting = ref(false)
  const showDetail = ref(false)
  const aiRevise = ref(false)
  const smartRevise = ref(false)
  const favoriteSubmitting = ref(false)

  const FAVORITE_FENLEI_KEY = 'favorite'

  const selectedFenlei = ref('all')
  const fenleiOptions = ref<FenleiOption[]>([])
  const classOptions = ref<LjxdClassItem[]>([])
  const favoriteCidSet = ref<Set<number>>(new Set())
  const queryRows = ref<QueryResultRow[]>([])
  const selectedCourses = ref<SelectedCourseItem[]>([])
  const showCourseId = ref(false)
  const queryTreeRef = ref<TreeInstance>()
  const applyingAiRevise = ref(false)
  const applyingSmartRevise = ref(false)
  const smartRevising = ref(false)
  const queryingNotice = ref<MessageHandler | null>(null)

  const classListCache = new Map<string, { expiresAt: number; data: LjxdClassItem[] }>()
  const CLASS_LIST_CACHE_TTL_MS = 0
  const SMART_REVISE_DEBOUNCE_MS = 700
  let smartReviseTimer: ReturnType<typeof setTimeout> | null = null

  const queryForm = reactive({
    cid: undefined as number | undefined,
    userinfo: '',
    score: 100,
    shichang: 25,
    xiuxi: 10,
    jiaojuan: false,
    anquan: false
  })

  const treeProps = {
    children: 'children',
    label: 'label'
  }

  const selectedClass = computed(() => {
    const cid = queryForm.cid
    if (!cid) return null
    return classOptions.value.find((item) => Number(item.cid) === Number(cid)) ?? null
  })

  const classSelectOptions = computed(() =>
    classOptions.value.map((item) => ({
      value: Number(item.cid),
      name: String(item.name || ''),
      priceText: `(${toFixed2(item.price)}积分)`,
      label: `${String(item.name || '')} (${toFixed2(item.price)}积分)`
    }))
  )

  const selectedClassFavorite = computed(() => {
    const cid = Number(queryForm.cid || 0)
    if (!cid) return false
    return favoriteCidSet.value.has(cid)
  })

  const showScore = computed(() => {
    if (!selectedClass.value) return false
    return toFlag(selectedClass.value.zdyfskg)
  })

  const showShichang = computed(() => {
    if (!selectedClass.value) return false
    return toFlag(selectedClass.value.zdysckg)
  })

  const showJiaojuan = computed(() => {
    if (!selectedClass.value) return false
    return toFlag(selectedClass.value.shoudongjiaojuankg)
  })

  const showAnquan = computed(() => {
    if (!selectedClass.value) return false
    return toFlag(selectedClass.value.anquanmoshikg)
  })

  const showXiuxi = computed(() => {
    if (!selectedClass.value) return false
    return toFlag(selectedClass.value.kjxxkg)
  })

  const isNoCheckClass = computed(() => Number(selectedClass.value?.nocheck || 0) === 1)

  const submitCount = computed(() => {
    if (isNoCheckClass.value) {
      return normalizeAccountLines(queryForm.userinfo).length
    }
    return selectedCourses.value.length
  })

  const selectionCountLabel = computed(() => (isNoCheckClass.value ? '账号数量' : '已选课程'))

  const safeClassContent = computed(() =>
    sanitizeHtml(String(selectedClass.value?.content || '暂无商品说明'))
  )

  const estimatedCostText = computed(() => {
    const unit = toNumber(selectedClass.value?.price)
    const total = unit * submitCount.value
    return toFixed2(total)
  })

  const totalCourses = computed(() =>
    queryRows.value.reduce((sum, row) => sum + row.data.length, 0)
  )

  const allCoursesSelected = computed(() => {
    if (totalCourses.value === 0) return false
    return selectedCourses.value.length === totalCourses.value
  })

  const queryTreeData = computed<QueryTreeNode[]>(() =>
    queryRows.value.map((row) => ({
      key: `account_${row.rowKey}`,
      nodeType: 'account',
      label: [row.userName, row.school, row.userinfo].filter(Boolean).join(' '),
      rowKey: row.rowKey,
      userinfo: row.userinfo,
      userName: row.userName,
      school: row.school,
      code: row.code,
      msg: row.msg,
      children: row.data.map((course) => ({
        key: buildSelectionKey(row, course),
        nodeType: 'course',
        label: course.name,
        courseId: course.id,
        rowKey: row.rowKey,
        userinfo: row.userinfo,
        userName: row.userName,
        school: row.school
      }))
    }))
  )

  function isRecord(value: unknown): value is RecordValue {
    return typeof value === 'object' && value !== null && !Array.isArray(value)
  }

  function sanitizeHtml(html: string) {
    return html.replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
  }

  function normalizeFenlei(value: unknown) {
    if (value === undefined || value === null) return ''
    const text = String(value).trim()
    return text === '' ? '' : text
  }

  function normalizeCid(value: unknown) {
    const cid = Number(value)
    return Number.isInteger(cid) && cid > 0 ? cid : 0
  }

  function toText(value: unknown) {
    if (value === undefined || value === null) return ''
    return String(value)
  }

  function toTrimmedText(value: unknown) {
    return toText(value).trim()
  }

  function pickFirstNonEmpty(source: RecordValue | null, keys: string[]) {
    if (!source) return ''
    for (const key of keys) {
      const text = toTrimmedText(source[key])
      if (text) return text
    }
    return ''
  }

  function toNumber(value: unknown) {
    const num = Number(value)
    return Number.isFinite(num) ? num : 0
  }

  function toFixed2(value: unknown) {
    return toNumber(value).toFixed(2)
  }

  function toFlag(value: unknown) {
    return Number(value) === 1
  }

  function normalizeClassList(data: unknown): LjxdClassItem[] {
    if (!Array.isArray(data)) return []

    const list: LjxdClassItem[] = []
    data.forEach((item) => {
      if (!isRecord(item)) return

      const cid = toNumber(item.cid)
      if (!cid) return

      list.push({
        cid,
        sort: toNumber(item.sort),
        name: toText(item.name),
        noun: toText(item.noun),
        price: item.price as number | string,
        content: toText(item.content),
        status: toNumber(item.status),
        miaoshua: toNumber(item.miaoshua),
        fenlei: toText(item.fenlei),
        fenleiName: toText(item.fenleiName),
        nocheck: toNumber(item.nocheck),
        gaimi: toNumber(item.gaimi),
        zanting: toNumber(item.zanting),
        rizhi: toNumber(item.rizhi),
        fankui: toNumber(item.fankui),
        youxian: toNumber(item.youxian),
        qiehuanxiangmu: toNumber(item.qiehuanxiangmu),
        zdyfskg: toNumber(item.zdyfskg),
        zdysckg: toNumber(item.zdysckg),
        kjxxkg: toNumber(item.kjxxkg),
        shoudongjiaojuankg: toNumber(item.shoudongjiaojuankg),
        anquanmoshikg: toNumber(item.anquanmoshikg),
        zhsrzkg: toNumber(item.zhsrzkg),
        favorite: toNumber(item.favorite)
      })
    })

    return list
  }

  function normalizeFenleiList(data: unknown): FenleiOption[] {
    if (!Array.isArray(data)) return []

    const list: FenleiOption[] = []
    data.forEach((item) => {
      if (!isRecord(item)) return

      const value = normalizeFenlei(item.id)
      if (!value) return

      const label = normalizeFenlei(item.name) || value
      const tagText = normalizeTagText(item.tagsJson)
      list.push({ value, label, tagText })
    })

    return list
  }

  function normalizeFavoriteCidList(data: unknown) {
    let items: unknown[] = []
    if (Array.isArray(data)) {
      items = data
    } else if (isRecord(data) && Array.isArray(data.favorites)) {
      items = data.favorites as unknown[]
    }

    const list: number[] = []
    const exists = new Set<number>()
    items.forEach((item) => {
      const cid = normalizeCid(item)
      if (!cid || exists.has(cid)) return
      exists.add(cid)
      list.push(cid)
    })
    return list
  }

  function decorateClassListWithFavorite(list: LjxdClassItem[]) {
    return list.map((item) => ({
      ...item,
      favorite: favoriteCidSet.value.has(normalizeCid(item.cid)) ? 1 : 0
    }))
  }

  function applyClassOptions(list: LjxdClassItem[], onlyFavorite = false) {
    const decorated = decorateClassListWithFavorite(list)
    const result = onlyFavorite ? decorated.filter((item) => Number(item.favorite) === 1) : decorated
    classOptions.value = result

    if (queryForm.cid && !result.some((item) => Number(item.cid) === Number(queryForm.cid))) {
      queryForm.cid = undefined
      clearQueryRows()
    }
  }

  function normalizeTagText(value: unknown) {
    const raw = toText(value).trim()
    if (!raw) return ''

    let text = raw
    try {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) {
        text = toText(parsed[0]).trim()
      } else if (typeof parsed === 'string') {
        text = parsed.trim()
      }
    } catch {
      // ignore
    }

    while (text.startsWith('[') && text.endsWith(']') && text.length >= 2) {
      text = text.slice(1, -1).trim()
    }
    while (
      ((text.startsWith('"') && text.endsWith('"')) || (text.startsWith("'") && text.endsWith("'"))) &&
      text.length >= 2
    ) {
      text = text.slice(1, -1).trim()
    }
    text = text.split(/[,，\r\n\t]+/g)[0]?.trim() || ''
    text = text.replace(/^[\[\]"'`]+|[\[\]"'`]+$/g, '').trim()

    if (!text || text === '[]' || text === '""' || text.toLowerCase() === 'null') {
      return ''
    }
    return text
  }

  function normalizeAccountLines(text: string) {
    const source = aiRevise.value ? aiReviseMultiline(text) : text

    return Array.from(
      new Set(
        String(source || '')
          .replace(/\r\n|\r/g, '\n')
          .split('\n')
          .map((line) => line.trim().replace(/\s+/g, ' '))
          .filter(Boolean)
      )
    )
  }

  function applyAiReviseToUserinfo(rawValue: string) {
    if (!aiRevise.value || applyingAiRevise.value) return

    const revised = aiReviseMultiline(rawValue)
    if (revised === rawValue) return

    applyingAiRevise.value = true
    queryForm.userinfo = revised
    nextTick(() => {
      applyingAiRevise.value = false
      scheduleSmartRevise(queryForm.userinfo)
    })
  }

  function clearSmartReviseTimer() {
    if (smartReviseTimer !== null) {
      clearTimeout(smartReviseTimer)
      smartReviseTimer = null
    }
  }

  function scheduleSmartRevise(rawValue: string) {
    clearSmartReviseTimer()
    if (!smartRevise.value) return
    if (querying.value || submitting.value) return
    if (applyingAiRevise.value || applyingSmartRevise.value) return

    const source = String(rawValue || '').trim()
    if (!source) return

    smartReviseTimer = setTimeout(() => {
      smartReviseTimer = null
      if (!smartRevise.value || querying.value || submitting.value) return
      if (smartRevising.value) {
        scheduleSmartRevise(queryForm.userinfo)
        return
      }
      void applySmartRevise(source)
    }, SMART_REVISE_DEBOUNCE_MS)
  }

  function openQueryingNotice(total: number) {
    queryingNotice.value?.close()
    queryingNotice.value = ElMessage({
      type: 'info',
      duration: 0,
      showClose: false,
      message: total > 1 ? `查课中...（${total}条）` : '查课中...'
    })
  }

  function closeQueryingNotice() {
    queryingNotice.value?.close()
    queryingNotice.value = null
  }

  async function applySmartRevise(sourceInput?: string) {
    if (!smartRevise.value || smartRevising.value) return
    const source = String(sourceInput ?? queryForm.userinfo ?? '').trim()
    if (!source) return

    smartRevising.value = true
    const notice = ElMessage({
      type: 'info',
      duration: 0,
      showClose: false,
      message: '智能校准中...'
    })
    try {
      const result = await fetchLjxdAiRevise({ text: source })
      if (String(queryForm.userinfo || '').trim() !== source) return

      if (result.code === 1 && typeof result.data === 'string' && result.data.trim()) {
        const revised = result.data.trim()
        if (revised !== source) {
          applyingSmartRevise.value = true
          queryForm.userinfo = result.data
          await nextTick()
        }
      } else if (result.code !== 1) {
        ElMessage.warning(result.msg || '智能校准失败，已继续使用当前内容')
      }
    } finally {
      applyingSmartRevise.value = false
      smartRevising.value = false
      notice.close()
    }
  }

  function normalizeQueryApiResult(raw: unknown): LjxdApiResult<unknown> {
    if (isRecord(raw)) {
      return {
        code: toNumber(raw.code),
        msg: toText(raw.msg),
        data: (raw.data ?? null) as unknown
      }
    }
    return { code: -1, msg: '查询失败', data: null }
  }

  async function queryCoursesWithPool(lines: string[], cid: number, concurrency = 4) {
    const workerCount = Math.max(1, Math.min(concurrency, lines.length))
    const results = new Array<LjxdApiResult<unknown>>(lines.length)
    let cursor = 0

    async function worker() {
      while (true) {
        const index = cursor
        cursor += 1
        if (index >= lines.length) return
        const payload: LjxdQueryPayload = { cid, userinfo: lines[index] }
        results[index] = await fetchLjxdQuery(payload)
      }
    }

    await Promise.all(Array.from({ length: workerCount }, () => worker()))
    return results
  }

  async function queryCoursesByBatch(lines: string[], cid: number) {
    const payload: LjxdBatchQueryPayload = { cid, userinfos: lines }
    const batchResult = await fetchLjxdQueryBatch(payload)
    if (batchResult.code === 1 && Array.isArray(batchResult.data)) {
      const normalized = batchResult.data.map((item) => normalizeQueryApiResult(item))
      if (normalized.length === lines.length) {
        return normalized
      }
    }
    return queryCoursesWithPool(lines, cid, 5)
  }

  function extractCourseList(raw: unknown): CourseViewItem[] {
    const list: CourseViewItem[] = []
    let source: unknown = raw

    if (isRecord(raw) && Array.isArray(raw.data)) {
      source = raw.data
    }

    if (!Array.isArray(source)) return list

    source.forEach((item, index) => {
      if (!isRecord(item)) return

      const idText = toText(item.id ?? item.kcid ?? item.cid ?? index + 1)
      const name = toText(item.name ?? item.title ?? item.kcname)
      if (!name) return

      const kcjs = toText(item.kcjs ?? item.courseEndTime)
      list.push({
        id: idText,
        idKey: `${idText}_${name}_${index}`,
        name,
        kcjs: kcjs || undefined,
        raw: item as LjxdCourseItem
      })
    })

    return list
  }

  function extractQueryMeta(raw: unknown, fallbackUserinfo: string) {
    const root = isRecord(raw) ? raw : null
    const nested = root && isRecord(root.data) ? root.data : null

    const userName =
      pickFirstNonEmpty(root, ['userName', 'username', 'realName', 'realname', 'studentName', 'uname', 'name']) ||
      pickFirstNonEmpty(nested, ['userName', 'username', 'realName', 'realname', 'studentName', 'uname', 'name'])

    const school =
      pickFirstNonEmpty(root, ['school', 'schoolName']) ||
      pickFirstNonEmpty(nested, ['school', 'schoolName'])

    const userinfo =
      pickFirstNonEmpty(root, ['userinfo', 'accountInfo', 'account']) ||
      pickFirstNonEmpty(nested, ['userinfo', 'accountInfo', 'account']) ||
      toTrimmedText(fallbackUserinfo)

    return {
      userName,
      school,
      userinfo
    }
  }

  function buildSelectionKey(row: QueryResultRow, course: CourseViewItem) {
    return `${row.rowKey}_${course.id}_${course.name}`
  }

  function clearQueryRows() {
    queryRows.value = []
    selectedCourses.value = []
  }

  function syncSelectedCoursesByKeys(keys: string[]) {
    const keySet = new Set(keys)
    const list: SelectedCourseItem[] = []

    queryRows.value.forEach((row) => {
      row.data.forEach((course) => {
        const key = buildSelectionKey(row, course)
        if (!keySet.has(key)) return

        list.push({
          key,
          rowKey: row.rowKey,
          userinfo: row.userinfo,
          userName: row.userName,
          data: {
            id: course.id,
            name: course.name,
            kcjs: course.kcjs
          }
        })
      })
    })

    selectedCourses.value = list
  }

  function handleTreeCheck(
    _node: QueryTreeNode,
    checkedInfo: { checkedKeys: Array<string | number> }
  ) {
    const keys = checkedInfo.checkedKeys.map((key) => String(key))
    syncSelectedCoursesByKeys(keys)
  }

  function getAllCourseKeys() {
    const keys: string[] = []
    queryRows.value.forEach((row) => {
      row.data.forEach((course) => {
        keys.push(buildSelectionKey(row, course))
      })
    })
    return keys
  }

  function toggleSelectAllCourses() {
    if (!queryRows.value.length) {
      ElMessage.info('请先查询课程')
      return
    }

    const keys = allCoursesSelected.value ? [] : getAllCourseKeys()
    queryTreeRef.value?.setCheckedKeys(keys)
    syncSelectedCoursesByKeys(keys)
  }

  function clearLjxdForm() {
    clearSmartReviseTimer()
    queryForm.userinfo = ''
    clearQueryRows()
  }

  async function loadFavoriteCidList() {
    try {
      const result = await fetchLjxdFavoriteCidList()
      if (result.code !== 1 && result.code !== 0) {
        ElMessage.error(result.msg || '收藏列表加载失败')
        favoriteCidSet.value = new Set()
        return
      }
      favoriteCidSet.value = new Set(normalizeFavoriteCidList(result.data))
    } catch (error) {
      console.error(error)
      favoriteCidSet.value = new Set()
      ElMessage.error('收藏列表加载失败')
    }
  }

  async function loadFenleiOptions() {
    fenleiLoading.value = true
    try {
      const result = await fetchLjxdFenleiList()
      if (result.code !== 1 && result.code !== 0) {
        ElMessage.error(result.msg || '分类列表加载失败')
        fenleiOptions.value = []
        return
      }

      fenleiOptions.value = normalizeFenleiList(result.data as LjxdFenleiItem[])

      const valid =
        selectedFenlei.value === 'all' ||
        selectedFenlei.value === FAVORITE_FENLEI_KEY ||
        fenleiOptions.value.some((x) => x.value === selectedFenlei.value)
      if (!valid) {
        selectedFenlei.value = 'all'
      }
    } finally {
      fenleiLoading.value = false
    }
  }

  async function loadClassListByFenlei(fenleiId: string) {
    const selectedKey = fenleiId || 'all'
    const onlyFavorite = selectedKey === FAVORITE_FENLEI_KEY
    const sourceKey = onlyFavorite ? 'all' : selectedKey
    const cached = classListCache.get(sourceKey)

    if (cached && cached.expiresAt > Date.now()) {
      applyClassOptions(cached.data.slice(), onlyFavorite)
      return
    }

    classLoading.value = true
    try {
      const result = await fetchLjxdClassList(sourceKey === 'all' ? undefined : sourceKey)
      if (result.code !== 1 && result.code !== 0) {
        ElMessage.error(result.msg || '分类商品加载失败')
        classOptions.value = []
        return
      }

      const list = normalizeClassList(result.data)
      classListCache.set(sourceKey, {
        expiresAt: Date.now() + CLASS_LIST_CACHE_TTL_MS,
        data: list
      })
      applyClassOptions(list, onlyFavorite)
    } finally {
      classLoading.value = false
    }
  }

  async function toggleCurrentClassFavorite() {
    const cid = normalizeCid(queryForm.cid)
    if (!cid) {
      ElMessage.warning('请先选择商品')
      return
    }

    favoriteSubmitting.value = true
    const targetFavorite = !favoriteCidSet.value.has(cid)
    try {
      const payload: LjxdFavoriteTogglePayload = { cid, favorite: targetFavorite }
      const result = await fetchLjxdFavoriteToggle(payload)
      if (result.code !== 1 && result.code !== 0) {
        ElMessage.error(result.msg || (targetFavorite ? '收藏失败' : '取消收藏失败'))
        return
      }

      const nextSet = new Set(favoriteCidSet.value)
      if (targetFavorite) nextSet.add(cid)
      else nextSet.delete(cid)

      if (Array.isArray(result.data) || (isRecord(result.data) && Array.isArray(result.data.favorites))) {
        favoriteCidSet.value = new Set(normalizeFavoriteCidList(result.data))
      } else {
        favoriteCidSet.value = nextSet
      }

      classListCache.clear()
      await loadClassListByFenlei(selectedFenlei.value || 'all')
      ElMessage.success(result.msg || (targetFavorite ? '收藏成功' : '取消收藏成功'))
    } finally {
      favoriteSubmitting.value = false
    }
  }

  function handleClassChange() {
    clearQueryRows()
  }

  function buildQueryRow(
    result: LjxdApiResult<unknown>,
    line: string,
    index: number
  ): QueryResultRow {
    const data = extractCourseList(result.data)
    const meta = extractQueryMeta(result.data, line)
    const rowKey = `${Date.now()}_${index}_${Math.random().toString(16).slice(2, 8)}`

    return {
      rowKey,
      userinfo: meta.userinfo,
      userName: meta.userName,
      school: meta.school,
      msg: result.msg || (result.code === 1 ? '查询成功' : '查询失败'),
      code: result.code,
      data
    }
  }

  async function handleQueryCourses() {
    if (isNoCheckClass.value) {
      ElMessage.info('当前商品为无查课模式，可直接提交下单')
      return
    }

    if (!queryForm.cid) {
      ElMessage.warning('请先选择商品')
      return
    }

    const lines = normalizeAccountLines(queryForm.userinfo)
    if (!lines.length) {
      ElMessage.warning('请输入账号信息')
      return
    }

    querying.value = true
    clearQueryRows()
    openQueryingNotice(lines.length)

    try {
      const results = await queryCoursesByBatch(lines, queryForm.cid)
      const rows = results.map((result, index) => buildQueryRow(result, lines[index], index))

      queryRows.value = rows
      await nextTick()
      queryTreeRef.value?.setCheckedKeys([])

      ElMessage.success(`查询完成，共返回 ${rows.reduce((sum, row) => sum + row.data.length, 0)} 门课程`)
    } finally {
      querying.value = false
      closeQueryingNotice()
    }
  }

  async function handleSubmitLjxd() {
    if (!queryForm.cid) {
      ElMessage.warning('请先选择商品')
      return
    }

    const nocheck = isNoCheckClass.value
    const accountLines = normalizeAccountLines(queryForm.userinfo)
    if (nocheck && accountLines.length === 0) {
      ElMessage.warning('请输入账号信息')
      return
    }
    if (!nocheck && !selectedCourses.value.length) {
      ElMessage.warning('请先勾选课程')
      return
    }

    submitting.value = true

    try {
      const noCheckData = accountLines.map((line) => ({
        userinfo: line,
        userName: '',
        data: {
          id: String(selectedClass.value?.noun || selectedClass.value?.cid || queryForm.cid || ''),
          name: String(selectedClass.value?.name || `CID-${queryForm.cid}`),
          kcjs: ''
        }
      }))

      const payload: LjxdSubmitPayload = {
        cid: queryForm.cid,
        userinfo: nocheck ? accountLines.join('\n') : '',
        nochake: nocheck ? '1' : '0',
        score: showScore.value ? String(queryForm.score) : '',
        shichang: showShichang.value ? String(queryForm.shichang) : '',
        xiuxi: showXiuxi.value ? String(queryForm.xiuxi) : '',
        jiaojuan: showJiaojuan.value && queryForm.jiaojuan ? 'true' : '',
        anquan: showAnquan.value && queryForm.anquan ? 'true' : '',
        data: nocheck
          ? noCheckData
          : selectedCourses.value.map((item) => ({
              userinfo: item.userinfo,
              userName: item.userName || '',
              data: {
                id: item.data.id,
                name: item.data.name,
                kcjs: item.data.kcjs
              }
          }))
      }

      const result = await fetchLjxdSubmit(payload)
      if (result.code === 1) {
        ElMessage.success(result.msg || '提交成功')
        clearQueryRows()
        return
      }

      ElMessage.error(result.msg || '提交失败')
    } finally {
      submitting.value = false
    }
  }

  async function handleCopyResults() {
    if (!queryRows.value.length) {
      ElMessage.info('请先查询课程')
      return
    }

    const lines: string[] = []
    queryRows.value.forEach((row, index) => {
      const infoText = [row.userName, row.school, row.userinfo].filter(Boolean).join(' ')
      lines.push(`信息：${infoText}`)
      lines.push('------课程列表------')

      if (row.data.length) {
        row.data.forEach((course, courseIndex) => {
          lines.push(`${courseIndex + 1}. ${course.name} (ID: ${course.id})`)
        })
      } else {
        lines.push('（无课程）')
      }

      lines.push('------课程列表------')
      if (index < queryRows.value.length - 1) lines.push('')
    })

    const text = lines.join('\n')

    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      ElMessage.success('查询结果已复制')
      return
    }

    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success('查询结果已复制')
  }

  watch(
    () => selectedFenlei.value,
    async (value) => {
      clearQueryRows()
      await loadClassListByFenlei(value || 'all')
    }
  )

  watch(
    () => selectedClass.value?.cid,
    () => {
      if (!showScore.value) queryForm.score = 100
      if (!showShichang.value) queryForm.shichang = 25
      if (!showXiuxi.value) queryForm.xiuxi = 10
      if (!showJiaojuan.value) queryForm.jiaojuan = false
      if (!showAnquan.value) queryForm.anquan = false
    }
  )

  watch(
    () => smartRevise.value,
    (enabled) => {
      clearSmartReviseTimer()
      if (enabled) {
        ElMessage.info('已开启智能校准：输入停顿后会自动校准账号信息。')
        scheduleSmartRevise(queryForm.userinfo)
      }
    }
  )

  watch(
    () => aiRevise.value,
    (enabled) => {
      if (!enabled) return
      applyAiReviseToUserinfo(queryForm.userinfo)
    }
  )

  watch(
    () => queryForm.userinfo,
    (value) => {
      applyAiReviseToUserinfo(value)
      scheduleSmartRevise(value)
    }
  )

  onMounted(async () => {
    await loadFavoriteCidList()
    await loadFenleiOptions()
    await loadClassListByFenlei(selectedFenlei.value || 'all')
  })
</script>

<style scoped lang="scss">
  .order-add-page {
    --paper-bg-start: color-mix(in srgb, var(--el-color-primary-light-9) 52%, var(--el-bg-color-page));
    --paper-bg-mid: var(--el-bg-color-page);
    --paper-bg-end: color-mix(in srgb, var(--el-bg-color-page) 86%, var(--el-fill-color));
    --panel-bg: var(--el-bg-color);
    --panel-head-start: var(--el-bg-color);
    --panel-head-end: var(--el-bg-color);
    --panel-border: var(--el-border-color);
    --ink: var(--el-text-color-primary);
    --sub-ink: var(--el-text-color-secondary);
    --tag-bg: color-mix(in srgb, var(--el-color-primary-light-9) 80%, var(--el-bg-color-overlay));
    --brand: var(--el-color-primary);
    --warn: var(--el-color-warning);
    --line: var(--el-border-color-lighter);
    --chip-border: color-mix(in srgb, var(--el-color-primary-light-3) 68%, var(--el-border-color));
    --chip-bg: transparent;
    --chip-ink: var(--el-text-color-primary);
    --chip-shadow: none;
    --chip-hover-border: color-mix(in srgb, var(--el-color-primary) 62%, var(--el-border-color));
    --chip-hover-bg: color-mix(in srgb, var(--el-color-primary-light-9) 52%, transparent);
    --chip-hover-ink: var(--el-text-color-primary);
    --chip-active-border: var(--el-color-primary);
    --chip-active-start: color-mix(in srgb, var(--el-color-primary-light-9) 70%, transparent);
    --chip-active-end: color-mix(in srgb, var(--el-color-primary-light-8) 62%, transparent);
    --chip-active-ink: var(--el-text-color-primary);
    --chip-active-shadow: none;
    --inline-border: var(--el-border-color);
    --inline-bg: var(--el-fill-color-light);
    --inline-ink: var(--el-text-color-regular);
    --desc-border: var(--el-color-warning-light-5);
    --desc-bg: color-mix(in srgb, var(--el-color-warning-light-9) 72%, var(--el-bg-color-overlay));
    --desc-ink: var(--el-text-color-regular);
    --detail-border: var(--el-border-color-light);
    --detail-bg-start: var(--el-fill-color-extra-light);
    --detail-bg-end: color-mix(in srgb, var(--el-color-primary-light-9) 45%, var(--el-fill-color-extra-light));
    --detail-card-border: var(--el-border-color-light);
    --detail-card-bg: var(--el-bg-color);
    --detail-accent-border: var(--el-color-primary-light-5);
    --detail-accent-bg: color-mix(in srgb, var(--el-color-primary-light-9) 72%, var(--el-bg-color-overlay));
    --detail-label-ink: var(--el-text-color-secondary);
    --detail-value-ink: var(--el-text-color-primary);
    --account-extra-ink: var(--el-text-color-regular);
    --account-extra-split: var(--el-border-color);
    --result-switch-ink: var(--el-text-color-regular);
    --result-switch-bg: var(--el-fill-color-light);
    --result-switch-border: var(--el-border-color);
    --query-tree-border: var(--el-border-color);
    --query-tree-bg: var(--el-bg-color);
    --query-tree-hover-bg: var(--el-fill-color-light);
    --tree-account-ink: var(--el-text-color-primary);
    --tree-student-ink: var(--el-color-primary);
    --tree-student-bg: color-mix(in srgb, var(--el-color-primary-light-9) 70%, var(--el-bg-color));
    --tree-student-border: var(--el-color-primary-light-5);
    --tree-school-ink: var(--el-text-color-secondary);
    --tree-count-ink: var(--el-text-color-secondary);
    --tree-course-ink: var(--el-text-color-regular);
    --tree-course-id-ink: var(--el-text-color-secondary);
    background: transparent;
    padding: 0 0 24px;
  }

  :global(html.dark) .order-add-page {
    --chip-border: color-mix(in srgb, var(--el-color-primary-light-3) 78%, var(--el-border-color));
    --chip-bg: transparent;
    --chip-ink: var(--el-color-white);
    --chip-shadow: none;
    --chip-hover-border: color-mix(in srgb, var(--el-color-primary-light-3) 88%, var(--el-border-color));
    --chip-hover-bg: color-mix(in srgb, var(--el-color-primary) 20%, transparent);
    --chip-hover-ink: var(--el-color-white);
    --chip-active-start: color-mix(in srgb, var(--el-color-primary) 38%, #0f172a);
    --chip-active-end: color-mix(in srgb, var(--el-color-primary) 32%, #0f172a);
    --chip-active-ink: var(--el-color-white);
    --chip-active-shadow: none;
  }

  .surface-card {
    border: 1px solid var(--panel-border);
    border-radius: 10px;
    background: var(--panel-bg);
    box-shadow: none;
    overflow: hidden;
  }

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
    padding: 14px 18px;
    border-bottom: 1px solid var(--line);
    background: linear-gradient(180deg, var(--panel-head-start) 0%, var(--panel-head-end) 100%);
  }

  .panel-title {
    margin: 0;
    color: var(--ink);
    font-size: 16px;
    font-weight: 700;
    letter-spacing: 0.2px;
  }

  .detail-switch {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    color: var(--sub-ink);
    font-size: 13px;
  }

  .panel-body {
    padding: 16px 18px 20px;
  }

  .section-block {
    margin-bottom: 16px;
  }

  .section-block:last-child {
    margin-bottom: 0;
  }

  .section-tag {
    display: inline-block;
    margin-bottom: 10px;
    padding: 5px 10px;
    border-radius: 4px;
    background: var(--tag-bg);
    color: var(--brand);
    font-size: 12px;
    font-weight: 700;
  }

  .fenlei-chips {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
  }

  .chip-btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    position: relative;
    border: 1px solid var(--chip-border);
    background: var(--chip-bg);
    color: var(--chip-ink);
    border-radius: 6px;
    min-height: 30px;
    padding: 0 11px;
    line-height: 1.1;
    font-size: 12px;
    font-weight: 400;
    letter-spacing: 0.1px;
    cursor: pointer;
    box-shadow: var(--chip-shadow);
    transition:
      border-color 0.2s ease,
      color 0.2s ease,
      background 0.2s ease,
      box-shadow 0.2s ease,
      transform 0.2s ease;
    overflow: visible;
  }

  .chip-label {
    line-height: 1.2;
  }

  .chip-corner-text {
    position: absolute;
    right: -4px;
    top: -6px;
    max-width: 170px;
    padding: 0 6px;
    border-radius: 999px;
    background: linear-gradient(
      180deg,
      var(--el-color-danger-light-3) 0%,
      var(--el-color-danger) 100%
    );
    color: var(--el-color-white);
    font-size: 10px;
    font-weight: 700;
    line-height: 1.3;
    white-space: nowrap;
    text-overflow: ellipsis;
    overflow: hidden;
    border: 1px solid var(--el-color-danger-dark-2);
    box-shadow: 0 2px 6px color-mix(in srgb, var(--el-color-danger) 36%, transparent);
  }

  .chip-btn:hover {
    border-color: var(--chip-hover-border);
    background: var(--chip-hover-bg);
    color: var(--chip-hover-ink);
    transform: translateY(0);
  }

  .chip-btn.active {
    color: var(--chip-active-ink);
    border-color: var(--chip-active-border);
    background: linear-gradient(180deg, var(--chip-active-start) 0%, var(--chip-active-end) 100%);
    box-shadow: var(--chip-active-shadow);
  }

  .chip-btn:focus-visible {
    outline: 2px solid color-mix(in srgb, var(--el-color-primary) 72%, white);
    outline-offset: 2px;
  }

  .chip-btn.active .chip-corner-text {
    border-color: var(--el-color-danger-light-5);
    background: linear-gradient(
      180deg,
      var(--el-color-danger-light-3) 0%,
      var(--el-color-danger) 100%
    );
    color: var(--el-color-white);
  }

  .hint-text {
    margin: 8px 0 0;
    font-size: 12px;
    color: var(--sub-ink);
  }

  .hint-text.warning {
    color: var(--warn);
  }

  .class-select :deep(.el-select__wrapper) {
    min-height: 36px;
    font-size: 13px;
  }

  .class-select-row {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .class-select-row .class-select {
    flex: 1;
    min-width: 0;
  }

  .favorite-toggle-btn {
    min-width: 64px;
    min-height: 36px;
    padding: 0 8px;
    gap: 4px;
    white-space: nowrap;
  }

  .favorite-toggle-btn :deep(span) {
    display: inline-flex;
    align-items: center;
  }

  .favorite-toggle-btn.active {
    color: var(--el-color-warning);
    border-color: var(--el-color-warning-light-5);
    background: color-mix(in srgb, var(--el-color-warning-light-9) 78%, transparent);
  }

  .favorite-star {
    font-size: 14px;
    line-height: 1;
  }

  .class-option-row {
    display: block;
    min-width: 0;
    width: 100%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .class-option-name {
    display: inline;
  }

  .class-option-price {
    display: inline;
    margin-left: 2px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .inline-fields {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
  }

  .inline-field {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    border: 1px solid var(--inline-border);
    border-radius: 8px;
    background: var(--inline-bg);
  }

  .field-label {
    font-size: 13px;
    color: var(--inline-ink);
  }

  .desc-box {
    border: 1px solid var(--desc-border);
    border-radius: 8px;
    background: var(--desc-bg);
    color: var(--desc-ink);
    min-height: 86px;
    max-height: 220px;
    overflow: auto;
    padding: 10px 12px;
    line-height: 1.65;
    word-break: break-word;
  }

  .detail-box {
    border: 1px solid var(--detail-border);
    border-radius: 10px;
    padding: 12px;
    background: linear-gradient(180deg, var(--detail-bg-start) 0%, var(--detail-bg-end) 100%);
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
    gap: 10px;
  }

  .detail-card {
    border: 1px solid var(--detail-card-border);
    border-radius: 8px;
    background: var(--detail-card-bg);
    padding: 10px 12px;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .detail-card.wide {
    grid-column: 1 / -1;
  }

  .detail-card.accent {
    border-color: var(--detail-accent-border);
    background: var(--detail-accent-bg);
  }

  .detail-label {
    font-size: 12px;
    color: var(--detail-label-ink);
  }

  .detail-value {
    color: var(--detail-value-ink);
    font-size: 14px;
    line-height: 1.4;
    word-break: break-word;
  }

  .account-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
  }

  .account-extra {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    color: var(--account-extra-ink);
    font-size: 12px;
  }

  .account-extra .split {
    color: var(--account-extra-split);
  }

  .action-row {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }

  .action-row :deep(.el-button) {
    min-height: 34px;
    padding: 0 14px;
    font-size: 12px;
    border-radius: 7px;
  }

  .section-block :deep(.el-radio-button__inner) {
    padding: 7px 10px;
    font-size: 12px;
  }

  .result-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .result-actions :deep(.el-button) {
    min-height: 30px;
    padding: 0 10px;
    font-size: 12px;
    border-radius: 6px;
  }

  .result-id-switch {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: var(--result-switch-ink);
  }

  .query-tree {
    border: 1px solid var(--query-tree-border);
    border-radius: 10px;
    padding: 8px 10px;
    background: var(--query-tree-bg);
  }

  .query-tree :deep(.el-tree-node__content) {
    min-height: 34px;
    border-radius: 6px;
    margin: 2px 0;
  }

  .query-tree :deep(.el-tree-node__content:hover) {
    background: var(--query-tree-hover-bg);
  }

  .tree-node {
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .tree-node-account {
    color: var(--tree-account-ink);
    font-weight: 600;
  }

  .tree-account-name {
    max-width: 420px;
    word-break: break-all;
  }

  .tree-student-name {
    color: var(--tree-student-ink);
    background: var(--tree-student-bg);
    border: 1px solid var(--tree-student-border);
    border-radius: 4px;
    padding: 1px 6px;
    font-size: 12px;
    font-weight: 700;
    line-height: 1.4;
  }

  .tree-account-school {
    color: var(--tree-school-ink);
    font-size: 12px;
    font-weight: 500;
  }

  .tree-count {
    color: var(--tree-count-ink);
    font-size: 12px;
    font-weight: 500;
  }

  .tree-node-course {
    color: var(--tree-course-ink);
    font-weight: 500;
  }

  .tree-course-name {
    word-break: break-word;
  }

  .tree-course-id {
    font-size: 12px;
    color: var(--tree-course-id-ink);
    font-weight: 500;
  }

  @media (max-width: 768px) {
    .panel-head {
      padding: 12px;
    }

    .panel-body {
      padding: 12px;
    }

    .action-row :deep(.el-button) {
      flex: 1;
      min-width: 98px;
    }

    .class-select-row {
      gap: 6px;
    }

    .favorite-toggle-btn {
      min-width: 60px;
      min-height: 32px;
      font-size: 12px;
      padding: 0 6px;
    }

    .class-option-row {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .class-option-name {
      display: block;
      flex: 1;
      min-width: 0;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .class-option-price {
      display: inline-flex;
      flex-shrink: 0;
      margin-left: 0;
      white-space: nowrap;
    }

    .result-id-switch {
      gap: 4px;
    }

    .tree-account-name {
      max-width: 100%;
    }
  }
</style>



