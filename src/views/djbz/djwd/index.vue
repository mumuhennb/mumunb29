<template>
  <div :class="['dock-doc-page', { 'is-dark': isDark }]">
    <ElAlert type="warning" :closable="false" class="top-alert">
      <template #title>
        <span class="alert-text">
          以下所有接口都请在请求头中添加
          <code>Content-Type: application/x-www-form-urlencoded</code>
          参数
        </span>
      </template>
    </ElAlert>

    <ElSkeleton v-if="loading" animated :rows="8" />

    <ElCollapse v-else v-model="activeCode" accordion class="doc-collapse">
      <ElCollapseItem v-for="doc in docs" :key="doc.code" :name="doc.code" class="doc-item">
        <template #title>
          <div class="doc-title-row">
            <span class="doc-title">{{ doc.title }}</span>
            <ElTag size="small" :type="doc.method === 'GET' ? 'success' : 'warning'" effect="light">
              {{ doc.method }}
            </ElTag>
          </div>
        </template>

        <div class="doc-body">
          <ElAlert
            v-if="doc.warning"
            type="warning"
            :closable="false"
            :title="doc.warning"
            class="inline-alert"
          />

          <div class="api-url-wrap">
            <div class="method-chip">{{ doc.method }}</div>
            <ElInput :model-value="buildDocUrl(doc.act)" readonly />
            <ElButton type="primary" :icon="CopyDocument" @click="copyDocUrl(doc)"
              >点击复制</ElButton
            >
          </div>

          <ElTable :data="doc.params" border class="params-table">
            <ElTableColumn prop="name" label="参数名称" :min-width="isMobile ? 100 : 180" />
            <ElTableColumn prop="description" label="参数解释" :min-width="isMobile ? 160 : 360" />
            <ElTableColumn label="是否必传" :width="isMobile ? 96 : 120" align="center">
              <template #default="{ row }">
                <span :class="row.required ? 'required-text' : 'optional-text'">
                  {{ row.required ? '必传' : '非必传' }}
                </span>
              </template>
            </ElTableColumn>
          </ElTable>
        </div>
      </ElCollapseItem>
    </ElCollapse>
  </div>
</template>

<script setup lang="ts">
  import { useWindowSize } from '@vueuse/core'
  import { storeToRefs } from 'pinia'
  import { CopyDocument } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import { useSettingStore } from '@/store/modules/setting'
  import { fetchDjwdDocList, type DjwdDocItem, type DjwdParamItem } from '@/api/djbz/djwdapi'

  defineOptions({ name: 'DjbzDjwd' })

  interface DocViewItem {
    code: string
    title: string
    act: string
    method: 'POST' | 'GET'
    warning: string
    params: DjwdParamItem[]
  }

  interface DocPresetItem extends Omit<DocViewItem, 'warning'> {
    warning?: string
  }

  const { isDark } = storeToRefs(useSettingStore())
  const route = useRoute()
  const router = useRouter()
  const { width } = useWindowSize()

  const loading = ref(false)
  const activeCode = ref('')
  const docs = ref<DocViewItem[]>([])
  const isMobile = computed(() => width.value <= 768)

  const DOC_ORDER = ['get', 'add', 'chadan', 'budan', 'stop', 'gaimi'] as const

  const DOC_PRESET: Record<string, DocPresetItem> = {
    get: {
      code: 'get',
      title: '查课接口',
      act: 'get',
      method: 'POST',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        { name: 'platform', required: true, description: '项目 ID', defaultValue: '' },
        { name: 'user', required: true, description: '下单账号', defaultValue: '' },
        { name: 'pass', required: true, description: '下单密码', defaultValue: '' },
        { name: 'school', required: true, description: '用户学校', defaultValue: '' }
      ]
    },
    add: {
      code: 'add',
      title: '下单接口',
      act: 'add',
      method: 'POST',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        { name: 'platform', required: true, description: '项目 ID', defaultValue: '' },
        { name: 'user', required: true, description: '下单账号', defaultValue: '' },
        { name: 'pass', required: true, description: '下单密码', defaultValue: '' },
        { name: 'school', required: true, description: '用户学校', defaultValue: '' },
        { name: 'kcname', required: true, description: '课程名称', defaultValue: '' },
        { name: 'kcid', required: false, description: '课程 ID', defaultValue: '' },
        { name: 'expand', required: false, description: '扩展参数（JSON）', defaultValue: '' }
      ]
    },
    chadan: {
      code: 'chadan',
      title: '进度接口',
      act: 'chadan',
      method: 'POST',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        {
          name: 'id',
          required: true,
          description: '订单 ID（与 username 二选一）',
          defaultValue: ''
        },
        {
          name: 'username',
          required: true,
          description: '下单账号（与订单 ID 二选一）',
          defaultValue: ''
        }
      ]
    },
    budan: {
      code: 'budan',
      title: '补刷接口',
      act: 'budan',
      method: 'POST',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        { name: 'id', required: true, description: '订单 ID', defaultValue: '' }
      ]
    },
    stop: {
      code: 'stop',
      title: '暂停接口',
      act: 'stop',
      method: 'POST',
      warning: '暂时支持部分项目，请先确认上游接口是否开启暂停能力。',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        { name: 'id', required: true, description: '订单 ID', defaultValue: '' }
      ]
    },
    gaimi: {
      code: 'gaimi',
      title: '改密接口',
      act: 'gaimi',
      method: 'POST',
      warning: '改密仅支持部分项目，请先确认上游平台是否支持该能力。',
      params: [
        { name: 'uid', required: true, description: '您的 UID', defaultValue: '' },
        { name: 'key', required: true, description: '您的 KEY', defaultValue: '' },
        { name: 'id', required: true, description: '订单 ID', defaultValue: '' },
        { name: 'newPwd', required: true, description: '新密码', defaultValue: '' }
      ]
    }
  }

  onMounted(async () => {
    await loadDocs()
  })

  watch(
    () =>
      String(route.query.doc || '')
        .trim()
        .toLowerCase(),
    (docCode) => {
      if (!docCode || !docs.value.some((item) => item.code === docCode)) return
      activeCode.value = docCode
    }
  )

  watch(activeCode, (code) => {
    if (!code) return
    const current = String(route.query.doc || '')
      .trim()
      .toLowerCase()
    if (current === code) return
    router.replace({
      path: route.path,
      query: {
        ...route.query,
        doc: code
      }
    })
  })

  async function loadDocs() {
    loading.value = true
    try {
      const list = await fetchDjwdDocList()
      docs.value = DOC_ORDER.map((code) =>
        mergeDocItem(
          DOC_PRESET[code],
          list.find((row) => normalizeCode(row.code) === code)
        )
      )
    } catch {
      docs.value = DOC_ORDER.map((code) => mergeDocItem(DOC_PRESET[code], null))
      ElMessage.warning('文档接口暂不可用，已展示默认文档内容')
    } finally {
      loading.value = false
      initActivePanel()
    }
  }

  function mergeDocItem(
    preset: DocPresetItem,
    upstream: DjwdDocItem | null | undefined
  ): DocViewItem {
    const method = normalizeMethod(upstream?.method || preset.method)
    const act = safeText(upstream?.act) || preset.act
    return {
      code: preset.code,
      title: preset.title,
      act,
      method,
      warning: preset.warning || '',
      params: normalizeParams(upstream?.params, preset.params)
    }
  }

  function initActivePanel() {
    const queryCode = String(route.query.doc || '')
      .trim()
      .toLowerCase()
    if (queryCode && docs.value.some((item) => item.code === queryCode)) {
      activeCode.value = queryCode
      return
    }
    activeCode.value = docs.value[0]?.code || ''
  }

  function normalizeParams(input: DjwdParamItem[] | undefined, fallback: DjwdParamItem[]) {
    if (!Array.isArray(input) || !input.length) return fallback
    const out = input
      .map((item) => ({
        name: safeText(item.name),
        required: item.required === true,
        description: safeText(item.description),
        defaultValue: safeText(item.defaultValue)
      }))
      .filter((item) => item.name)
    return out.length ? out : fallback
  }

  function normalizeCode(code: unknown) {
    return safeText(code).toLowerCase()
  }

  function normalizeMethod(method: unknown): 'POST' | 'GET' {
    return safeText(method).toUpperCase() === 'GET' ? 'GET' : 'POST'
  }

  function safeText(value: unknown) {
    return value === undefined || value === null ? '' : String(value).trim()
  }

  function buildDocUrl(act: string) {
    return `${window.location.origin}/api.php?act=${act}`
  }

  async function copyDocUrl(doc: DocViewItem) {
    const url = buildDocUrl(doc.act)
    try {
      await navigator.clipboard.writeText(url)
      ElMessage.success(`${doc.title}地址已复制`)
    } catch {
      const input = document.createElement('textarea')
      input.value = url
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
      ElMessage.success(`${doc.title}地址已复制`)
    }
  }
</script>

<style scoped lang="scss">
  .dock-doc-page {
    padding: 0;
    min-height: auto;
  }

  .top-alert {
    margin-bottom: 14px;
    border-radius: 8px;
  }

  .alert-text code {
    color: #e11d48;
    font-weight: 400;
  }

  .doc-collapse {
    border: none;
  }

  .doc-item {
    margin-bottom: 14px;
    border: none;
    border-radius: 8px;
    overflow: hidden;
    background: #ffffff;
    box-shadow: 0 1px 2px rgba(15, 23, 42, 0.08);
  }

  .dock-doc-page.is-dark .doc-item {
    background: #1f2937;
    box-shadow: none;
    border: 1px solid #334155;
  }

  .doc-item :deep(.el-collapse-item__header) {
    height: 54px;
    padding: 0 18px;
    border-bottom: none;
    font-size: 17px;
    font-weight: 400;
    color: #111827;
  }

  .dock-doc-page.is-dark .doc-item :deep(.el-collapse-item__header) {
    color: #e5e7eb;
    background: #1f2937;
  }

  .doc-item :deep(.el-collapse-item__wrap) {
    border-bottom: none;
    background: transparent;
  }

  .doc-item :deep(.el-collapse-item__content) {
    padding-bottom: 0;
  }

  .doc-title-row {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding-right: 10px;
  }

  .doc-title {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .doc-body {
    padding: 0 16px 16px;
  }

  .inline-alert {
    margin-bottom: 12px;
  }

  .api-url-wrap {
    display: grid;
    grid-template-columns: 92px minmax(0, 1fr) auto;
    gap: 0;
    margin-bottom: 12px;
    border: 1px solid var(--el-border-color);
    border-radius: 8px;
    overflow: hidden;
    background: #fff;
  }

  .dock-doc-page.is-dark .api-url-wrap {
    background: #0f172a;
    border-color: #334155;
  }

  .method-chip {
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 400;
    font-size: 22px;
    letter-spacing: 0.4px;
    background: #f3f4f6;
    color: #111827;
  }

  .dock-doc-page.is-dark .method-chip {
    background: #111827;
    color: #e5e7eb;
  }

  .api-url-wrap :deep(.el-input__wrapper) {
    border-radius: 0;
    box-shadow: none;
    background: transparent;
    border-left: 1px solid var(--el-border-color);
    border-right: 1px solid var(--el-border-color);
  }

  .dock-doc-page.is-dark .api-url-wrap :deep(.el-input__wrapper) {
    border-left-color: #334155;
    border-right-color: #334155;
  }

  .api-url-wrap :deep(.el-input__inner) {
    font-size: 16px;
    font-weight: 400;
  }

  .api-url-wrap :deep(.el-button) {
    border-radius: 0;
    margin-left: 0;
    font-weight: 400;
    padding: 0 16px;
  }

  .params-table :deep(.el-table__cell .cell) {
    font-size: 15px;
    line-height: 1.5;
    white-space: normal;
    word-break: break-word;
  }

  .required-text {
    color: #ec4899;
    font-weight: 400;
  }

  .optional-text {
    color: var(--el-text-color-secondary);
    font-weight: 400;
  }

  .dock-doc-page :deep(.el-tag) {
    font-weight: 400;
  }

  .dock-doc-page :deep(.el-alert__title) {
    font-weight: 400;
  }

  .dock-doc-page :deep(.el-table th.el-table__cell > .cell) {
    font-weight: 400;
  }

  @media (max-width: 768px) {
    .dock-doc-page {
      padding: 0;
    }

    .doc-item :deep(.el-collapse-item__header) {
      height: 48px;
      padding: 0 12px;
      font-size: 15px;
    }

    .doc-body {
      padding: 0 10px 10px;
    }

    .api-url-wrap {
      grid-template-columns: 1fr;
      gap: 0;
    }

    .method-chip {
      height: 38px;
      font-size: 16px;
      border-bottom: 1px solid var(--el-border-color);
    }

    .dock-doc-page.is-dark .method-chip {
      border-bottom-color: #334155;
    }

    .api-url-wrap :deep(.el-input__wrapper) {
      border: none;
      border-bottom: 1px solid var(--el-border-color);
    }

    .dock-doc-page.is-dark .api-url-wrap :deep(.el-input__wrapper) {
      border-bottom-color: #334155;
    }

    .api-url-wrap :deep(.el-button) {
      height: 40px;
      width: 100%;
    }
  }
</style>
