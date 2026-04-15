<template>
  <div class="zwlw-page" v-loading="loading">
    <ElTabs v-model="activeTab">
      <ElTabPane label="论文下单" name="paper">
        <ElRow :gutter="16">
          <ElCol :xs="24" :md="10">
            <ElCard shadow="never">
              <ElForm label-width="96px">
                <ElFormItem label="服务类型">
                  <ElSelect v-model="paperForm.serviceKey" style="width: 100%">
                    <ElOption
                      v-for="item in paperServiceOptions"
                      :key="item.serviceKey"
                      :label="item.serviceName"
                      :value="item.serviceKey"
                    />
                  </ElSelect>
                </ElFormItem>
                <ElFormItem label="订单价格">
                  <ElTag type="danger" effect="dark">￥{{ formatMoney(paperTotalPrice) }}</ElTag>
                </ElFormItem>
                <ElFormItem label="论文标题">
                  <ElInput v-model.trim="paperForm.title" placeholder="请输入论文标题">
                    <template #append
                      ><ElButton @click="openTitleDialog">生成标题</ElButton></template
                    >
                  </ElInput>
                </ElFormItem>
                <ElFormItem label="学生姓名"
                  ><ElInput v-model.trim="paperForm.studentName" placeholder="可选"
                /></ElFormItem>
                <ElFormItem label="专业"
                  ><ElInput v-model.trim="paperForm.major" placeholder="可选"
                /></ElFormItem>
                <ElFormItem>
                  <ElSpace wrap>
                    <ElButton
                      type="primary"
                      :loading="outlineLoading"
                      @click="handleGenerateOutline"
                      >生成提纲</ElButton
                    >
                    <ElButton
                      :disabled="!outlineOrderId"
                      :loading="outlineChecking"
                      @click="handleCheckOutlineNow"
                      >检查状态</ElButton
                    >
                    <ElTag v-if="outlineOrderId">任务ID：{{ outlineOrderId }}</ElTag>
                  </ElSpace>
                </ElFormItem>
                <ElFormItem label="写作要求">
                  <ElInput
                    v-model.trim="paperForm.requires"
                    type="textarea"
                    :rows="4"
                    placeholder="请输入论文要求（可选）"
                  />
                </ElFormItem>
                <ElFormItem label="增值服务">
                  <div class="addon-box">
                    <div class="addon-row"
                      ><span>任务书</span><span>+￥{{ formatMoney(priceOf('zhiwenrws')) }}</span
                      ><ElSwitch v-model="paperForm.rws"
                    /></div>
                    <div class="addon-row"
                      ><span>开题报告</span><span>+￥{{ formatMoney(priceOf('zhiwenktbg')) }}</span
                      ><ElSwitch v-model="paperForm.ktbg"
                    /></div>
                    <div class="addon-row"
                      ><span>降低AIGC痕迹</span
                      ><span>+￥{{ formatMoney(priceOf('zhiwenjiangchong')) }}</span
                      ><ElSwitch v-model="paperForm.jiangchong"
                    /></div>
                    <div class="addon-row">
                      <span>模板</span>
                      <ElSpace>
                        <ElButton size="small" @click="openTemplateDialog">{{
                          selectedTemplateName || '选择模板'
                        }}</ElButton>
                        <ElButton size="small" type="success" @click="openAddTemplateDialog"
                          >上传模板</ElButton
                        >
                      </ElSpace>
                    </div>
                  </div>
                </ElFormItem>
                <ElFormItem>
                  <ElSpace>
                    <ElButton type="primary" :loading="paperSubmitting" @click="handleSubmitPaper"
                      >提交订单</ElButton
                    >
                    <ElButton @click="resetPaper">重置</ElButton>
                  </ElSpace>
                </ElFormItem>
              </ElForm>
            </ElCard>
          </ElCol>

          <ElCol :xs="24" :md="14">
            <ElCard shadow="never">
              <template #header
                ><div class="head-between"
                  ><span>提纲编辑</span
                  ><ElButton v-if="showOutline" text type="primary" @click="addChapter"
                    >添加章节</ElButton
                  ></div
                ></template
              >
              <ElEmpty v-if="!showOutline" description="暂无提纲，请先生成。" />
              <div v-else class="outline-wrap" v-loading="outlineLoading">
                <div
                  v-for="(chapter, cIdx) in outlineChapters"
                  :key="`c-${cIdx}`"
                  class="chapter-item"
                >
                  <ElRow :gutter="8" align="middle">
                    <ElCol :span="2">{{ cIdx + 1 }}</ElCol>
                    <ElCol :span="18"
                      ><ElInput v-model.trim="chapter.chapter_title" placeholder="章节标题"
                    /></ElCol>
                    <ElCol :span="4" class="tr"
                      ><ElButton text type="danger" @click="removeChapter(cIdx)"
                        >删除</ElButton
                      ></ElCol
                    >
                  </ElRow>
                  <ElInput
                    class="mt8"
                    v-model.trim="chapter.chapter_desc"
                    type="textarea"
                    :rows="2"
                    placeholder="章节说明（可选）"
                  />
                  <div
                    v-for="(section, sIdx) in chapter.sections"
                    :key="`s-${cIdx}-${sIdx}`"
                    class="section-item"
                  >
                    <ElRow :gutter="8" align="middle">
                      <ElCol :span="18">
                        <ElInput
                          v-model.trim="section.section_title"
                          placeholder="小节标题"
                          size="small"
                        >
                          <template #prepend>{{ cIdx + 1 }}.{{ sIdx + 1 }}</template>
                        </ElInput>
                      </ElCol>
                      <ElCol :span="6" class="tr"
                        ><ElButton text type="danger" @click="removeSection(cIdx, sIdx)"
                          >删除</ElButton
                        ></ElCol
                      >
                    </ElRow>
                    <ElInput
                      class="mt8"
                      v-model.trim="section.section_desc"
                      type="textarea"
                      :rows="2"
                      placeholder="小节说明（可选）"
                    />
                  </div>
                  <div class="tr mt8"
                    ><ElButton text type="primary" @click="addSection(cIdx)"
                      >添加小节</ElButton
                    ></div
                  >
                </div>
              </div>
            </ElCard>
          </ElCol>
        </ElRow>
      </ElTabPane>

      <ElTabPane label="查重/AIGC降重" name="dedup">
        <ElRow :gutter="16">
          <ElCol :xs="24" :md="12">
            <ElCard shadow="never">
              <template #header
                ><div class="head-between"
                  ><span>文件查重</span
                  ><ElTag type="info"
                    >￥{{ formatMoney(priceOf('zhiwenjdaigcl')) }} / 千字</ElTag
                  ></div
                ></template
              >
              <ElUpload
                action="#"
                :auto-upload="false"
                :show-file-list="false"
                accept=".doc,.docx"
                :on-change="onDedupFileChange"
              >
                <ElButton type="primary" plain>上传论文文件</ElButton>
              </ElUpload>
              <div v-if="dedupFileName" class="muted"
                >{{ dedupFileName }} ({{ dedupFileSize }})</div
              >
              <ElSpace class="mt8" wrap
                ><ElButton :disabled="!dedupFile" @click="handleCountWords">统计字数</ElButton
                ><ElTag>字数：{{ dedupForm.wordCount || 0 }}</ElTag></ElSpace
              >
              <div class="mt8"
                ><ElSpace wrap
                  ><ElCheckbox v-model="dedupForm.jiangchong">查重降重</ElCheckbox
                  ><ElCheckbox v-model="dedupForm.aigc">降低AIGC痕迹</ElCheckbox></ElSpace
                ></div
              >
              <div class="mt12"
                ><ElButton
                  type="primary"
                  :loading="dedupSubmitting"
                  :disabled="!dedupForm.jiangchong && !dedupForm.aigc"
                  @click="handleSubmitFileDedup"
                  >提交</ElButton
                ></div
              >
            </ElCard>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElCard shadow="never">
              <template #header><span>文本改写</span></template>
              <ElInput
                v-model.trim="textDedupContent"
                type="textarea"
                :rows="8"
                placeholder="请粘贴文本内容"
              />
              <div class="mt8"
                ><ElSpace wrap
                  ><ElButton :loading="textDedupSubmitting" @click="handleTextRewrite(false)"
                    >降低重复率</ElButton
                  ><ElButton
                    type="success"
                    :loading="textDedupSubmitting"
                    @click="handleTextRewrite(true)"
                    >降低AIGC痕迹</ElButton
                  ><ElButton type="warning" @click="clearTextDedup">清空</ElButton></ElSpace
                ></div
              >
              <ElInput
                v-if="textDedupResult"
                class="mt8"
                v-model="textDedupResult"
                type="textarea"
                :rows="9"
                readonly
              />
            </ElCard>
          </ElCol>
        </ElRow>
      </ElTabPane>

      <ElTabPane label="段落改写" name="para">
        <ElCard shadow="never">
          <template #header
            ><div class="head-between"
              ><span>段落改写</span
              ><ElTag type="info">￥{{ formatMoney(priceOf('zhiwenxgdl')) }} / 千字</ElTag></div
            ></template
          >
          <ElForm label-width="100px">
            <ElFormItem label="原文内容"
              ><ElInput v-model.trim="paraForm.content" type="textarea" :rows="6"
            /></ElFormItem>
            <ElFormItem label="修改意见"
              ><ElInput v-model.trim="paraForm.yijian" type="textarea" :rows="5"
            /></ElFormItem>
            <ElFormItem
              ><ElButton type="primary" :loading="paraSubmitting" @click="handleSubmitParaEdit"
                >提交</ElButton
              ></ElFormItem
            >
          </ElForm>
          <ElInput v-if="paraResult" v-model="paraResult" type="textarea" :rows="10" readonly />
        </ElCard>
      </ElTabPane>

      <ElTabPane label="论文管理" name="manager">
        <ElCard shadow="never">
          <ElForm inline>
            <ElFormItem label="标题"
              ><ElInput v-model.trim="query.title" clearable style="width: 180px"
            /></ElFormItem>
            <ElFormItem label="商品"
              ><ElInput v-model.trim="query.shopname" clearable style="width: 150px"
            /></ElFormItem>
            <ElFormItem label="学生"
              ><ElInput v-model.trim="query.studentName" clearable style="width: 140px"
            /></ElFormItem>
            <ElFormItem label="状态"
              ><ElSelect v-model="query.state" clearable style="width: 120px"
                ><ElOption label="待处理" value="0" /><ElOption label="处理中" value="1" /><ElOption
                  label="已完成"
                  value="2" /><ElOption label="失败" value="3" /></ElSelect
            ></ElFormItem>
            <ElFormItem
              ><ElSpace
                ><ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton
                ><ElButton :icon="RefreshLeft" @click="handleResetQuery">重置</ElButton
                ><ElButton :icon="RefreshLeft" @click="refreshAll">刷新</ElButton></ElSpace
              ></ElFormItem
            >
          </ElForm>
          <ElTable :data="list" border stripe max-height="560">
            <ElTableColumn label="操作" width="340" fixed="left">
              <template #default="{ row }">
                <ElSpace wrap>
                  <ElButton link type="primary" @click="handleDownload(row)">下载论文</ElButton>
                  <template v-if="isMainPaperOrder(row)">
                    <ElButton link type="warning" @click="handleTaskbookAction(row)">{{
                      hasAddonFile(row, 'rws') ? '下载任务书' : '生成任务书'
                    }}</ElButton>
                    <ElButton link type="success" @click="handleProposalAction(row)">{{
                      hasAddonFile(row, 'ktbg') ? '下载开题报告' : '生成开题报告'
                    }}</ElButton>
                  </template>
                  <span v-else class="muted">仅论文主商品支持该操作</span>
                </ElSpace>
              </template>
            </ElTableColumn>
            <ElTableColumn prop="id" label="上游ID" width="130" />
            <ElTableColumn prop="shopname" label="商品" min-width="140" />
            <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <ElTableColumn prop="studentName" label="学生" width="100" />
            <ElTableColumn label="状态" width="100" align="center"
              ><template #default="{ row }"
                ><ElTag :type="stateTagType(row.state)">{{
                  stateLabel(row.state)
                }}</ElTag></template
              ></ElTableColumn
            >
            <ElTableColumn label="价格" width="100" align="right"
              ><template #default="{ row }">{{ formatMoney(row.price) }}</template></ElTableColumn
            >
            <ElTableColumn prop="createTime" label="创建时间" width="170" />
          </ElTable>
          <div class="pager-wrap"
            ><ElPagination
              v-model:current-page="pagination.page"
              v-model:page-size="pagination.size"
              background
              layout="sizes, prev, pager, next, jumper"
              :page-sizes="[10, 20, 50, 100]"
              :total="pagination.total"
              @current-change="loadList"
              @size-change="handleSizeChange"
          /></div>
        </ElCard>
      </ElTabPane>
    </ElTabs>

    <ElDialog v-model="titleDialogVisible" title="生成论文标题" width="620px">
      <ElInput v-model.trim="titleDirection" placeholder="请输入专业方向" />
      <div class="mt8"
        ><ElButton type="primary" :loading="titleGenerating" @click="handleGenerateTitles"
          >生成</ElButton
        ></div
      >
      <ElRadioGroup v-model="selectedTitle" class="title-list mt8"
        ><ElRadio v-for="item in titleOptions" :key="item" :label="item">{{
          item
        }}</ElRadio></ElRadioGroup
      >
      <template #footer
        ><ElButton @click="titleDialogVisible = false">取消</ElButton
        ><ElButton type="primary" :disabled="!selectedTitle" @click="useSelectedTitle"
          >使用该标题</ElButton
        ></template
      >
    </ElDialog>

    <ElDialog v-model="templateDialogVisible" title="选择模板" width="760px">
      <ElForm inline>
        <ElFormItem
          ><ElInput
            v-model.trim="templateQuery.name"
            clearable
            placeholder="模板名称"
            @keyup.enter="searchTemplates"
        /></ElFormItem>
        <ElFormItem
          ><ElRadioGroup v-model="templateQuery.type" @change="searchTemplates"
            ><ElRadioButton label="all">全部</ElRadioButton
            ><ElRadioButton label="public">公有</ElRadioButton
            ><ElRadioButton label="mine">我的</ElRadioButton></ElRadioGroup
          ></ElFormItem
        >
        <ElFormItem
          ><ElButton type="primary" :loading="templateLoading" @click="searchTemplates"
            >查询</ElButton
          ></ElFormItem
        >
      </ElForm>
      <ElTable
        :data="templateRows"
        border
        stripe
        max-height="380"
        highlight-current-row
        @current-change="onTemplateCurrentChange"
      >
        <ElTableColumn prop="name" label="模板名称" min-width="220" />
        <ElTableColumn label="可见范围" width="110" align="center"
          ><template #default="{ row }">{{ templateVisibleText(row) }}</template></ElTableColumn
        >
      </ElTable>
      <div class="pager-wrap mt8"
        ><ElPagination
          v-model:current-page="templatePager.pageNum"
          v-model:page-size="templatePager.pageSize"
          background
          layout="sizes, prev, pager, next"
          :page-sizes="[10, 20, 50]"
          :total="templatePager.total"
          @current-change="loadTemplateList"
          @size-change="onTemplateSizeChange"
      /></div>
      <template #footer
        ><ElButton @click="templateDialogVisible = false">取消</ElButton
        ><ElButton type="primary" :disabled="!currentTemplateRow" @click="confirmTemplateSelect"
          >使用模板</ElButton
        ></template
      >
    </ElDialog>

    <ElDialog v-model="addTemplateDialogVisible" title="上传模板" width="560px">
      <ElForm label-width="100px">
        <ElFormItem label="模板名称"><ElInput v-model.trim="addTemplateForm.name" /></ElFormItem>
        <ElFormItem label="可见范围"
          ><ElRadioGroup v-model="addTemplateForm.isPublic"
            ><ElRadio :value="1">公有</ElRadio><ElRadio :value="0">我的</ElRadio></ElRadioGroup
          ></ElFormItem
        >
        <ElFormItem label="模板文件">
          <ElUpload
            ref="templateUploadRef"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            accept=".doc,.docx"
            :on-change="handleTemplateUploadChange"
            ><ElButton :loading="templateUploadLoading">{{
              templateUploadLoading ? '上传中...' : '选择并上传'
            }}</ElButton></ElUpload
          >
          <div v-if="uploadedTemplateFileName" class="muted mt8"
            >已上传：{{ uploadedTemplateFileName }}</div
          >
        </ElFormItem>
      </ElForm>
      <template #footer
        ><ElButton @click="addTemplateDialogVisible = false">取消</ElButton
        ><ElButton type="primary" :loading="templateSaving" @click="handleSaveTemplate"
          >保存</ElButton
        ></template
      >
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
  import { ElMessage, type UploadFile, type UploadInstance } from 'element-plus'
  import { RefreshLeft, Search } from '@element-plus/icons-vue'
  import {
    countZwlwWords,
    fetchZwlwDownload,
    fetchZwlwList,
    fetchZwlwOutlineStatus,
    fetchZwlwPrice,
    fetchZwlwTemplateList,
    generateZwlwOutline,
    generateZwlwProposal,
    generateZwlwTaskbook,
    generateZwlwTitles,
    saveZwlwTemplate,
    submitZwlwDedupFile,
    submitZwlwPaper,
    submitZwlwParaEdit,
    submitZwlwTextRewrite,
    submitZwlwTextRewriteAigc,
    uploadZwlwTemplateCover
  } from '@/api/lwxd/zwlwapi'

  defineOptions({ name: 'LwxdZwlw' })

  interface OutlineSection {
    section_title: string
    section_desc: string
    sub_sections: any[]
  }
  interface OutlineChapter {
    chapter_title: string
    chapter_desc: string
    sections: OutlineSection[]
  }

  const MAIN_KEYS = ['zhiwen6000', 'zhiwen8000', 'zhiwen10000', 'zhiwen12000', 'zhiwen15000']
  const DEFAULT_TEMPLATE_FORMAT_SETTINGS = {
    margins: { top: 2.54, bottom: 2.54, left: 2.54, right: 2.54 },
    body: { fontFamily: 'Songti', fontSize: '12', lineHeight: '1.5' },
    cover: { templateName: '智文默认模板', coverUrl: '', coverFileName: '' }
  }

  const loading = ref(false)
  const activeTab = ref('paper')
  const priceConfig = ref<Record<string, any>[]>([])

  const paperForm = reactive({
    serviceKey: 'zhiwen6000',
    title: '',
    studentName: '',
    major: '',
    requires: '',
    rws: false,
    ktbg: false,
    jiangchong: false,
    format: ''
  })
  const paperSubmitting = ref(false)
  const outlineLoading = ref(false)
  const outlineChecking = ref(false)
  const outlineOrderId = ref('')
  const showOutline = ref(false)
  const outlineChapters = ref<OutlineChapter[]>([])
  let outlineTimer: number | null = null

  const titleDialogVisible = ref(false)
  const titleDirection = ref('')
  const titleGenerating = ref(false)
  const titleOptions = ref<string[]>([])
  const selectedTitle = ref('')

  const templateDialogVisible = ref(false)
  const templateLoading = ref(false)
  const templateRows = ref<Record<string, any>[]>([])
  const templateQuery = reactive({ name: '', type: 'all' as 'all' | 'public' | 'mine' })
  const templatePager = reactive({ pageNum: 1, pageSize: 20, total: 0 })
  const currentTemplateRow = ref<Record<string, any> | null>(null)
  const selectedTemplateName = ref('')
  const selectedTemplateFormat = ref('')

  const addTemplateDialogVisible = ref(false)
  const addTemplateForm = reactive({ name: '', isPublic: 1, coverUrl: '' })
  const templateUploadRef = ref<UploadInstance>()
  const templateUploadLoading = ref(false)
  const templateSaving = ref(false)
  const uploadedTemplateFileName = ref('')

  const dedupFile = ref<File | null>(null)
  const dedupFileName = ref('')
  const dedupFileSize = ref('')
  const dedupForm = reactive({ wordCount: 0, jiangchong: true, aigc: false })
  const dedupSubmitting = ref(false)
  const textDedupContent = ref('')
  const textDedupResult = ref('')
  const textDedupSubmitting = ref(false)

  const paraForm = reactive({ content: '', yijian: '' })
  const paraResult = ref('')
  const paraSubmitting = ref(false)

  const query = reactive({ title: '', shopname: '', studentName: '', state: '' })
  const list = ref<Record<string, any>[]>([])
  const pagination = reactive({ page: 1, size: 20, total: 0 })

  const paperServiceOptions = computed(() =>
    (priceConfig.value || []).filter((x) => MAIN_KEYS.includes(normKey(x.serviceKey)))
  )
  const paperTotalPrice = computed(
    () =>
      priceOf(paperForm.serviceKey) +
      (paperForm.rws ? priceOf('zhiwenrws') : 0) +
      (paperForm.ktbg ? priceOf('zhiwenktbg') : 0) +
      (paperForm.jiangchong ? priceOf('zhiwenjiangchong') : 0)
  )

  const firstText = (...vals: unknown[]) =>
    vals.map((v) => String(v ?? '').trim()).find(Boolean) || ''
  const normKey = (raw: unknown) => {
    const v = String(raw ?? '')
      .trim()
      .toLowerCase()
    if (!v) return ''
    if (v.startsWith('zhiwen')) return v
    if (/^\d{4,6}$/.test(v)) return `zhiwen${v}`
    return v
  }
  const wordCountByKey = (k: string) => {
    const n = normKey(k).replace('zhiwen', '')
    return /^\d{4,6}$/.test(n) ? n : '6000'
  }
  const formatMoney = (v: unknown) =>
    Number.isFinite(Number(v || 0)) ? Number(v || 0).toFixed(2) : '0.00'
  const rowsOf = (d: any) =>
    Array.isArray(d?.list)
      ? d.list
      : Array.isArray(d?.rows)
        ? d.rows
        : Array.isArray(d?.data)
          ? d.data
          : Array.isArray(d?.data?.rows)
            ? d.data.rows
            : Array.isArray(d?.data?.list)
              ? d.data.list
              : []
  const priceOf = (key: string) =>
    Number(
      (priceConfig.value.find((x) => normKey(x.serviceKey) === normKey(key))?.agentPrice ??
        priceConfig.value.find((x) => normKey(x.serviceKey) === normKey(key))?.price ??
        0) ||
        0
    )

  function stateLabel(s: unknown) {
    const v = String(s ?? '')
    return v === '1' ? '处理中' : v === '2' ? '已完成' : v === '3' ? '失败' : '待处理'
  }
  function stateTagType(s: unknown) {
    const v = String(s ?? '')
    return v === '2' ? 'success' : v === '3' ? 'danger' : v === '1' ? 'warning' : 'info'
  }

  async function refreshPriceConfig() {
    const d = await fetchZwlwPrice()
    priceConfig.value = Array.isArray(d?.priceConfig) ? d.priceConfig : []
    if (!paperServiceOptions.value.find((x) => x.serviceKey === paperForm.serviceKey))
      paperForm.serviceKey = paperServiceOptions.value[0]?.serviceKey || 'zhiwen6000'
  }
  async function loadList() {
    const d = await fetchZwlwList({
      page: pagination.page,
      size: pagination.size,
      title: query.title || undefined,
      shopname: query.shopname || undefined,
      studentName: query.studentName || undefined,
      state: query.state || undefined
    })
    list.value = rowsOf(d)
    pagination.total = Number(d?.total || 0)
    pagination.page = Number(d?.page || pagination.page)
    pagination.size = Number(d?.size || pagination.size)
  }
  async function refreshAll() {
    loading.value = true
    try {
      await Promise.all([refreshPriceConfig(), loadList()])
    } finally {
      loading.value = false
    }
  }
  function openTitleDialog() {
    titleDialogVisible.value = true
    titleDirection.value = paperForm.major || ''
    titleOptions.value = []
    selectedTitle.value = ''
  }
  async function handleGenerateTitles() {
    const direction = titleDirection.value.trim() || paperForm.major.trim()
    if (!direction) {
      ElMessage.warning('请输入专业方向')
      return
    }
    titleGenerating.value = true
    try {
      const d = await generateZwlwTitles({ direction, major: direction, count: 8 })
      const t = d?.titles || d?.data?.titles || []
      titleOptions.value = Array.isArray(t) ? t.map((x: any) => String(x || '')) : []
      if (!titleOptions.value.length) ElMessage.warning('上游未返回可用标题')
    } finally {
      titleGenerating.value = false
    }
  }
  function useSelectedTitle() {
    if (!selectedTitle.value) return
    paperForm.title = selectedTitle.value
    titleDialogVisible.value = false
  }

  function stopOutlineTimer() {
    if (outlineTimer) {
      clearInterval(outlineTimer)
      outlineTimer = null
    }
  }
  function normalizeOutline(data: any): OutlineChapter[] {
    const chapters = Array.isArray(data?.chapters) ? data.chapters : Array.isArray(data) ? data : []
    return chapters.map((c: any) => ({
      chapter_title: firstText(c?.chapter_title, c?.chapterTitle),
      chapter_desc: firstText(c?.chapter_desc, c?.chapterDesc),
      sections: Array.isArray(c?.sections)
        ? c.sections.map((s: any) => ({
            section_title: firstText(s?.section_title, s?.sectionTitle),
            section_desc: firstText(s?.section_desc, s?.sectionDesc),
            sub_sections: Array.isArray(s?.sub_sections) ? s.sub_sections : []
          }))
        : []
    }))
  }
  function applyOutline(payload: any) {
    const src = payload?.data ?? payload
    outlineChapters.value = normalizeOutline(src)
    showOutline.value = outlineChapters.value.length > 0
  }
  async function checkOutlineProgress() {
    if (!outlineOrderId.value) return
    const d = await fetchZwlwOutlineStatus(outlineOrderId.value)
    const msg = String(d?.msg || d?.data?.msg || '').toLowerCase()
    if (msg === 'processing' || msg === 'pending' || msg === 'running') return
    applyOutline(d)
    outlineLoading.value = false
    stopOutlineTimer()
  }
  async function handleGenerateOutline() {
    if (!paperForm.title.trim()) {
      ElMessage.warning('请先填写论文标题')
      return
    }
    stopOutlineTimer()
    showOutline.value = true
    outlineLoading.value = true
    const d = await generateZwlwOutline({
      title: paperForm.title.trim(),
      customRequirements: paperForm.requires.trim(),
      wordCount: wordCountByKey(paperForm.serviceKey)
    })
    outlineOrderId.value = firstText(d?.orderId, d?.id, d?.msg, d?.data?.id)
    if (d?.data?.chapters || d?.chapters) {
      applyOutline(d)
      outlineLoading.value = false
      return
    }
    if (!outlineOrderId.value) {
      outlineLoading.value = false
      ElMessage.warning('缺少提纲任务ID')
      return
    }
    outlineTimer = window.setInterval(() => {
      void checkOutlineProgress()
    }, 3000)
    ElMessage.success('提纲任务已提交')
  }
  async function handleCheckOutlineNow() {
    if (!outlineOrderId.value) {
      ElMessage.warning('缺少任务ID')
      return
    }
    outlineChecking.value = true
    try {
      await checkOutlineProgress()
      ElMessage.info(outlineLoading.value ? '仍在处理中' : '提纲已更新')
    } finally {
      outlineChecking.value = false
    }
  }

  function addChapter() {
    outlineChapters.value.push({
      chapter_title: '',
      chapter_desc: '',
      sections: [{ section_title: '', section_desc: '', sub_sections: [] }]
    })
    showOutline.value = true
  }
  function removeChapter(i: number) {
    outlineChapters.value.splice(i, 1)
    if (!outlineChapters.value.length) showOutline.value = false
  }
  function addSection(i: number) {
    const c = outlineChapters.value[i]
    if (!c) return
    c.sections.push({ section_title: '', section_desc: '', sub_sections: [] })
  }
  function removeSection(ci: number, si: number) {
    const c = outlineChapters.value[ci]
    if (!c) return
    c.sections.splice(si, 1)
    if (!c.sections.length)
      c.sections.push({ section_title: '', section_desc: '', sub_sections: [] })
  }

  function validateOutline() {
    if (!outlineChapters.value.length) {
      ElMessage.warning('请先生成提纲')
      return false
    }
    for (const c of outlineChapters.value) {
      if (!c.chapter_title.trim()) {
        ElMessage.warning('章节标题不能为空')
        return false
      }
      for (const s of c.sections)
        if (!s.section_title.trim()) {
          ElMessage.warning('小节标题不能为空')
          return false
        }
    }
    return true
  }
  function tigang() {
    return {
      chapters: outlineChapters.value.map((c) => ({
        chapter_title: c.chapter_title.trim(),
        chapter_desc: c.chapter_desc.trim(),
        sections: c.sections.map((s) => ({
          section_title: s.section_title.trim(),
          section_desc: s.section_desc.trim(),
          sub_sections: Array.isArray(s.sub_sections) ? s.sub_sections : []
        }))
      }))
    }
  }
  async function handleSubmitPaper() {
    if (!paperForm.title.trim()) {
      ElMessage.warning('请输入论文标题')
      return
    }
    if (!validateOutline()) return
    paperSubmitting.value = true
    try {
      const p: Record<string, any> = {
        serviceKey: paperForm.serviceKey,
        shopcode: wordCountByKey(paperForm.serviceKey),
        title: String(paperForm.title).replace(/[^\u4e00-\u9fa5a-zA-Z0-9]/g, ''),
        studentName: paperForm.studentName.trim(),
        major: paperForm.major.trim(),
        requires: paperForm.requires.trim(),
        rws: paperForm.rws ? 1 : 0,
        ktbg: paperForm.ktbg ? 1 : 0,
        jiangchong: paperForm.jiangchong ? 1 : 0,
        tigang: JSON.stringify(tigang())
      }
      if (selectedTemplateFormat.value) p.format = selectedTemplateFormat.value
      const d = await submitZwlwPaper(p)
      ElMessage.success(`下单成功${d?.orderId ? `，订单号：${d.orderId}` : ''}`)
      await loadList()
      resetPaper()
    } finally {
      paperSubmitting.value = false
    }
  }
  function resetPaper() {
    paperForm.serviceKey = paperServiceOptions.value[0]?.serviceKey || 'zhiwen6000'
    paperForm.title = ''
    paperForm.studentName = ''
    paperForm.major = ''
    paperForm.requires = ''
    paperForm.rws = false
    paperForm.ktbg = false
    paperForm.jiangchong = false
    paperForm.format = ''
    selectedTemplateName.value = ''
    selectedTemplateFormat.value = ''
    outlineOrderId.value = ''
    showOutline.value = false
    outlineChapters.value = []
    stopOutlineTimer()
  }

  function openTemplateDialog() {
    templateDialogVisible.value = true
    if (!templateRows.value.length) void loadTemplateList()
  }
  function openAddTemplateDialog() {
    addTemplateDialogVisible.value = true
    addTemplateForm.name = ''
    addTemplateForm.isPublic = 1
    addTemplateForm.coverUrl = ''
    uploadedTemplateFileName.value = ''
    templateUploadRef.value?.clearFiles()
  }
  function templateVisibleText(row: Record<string, any>) {
    return Number(row?.isPublic ?? row?.is_public ?? 0) === 1 ? '公有' : '我的'
  }
  async function loadTemplateList() {
    templateLoading.value = true
    try {
      const params: Record<string, any> = {
        pageNum: templatePager.pageNum,
        pageSize: templatePager.pageSize,
        name: templateQuery.name || undefined
      }
      if (templateQuery.type === 'public') params.isPublic = 1
      if (templateQuery.type === 'mine') params.isPublic = 0
      const d = await fetchZwlwTemplateList(params)
      const rows = rowsOf(d)
      templateRows.value = rows
      templatePager.total = Number(d?.total || d?.data?.total || rows.length)
    } finally {
      templateLoading.value = false
    }
  }
  async function searchTemplates() {
    templatePager.pageNum = 1
    await loadTemplateList()
  }
  async function onTemplateSizeChange() {
    templatePager.pageNum = 1
    await loadTemplateList()
  }
  function onTemplateCurrentChange(row: Record<string, any> | null) {
    currentTemplateRow.value = row
  }
  function confirmTemplateSelect() {
    if (!currentTemplateRow.value) {
      ElMessage.warning('请选择模板')
      return
    }
    selectedTemplateName.value = firstText(
      currentTemplateRow.value.name,
      currentTemplateRow.value.title,
      currentTemplateRow.value.templateName,
      '未命名模板'
    )
    const f = currentTemplateRow.value.formatSettings ?? currentTemplateRow.value.format ?? ''
    selectedTemplateFormat.value = typeof f === 'string' ? f : JSON.stringify(f || {})
    paperForm.format = selectedTemplateFormat.value
    templateDialogVisible.value = false
    ElMessage.success(`已选择模板：${selectedTemplateName.value}`)
  }

  async function handleTemplateUploadChange(file: UploadFile) {
    const raw = file.raw
    if (!raw) return
    templateUploadLoading.value = true
    try {
      const d = await uploadZwlwTemplateCover(raw)
      const coverUrl = firstText(d?.url, d?.data?.url, d?.msg)
      if (!coverUrl) {
        ElMessage.warning('上传接口未返回文件地址')
        return
      }
      addTemplateForm.coverUrl = coverUrl
      uploadedTemplateFileName.value = raw.name
      if (!addTemplateForm.name.trim())
        addTemplateForm.name = raw.name.replace(/\.(doc|docx)$/i, '')
      ElMessage.success('模板文件上传成功')
    } finally {
      templateUploadLoading.value = false
      templateUploadRef.value?.clearFiles()
    }
  }
  async function handleSaveTemplate() {
    if (!addTemplateForm.name.trim()) {
      ElMessage.warning('模板名称不能为空')
      return
    }
    if (!addTemplateForm.coverUrl.trim()) {
      ElMessage.warning('请先上传模板文件')
      return
    }
    templateSaving.value = true
    try {
      const fs = {
        ...DEFAULT_TEMPLATE_FORMAT_SETTINGS,
        cover: {
          ...DEFAULT_TEMPLATE_FORMAT_SETTINGS.cover,
          coverUrl: addTemplateForm.coverUrl,
          coverFileName: uploadedTemplateFileName.value
        }
      }
      await saveZwlwTemplate({
        name: addTemplateForm.name.trim(),
        coverUrl: addTemplateForm.coverUrl,
        imgString: '',
        formatSettings: JSON.stringify(fs),
        isPublic: addTemplateForm.isPublic
      })
      ElMessage.success('模板创建成功')
      addTemplateDialogVisible.value = false
      templateDialogVisible.value = true
      templatePager.pageNum = 1
      await loadTemplateList()
    } finally {
      templateSaving.value = false
    }
  }

  function onDedupFileChange(file: UploadFile) {
    const f = file.raw || null
    dedupFile.value = f
    dedupForm.wordCount = 0
    dedupFileName.value = f?.name || ''
    dedupFileSize.value = f ? `${(f.size / 1024).toFixed(2)}KB` : ''
  }
  async function handleCountWords() {
    if (!dedupFile.value) {
      ElMessage.warning('请先选择文件')
      return
    }
    const d = await countZwlwWords(dedupFile.value)
    dedupForm.wordCount = Number(d?.wordCount || 0)
    ElMessage.success('字数统计完成')
  }
  async function handleSubmitFileDedup() {
    if (!dedupFile.value) {
      ElMessage.warning('请先上传文件')
      return
    }
    if (!dedupForm.jiangchong && !dedupForm.aigc) {
      ElMessage.warning('请至少选择一个处理项')
      return
    }
    dedupSubmitting.value = true
    try {
      const d = await submitZwlwDedupFile(
        {
          wordCount: dedupForm.wordCount || undefined,
          jiangchong: dedupForm.jiangchong ? 1 : 0,
          aigc: dedupForm.aigc ? 1 : 0
        },
        dedupFile.value
      )
      ElMessage.success(`提交成功，订单号：${String(d?.orderId || '-')}`)
      await loadList()
    } finally {
      dedupSubmitting.value = false
    }
  }
  async function handleTextRewrite(aigcMode: boolean) {
    if (!textDedupContent.value.trim()) {
      ElMessage.warning('请先输入文本')
      return
    }
    textDedupSubmitting.value = true
    try {
      const d = aigcMode
        ? await submitZwlwTextRewriteAigc({ content: textDedupContent.value.trim() })
        : await submitZwlwTextRewrite({ content: textDedupContent.value.trim() })
      textDedupResult.value = String(d?.content || '')
      ElMessage.success('处理完成')
      await loadList()
    } finally {
      textDedupSubmitting.value = false
    }
  }
  function clearTextDedup() {
    textDedupContent.value = ''
    textDedupResult.value = ''
  }

  async function handleSubmitParaEdit() {
    if (!paraForm.content.trim()) {
      ElMessage.warning('请先输入原文')
      return
    }
    paraSubmitting.value = true
    try {
      const d = await submitZwlwParaEdit({
        content: paraForm.content.trim(),
        yijian: paraForm.yijian.trim()
      })
      paraResult.value = String(d?.content || '')
      ElMessage.success('处理完成')
      await loadList()
    } finally {
      paraSubmitting.value = false
    }
  }

  const resolveOrderId = (row: Record<string, any>) => firstText(row.order_id, row.id)
  const resolveAddonId = (row: Record<string, any>, key: 'rws' | 'ktbg') =>
    firstText(
      row[key],
      row[`${key}Id`],
      row[`${key}_id`],
      row[`${key}OrderId`],
      row[`${key}_order_id`]
    )
  function hasAddonFile(row: Record<string, any>, key: 'rws' | 'ktbg') {
    const v = resolveAddonId(row, key).toLowerCase()
    return !!v && v !== '0' && v !== 'null' && v !== 'undefined'
  }
  function isMainPaperOrder(row: Record<string, any>) {
    const code = normKey(firstText(row.shopcode, row.local_shopcode))
    return MAIN_KEYS.includes(code) || /^\d{4,6}$/.test(code)
  }
  async function openDownload(orderId: string, fileName: string) {
    if (!orderId) {
      ElMessage.warning('缺少订单ID')
      return
    }
    const d = await fetchZwlwDownload({ orderId, fileName })
    const url = firstText(d?.url, d?.msg)
    if (!url) {
      ElMessage.warning('未获取到下载链接')
      return
    }
    window.open(url, '_blank')
  }
  async function handleDownload(row: Record<string, any>) {
    await openDownload(resolveOrderId(row), firstText(row.title, 'paper'))
  }
  async function handleTaskbookAction(row: Record<string, any>) {
    if (!isMainPaperOrder(row)) {
      ElMessage.warning('仅论文主商品支持该操作')
      return
    }
    const aid = resolveAddonId(row, 'rws')
    if (aid && hasAddonFile(row, 'rws')) {
      await openDownload(aid, `taskbook-${firstText(row.title, 'paper')}`)
      return
    }
    await handleGenerateTaskbook(row)
  }
  async function handleProposalAction(row: Record<string, any>) {
    if (!isMainPaperOrder(row)) {
      ElMessage.warning('仅论文主商品支持该操作')
      return
    }
    const aid = resolveAddonId(row, 'ktbg')
    if (aid && hasAddonFile(row, 'ktbg')) {
      await openDownload(aid, `proposal-${firstText(row.title, 'paper')}`)
      return
    }
    await handleGenerateProposal(row)
  }
  async function handleGenerateTaskbook(row: Record<string, any>) {
    if (!isMainPaperOrder(row)) {
      ElMessage.warning('仅论文主商品支持该操作')
      return
    }
    const orderId = resolveOrderId(row)
    if (!orderId) {
      ElMessage.warning('缺少订单ID')
      return
    }
    await generateZwlwTaskbook({ orderId, id: orderId })
    ElMessage.success('任务书生成已提交')
    await loadList()
  }
  async function handleGenerateProposal(row: Record<string, any>) {
    if (!isMainPaperOrder(row)) {
      ElMessage.warning('仅论文主商品支持该操作')
      return
    }
    const orderId = resolveOrderId(row)
    if (!orderId) {
      ElMessage.warning('缺少订单ID')
      return
    }
    await generateZwlwProposal({ orderId, id: orderId })
    ElMessage.success('开题报告生成已提交')
    await loadList()
  }

  async function handleSearch() {
    pagination.page = 1
    await loadList()
  }
  async function handleResetQuery() {
    query.title = ''
    query.shopname = ''
    query.studentName = ''
    query.state = ''
    pagination.page = 1
    await loadList()
  }
  async function handleSizeChange() {
    pagination.page = 1
    await loadList()
  }

  onMounted(() => {
    void refreshAll()
  })
  onBeforeUnmount(() => {
    stopOutlineTimer()
  })
</script>

<style scoped lang="scss">
  .zwlw-page {
    .outline-wrap {
      max-height: 720px;
      overflow: auto;
    }
    .chapter-item {
      border: 1px solid var(--el-border-color-light);
      border-radius: 8px;
      padding: 10px;
      margin-bottom: 10px;
    }
    .section-item {
      margin-top: 8px;
      border: 1px dashed var(--el-border-color);
      border-radius: 6px;
      padding: 8px;
    }
    .addon-box {
      width: 100%;
      border: 1px solid var(--el-border-color);
      border-radius: 8px;
      padding: 10px;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
    .addon-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }
    .head-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }
    .pager-wrap {
      margin-top: 12px;
      display: flex;
      justify-content: center;
    }
    .muted {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
    .title-list {
      display: grid;
      grid-template-columns: 1fr;
      gap: 6px;
      max-height: 320px;
      overflow: auto;
    }
    .mt8 {
      margin-top: 8px;
    }
    .mt12 {
      margin-top: 12px;
    }
    .tr {
      text-align: right;
    }
  }
</style>
