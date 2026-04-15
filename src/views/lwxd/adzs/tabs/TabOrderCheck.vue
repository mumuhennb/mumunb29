<template>
  <ElCard shadow="never" class="order-tab">
    <template #header>
      <div class="row-between">
        <span class="title">降重订单</span>
        <ElButton text :loading="state.loading" @click="loadCheckOrders">刷新</ElButton>
      </div>
    </template>

    <ElForm inline>
      <ElFormItem label="关键词">
        <ElInput
          v-model.trim="state.query.keyword"
          clearable
          style="width: 240px"
          placeholder="输入订单号或标题"
        />
      </ElFormItem>
      <ElFormItem>
        <ElButton type="primary" @click="searchCheckOrders">查询</ElButton>
        <ElButton @click="resetCheckOrders">重置</ElButton>
      </ElFormItem>
    </ElForm>

    <ElTable :data="state.list" border stripe max-height="520" v-loading="state.loading">
      <ElTableColumn label="操作" width="180" fixed="left">
        <template #default="{ row }">
          <ElButton
            link
            type="primary"
            :loading="syncing === row.orderId"
            @click="syncOrder(row, 'check')"
          >
            同步
          </ElButton>
          <ElButton
            link
            type="success"
            :disabled="!canDownload(row)"
            :loading="downloading === row.orderId"
            @click="downloadOrder(row, 'check')"
          >
            下载
          </ElButton>
        </template>
      </ElTableColumn>
      <ElTableColumn prop="orderId" label="订单号" min-width="180" />
      <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <ElTableColumn label="降重类型" width="130">
        <template #default="{ row }">{{ checkTypeLabel(row) }}</template>
      </ElTableColumn>
      <ElTableColumn label="降重程度" width="120">
        <template #default="{ row }">{{ checkLevelLabel(row) }}</template>
      </ElTableColumn>
      <ElTableColumn label="金额" width="110" align="right">
        <template #default="{ row }">¥{{ money(amount(row)) }}</template>
      </ElTableColumn>
      <ElTableColumn label="处理状态" width="120">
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
        @current-change="loadCheckOrders"
        @size-change="onCheckOrderSizeChange"
      />
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject } from 'vue'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const state = s.checkOrders
  const syncing = s.syncing
  const downloading = s.downloading
  const money = s.money

  const loadCheckOrders = s.loadCheckOrders
  const searchCheckOrders = s.searchCheckOrders
  const resetCheckOrders = s.resetCheckOrders
  const onCheckOrderSizeChange = s.onCheckOrderSizeChange
  const syncOrder = s.syncOrder
  const downloadOrder = s.downloadOrder

  const checkTypeMap: Record<string, string> = {
    full: '全文降重',
    weipu: '维普降重',
    paperpass: 'PaperPass',
    paper: 'Paper系列'
  }

  const checkLevelMap: Record<string, string> = {
    normal: '普通降重',
    deep: '深度降重'
  }

  const statusMap: Record<number, string> = {
    0: '待处理',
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

  function parseConjson(row: Record<string, any>) {
    const raw = rawOf(row)
    const candidate =
      raw.conjson ??
      raw.config_json ??
      raw.configJson ??
      raw.config ??
      raw.params_json ??
      raw.params
    if (!candidate) return {}
    if (typeof candidate === 'object') return candidate as Record<string, any>
    if (typeof candidate !== 'string') return {}
    try {
      const parsed = JSON.parse(candidate)
      if (parsed && typeof parsed === 'object') return parsed as Record<string, any>
      return {}
    } catch {
      return {}
    }
  }

  function checkTypeLabel(row: Record<string, any>) {
    const raw = rawOf(row)
    const conjson = parseConjson(row)
    const code = textOf(conjson.type, raw.type).toLowerCase()
    return checkTypeMap[code] || code || '降重服务'
  }

  function checkLevelLabel(row: Record<string, any>) {
    const raw = rawOf(row)
    const conjson = parseConjson(row)
    const code = textOf(conjson.level, raw.level).toLowerCase()
    return checkLevelMap[code] || code || '-'
  }

  function amount(row: Record<string, any>) {
    return (
      numberOf(
        row.orderAmount,
        read(row, 'order_amount'),
        read(row, 'total_amount'),
        read(row, 'price')
      ) || 0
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
    if (textOf(raw.download_url, raw.zipurl, raw.file_url, raw.fileUrl)) return true
    return statusCode(row) === 2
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
