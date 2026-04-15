<template>
  <ElCard shadow="never" class="order-tab">
    <template #header>
      <div class="row-between">
        <span class="title">论文订单</span>
        <ElButton text :loading="state.loading" @click="loadPaperOrders">刷新</ElButton>
      </div>
    </template>

    <ElForm inline>
      <ElFormItem label="关键词">
        <ElInput v-model.trim="state.query.keyword" clearable style="width: 220px" />
      </ElFormItem>
      <ElFormItem label="状态">
        <ElInput v-model.trim="state.query.status" clearable style="width: 160px" />
      </ElFormItem>
      <ElFormItem>
        <ElButton type="primary" @click="searchPaperOrders">查询</ElButton>
        <ElButton @click="resetPaperOrders">重置</ElButton>
      </ElFormItem>
    </ElForm>

    <ElTable :data="state.list" border stripe max-height="520" v-loading="state.loading">
      <ElTableColumn label="操作" width="170" fixed="left">
        <template #default="{ row }">
          <ElButton
            link
            type="primary"
            :loading="syncing === row.orderId"
            @click="syncOrder(row, 'paper')"
          >
            同步
          </ElButton>
          <ElButton
            link
            type="success"
            :loading="downloading === row.orderId"
            @click="downloadOrder(row, 'paper')"
          >
            下载
          </ElButton>
        </template>
      </ElTableColumn>
      <ElTableColumn prop="orderId" label="订单号" min-width="180" />
      <ElTableColumn label="类别" width="110">
        <template #default="{ row }">{{ sceneName(row.scene) }}</template>
      </ElTableColumn>
      <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <ElTableColumn label="金额" width="100" align="right">
        <template #default="{ row }">¥{{ money(row.orderAmount) }}</template>
      </ElTableColumn>
      <ElTableColumn label="支付状态" width="120">
        <template #default="{ row }">
          {{ read(row, 'pay_status_desc', 'status_text') || '-' }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="生成状态" width="120">
        <template #default="{ row }">
          {{ read(row, 'gen_status_desc', 'status_name', 'status') || '-' }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="进度" width="130">
        <template #default="{ row }">{{ read(row, 'progress_bar', 'progress') || '-' }}</template>
      </ElTableColumn>
      <ElTableColumn label="支付时间" width="170">
        <template #default="{ row }">{{ read(row, 'pay_time') || '-' }}</template>
      </ElTableColumn>
      <ElTableColumn prop="createTime" label="创建时间" width="170" />
    </ElTable>

    <div class="pager">
      <ElPagination
        v-model:current-page="state.pager.page"
        v-model:page-size="state.pager.size"
        background
        layout="sizes, prev, pager, next, jumper"
        :total="state.pager.total"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="loadPaperOrders"
        @size-change="onPaperOrderSizeChange"
      />
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject } from 'vue'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const state = s.paperOrders
  const syncing = s.syncing
  const downloading = s.downloading
  const money = s.money
  const sceneName = s.sceneName

  const loadPaperOrders = s.loadPaperOrders
  const searchPaperOrders = s.searchPaperOrders
  const resetPaperOrders = s.resetPaperOrders
  const onPaperOrderSizeChange = s.onPaperOrderSizeChange
  const syncOrder = s.syncOrder
  const downloadOrder = s.downloadOrder

  function read(row: Record<string, any>, ...keys: string[]) {
    const raw = (row.raw || {}) as Record<string, any>
    for (const key of keys) {
      const value = raw[key]
      if (value !== null && value !== undefined && String(value).trim() !== '') {
        return String(value)
      }
    }
    return ''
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
