<template>
  <ElCard shadow="never" class="autodoc-list-tab">
    <template #header>
      <div class="row-between">
        <span class="title">模板列表</span>
        <ElButton text :loading="busy.autodocList" @click="loadAutodocList">刷新</ElButton>
      </div>
    </template>

    <ElForm inline class="query-form">
      <ElFormItem label="关键词">
        <ElInput
          v-model.trim="autodocQuery.keyword"
          clearable
          style="width: 220px"
          placeholder="输入模板名称搜索"
          @keyup.enter="searchAutodoc"
        />
      </ElFormItem>
      <ElFormItem>
        <ElButton type="primary" @click="searchAutodoc">查询</ElButton>
        <ElButton @click="resetAutodocQuery">重置</ElButton>
      </ElFormItem>
    </ElForm>

    <ElTable :data="autodocRows" border stripe max-height="560" v-loading="busy.autodocList">
      <ElTableColumn label="学院标识" width="110" align="center">
        <template #default="{ row }">
          <img v-if="logoUrl(row)" :src="logoUrl(row)" class="logo" alt="学院标识" />
          <span v-else class="logo-empty">-</span>
        </template>
      </ElTableColumn>
      <ElTableColumn prop="name" label="模板名称" min-width="220" show-overflow-tooltip />
      <ElTableColumn prop="create_time" label="创建时间" width="180">
        <template #default="{ row }">{{ row.create_time || row.created_at || row.updated_at || '-' }}</template>
      </ElTableColumn>
      <ElTableColumn label="状态" width="150" align="center">
        <template #default="{ row }">
          <div class="status-cell">
            <ElSwitch
              :model-value="Number(row.status || row.zt || 0) === 1"
              :loading="busy.autodocStatus"
              @change="(val: string | number | boolean) => onAutodocStatusChange(row, Boolean(val))"
            />
            <span>{{ Number(row.status || row.zt || 0) === 1 ? '启用' : '关闭' }}</span>
          </div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <ElButton link type="primary" :loading="busy.autodocDetail" @click="showAutodocDetail(row)">
            编辑
          </ElButton>
          <ElButton link type="danger" :loading="busy.autodocDelete" @click="removeAutodoc(row)">
            删除
          </ElButton>
        </template>
      </ElTableColumn>
    </ElTable>

    <div class="pager">
      <ElPagination
        v-model:current-page="autodocPager.page"
        v-model:page-size="autodocPager.size"
        background
        layout="total, sizes, prev, pager, next, jumper"
        :total="autodocPager.total"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="loadAutodocList"
        @size-change="onAutodocSizeChange"
      />
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject } from 'vue'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const busy = s.busy
  const autodocRows = s.autodocRows
  const autodocQuery = s.autodocQuery
  const autodocPager = s.autodocPager

  const loadAutodocList = s.loadAutodocList
  const searchAutodoc = s.searchAutodoc
  const resetAutodocQuery = s.resetAutodocQuery
  const onAutodocSizeChange = s.onAutodocSizeChange
  const showAutodocDetail = s.showAutodocDetail
  const removeAutodoc = s.removeAutodoc
  const onAutodocStatusChange = s.onAutodocStatusChange

  function logoUrl(row: Record<string, any>) {
    return String(row.avt || row.collegelogo || row.cover || row.image || row.url || '').trim()
  }
</script>

<style scoped lang="scss">
  .autodoc-list-tab {
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .title {
      font-weight: 600;
    }

    .query-form {
      margin-bottom: 6px;
    }

    .logo {
      width: 40px;
      height: 40px;
      object-fit: contain;
      border-radius: 6px;
      border: 1px solid var(--el-border-color-light);
      background: #f8fafc;
      padding: 4px;
    }

    .logo-empty {
      color: var(--el-text-color-secondary);
    }

    .status-cell {
      display: inline-flex;
      align-items: center;
      gap: 8px;
    }

    .pager {
      margin-top: 12px;
      display: flex;
      justify-content: flex-end;
    }
  }
</style>
