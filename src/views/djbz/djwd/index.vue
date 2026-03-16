<template>
  <div :class="['djwd-page', { 'is-dark': isDark }]">
    <div class="layout-grid">
      <ElCard shadow="never" class="panel left-panel" v-loading="loadingList">
        <template #header>
          <div class="panel-header">
            <span class="panel-title">文档目录</span>
            <ElButton :icon="RefreshRight" text @click="handleRefresh">刷新</ElButton>
          </div>
        </template>

        <ElInput
          v-model.trim="keyword"
          clearable
          placeholder="搜索标题 / act / 参数名"
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <ElIcon><Search /></ElIcon>
          </template>
          <template #append>
            <ElButton @click="handleSearch">搜索</ElButton>
          </template>
        </ElInput>

        <ElRadioGroup v-model="activeCategory" class="category-group" size="small" @change="handleCategoryChange">
          <ElRadioButton v-for="item in categoryOptions" :key="item.code" :label="item.code">
            {{ item.name }}
            <span class="count-text">({{ item.count }})</span>
          </ElRadioButton>
        </ElRadioGroup>

        <div v-if="!docList.length" class="empty-wrap">
          <ElEmpty description="暂无对接文档" :image-size="78" />
        </div>

        <ElScrollbar v-else max-height="560px" class="doc-list-scroll">
          <div
            v-for="item in docList"
            :key="item.code"
            class="doc-list-item"
            :class="{ active: item.code === activeDocCode }"
            @click="handleSelectDoc(item.code)"
          >
            <div class="doc-title-row">
              <span class="doc-title">{{ item.title }}</span>
              <ElTag size="small" :type="item.method === 'GET' ? 'success' : 'warning'">{{ item.method }}</ElTag>
            </div>
            <div class="doc-subtext">act={{ item.act }}</div>
            <div class="doc-subtext">{{ item.description }}</div>
          </div>
        </ElScrollbar>
      </ElCard>

      <div class="right-panel">
        <ElCard shadow="never" class="panel" v-loading="loadingDetail">
          <template #header>
            <div class="panel-header panel-header-wrap">
              <div class="doc-main-title-wrap">
                <span class="panel-title">{{ currentDoc?.title || '对接文档' }}</span>
                <ElTag size="small" :type="statusTagType">{{ statusText }}</ElTag>
              </div>
              <div class="toolbar-actions">
                <ElButton :icon="Link" @click="copyDocLink">复制链接</ElButton>
                <ElButton :icon="DocumentCopy" @click="copyApiUrl">复制接口</ElButton>
                <ElButton :icon="Download" :loading="downloading" @click="downloadCurrentDoc">下载文档</ElButton>
                <ElButton :icon="InfoFilled" @click="showDescription = true">查看说明</ElButton>
              </div>
            </div>
          </template>

          <div v-if="!currentDoc" class="empty-wrap">
            <ElEmpty description="请选择左侧文档" :image-size="86" />
          </div>

          <template v-else>
            <div class="anchor-actions">
              <ElButton
                v-for="item in anchors"
                :key="item.key"
                text
                :type="activeAnchor === item.key ? 'primary' : 'default'"
                @click="jumpToAnchor(item.key)"
              >
                {{ item.label }}
              </ElButton>
            </div>

            <div id="djwd-anchor-overview" class="section-block">
              <div class="section-title">接口概览</div>
              <ElDescriptions :column="2" border>
                <ElDescriptionsItem label="请求方式">{{ currentDoc.method }}</ElDescriptionsItem>
                <ElDescriptionsItem label="默认接口">{{ buildDefaultUrl(currentDoc.act) }}</ElDescriptionsItem>
                <ElDescriptionsItem label="分类">{{ currentDoc.categoryName }}</ElDescriptionsItem>
                <ElDescriptionsItem label="状态">{{ statusText }}</ElDescriptionsItem>
                <ElDescriptionsItem :span="2" label="说明">{{ currentDoc.description }}</ElDescriptionsItem>
              </ElDescriptions>
            </div>

            <div id="djwd-anchor-params" class="section-block">
              <div class="section-title">参数说明</div>
              <ElTable :data="currentDoc.params" border>
                <ElTableColumn prop="name" label="参数名" width="180" />
                <ElTableColumn label="必填" width="90" align="center">
                  <template #default="{ row }">
                    <ElTag :type="row.required ? 'danger' : 'info'" effect="light">
                      {{ row.required ? '是' : '否' }}
                    </ElTag>
                  </template>
                </ElTableColumn>
                <ElTableColumn prop="defaultValue" label="默认值" min-width="160" />
                <ElTableColumn prop="description" label="说明" min-width="280" />
              </ElTable>
            </div>

            <div id="djwd-anchor-sample" class="section-block">
              <div class="section-title">旧版代码片段</div>
              <div class="code-block"><pre>{{ currentDoc.sampleCode }}</pre></div>
              <div class="inline-actions">
                <ElButton @click="copySampleCode">复制代码</ElButton>
              </div>
            </div>

            <div id="djwd-anchor-tester" class="section-block">
              <div class="section-title">请求测试器</div>
              <ElAlert
                title="测试器将直接请求目标 URL；若跨域或证书异常，浏览器会阻止请求。"
                type="warning"
                :closable="false"
                class="tester-alert"
              />

              <ElForm label-width="90px">
                <ElFormItem label="请求方式">
                  <ElSelect v-model="tester.method" class="w-160">
                    <ElOption label="POST" value="POST" />
                    <ElOption label="GET" value="GET" />
                  </ElSelect>
                </ElFormItem>
                <ElFormItem label="请求地址">
                  <ElInput v-model="tester.url" placeholder="https://example.com/api.php?act=add" />
                </ElFormItem>
                <ElFormItem label="请求参数">
                  <div class="param-box">
                    <div v-for="(item, index) in tester.params" :key="index" class="param-row">
                      <ElInput v-model="item.key" placeholder="key" class="w-220" />
                      <ElInput v-model="item.value" placeholder="value" />
                      <ElButton text type="danger" @click="removeParam(index)">删除</ElButton>
                    </div>
                    <ElButton text type="primary" @click="addParam">+ 新增参数</ElButton>
                  </div>
                </ElFormItem>
              </ElForm>

              <div class="inline-actions">
                <ElButton @click="fillTesterFromCurrentDoc">填充当前文档参数</ElButton>
                <ElButton type="primary" :loading="testing" :icon="Position" @click="sendRequest">
                  发送请求
                </ElButton>
              </div>
              <div class="response-block"><pre>{{ responseText }}</pre></div>
            </div>
          </template>
        </ElCard>
      </div>
    </div>

    <ElDialog v-model="showDescription" title="文档说明" width="560px">
      <div class="desc-content">{{ currentDoc?.description || '暂无说明' }}</div>
      <template #footer>
        <ElButton @click="showDescription = false">关闭</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { storeToRefs } from 'pinia'
  import { DocumentCopy, Download, InfoFilled, Link, Position, RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import { useSettingStore } from '@/store/modules/setting'
  import {
    exportDjwdDoc,
    fetchDjwdCategories,
    fetchDjwdDocDetail,
    fetchDjwdDocList,
    type DjwdCategoryItem,
    type DjwdDocItem
  } from '@/api/djbz/djwdapi'

  defineOptions({ name: 'DjbzDjwd' })

  type TesterMethod = 'POST' | 'GET'

  const WAITING_TEXT = '等待请求...'
  const { isDark } = storeToRefs(useSettingStore())

  const route = useRoute()
  const router = useRouter()

  const loadingList = ref(false)
  const loadingDetail = ref(false)
  const testing = ref(false)
  const downloading = ref(false)
  const showDescription = ref(false)

  const keyword = ref('')
  const activeCategory = ref('all')
  const categories = ref<DjwdCategoryItem[]>([])
  const docList = ref<DjwdDocItem[]>([])
  const activeDocCode = ref('')
  const currentDoc = ref<DjwdDocItem | null>(null)

  const activeAnchor = ref('overview')
  const responseText = ref(WAITING_TEXT)

  const anchors = [
    { key: 'overview', label: '接口概览' },
    { key: 'params', label: '参数说明' },
    { key: 'sample', label: '代码片段' },
    { key: 'tester', label: '请求测试' }
  ]

  const tester = reactive({
    method: 'POST' as TesterMethod,
    url: '',
    params: [] as Array<{ key: string; value: string }>
  })

  const categoryOptions = computed(() => {
    const total = categories.value.reduce((sum, item) => sum + item.count, 0)
    return [{ code: 'all', name: '全部', count: total }, ...categories.value]
  })

  const statusText = computed(() => {
    const status = String(currentDoc.value?.status || 'ready').toLowerCase()
    if (status === 'draft') return '草稿'
    if (status === 'deprecated') return '已废弃'
    return '可联调'
  })

  const statusTagType = computed(() => {
    const status = String(currentDoc.value?.status || 'ready').toLowerCase()
    if (status === 'draft') return 'info'
    if (status === 'deprecated') return 'danger'
    return 'success'
  })

  const baseOrigin = window.location.origin

  onMounted(async () => {
    await initializePage()
  })

  watch(
    () => String(route.query.doc || ''),
    async (code) => {
      const docCode = code.trim()
      if (!docCode || docCode === activeDocCode.value) return
      if (!docList.value.some((item) => item.code === docCode)) return
      await loadDocDetail(docCode)
    }
  )

  async function initializePage() {
    loadingList.value = true
    try {
      categories.value = await fetchDjwdCategories()
      await loadDocList(resolveRouteDocCode())
    } catch (error: unknown) {
      docList.value = []
      currentDoc.value = null
      ElMessage.error(resolveErrorMessage(error, '加载对接文档失败'))
    } finally {
      loadingList.value = false
    }
  }

  async function handleRefresh() {
    await initializePage()
    ElMessage.success('文档已刷新')
  }

  async function handleSearch() {
    await loadDocList(resolveRouteDocCode())
  }

  async function handleCategoryChange() {
    await loadDocList(resolveRouteDocCode())
  }

  async function handleSelectDoc(code: string) {
    await loadDocDetail(code)
  }

  async function loadDocList(preferredCode = '') {
    loadingList.value = true
    try {
      const list = await fetchDjwdDocList({
        category: activeCategory.value === 'all' ? '' : activeCategory.value,
        keyword: keyword.value.trim()
      })
      docList.value = list

      if (!list.length) {
        activeDocCode.value = ''
        currentDoc.value = null
        responseText.value = WAITING_TEXT
        return
      }

      const nextCode = pickDocCode(list, preferredCode, activeDocCode.value)
      await loadDocDetail(nextCode)
    } catch (error: unknown) {
      docList.value = []
      currentDoc.value = null
      ElMessage.error(resolveErrorMessage(error, '查询文档失败'))
    } finally {
      loadingList.value = false
    }
  }

  async function loadDocDetail(code: string) {
    if (!code) return
    loadingDetail.value = true
    try {
      const detail = await fetchDjwdDocDetail(code)
      currentDoc.value = detail
      activeDocCode.value = detail.code
      activeAnchor.value = 'overview'
      resetTesterFromDoc(detail)
      syncRouteDocCode(detail.code)
    } catch (error: unknown) {
      currentDoc.value = null
      ElMessage.error(resolveErrorMessage(error, '加载文档详情失败'))
    } finally {
      loadingDetail.value = false
    }
  }

  function resolveRouteDocCode() {
    return String(route.query.doc || '').trim()
  }

  function syncRouteDocCode(code: string) {
    const current = resolveRouteDocCode()
    if (current === code) return
    router.replace({
      path: route.path,
      query: {
        ...route.query,
        doc: code || undefined
      }
    })
  }

  function pickDocCode(list: DjwdDocItem[], preferredCode: string, previousCode: string) {
    if (preferredCode && list.some((item) => item.code === preferredCode)) {
      return preferredCode
    }
    if (previousCode && list.some((item) => item.code === previousCode)) {
      return previousCode
    }
    return list[0].code
  }

  function jumpToAnchor(anchorKey: string) {
    activeAnchor.value = anchorKey
    const target = document.getElementById(`djwd-anchor-${anchorKey}`)
    if (!target) return
    target.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }

  function buildDefaultUrl(act: string) {
    return `${baseOrigin}/api.php?act=${act}`
  }

  function fillTesterFromCurrentDoc() {
    if (!currentDoc.value) {
      ElMessage.warning('请先选择文档')
      return
    }
    resetTesterFromDoc(currentDoc.value)
  }

  function resetTesterFromDoc(doc: DjwdDocItem) {
    tester.method = doc.method
    tester.url = buildDefaultUrl(doc.act)
    tester.params = doc.params.map((item) => ({ key: item.name, value: item.defaultValue || '' }))
    responseText.value = WAITING_TEXT
  }

  function addParam() {
    tester.params.push({ key: '', value: '' })
  }

  function removeParam(index: number) {
    tester.params.splice(index, 1)
  }

  function buildParamsRecord() {
    const result: Record<string, string> = {}
    tester.params.forEach((item) => {
      const key = String(item.key || '').trim()
      if (!key) return
      result[key] = String(item.value || '')
    })
    return result
  }

  function buildRequest() {
    const baseUrl = tester.url.trim()
    const params = buildParamsRecord()
    const usp = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => usp.append(key, value))

    if (tester.method === 'GET') {
      const queryString = usp.toString()
      const fullUrl = queryString ? `${baseUrl}${baseUrl.includes('?') ? '&' : '?'}${queryString}` : baseUrl
      return { url: fullUrl, options: { method: 'GET' as const } }
    }

    return {
      url: baseUrl,
      options: {
        method: 'POST' as const,
        headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
        body: usp.toString()
      }
    }
  }

  async function sendRequest() {
    if (!tester.url.trim()) {
      ElMessage.warning('请先填写请求地址')
      return
    }

    const { url, options } = buildRequest()
    const startAt = performance.now()
    testing.value = true
    responseText.value = `请求中...\n${options.method} ${url}`

    try {
      const res = await fetch(url, options)
      const text = await res.text()
      const elapsed = Math.round(performance.now() - startAt)
      responseText.value =
        `HTTP ${res.status} ${res.statusText}\n` +
        `耗时: ${elapsed} ms\n` +
        `请求: ${options.method} ${url}\n` +
        '----------------------------------------\n' +
        `${prettyText(text)}`
    } catch (error: unknown) {
      const elapsed = Math.round(performance.now() - startAt)
      responseText.value =
        `请求失败（${elapsed} ms）\n` +
        '可能原因：目标站点未开启 CORS、网络不可达或证书异常。\n\n' +
        String(error || '')
      ElMessage.error('请求失败')
    } finally {
      testing.value = false
    }
  }

  function prettyText(text: string) {
    try {
      return JSON.stringify(JSON.parse(text), null, 2)
    } catch {
      return text
    }
  }

  async function copyDocLink() {
    if (!activeDocCode.value) {
      ElMessage.warning('请选择文档')
      return
    }
    const link = `${window.location.origin}/#/djbz/djwd?doc=${encodeURIComponent(activeDocCode.value)}`
    await copyText(link, '文档链接已复制')
  }

  async function copyApiUrl() {
    if (!currentDoc.value) {
      ElMessage.warning('请选择文档')
      return
    }
    await copyText(buildDefaultUrl(currentDoc.value.act), '接口地址已复制')
  }

  async function copySampleCode() {
    if (!currentDoc.value?.sampleCode) {
      ElMessage.warning('暂无可复制代码')
      return
    }
    await copyText(currentDoc.value.sampleCode, '代码已复制')
  }

  async function copyText(text: string, successMessage: string) {
    const value = String(text || '').trim()
    if (!value) {
      ElMessage.warning('没有可复制内容')
      return
    }

    try {
      await navigator.clipboard.writeText(value)
      ElMessage.success(successMessage)
    } catch {
      const input = document.createElement('textarea')
      input.value = value
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
      ElMessage.success(successMessage)
    }
  }

  async function downloadCurrentDoc() {
    if (!currentDoc.value) {
      ElMessage.warning('请选择文档')
      return
    }

    downloading.value = true
    try {
      const result = await exportDjwdDoc(currentDoc.value.code)
      if (!result.content.trim()) {
        ElMessage.warning('文档内容为空，无法导出')
        return
      }

      const blob = new Blob([result.content], { type: 'text/markdown;charset=utf-8' })
      const link = document.createElement('a')
      link.href = URL.createObjectURL(blob)
      link.download = result.fileName || `djwd-${currentDoc.value.code}.md`
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      URL.revokeObjectURL(link.href)
      ElMessage.success('文档已下载')
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '下载文档失败'))
    } finally {
      downloading.value = false
    }
  }

  function resolveErrorMessage(error: unknown, fallback: string) {
    if (error instanceof Error && error.message) {
      return error.message
    }
    return fallback
  }
</script>

<style scoped lang="scss">
  .djwd-page {
    --panel-border: var(--el-border-color-light);
    --list-bg: var(--el-bg-color-overlay);
    --list-hover-bg: var(--el-fill-color-light);
    --list-active-bg: var(--el-color-primary-light-9);
    --list-active-border: var(--el-color-primary);
    --code-border: var(--el-border-color-light);
    --code-bg: var(--el-fill-color-lighter);
    --code-ink: var(--el-text-color-primary);
    --resp-border: var(--el-border-color-light);
    --resp-bg: #111827;
    --resp-ink: #d1e0ff;
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 8px;
  }

  .djwd-page.is-dark {
    --panel-border: var(--el-border-color);
    --list-bg: var(--el-bg-color-overlay);
    --list-hover-bg: var(--el-fill-color);
    --list-active-bg: color-mix(in srgb, var(--el-color-primary) 18%, var(--el-bg-color-overlay));
    --list-active-border: var(--el-color-primary-light-3);
    --code-border: var(--el-border-color);
    --code-bg: #121b2a;
    --code-ink: #dbe6ff;
    --resp-border: var(--el-border-color);
    --resp-bg: #0f172a;
    --resp-ink: #d1e0ff;
  }

  .layout-grid {
    display: grid;
    grid-template-columns: 360px minmax(0, 1fr);
    gap: 12px;
    align-items: start;
  }

  .panel {
    border: 1px solid var(--panel-border);
  }

  .left-panel {
    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding-top: 12px;
    }
  }

  .right-panel {
    min-width: 0;
  }

  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .panel-header-wrap {
    flex-wrap: wrap;
  }

  .panel-title {
    color: var(--el-text-color-primary);
    font-size: 16px;
    font-weight: 600;
  }

  .doc-main-title-wrap {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .toolbar-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .search-input {
    width: 100%;
  }

  .category-group {
    width: 100%;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .count-text {
    color: var(--el-text-color-secondary);
    margin-left: 2px;
  }

  .doc-list-scroll {
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    background: var(--list-bg);
  }

  .doc-list-item {
    border-bottom: 1px solid var(--el-border-color-lighter);
    padding: 10px 12px;
    cursor: pointer;
    transition: all 0.18s ease;
  }

  .doc-list-item:last-child {
    border-bottom: none;
  }

  .doc-list-item:hover {
    background: var(--list-hover-bg);
  }

  .doc-list-item.active {
    background: var(--list-active-bg);
    border-left: 3px solid var(--list-active-border);
    padding-left: 9px;
  }

  .doc-title-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .doc-title {
    color: var(--el-text-color-primary);
    font-size: 14px;
    font-weight: 600;
  }

  .doc-subtext {
    margin-top: 4px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.4;
    word-break: break-all;
  }

  .anchor-actions {
    margin-bottom: 10px;
    display: flex;
    align-items: center;
    gap: 4px;
    flex-wrap: wrap;
  }

  .section-block {
    margin-top: 12px;
    scroll-margin-top: 76px;
  }

  .section-title {
    margin-bottom: 8px;
    color: var(--el-text-color-primary);
    font-size: 14px;
    font-weight: 600;
  }

  .code-block {
    border: 1px solid var(--code-border);
    border-radius: 8px;
    background: var(--code-bg);
    color: var(--code-ink);
    max-height: 260px;
    overflow: auto;
    padding: 10px 12px;
    font-size: 12px;
    line-height: 1.6;
  }

  .code-block pre {
    margin: 0;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .tester-alert {
    margin-bottom: 10px;
  }

  .param-box {
    width: 100%;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .param-row {
    display: grid;
    grid-template-columns: 220px 1fr auto;
    align-items: center;
    gap: 8px;
  }

  .inline-actions {
    margin-top: 10px;
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  .response-block {
    margin-top: 12px;
    border: 1px solid var(--resp-border);
    border-radius: 8px;
    background: var(--resp-bg);
    color: var(--resp-ink);
    padding: 10px 12px;
    max-height: 320px;
    overflow: auto;
    font-size: 12px;
    line-height: 1.6;
  }

  .response-block pre {
    margin: 0;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .empty-wrap {
    padding: 24px 10px;
  }

  .desc-content {
    color: var(--el-text-color-regular);
    line-height: 1.8;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .w-160 {
    width: 160px;
  }

  .w-220 {
    width: 220px;
  }

  @media (max-width: 1200px) {
    .layout-grid {
      grid-template-columns: 1fr;
    }

    .doc-list-scroll {
      max-height: 320px;
    }
  }

  @media (max-width: 768px) {
    .param-row {
      grid-template-columns: 1fr;
    }

    .w-160,
    .w-220 {
      width: 100%;
    }
  }
</style>

