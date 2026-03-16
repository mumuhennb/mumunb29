<template>
  <div class="bzzx-page" v-loading="loading">
    <ElCard shadow="never" class="help-card">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="card-title">帮助中心</span>
          </div>
          <ElButton :icon="RefreshRight" text @click="loadDocs(true)">刷新</ElButton>
        </div>
      </template>

      <div class="toolbar">
        <ElInput
          v-model.trim="searchKeyword"
          clearable
          placeholder="搜索问题标题或内容"
          class="search-input"
        >
          <template #prefix>
            <ElIcon><Search /></ElIcon>
          </template>
        </ElInput>

        <ElRadioGroup v-model="activeTab" size="small">
          <ElRadioButton label="all">全部问题</ElRadioButton>
          <ElRadioButton label="recent">最近更新</ElRadioButton>
        </ElRadioGroup>
      </div>

      <ElAlert
        v-if="tipsText"
        :title="tipsText"
        type="info"
        :closable="false"
        show-icon
        class="tips-alert"
      />

      <div v-if="!filteredDocs.length" class="empty-text">暂无帮助内容</div>

      <ElCollapse v-else v-model="activeNames" class="help-collapse">
        <ElCollapseItem
          v-for="item in filteredDocs"
          :key="item.id"
          :name="String(item.id)"
          class="help-item"
        >
          <template #title>
            <div class="item-title-wrap">
              <span class="item-title">{{ item.title || '-' }}</span>
            </div>
          </template>

          <div class="item-meta">更新时间：{{ item.upTime || '-' }}</div>
          <div class="item-content" v-html="item.content || ''"></div>
        </ElCollapseItem>
      </ElCollapse>

      <div class="contact-box">
        <p>说明：若未找到答案，请联系平台管理员或反馈至工单渠道。</p>
      </div>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import { fetchBzzxList, type BzzxItem } from '@/api/djbz/bzzxapi'

  defineOptions({ name: 'DjbzBzzx' })

  type HelpTab = 'all' | 'recent'

  const loading = ref(false)
  const docs = ref<BzzxItem[]>([])
  const activeNames = ref<string[]>([])
  const searchKeyword = ref('')
  const activeTab = ref<HelpTab>('all')
  const tipsText = ref('')

  const filteredDocs = computed(() => {
    const keyword = searchKeyword.value.trim().toLowerCase()
    let rows = docs.value.filter((item) => {
      const title = String(item.title || '').toLowerCase()
      const content = String(item.content || '').toLowerCase()
      return !keyword || title.includes(keyword) || content.includes(keyword)
    })

    if (activeTab.value === 'recent') {
      rows = [...rows]
        .sort((a, b) => new Date(b.upTime || '').getTime() - new Date(a.upTime || '').getTime())
        .slice(0, 20)
    }

    return rows
  })

  watch(filteredDocs, (rows) => {
    const ids = rows.map((item) => String(item.id))
    activeNames.value = activeNames.value.filter((name) => ids.includes(name))
    if (!activeNames.value.length) {
      activeNames.value = ids
    }
  })

  onMounted(async () => {
    await loadDocs(false)
  })

  const loadDocs = async (showMessage: boolean) => {
    loading.value = true
    tipsText.value = ''
    try {
      const pageData = await fetchBzzxList({
        page: 1,
        size: 200,
        type: '1'
      })

      docs.value = pageData.records.filter((item) => String(item.status || '0') !== '0')
      activeNames.value = docs.value.map((item) => String(item.id))
      if (showMessage) {
        ElMessage.success('帮助中心已刷新')
      }
      if (!docs.value.length) {
        tipsText.value = '当前暂无已发布的帮助内容。'
      }
    } catch (error: unknown) {
      docs.value = []
      activeNames.value = []
      tipsText.value = '帮助内容加载失败，请稍后重试。'
      if (error instanceof Error && error.message) {
        ElMessage.error(error.message)
      } else {
        ElMessage.error('网络请求错误')
      }
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped lang="scss">
  .bzzx-page {
    padding-bottom: 8px;
  }

  .help-card {
    :deep(.el-card__body) {
      padding-top: 10px;
    }
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .header-left {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .card-title {
    color: var(--el-text-color-primary);
    font-size: 18px;
    font-weight: 600;
  }

  .toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .search-input {
    max-width: 380px;
  }

  .tips-alert {
    margin-bottom: 12px;
  }

  .empty-text {
    color: var(--el-color-success);
    font-size: 13px;
  }

  .help-collapse {
    border-top: none;
    border-bottom: 1px solid var(--el-border-color-light);
  }

  .help-item {
    :deep(.el-collapse-item__header) {
      height: 50px;
      padding: 0 12px;
      background: var(--el-fill-color-light);
      color: var(--el-text-color-primary);
      border-radius: 2px;
      font-size: 15px;
      font-weight: 500;
      line-height: 1;
      border-bottom: 1px solid var(--el-border-color-lighter);
    }

    :deep(.el-collapse-item__arrow) {
      margin-right: 10px;
    }

    :deep(.el-collapse-item__content) {
      padding: 14px 16px 18px;
      color: var(--el-text-color-regular);
      line-height: 1.8;
    }
  }

  .item-title-wrap {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-size: 15px;
  }

  .item-title {
    color: var(--el-text-color-primary);
    font-size: 15px;
    font-weight: 500;
    line-height: 1.2;
  }

  .item-views {
    color: var(--el-color-success);
    font-size: 13px;
    font-weight: 500;
    line-height: 1;
  }

  .item-meta {
    margin-bottom: 10px;
    color: var(--el-color-success);
    font-size: 13px;
    font-weight: 500;
  }

  .item-content {
    color: var(--el-text-color-primary);
    font-size: 14px;
    line-height: 1.85;
    word-break: break-word;
  }

  .contact-box {
    margin-top: 14px;
    padding: 10px 12px;
    border-radius: 6px;
    background: var(--el-fill-color-lighter);
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  @media (max-width: 768px) {
    .toolbar {
      align-items: stretch;
      flex-direction: column;
    }

    .search-input {
      max-width: none;
    }

    .help-item {
      :deep(.el-collapse-item__header) {
        padding: 0 10px;
      }
    }

    .item-title-wrap {
      font-size: 14px;
    }

    .item-title {
      font-size: 14px;
    }

    .item-views,
    .item-meta {
      font-size: 12px;
    }

    .item-content {
      font-size: 13px;
      line-height: 1.75;
    }
  }
</style>
