<template>
  <div class="literature-tab">
    <ElRow :gutter="12" class="literature-row">
      <ElCol :xs="24" :md="11" class="literature-col">
        <ElCard shadow="never" class="full-card">
          <template #header>
            <div class="card-title-row">
              <span>文献综述生成</span>
              <ElTag type="info" effect="light">预计费用 ¥{{ literaturePrice }}</ElTag>
            </div>
          </template>

          <ElForm :model="literatureForm" label-width="96px">
            <ElFormItem label="综述标题" required>
              <ElInput v-model.trim="literatureForm.title" placeholder="请输入综述标题" />
            </ElFormItem>

            <ElFormItem label="检索关键词" required>
              <ElInput
                v-model.trim="literatureForm.keyword"
                placeholder="请输入关键词（建议 2-3 个）"
              />
            </ElFormItem>

            <ElFormItem label="目标字数">
              <ElRadioGroup v-model="literatureForm.word_count">
                <ElRadioButton v-for="count in wordCountOptions" :key="count" :label="count">
                  {{ count }}字
                </ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>

            <ElFormItem label="补充要求">
              <ElInput
                v-model.trim="literatureForm.requirements"
                type="textarea"
                :rows="3"
                placeholder="可选：研究角度、引用风格、章节偏好"
              />
            </ElFormItem>

            <ElFormItem>
              <ElSpace>
                <ElButton :loading="searching" @click="searchLiterature">搜索文献</ElButton>
                <ElButton type="primary" :loading="submitting" @click="submitLiterature">
                  提交综述任务
                </ElButton>
              </ElSpace>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :md="13" class="literature-col">
        <ElCard shadow="never" class="full-card">
          <template #header>
            <div class="card-title-row">
              <span>文献选择（至少 5 篇）</span>
              <div class="select-tip">已选 {{ selectedRows.length }} 篇</div>
            </div>
          </template>

          <ElTable
            :data="searchRows"
            border
            stripe
            max-height="420"
            empty-text="请先搜索文献"
            @selection-change="handleSelectionChange"
          >
            <ElTableColumn type="selection" width="54" />
            <ElTableColumn prop="title" label="标题" min-width="260" show-overflow-tooltip />
            <ElTableColumn prop="authorsText" label="作者" min-width="140" show-overflow-tooltip />
            <ElTableColumn prop="journal" label="来源" min-width="130" show-overflow-tooltip />
            <ElTableColumn prop="year" label="年份" width="80" align="center" />
            <ElTableColumn prop="langLabel" label="语种" width="82" align="center" />
          </ElTable>

          <ElInput
            v-model.trim="pasteText"
            type="textarea"
            :rows="4"
            placeholder="可选：粘贴参考文献，每行一条，点击“添加到已选”"
            class="mt-12"
          />
          <div class="mt-8">
            <ElButton size="small" @click="appendPasteReferences">添加到已选</ElButton>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { searchYylwLiterature } from '@/api/lwxd/yylwapi'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  interface LiteratureRow {
    id: string
    title: string
    authors: string[]
    authorsText: string
    journal: string
    year: string
    langLabel: '中文' | '英文'
    abstract?: string
    source: Record<string, any>
  }

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const literatureForm = s.literatureForm
  const submitting = s.submitting
  const priceInfo = s.priceInfo as Record<string, any>
  const formatMoney = s.formatMoney as (value: unknown) => string
  const handleSubmitCurrent = s.handleSubmitCurrent as () => Promise<void>

  const searching = ref(false)
  const pasteText = ref('')
  const searchRows = ref<LiteratureRow[]>([])
  const selectedRows = ref<LiteratureRow[]>([])

  const wordCountOptions = [3000, 5000, 8000, 10000, 15000]

  const literaturePrice = computed(() => {
    const rows = Array.isArray(priceInfo?.priceConfig) ? priceInfo.priceConfig : []
    const hit = rows.find((item: any) => {
      const key = String(
        item?.service_type || item?.serviceType || item?.service_key || item?.serviceKey || ''
      ).toLowerCase()
      return key === 'literature_review'
    })
    const unit = Number(hit?.base_price ?? hit?.basePrice ?? hit?.price ?? 1.2)
    const rate = Number(priceInfo?.userRate || 1)
    const wordCount = Number(literatureForm.word_count || 3000)
    const amount = (wordCount / 1000) * unit * rate
    return formatMoney(amount)
  })

  function containsChinese(text: string) {
    return /[\u4e00-\u9fa5]/.test(text)
  }

  function asItems(source: any): any[] {
    if (Array.isArray(source)) return source
    if (Array.isArray(source?.items)) return source.items
    if (Array.isArray(source?.list)) return source.list
    if (Array.isArray(source?.data)) return source.data
    if (Array.isArray(source?.results)) return source.results

    const chinese = Array.isArray(source?.chinese) ? source.chinese : []
    const english = Array.isArray(source?.english) ? source.english : []
    if (chinese.length > 0 || english.length > 0) {
      return [...chinese, ...english]
    }
    return []
  }

  function normalizeSearchRow(item: Record<string, any>, index: number): LiteratureRow {
    const title =
      String(item.title || item.name || item.paper_title || '').trim() || `文献-${index + 1}`
    const authors = Array.isArray(item.authors)
      ? item.authors.map((v) => String(v))
      : String(item.author || item.authors || '')
          .split(/[;,，、]/)
          .map((v) => v.trim())
          .filter(Boolean)

    const journal = String(item.journal || item.source || item.publisher || '-').trim()
    const year = String(item.year || item.publish_year || '-').trim()
    const lang = String(item.language || item.lang || '').toLowerCase()

    const langLabel: '中文' | '英文' =
      lang.includes('zh') || (!lang && containsChinese(title)) ? '中文' : '英文'

    return {
      id: String(item.id || item.uid || `${title}-${index}`),
      title,
      authors,
      authorsText: authors.join(', ') || '-',
      journal,
      year,
      langLabel,
      abstract: String(item.abstract || '').trim(),
      source: item
    }
  }

  function handleSelectionChange(rows: LiteratureRow[]) {
    selectedRows.value = rows
  }

  async function searchLiterature() {
    const keyword = String(literatureForm.keyword || '').trim()
    if (!keyword) {
      ElMessage.warning('请先输入关键词')
      return
    }

    searching.value = true
    try {
      const data = await searchYylwLiterature({ keyword, title: literatureForm.title })
      const source = data?.data || data
      searchRows.value = asItems(source).map((item, index) => normalizeSearchRow(item, index))

      if (searchRows.value.length === 0) {
        ElMessage.warning('未搜索到可选文献，请更换关键词后重试')
      } else {
        ElMessage.success(`搜索完成，共 ${searchRows.value.length} 篇`)
      }
    } finally {
      searching.value = false
    }
  }

  function appendPasteReferences() {
    const lines = pasteText.value
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean)

    if (lines.length === 0) {
      ElMessage.warning('请先输入要追加的参考文献')
      return
    }

    const nextRows: LiteratureRow[] = lines.map((line, index) => {
      const id = `paste-${Date.now()}-${index}`
      return {
        id,
        title: line.replace(/^\[?\d+[\].]?\s*/, '').slice(0, 200),
        authors: [],
        authorsText: '-',
        journal: '手动粘贴',
        year: '-',
        langLabel: containsChinese(line) ? '中文' : '英文',
        source: { title: line, isPasted: true }
      }
    })

    const exists = new Set(searchRows.value.map((item) => item.id))
    const appended = nextRows.filter((item) => !exists.has(item.id))
    searchRows.value = [...searchRows.value, ...appended]
    pasteText.value = ''
    ElMessage.success(`已追加 ${appended.length} 条参考文献，请在列表中勾选后提交`)
  }

  async function submitLiterature() {
    if (selectedRows.value.length > 0 && selectedRows.value.length < 5) {
      ElMessage.warning('请至少选择 5 篇文献后再提交')
      return
    }

    literatureForm.selected_literature = selectedRows.value.map((item) => ({
      id: item.id,
      title: item.title,
      authors: item.authors,
      journal: item.journal,
      year: item.year,
      abstract: item.abstract,
      ...item.source
    }))

    await handleSubmitCurrent()
  }

  onMounted(() => {
    if (!literatureForm.word_count) {
      literatureForm.word_count = 3000
    }
  })
</script>

<style scoped lang="scss">
  .literature-tab {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .literature-row {
      align-items: stretch;
    }

    .literature-col {
      display: flex;
    }

    .full-card {
      width: 100%;
    }

    .card-title-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .select-tip {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }

    .mt-12 {
      margin-top: 12px;
    }

    .mt-8 {
      margin-top: 8px;
    }

    @media (max-width: 768px) {
      .card-title-row {
        flex-direction: column;
        align-items: flex-start;
      }
    }
  }
</style>
