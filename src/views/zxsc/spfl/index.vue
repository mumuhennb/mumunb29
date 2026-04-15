<template>
  <div class="zxcz-spfl-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            placeholder="CID / 商品名"
            clearable
            style="width: min(240px, 62vw)"
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="分类">
          <ElSelect v-model="query.fenlei" clearable style="width: min(220px, 56vw)" placeholder="全部分类">
            <ElOption
              v-for="item in categoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.status" clearable style="width: min(140px, 38vw)" placeholder="全部状态">
            <ElOption label="上架" :value="1" />
            <ElOption label="下架" :value="0" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard
      shadow="never"
      class="table-card art-table-card spfl-table-card"
      :style="{ 'margin-top': showSearchBar ? '12px' : '0' }"
    >
      <template #header>
        <div class="table-head">
          <h3>商品分类与售价配置</h3>
          <ElSpace>
            <ElTag type="info">总数 {{ pagination.total }}</ElTag>
            <ElTag type="success">已选 {{ selectedRows.length }}</ElTag>
          </ElSpace>
        </div>
      </template>

      <div class="table-toolbar">
        <ArtTableHeader
          v-model:columns="columnChecks"
          v-model:showSearchBar="showSearchBar"
          :loading="loading"
          fullClass="spfl-table-card"
          layout="search,refresh,size,fullscreen,columns,settings"
          @refresh="handleRefresh"
        >
          <template #left>
            <ElSpace wrap>
              <ElDropdown @command="handleBatchCommand">
                <ElButton type="primary">
                  批量操作
                  <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
                </ElButton>
                <template #dropdown>
                  <ElDropdownMenu>
                    <ElDropdownItem command="up" :disabled="!selectedRows.length">批量上架</ElDropdownItem>
                    <ElDropdownItem command="down" :disabled="!selectedRows.length">批量下架</ElDropdownItem>
                    <ElDropdownItem command="increase" :disabled="!selectedRows.length">批量加价</ElDropdownItem>
                    <ElDropdownItem command="restoreSelected" :disabled="!selectedRows.length">
                      恢复默认(选中)
                    </ElDropdownItem>
                    <ElDropdownItem command="restoreAll" divided>恢复默认(全部)</ElDropdownItem>
                  </ElDropdownMenu>
                </template>
              </ElDropdown>
            </ElSpace>
          </template>
        </ArtTableHeader>
      </div>

      <ArtTable
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        row-key="cid"
        empty-text="暂无商品数据"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="operation-actions">
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="view" icon="ri:refresh-line" @click="handleRestoreRow(row)" />
          </div>
        </template>

        <template #costPrice="{ row }">
          {{ formatMoney(row.costPrice) }}
        </template>

        <template #salePrice="{ row }">
          <span class="sale-price">{{ formatMoney(row.salePrice) }}</span>
        </template>

        <template #status="{ row }">
          <ElTag :type="Number(row.status) === 1 ? 'success' : 'info'">
            {{ Number(row.status) === 1 ? '上架' : '下架' }}
          </ElTag>
        </template>

        <template #customized="{ row }">
          <ElTag :type="row.customized ? 'success' : 'info'" effect="plain">
            {{ row.customized ? '自定义' : '默认' }}
          </ElTag>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog v-model="edit.visible" width="520px" title="编辑商品">
      <ElForm label-width="90px">
        <ElFormItem label="CID">
          <ElInput :model-value="String(edit.form.cid || '')" readonly />
        </ElFormItem>
        <ElFormItem label="基础名称">
          <ElInput :model-value="edit.baseName" readonly />
        </ElFormItem>
        <ElFormItem label="展示名称">
          <ElInput v-model.trim="edit.form.title" maxlength="255" show-word-limit />
        </ElFormItem>
        <ElFormItem label="售价">
          <ElInputNumber
            v-model="edit.form.salePrice"
            :min="0"
            :step="0.01"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </ElFormItem>
        <ElFormItem label="排序">
          <ElInputNumber
            v-model="edit.form.sort"
            :min="0"
            :step="1"
            controls-position="right"
            style="width: 100%"
          />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElRadioGroup v-model="edit.form.status">
            <ElRadio :value="1">上架</ElRadio>
            <ElRadio :value="0">下架</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
      </ElForm>

      <template #footer>
        <ElButton @click="edit.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="edit.submitting" @click="handleSaveEdit">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="increase.visible" width="420px" title="批量加价">
      <ElForm label-width="84px">
        <ElFormItem label="加价模式">
          <ElRadioGroup v-model="increase.form.mode">
            <ElRadio value="fixed">固定金额</ElRadio>
            <ElRadio value="percent">百分比</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
        <ElFormItem :label="increase.form.mode === 'fixed' ? '金额' : '比例(%)'">
          <ElInputNumber
            v-model="increase.form.value"
            :min="0"
            :step="0.01"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </ElFormItem>
      </ElForm>

      <template #footer>
        <ElButton @click="increase.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="increase.submitting" @click="handleSubmitIncrease">确定</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { useWindowSize } from '@vueuse/core'
  import { computed, onMounted, reactive, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { ArrowDown, RefreshRight, Search } from '@element-plus/icons-vue'
  import type { ColumnOption } from '@/types/component'
  import {
    batchSpflIncreasePrice,
    batchSpflStatus,
    fetchSpflCategories,
    fetchSpflList,
    restoreSpflDefault,
    saveSpflItem,
    type SpflCategory,
    type SpflItem
  } from '@/api/zxcz/spflapi'

  defineOptions({ name: 'ZxczSpfl' })

  const loading = ref(false)
  const { width } = useWindowSize()
  const isMobile = computed(() => width.value <= 768)
  const showSearchBar = ref(typeof window !== 'undefined' ? window.innerWidth <= 768 : false)
  const list = ref<SpflItem[]>([])
  const categories = ref<SpflCategory[]>([])
  const selectedRows = ref<SpflItem[]>([])

  const query = reactive({
    keyword: '',
    fenlei: undefined as string | undefined,
    status: undefined as number | undefined
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<SpflItem>[]>([
    { type: 'selection', width: 46, disabled: true },
    { prop: 'operation', label: '操作', width: 156, align: 'center', useSlot: true, disabled: true },
    { prop: 'cid', label: 'CID', width: 88, align: 'center' },
    { prop: 'fenleiName', label: '分类', width: 160, showOverflowTooltip: true },
    { prop: 'baseName', label: '基础名称', minWidth: 220, showOverflowTooltip: true },
    { prop: 'title', label: '展示名称', minWidth: 220, showOverflowTooltip: true },
    { prop: 'costPrice', label: '成本价', width: 110, align: 'right', useSlot: true },
    { prop: 'salePrice', label: '售价', width: 110, align: 'right', useSlot: true },
    { prop: 'sort', label: '排序', width: 90, align: 'center' },
    { prop: 'status', label: '状态', width: 88, align: 'center', useSlot: true },
    { prop: 'customized', label: '配置来源', width: 96, align: 'center', useSlot: true }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  const edit = reactive({
    visible: false,
    submitting: false,
    baseName: '',
    form: {
      cid: 0,
      title: '',
      salePrice: 0,
      sort: 0,
      status: 1 as 0 | 1
    }
  })

  const increase = reactive({
    visible: false,
    submitting: false,
    form: {
      mode: 'fixed' as 'fixed' | 'percent',
      value: 0
    }
  })

  const categoryOptions = computed(() =>
    categories.value.map((item) => ({
      value: String(item.id),
      label: item.name
    }))
  )

  const selectedIds = computed(() =>
    selectedRows.value.map((item) => Number(item.cid)).filter((id) => Number.isFinite(id) && id > 0)
  )

  watch(
    isMobile,
    (mobile) => {
      if (mobile) showSearchBar.value = true
    },
    { immediate: true }
  )

  onMounted(async () => {
    await Promise.all([loadCategories(), loadList(false, false)])
  })

  async function loadCategories() {
    try {
      const data = await fetchSpflCategories()
      categories.value = Array.isArray(data?.list) ? data.list : []
    } catch (error: any) {
      ElMessage.error(error?.message || '分类加载失败')
    }
  }

  async function loadList(resetPage = false, withLoading = true) {
    if (resetPage) {
      pagination.current = 1
    }
    if (withLoading) {
      loading.value = true
    }
    try {
      const data = await fetchSpflList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        fenlei: query.fenlei,
        status: query.status,
        _t: Date.now()
      })
      list.value = Array.isArray(data?.list) ? data.list : []
      pagination.total = Number(data?.total || 0)
      selectedRows.value = []
    } catch (error: any) {
      ElMessage.error(error?.message || '商品列表加载失败')
    } finally {
      if (withLoading) {
        loading.value = false
      }
    }
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.fenlei = undefined
    query.status = undefined
    await loadList(true)
  }

  async function handleRefresh() {
    await loadList()
  }

  async function handleCurrentChange(current: number) {
    pagination.current = current
    await loadList()
  }

  async function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  function handleSelectionChange(rows: SpflItem[]) {
    selectedRows.value = rows
  }

  function openEditDialog(row: SpflItem) {
    edit.visible = true
    edit.baseName = String(row.baseName || '')
    edit.form.cid = Number(row.cid || 0)
    edit.form.title = String(row.title || '')
    edit.form.salePrice = toNumber(row.salePrice)
    edit.form.sort = Number(row.sort || 0)
    edit.form.status = Number(row.status) === 0 ? 0 : 1
  }

  async function handleSaveEdit() {
    if (!edit.form.cid) {
      ElMessage.warning('CID 无效')
      return
    }
    if (edit.form.salePrice < 0) {
      ElMessage.warning('售价不能小于 0')
      return
    }
    edit.submitting = true
    try {
      const res = await saveSpflItem({
        cid: edit.form.cid,
        title: edit.form.title,
        price: Number(edit.form.salePrice.toFixed(2)),
        sort: edit.form.sort,
        status: edit.form.status
      })
      ElMessage.success(res?.msg || '保存成功')
      edit.visible = false
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '保存失败')
    } finally {
      edit.submitting = false
    }
  }

  async function handleBatchStatus(status: 0 | 1) {
    if (!selectedIds.value.length) {
      ElMessage.warning('请先选择商品')
      return
    }
    try {
      const res = await batchSpflStatus({
        cids: selectedIds.value,
        status
      })
      ElMessage.success(res?.msg || '批量更新成功')
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '批量更新失败')
    }
  }

  async function handleBatchCommand(command: string | number | object) {
    const action = String(command)
    if (action === 'up') {
      await handleBatchStatus(1)
      return
    }
    if (action === 'down') {
      await handleBatchStatus(0)
      return
    }
    if (action === 'increase') {
      openIncreaseDialog()
      return
    }
    if (action === 'restoreSelected') {
      await handleRestoreSelected()
      return
    }
    if (action === 'restoreAll') {
      await handleRestoreAll()
    }
  }

  function openIncreaseDialog() {
    if (!selectedIds.value.length) {
      ElMessage.warning('请先选择商品')
      return
    }
    increase.form.mode = 'fixed'
    increase.form.value = 0
    increase.visible = true
  }

  async function handleSubmitIncrease() {
    if (!selectedIds.value.length) {
      ElMessage.warning('请先选择商品')
      return
    }
    if (increase.form.value <= 0) {
      ElMessage.warning('加价值必须大于 0')
      return
    }
    increase.submitting = true
    try {
      const res = await batchSpflIncreasePrice({
        cids: selectedIds.value,
        mode: increase.form.mode,
        value: Number(increase.form.value.toFixed(2))
      })
      ElMessage.success(res?.msg || '批量加价成功')
      increase.visible = false
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '批量加价失败')
    } finally {
      increase.submitting = false
    }
  }

  async function handleRestoreRow(row: SpflItem) {
    try {
      await ElMessageBox.confirm(`确认恢复 CID ${row.cid} 为默认配置？`, '恢复默认', { type: 'warning' })
    } catch {
      return
    }
    try {
      const res = await restoreSpflDefault({ cids: [Number(row.cid)] })
      ElMessage.success(res?.msg || '已恢复默认')
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '恢复默认失败')
    }
  }

  async function handleRestoreSelected() {
    if (!selectedIds.value.length) {
      ElMessage.warning('请先选择商品')
      return
    }
    try {
      await ElMessageBox.confirm(`确认恢复选中的 ${selectedIds.value.length} 个商品为默认配置？`, '恢复默认', {
        type: 'warning'
      })
    } catch {
      return
    }
    try {
      const res = await restoreSpflDefault({ cids: selectedIds.value })
      ElMessage.success(res?.msg || '已恢复默认')
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '恢复默认失败')
    }
  }

  async function handleRestoreAll() {
    try {
      await ElMessageBox.confirm('确认恢复当前账号全部商品为默认配置？', '恢复默认(全部)', {
        type: 'warning'
      })
    } catch {
      return
    }
    try {
      const res = await restoreSpflDefault({})
      ElMessage.success(res?.msg || '已恢复默认')
      await loadList()
    } catch (error: any) {
      ElMessage.error(error?.message || '恢复默认失败')
    }
  }

  function toNumber(value: number | string) {
    const num = Number(value || 0)
    return Number.isFinite(num) ? num : 0
  }

  function formatMoney(value: number | string) {
    return toNumber(value).toFixed(2)
  }
</script>

<style scoped lang="scss">
  .zxcz-spfl-page {
    padding-bottom: 8px;
    display: flex;
    flex-direction: column;
  }

  .search-card {
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
  }

  .search-form {
    margin-bottom: -12px;
  }

  .table-card {
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);

    :deep(.el-card__body) {
      padding-top: 12px;
    }
  }

  .table-toolbar {
    margin-bottom: 12px;
  }

  .table-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;

    h3 {
      margin: 0;
      color: #1f2b45;
      font-size: 16px;
      font-weight: 700;
    }
  }

  .operation-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .sale-price {
    color: #0f766e;
    font-weight: 600;
  }

  @media (max-width: 768px) {
    .search-form {
      margin-bottom: 0;
    }

    :deep(.el-form--inline .el-form-item) {
      width: 100%;
      margin-right: 0;
    }

    :deep(.el-form--inline .el-form-item__content) {
      width: 100%;
    }

    .table-head {
      align-items: flex-start;
      flex-direction: column;
    }
  }
</style>
