<template>
  <ElCard shadow="never" class="order-tab">
    <template #header>
      <div class="row-between">
        <span class="title">写作中心订单</span>
        <ElButton text :loading="state.loading" @click="loadActionOrders">刷新</ElButton>
      </div>
    </template>

    <ElForm inline>
      <ElFormItem label="订单类型">
        <ElSelect
          v-model="state.query.actiontype"
          clearable
          placeholder="全部类型"
          style="width: 160px"
        >
          <ElOption
            v-for="item in actionTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </ElSelect>
      </ElFormItem>
      <ElFormItem label="关键词">
        <ElInput
          v-model.trim="state.query.keyword"
          clearable
          style="width: 240px"
          placeholder="输入订单号或标题"
        />
      </ElFormItem>
      <ElFormItem>
        <ElButton type="primary" @click="searchActionOrders">查询</ElButton>
        <ElButton @click="resetActionOrders">重置</ElButton>
      </ElFormItem>
    </ElForm>

    <ElTable :data="state.list" border stripe max-height="520" v-loading="state.loading">
      <ElTableColumn label="操作" width="180" fixed="left">
        <template #default="{ row }">
          <ElButton
            link
            type="primary"
            :loading="syncing === row.orderId"
            @click="syncOrder(row, 'action')"
          >
            同步
          </ElButton>
          <ElButton
            link
            type="success"
            :disabled="!canDownload(row)"
            :loading="downloading === row.orderId"
            @click="downloadOrder(row, 'action')"
          >
            下载
          </ElButton>
        </template>
      </ElTableColumn>
      <ElTableColumn prop="orderId" label="订单号" min-width="180" />
      <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <ElTableColumn label="模板" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ templateName(row) }}</template>
      </ElTableColumn>
      <ElTableColumn label="订单类型" width="120">
        <template #default="{ row }">
          <ElTag size="small" :type="actionTypeTagType(row)">
            {{ actionTypeLabel(row) }}
          </ElTag>
        </template>
      </ElTableColumn>
      <ElTableColumn label="文献数量" width="110" align="center">
        <template #default="{ row }">{{ literatureCount(row) }}</template>
      </ElTableColumn>
      <ElTableColumn label="金额" width="110" align="right">
        <template #default="{ row }">¥{{ amount(row) }}</template>
      </ElTableColumn>
      <ElTableColumn label="状态" width="120">
        <template #default="{ row }">
          <ElTag size="small" :type="statusTagType(row)">
            {{ statusLabel(row) }}
          </ElTag>
        </template>
      </ElTableColumn>
      <ElTableColumn label="创建时间" width="170">
        <template #default="{ row }">{{
          read(row, 'create_time') || row.createTime || '-'
        }}</template>
      </ElTableColumn>
    </ElTable>

    <div class="pager">
      <ElPagination
        v-model:current-page="state.pager.page"
        v-model:page-size="state.pager.size"
        background
        layout="sizes, prev, pager, next, jumper"
        :total="state.pager.total"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="loadActionOrders"
        @size-change="onActionOrderSizeChange"
      />
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject } from 'vue'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const state = s.actionOrders
  const syncing = s.syncing
  const downloading = s.downloading
  const money = s.money

  const loadActionOrders = s.loadActionOrders
  const searchActionOrders = s.searchActionOrders
  const resetActionOrders = s.resetActionOrders
  const onActionOrderSizeChange = s.onActionOrderSizeChange
  const syncOrder = s.syncOrder
  const downloadOrder = s.downloadOrder

  const actionTypeOptions = [
    { value: 'kaiti', label: '开题报告' },
    { value: 'rws', label: '任务书' },
    { value: 'sx', label: '实习报告' },
    { value: 'sxrz', label: '实习日志' }
  ]

  const actionTypeMap: Record<string, string> = {
    kaiti: '开题报告',
    rws: '任务书',
    sx: '实习报告',
    sxrz: '实习日志'
  }

  const statusMap: Record<number, string> = {
    0: '未开始',
    1: '进行中',
    2: '已完成',
    3: '失败'
  }

  function rawOf(row: Record<string, any>) {
    return (row.raw || {}) as Record<string, any>
  }

  function textOf(...values: any[]) {
    for (const v of values) {
      if (v === null || v === undefined) continue
      const t = String(v).trim()
      if (t) return t
    }
    return ''
  }

  function numberOf(...values: any[]) {
    for (const v of values) {
      if (v === null || v === undefined || v === '') continue
      const n = Number(v)
      if (Number.isFinite(n)) return n
    }
    return null
  }

  function read(row: Record<string, any>, ...keys: string[]) {
    const raw = rawOf(row)
    for (const key of keys) {
      const value = raw[key]
      if (value !== null && value !== undefined && String(value).trim() !== '') {
        return String(value)
      }
    }
    return ''
  }

  function normalizedActionType(row: Record<string, any>) {
    const raw = rawOf(row)
    const value = textOf(
      raw.actiontype,
      raw.scene,
      row.scene,
      raw.type,
      row.serviceKey
    ).toLowerCase()
    if (value === 'adkaiti') return 'kaiti'
    if (value === 'adrws') return 'rws'
    if (value === 'adshixi') return 'sx'
    if (value === 'adshizirizhi') return 'sxrz'
    return value
  }

  function actionTypeLabel(row: Record<string, any>) {
    return actionTypeMap[normalizedActionType(row)] || '未知'
  }

  function actionTypeTagType(row: Record<string, any>) {
    const v = normalizedActionType(row)
    if (v === 'kaiti') return 'success'
    if (v === 'rws') return 'warning'
    if (v === 'sx') return 'primary'
    if (v === 'sxrz') return 'info'
    return ''
  }

  function templateName(row: Record<string, any>) {
    if (normalizedActionType(row) === 'sxrz') return '通用模板'
    const v = textOf(
      read(row, 'tempname', 'template_name', 'templateName', 'template_title'),
      read(row, 'template'),
      read(row, 'template_id')
    )
    return v || '-'
  }

  function literatureCount(row: Record<string, any>) {
    const n = numberOf(
      read(row, 'literature_count'),
      read(row, 'literatureCount'),
      read(row, 'wxnum')
    )
    return n === null ? '-' : n
  }

  function amount(row: Record<string, any>) {
    return money(
      numberOf(row.orderAmount, read(row, 'total_amount'), read(row, 'order_amount')) || 0
    )
  }

  function statusCode(row: Record<string, any>) {
    return numberOf(read(row, 'status'), row.status)
  }

  function statusLabel(row: Record<string, any>) {
    const code = statusCode(row)
    if (code !== null && statusMap[code]) return statusMap[code]
    return textOf(read(row, 'status_name', 'status_text'), row.status) || '未知'
  }

  function statusTagType(row: Record<string, any>) {
    const code = statusCode(row)
    if (code === 0) return 'warning'
    if (code === 1) return 'primary'
    if (code === 2) return 'success'
    if (code === 3) return 'danger'
    return ''
  }

  function canDownload(row: Record<string, any>) {
    const raw = rawOf(row)
    if (textOf(raw.file_url, raw.fileUrl, raw.download_url, raw.zipurl)) return true
    if (statusCode(row) === 2) return true
    return textOf(row.status).includes('完成')
  }
</script>

<style scoped lang="scss">
  .order-tab {
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }

    .title {
      font-weight: 600;
    }

    .pager {
      margin-top: 12px;
    }
  }
</style>
