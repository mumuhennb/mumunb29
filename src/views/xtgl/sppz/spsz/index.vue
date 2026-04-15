<template>
  <div class="spsz-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            class="w-240"
            clearable
            placeholder="商品名称"
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="分类">
          <ElSelect v-model="query.fenlei" class="w-180" filterable clearable>
            <ElOption label="全部分类" value="" />
            <ElOption
              v-for="f in fenleiOptions"
              :key="`f-${f.id}`"
              :label="f.name"
              :value="String(f.id)"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="平台">
          <ElSelect v-model="query.huoyuan" class="w-180" filterable clearable>
            <ElOption label="全部平台" value="" />
            <ElOption label="自营" value="0" />
            <ElOption
              v-for="h in huoyuanOptions"
              :key="`h-${h.hid}`"
              :label="h.name"
              :value="String(h.hid)"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.shangjiastatus" class="w-140">
            <ElOption label="全部状态" value="" />
            <ElOption label="上架中" value="1" />
            <ElOption label="已下架" value="0" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" @click="handleSearch">
              <ArtSvgIcon icon="ri:search-line" class="mr-1" />
              查询
            </ElButton>
            <ElButton @click="handleReset">
              <ArtSvgIcon icon="ri:restart-line" class="mr-1" />
              重置
            </ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card spsz-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">商品管理</h3>
          <ElSpace>
            <ElTag type="success" effect="light">共 {{ pagination.total }} 条</ElTag>
            <ElTag type="info" effect="plain">已选 {{ selectedRows.length }} 条</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="spsz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <div class="toolbar">
            <ElButton type="primary" @click="openCreateDialog">
              <ArtSvgIcon icon="ri:add-circle-line" class="mr-1" />
              新增商品
            </ElButton>
            <ElDropdown @command="handleBatchCommand">
              <ElButton>
                <ArtSvgIcon icon="ri:stack-line" class="mr-1" />
                批量操作
                <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="statusUp">一键上架</ElDropdownItem>
                  <ElDropdownItem command="statusDown">一键下架</ElDropdownItem>
                  <ElDropdownItem command="applyPriceSort">应用改价/排序</ElDropdownItem>
                  <ElDropdownItem command="batchMore" divided>批量更多字段</ElDropdownItem>
                  <ElDropdownItem command="secret">批量密价</ElDropdownItem>
                  <ElDropdownItem command="keyword">批量关键词</ElDropdownItem>
                  <ElDropdownItem command="delete" divided>批量删除</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
            <ElButton @click="openSmartSortDialog">
              <ArtSvgIcon icon="ri:sort-asc" class="mr-1" />
              智能排序
            </ElButton>
          </div>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="cid"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无商品数据"
        empty-height="340px"
        @selection-change="onSelectionChange"
        @pagination:current-change="onPageChange"
        @pagination:size-change="onSizeChange"
      >
        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>

        <template #sortCell="{ row }">
          <ElInputNumber
            :model-value="toSafeNumber(row.newSort ?? row.sort ?? 0)"
            :controls="true"
            :min="0"
            :step="1"
            :step-strictly="true"
            :precision="0"
            :value-on-clear="0"
            size="default"
            :class="['cell-number', { dirty: isDirty(row.cid, 'sort') }]"
            @change="(v) => onSortChange(row, v)"
          />
        </template>

        <template #priceCell="{ row }">
          <ElInputNumber
            :model-value="toSafeNumber(row.newPrice ?? row.price ?? 0)"
            :controls="true"
            :min="0"
            :step="0.01"
            :precision="2"
            :value-on-clear="0"
            size="default"
            :class="['cell-number', { dirty: isDirty(row.cid, 'price') }]"
            @change="(v) => onPriceChange(row, v)"
          />
        </template>

        <template #statusCell="{ row }">
          <ElSwitch
            :model-value="Number(row.status) === 1"
            inline-prompt
            active-text="是"
            inactive-text="否"
            @change="(v) => onStatusSwitch(row, Boolean(v))"
          />
        </template>

        <template #yunsuanCell="{ row }">
          {{ row.yunsuan === '*' ? '乘法' : '加法' }}
        </template>

        <template #fenleiCell="{ row }">
          {{ fenleiName(row.fenlei) || '-' }}
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="editVisible"
      :title="editingId ? '编辑商品' : '新增商品'"
      width="860px"
      top="6vh"
      class="spsz-edit-dialog"
      destroy-on-close
    >
      <ElForm
        ref="editFormRef"
        :model="editForm"
        :rules="editRules"
        label-position="top"
        class="dialog-form"
      >
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="排序"><ElInput v-model.trim="editForm.sort" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="16"
            ><ElFormItem label="平台名字" prop="name"
              ><ElInput v-model.trim="editForm.name" /></ElFormItem
          ></ElCol>
        </ElRow>
        <ElFormItem label="定价" prop="price"><ElInput v-model.trim="editForm.price" /></ElFormItem>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="查询参数"><ElInput v-model.trim="editForm.getnoun" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="对接参数"><ElInput v-model.trim="editForm.noun" /></ElFormItem
          ></ElCol>
        </ElRow>
        <ElFormItem label="说明"
          ><ElInput v-model="editForm.content" type="textarea" :rows="4"
        /></ElFormItem>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="查询平台">
              <ElSelect v-model="editForm.queryplat" filterable>
                <ElOption label="自营" value="0" />
                <ElOption
                  v-for="h in huoyuanOptions"
                  :key="`eq-${h.hid}`"
                  :label="h.name"
                  :value="String(h.hid)"
                />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="下单平台">
              <ElSelect v-model="editForm.docking" filterable>
                <ElOption label="自营" value="0" />
                <ElOption
                  v-for="h in huoyuanOptions"
                  :key="`ed-${h.hid}`"
                  :label="h.name"
                  :value="String(h.hid)"
                />
              </ElSelect>
            </ElFormItem>
          </ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="计算方式"
              ><ElSelect v-model="editForm.yunsuan"
                ><ElOption label="乘法" value="*" /><ElOption
                  label="加法"
                  value="+" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="状态"
              ><ElSelect v-model="editForm.status"
                ><ElOption label="上架" value="1" /><ElOption
                  label="下架"
                  value="0" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="分类"
              ><ElSelect v-model="editForm.fenlei" filterable clearable
                ><ElOption
                  v-for="f in fenleiOptions"
                  :key="`ef-${f.id}`"
                  :label="f.name"
                  :value="String(f.id)" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElSpace
          ><ElButton @click="editVisible = false">取消</ElButton
          ><ElButton type="primary" :loading="saving" @click="submitEdit">保存</ElButton></ElSpace
        >
      </template>
    </ElDialog>

    <ElDialog v-model="batchMoreVisible" title="批量更多字段" width="680px" destroy-on-close>
      <ElForm :model="batchMoreForm" label-position="top" class="dialog-form">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="分类"
              ><ElSelect v-model="batchMoreForm.fenlei" filterable clearable
                ><ElOption
                  v-for="f in fenleiOptions"
                  :key="`bmf-${f.id}`"
                  :label="f.name"
                  :value="String(f.id)" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="状态"
              ><ElSelect v-model="batchMoreForm.status" clearable
                ><ElOption label="上架" value="1" /><ElOption
                  label="下架"
                  value="0" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="价格系数"
              ><ElInput v-model.trim="batchMoreForm.price" placeholder="为空不改价" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="计算方式"
              ><ElSelect v-model="batchMoreForm.yunsuan" clearable
                ><ElOption label="乘法（*）" value="*" /><ElOption
                  label="加法（+）"
                  value="+" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="查询平台"
              ><ElSelect v-model="batchMoreForm.queryplat" filterable clearable
                ><ElOption label="自营" value="0" /><ElOption
                  v-for="h in huoyuanOptions"
                  :key="`bmq-${h.hid}`"
                  :label="h.name"
                  :value="String(h.hid)" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="下单平台"
              ><ElSelect v-model="batchMoreForm.docking" filterable clearable
                ><ElOption label="自营" value="0" /><ElOption
                  v-for="h in huoyuanOptions"
                  :key="`bmd-${h.hid}`"
                  :label="h.name"
                  :value="String(h.hid)" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElSpace
          ><ElButton @click="batchMoreVisible = false">取消</ElButton
          ><ElButton @click="submitBatchMore(true)">预览</ElButton
          ><ElButton type="primary" @click="submitBatchMore(false)">执行</ElButton></ElSpace
        >
      </template>
    </ElDialog>

    <ElDialog v-model="secretVisible" title="批量密价" width="620px" destroy-on-close>
      <ElForm :model="secretForm" label-position="top" class="dialog-form">
        <ElFormItem label="方式">
          <ElRadioGroup v-model="secretForm.mode">
            <ElRadio value="rows">按已选商品</ElRadio>
            <ElRadio value="category">按分类</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
        <ElFormItem label="UID"><ElInput v-model.trim="secretForm.uid" /></ElFormItem>
        <ElFormItem label="密价"><ElInput v-model.trim="secretForm.price" /></ElFormItem>
        <ElFormItem v-if="secretForm.mode === 'category'" label="分类（多选）"
          ><ElSelect v-model="secretForm.fenleiIds" multiple filterable
            ><ElOption
              v-for="f in fenleiOptions"
              :key="`sf-${f.id}`"
              :label="f.name"
              :value="Number(f.id)" /></ElSelect
        ></ElFormItem>
      </ElForm>
      <template #footer
        ><ElSpace
          ><ElButton @click="secretVisible = false">取消</ElButton
          ><ElButton @click="submitSecret(true)">预览</ElButton
          ><ElButton type="primary" @click="submitSecret(false)">执行</ElButton></ElSpace
        ></template
      >
    </ElDialog>

    <ElDialog v-model="keywordVisible" title="批量关键词" width="700px" destroy-on-close>
      <ElForm :model="keywordForm" label-position="top" class="dialog-form">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="作用范围"
              ><ElSelect v-model="keywordForm.scope"
                ><ElOption label="已勾选" value="rows" /><ElOption
                  label="全部"
                  value="all" /><ElOption label="按分类" value="category" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="目标字段"
              ><ElSelect v-model="keywordForm.field"
                ><ElOption label="名称（name）" value="name" /><ElOption
                  label="查询参数（getnoun）"
                  value="getnoun" /><ElOption label="对接参数（noun）" value="noun" /><ElOption
                  label="说明（content）"
                  value="content" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
        <ElFormItem v-if="keywordForm.scope === 'category'" label="分类（多选）"
          ><ElSelect v-model="keywordForm.fenleiIds" multiple filterable
            ><ElOption
              v-for="f in fenleiOptions"
              :key="`kf-${f.id}`"
              :label="f.name"
              :value="Number(f.id)" /></ElSelect
        ></ElFormItem>
        <ElFormItem label="操作类型"
          ><ElRadioGroup v-model="keywordForm.mode"
            ><ElRadio value="add">新增前后缀</ElRadio
            ><ElRadio value="replace">查找替换</ElRadio></ElRadioGroup
          ></ElFormItem
        >
        <template v-if="keywordForm.mode === 'add'">
          <ElFormItem label="位置"
            ><ElSelect v-model="keywordForm.addWhere"
              ><ElOption label="前缀" value="prefix" /><ElOption
                label="后缀"
                value="suffix" /></ElSelect
          ></ElFormItem>
          <ElFormItem label="新增文本"><ElInput v-model="keywordForm.addText" /></ElFormItem>
        </template>
        <template v-else>
          <ElFormItem label="查找"><ElInput v-model="keywordForm.findText" /></ElFormItem>
          <ElFormItem label="替换为（留空=删除）"
            ><ElInput v-model="keywordForm.replaceText"
          /></ElFormItem>
        </template>
      </ElForm>
      <template #footer
        ><ElSpace
          ><ElButton @click="keywordVisible = false">取消</ElButton
          ><ElButton @click="submitKeyword(true)">预览</ElButton
          ><ElButton type="primary" @click="submitKeyword(false)">执行</ElButton></ElSpace
        ></template
      >
    </ElDialog>

    <ElDialog v-model="smartVisible" title="智能排序" width="760px" destroy-on-close>
      <ElForm :model="smartForm" label-position="top" class="dialog-form">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="作用范围"
              ><ElSelect v-model="smartForm.scope"
                ><ElOption label="全部" value="all" /><ElOption
                  label="已勾选"
                  value="rows" /><ElOption label="按分类" value="category" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="模式"
              ><ElSelect v-model="smartForm.uiMode"
                ><ElOption label="快捷模式" value="simple" /><ElOption
                  label="高级模式"
                  value="advanced" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
        <ElFormItem v-if="smartForm.scope === 'category'" label="分类（多选）"
          ><ElSelect v-model="smartForm.fenleiIds" multiple filterable
            ><ElOption
              v-for="f in fenleiOptions"
              :key="`ssf-${f.id}`"
              :label="f.name"
              :value="Number(f.id)" /></ElSelect
        ></ElFormItem>
        <ElFormItem v-if="smartForm.uiMode === 'simple'" label="排序方式"
          ><ElSelect v-model="smartForm.preset"
            ><ElOption label="按名称 ↑（推荐）" value="nameAsc" /><ElOption
              label="按名称 ↓"
              value="nameDesc" /><ElOption label="按ID ↑" value="cidAsc" /><ElOption
              label="按ID ↓"
              value="cidDesc" /><ElOption label="按对接参数 ↑" value="nounAsc" /></ElSelect
        ></ElFormItem>
        <template v-else>
          <ElRow :gutter="12">
            <ElCol :xs="24" :md="12"
              ><ElFormItem label="排序依据"
                ><ElSelect v-model="smartForm.key"
                  ><ElOption label="名称优先" value="name" /><ElOption
                    label="ID（cid）"
                    value="cid" /><ElOption
                    label="对接参数（noun）"
                    value="noun" /></ElSelect></ElFormItem
            ></ElCol>
            <ElCol :xs="24" :md="12"
              ><ElFormItem label="方向"
                ><ElSelect v-model="smartForm.dir"
                  ><ElOption label="升序" value="asc" /><ElOption
                    label="降序"
                    value="desc" /></ElSelect></ElFormItem
            ></ElCol>
          </ElRow>
          <ElFormItem label="按分类分组"
            ><ElSwitch
              v-model="smartForm.groupByFenlei"
              inline-prompt
              active-text="是"
              inactive-text="否"
          /></ElFormItem>
        </template>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="起始序号"><ElInput v-model.trim="smartForm.startFrom" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="分类顺序"
              ><ElSelect v-model="smartForm.groupOrder"
                ><ElOption label="按分类ID ↑" value="fenlei_id_asc" /><ElOption
                  label="按分类ID ↓"
                  value="fenlei_id_desc" /><ElOption
                  label="按分类数量（多→少）"
                  value="by_count_desc" /><ElOption
                  label="自定义顺序"
                  value="custom" /></ElSelect></ElFormItem
          ></ElCol>
        </ElRow>
        <ElFormItem v-if="smartForm.groupOrder === 'custom'" label="自定义分类顺序"
          ><ElSelect v-model="smartForm.fenleiIdsOrder" multiple filterable
            ><ElOption
              v-for="f in fenleiOptions"
              :key="`sso-${f.id}`"
              :label="f.name"
              :value="Number(f.id)" /></ElSelect
        ></ElFormItem>
      </ElForm>
      <template #footer
        ><ElSpace
          ><ElButton @click="smartVisible = false">取消</ElButton
          ><ElButton @click="submitSmartSort(true)">预览</ElButton
          ><ElButton type="primary" @click="submitSmartSort(false)">执行</ElButton></ElSpace
        ></template
      >
    </ElDialog>

    <ElDialog v-model="previewVisible" :title="previewTitle" width="760px">
      <pre class="preview-text">{{ previewText }}</pre
      ><template #footer
        ><ElButton type="primary" @click="previewVisible = false">关闭</ElButton></template
      ></ElDialog
    >
  </div>
</template>

<script setup lang="ts">
  import { ArrowDown } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchSpszBatchDelete,
    fetchSpszBatchMore,
    fetchSpszBatchPriceSort,
    fetchSpszBatchStatus,
    fetchSpszDelete,
    fetchSpszFenleiOptions,
    fetchSpszHuoyuanOptions,
    fetchSpszKeyword,
    fetchSpszList,
    fetchSpszSecret,
    fetchSpszSmartSort,
    fetchSpszUpclass,
    type SpszRow
  } from '@/api/xtgl/sppz/spszapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Spsz' })

  const loading = ref(false)
  const saving = ref(false)
  const showSearchBar = ref(false)
  const list = ref<SpszRow[]>([])
  const selectedRows = ref<SpszRow[]>([])
  const fenleiOptions = ref<Array<{ id: number; name: string }>>([])
  const huoyuanOptions = ref<Array<{ hid: number; name: string }>>([])
  const dirtyMap = reactive<Record<string, { sort?: number; price?: string }>>({})

  const query = reactive({
    keyword: '',
    fenlei: '',
    huoyuan: '',
    shangjiastatus: '' as '' | '0' | '1'
  })
  const pagination = reactive({ current: 1, size: 10, total: 0 })
  const paginationOptions = {
    pageSizes: [10, 20, 30, 50, 100],
    align: 'center' as const
  }

  const columnChecks = ref<ColumnOption<SpszRow>[]>([
    { type: 'selection', width: 48, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 118,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { type: 'globalIndex', label: '#', width: 64, align: 'center', disabled: true },
    { prop: 'cid', label: 'CID', width: 84, align: 'center' },
    {
      prop: 'newSort',
      label: '排序',
      minWidth: 170,
      align: 'center',
      useSlot: true,
      slotName: 'sortCell',
      className: 'num-op-col'
    },
    {
      prop: 'newPrice',
      label: '改价',
      minWidth: 170,
      align: 'center',
      useSlot: true,
      slotName: 'priceCell',
      className: 'num-op-col'
    },
    { prop: 'price_view', label: '顶价', width: 90, align: 'center' },
    { prop: 'name', label: '产品名称', minWidth: 220, showOverflowTooltip: true },
    {
      prop: 'status',
      label: '状态',
      width: 110,
      align: 'center',
      useSlot: true,
      slotName: 'statusCell'
    },
    { prop: 'cx_name', label: '查询', width: 100, align: 'center' },
    { prop: 'add_name', label: '下单', width: 100, align: 'center' },
    { prop: 'getnoun', label: '查询参数', width: 150, showOverflowTooltip: true },
    { prop: 'noun', label: '对接参数', width: 150, showOverflowTooltip: true },
    {
      prop: 'yunsuan',
      label: '计算',
      width: 90,
      align: 'center',
      useSlot: true,
      slotName: 'yunsuanCell'
    },
    {
      prop: 'fenlei',
      label: '分类',
      width: 130,
      align: 'center',
      useSlot: true,
      slotName: 'fenleiCell'
    },
    { prop: 'addtime', label: '添加时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const editVisible = ref(false)
  const editingId = ref<number | null>(null)
  const editFormRef = ref<FormInstance>()
  const editForm = reactive({
    sort: '10',
    name: '',
    price: '',
    getnoun: '',
    noun: '',
    content: '',
    queryplat: '0',
    docking: '0',
    yunsuan: '*',
    status: '1',
    fenlei: ''
  })
  const editRules: FormRules<typeof editForm> = {
    name: [{ required: true, message: '请输入平台名称', trigger: 'blur' }],
    price: [{ required: true, message: '请输入价格', trigger: 'blur' }]
  }

  const batchMoreVisible = ref(false)
  const batchMoreForm = reactive({
    fenlei: '',
    status: '',
    price: '',
    yunsuan: '',
    queryplat: '',
    docking: ''
  })
  const secretVisible = ref(false)
  const secretForm = reactive({
    mode: 'rows' as 'rows' | 'category',
    uid: '',
    price: '',
    fenleiIds: [] as number[]
  })
  const keywordVisible = ref(false)
  const keywordForm = reactive({
    scope: 'rows' as 'rows' | 'all' | 'category',
    fenleiIds: [] as number[],
    field: 'name',
    mode: 'add' as 'add' | 'replace',
    addWhere: 'prefix' as 'prefix' | 'suffix',
    addText: '',
    findText: '',
    replaceText: ''
  })
  const smartVisible = ref(false)
  const smartForm = reactive({
    scope: 'all' as 'all' | 'rows' | 'category',
    fenleiIds: [] as number[],
    uiMode: 'simple' as 'simple' | 'advanced',
    preset: 'nameAsc',
    key: 'name',
    dir: 'asc' as 'asc' | 'desc',
    groupByFenlei: true,
    startFrom: '1',
    groupOrder: 'fenlei_id_asc',
    fenleiIdsOrder: [] as number[]
  })
  const previewVisible = ref(false)
  const previewTitle = ref('预览结果')
  const previewText = ref('')

  onMounted(async () => {
    loading.value = true
    try {
      const [fenlei, huoyuan] = await Promise.all([
        fetchSpszFenleiOptions(),
        fetchSpszHuoyuanOptions()
      ])
      fenleiOptions.value = Array.isArray(fenlei) ? fenlei : []
      huoyuanOptions.value = Array.isArray(huoyuan) ? huoyuan : []
      await loadList()
    } catch (error) {
      ElMessage.error(errMsg(error, '初始化失败，请检查后端接口'))
    } finally {
      loading.value = false
    }
  })

  async function loadList(resetPage = false) {
    if (resetPage) pagination.current = 1
    loading.value = true
    try {
      const res = await fetchSpszList({
        page: pagination.current,
        pagesize: pagination.size,
        keyword: query.keyword || undefined,
        fenlei: query.fenlei || undefined,
        huoyuan: query.huoyuan || undefined,
        shangjiastatus: query.shangjiastatus || undefined
      })
      list.value = (res.data || []).map((row) => {
        const d = dirtyMap[String(row.cid)]
        return {
          ...row,
          status: Number(row.status || 0),
          newSort: d?.sort ?? Number(row.newSort ?? row.sort ?? 0),
          newPrice: d?.price ?? String(row.newPrice ?? row.price ?? '')
        }
      })
      pagination.total = Number(res.count || 0)
      pagination.size = Number(res.pagesize || pagination.size)
      pagination.current = Number(res.current_page || pagination.current)
      selectedRows.value = []
    } catch (error) {
      ElMessage.error(errMsg(error, '商品列表加载失败'))
    } finally {
      loading.value = false
    }
  }

  function fenleiName(fid: string) {
    return fenleiOptions.value.find((f) => String(f.id) === String(fid))?.name || String(fid || '')
  }

  function isDirty(cid: number, field: 'sort' | 'price') {
    const d = dirtyMap[String(cid)]
    return field === 'sort' ? typeof d?.sort !== 'undefined' : typeof d?.price !== 'undefined'
  }

  function toSafeNumber(value: unknown) {
    const num = Number(value)
    if (!Number.isFinite(num)) {
      return 0
    }
    return num
  }

  function onSortChange(row: SpszRow, v: number | null | undefined) {
    if (v === null || typeof v === 'undefined') {
      const key = String(row.cid)
      delete dirtyMap[key]?.sort
      if (!dirtyMap[key]?.price) delete dirtyMap[key]
      row.newSort = Number(row.sort || 0)
      return
    }
    const n = Number(v)
    if (!Number.isFinite(n)) return ElMessage.warning('排序必须是数字')
    row.newSort = Math.trunc(n)
    const key = String(row.cid)
    dirtyMap[key] ||= {}
    if (row.newSort === Number(row.sort || 0)) delete dirtyMap[key].sort
    else dirtyMap[key].sort = row.newSort
    if (!dirtyMap[key].sort && !dirtyMap[key].price) delete dirtyMap[key]
  }

  function onPriceChange(row: SpszRow, v: number | null | undefined) {
    if (v === null || typeof v === 'undefined') {
      const key = String(row.cid)
      delete dirtyMap[key]?.price
      if (!dirtyMap[key]?.sort) delete dirtyMap[key]
      row.newPrice = String(row.price ?? '')
      return
    }
    const n = Number(v)
    if (!Number.isFinite(n)) return ElMessage.warning('价格必须是数字')
    const text = n.toFixed(2)
    row.newPrice = text
    const key = String(row.cid)
    dirtyMap[key] ||= {}
    if (Math.abs(n - Number(row.price || 0)) < 1e-12) delete dirtyMap[key].price
    else dirtyMap[key].price = text
    if (!dirtyMap[key].sort && !dirtyMap[key].price) delete dirtyMap[key]
  }

  function handleSearch() {
    void loadList(true)
  }

  function handleRefresh() {
    void loadList()
  }

  function handleReset() {
    query.keyword = ''
    query.fenlei = ''
    query.huoyuan = ''
    query.shangjiastatus = ''
    void loadList(true)
  }
  function onPageChange(page: number) {
    pagination.current = page
    void loadList()
  }
  function onSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    void loadList()
  }
  function onSelectionChange(rows: SpszRow[]) {
    selectedRows.value = rows
  }

  function openCreateDialog() {
    editingId.value = null
    Object.assign(editForm, {
      sort: '10',
      name: '',
      price: '',
      getnoun: '',
      noun: '',
      content: '',
      queryplat: '0',
      docking: '0',
      yunsuan: '*',
      status: '1',
      fenlei: ''
    })
    editVisible.value = true
  }

  function openEditDialog(row: SpszRow) {
    editingId.value = Number(row.cid)
    Object.assign(editForm, {
      sort: String(row.sort ?? 10),
      name: row.name || '',
      price: String(row.price ?? ''),
      getnoun: row.getnoun || '',
      noun: row.noun || '',
      content: row.content || '',
      queryplat: String(row.queryplat ?? '0'),
      docking: String(row.docking ?? '0'),
      yunsuan: row.yunsuan || '*',
      status: String(Number(row.status || 0)),
      fenlei: String(row.fenlei || '')
    })
    editVisible.value = true
  }

  async function submitEdit() {
    if (!editFormRef.value) return
    const ok = await editFormRef.value.validate().catch(() => false)
    if (!ok) return
    const sortNum = Number(editForm.sort || 10)
    const priceNum = Number(editForm.price)
    if (!Number.isFinite(sortNum)) return ElMessage.warning('排序必须是数字')
    if (!Number.isFinite(priceNum)) return ElMessage.warning('价格必须是数字')
    saving.value = true
    try {
      await fetchSpszUpclass({
        action: editingId.value ? 'update' : 'add',
        cid: editingId.value || undefined,
        sort: Math.trunc(sortNum),
        name: editForm.name,
        price: priceNum.toFixed(2),
        getnoun: editForm.getnoun,
        noun: editForm.noun,
        content: editForm.content,
        queryplat: editForm.queryplat,
        docking: editForm.docking,
        yunsuan: editForm.yunsuan,
        status: Number(editForm.status || 0),
        fenlei: editForm.fenlei
      })
      ElMessage.success('保存成功')
      editVisible.value = false
      await loadList(!editingId.value)
    } catch (error) {
      ElMessage.error(errMsg(error, '保存失败'))
    } finally {
      saving.value = false
    }
  }

  function upPayload(row: SpszRow, status?: number) {
    return {
      action: 'update',
      cid: row.cid,
      sort: Number(row.sort || 0),
      name: row.name || '',
      price: row.price || '',
      getnoun: row.getnoun || '',
      noun: row.noun || '',
      content: row.content || '',
      queryplat: row.queryplat ?? '0',
      docking: row.docking ?? '0',
      yunsuan: row.yunsuan || '*',
      status: typeof status === 'number' ? status : Number(row.status || 0),
      fenlei: row.fenlei || ''
    }
  }

  async function onStatusSwitch(row: SpszRow, checked: boolean) {
    const target = checked ? 1 : 0
    const prev = Number(row.status || 0)
    row.status = target
    try {
      await fetchSpszUpclass(upPayload(row, target))
      ElMessage.success(target ? '已上架' : '已下架')
    } catch (error) {
      row.status = prev
      ElMessage.error(errMsg(error, '状态更新失败'))
    }
  }

  async function handleDelete(row: SpszRow) {
    try {
      await ElMessageBox.confirm(`确定删除商品【${row.name || row.cid}】？`, '删除确认', {
        type: 'warning'
      })
      await fetchSpszDelete(Number(row.cid))
      delete dirtyMap[String(row.cid)]
      ElMessage.success('删除成功')
      await loadList()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(errMsg(error, '删除失败'))
    }
  }

  function idsFromSelected() {
    return selectedRows.value.map((r) => Number(r.cid)).filter((n) => Number.isFinite(n) && n > 0)
  }

  async function batchDelete() {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先勾选商品')
    try {
      await ElMessageBox.confirm(`确定批量删除 ${ids.length} 条商品？`, '批量删除', {
        type: 'warning'
      })
      await fetchSpszBatchDelete(ids)
      ids.forEach((id) => delete dirtyMap[String(id)])
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(errMsg(error, '批量删除失败'))
    }
  }

  async function handleBatchCommand(command: string | number | object) {
    const action = String(command)
    if (action === 'statusUp') {
      await batchUpdateStatus(1)
      return
    }
    if (action === 'statusDown') {
      await batchUpdateStatus(0)
      return
    }
    if (action === 'applyPriceSort') {
      await applyPriceSort()
      return
    }
    if (action === 'batchMore') {
      openBatchMoreDialog()
      return
    }
    if (action === 'secret') {
      openSecretDialog()
      return
    }
    if (action === 'keyword') {
      openKeywordDialog()
      return
    }
    if (action === 'delete') {
      await batchDelete()
    }
  }

  async function batchUpdateStatus(status: 0 | 1) {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先勾选商品')
    try {
      await fetchSpszBatchStatus(ids, status)
      ElMessage.success(status ? '已批量上架' : '已批量下架')
      await loadList()
    } catch (error) {
      ElMessage.error(errMsg(error, '批量状态更新失败'))
    }
  }

  async function applyPriceSort() {
    const rows = selectedRows.value
    if (!rows.length) return ElMessage.warning('请先勾选商品')
    const updates = rows.map((r) => ({
      cid: Number(r.cid),
      newPrice: String(r.newPrice ?? r.price ?? ''),
      newSort: Number(r.newSort ?? r.sort ?? 0)
    }))
    try {
      await fetchSpszBatchPriceSort(updates)
      rows.forEach((r) => delete dirtyMap[String(r.cid)])
      ElMessage.success('批量改价/排序完成')
      await loadList()
    } catch (error) {
      ElMessage.error(errMsg(error, '应用改价/排序失败'))
    }
  }

  function openBatchMoreDialog() {
    if (!selectedRows.value.length) return ElMessage.warning('请先勾选商品')
    batchMoreVisible.value = true
  }

  async function submitBatchMore(dryRun: boolean) {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先勾选商品')
    const payload: Record<string, unknown> = { sex: ids, dry_run: dryRun ? 1 : 0 }
    ;(['fenlei', 'status', 'price', 'yunsuan', 'queryplat', 'docking'] as const).forEach((k) => {
      const v = batchMoreForm[k]
      if (v !== '' && v !== null && typeof v !== 'undefined') payload[k] = v
    })
    try {
      const res = await fetchSpszBatchMore(payload)
      if (dryRun) showPreview('批量更多字段预览', res)
      else {
        batchMoreVisible.value = false
        ElMessage.success('批量修改完成')
        await loadList()
      }
    } catch (error) {
      ElMessage.error(errMsg(error, dryRun ? '预览失败' : '执行失败'))
    }
  }

  function openSecretDialog() {
    secretVisible.value = true
  }

  async function submitSecret(dryRun: boolean) {
    const uid = Number(String(secretForm.uid || '').trim())
    const price = Number(String(secretForm.price || '').trim())
    if (uid <= 0) return ElMessage.warning('请输入有效UID')
    if (!Number.isFinite(price)) return ElMessage.warning('请输入有效密价')
    if (secretForm.mode === 'rows' && !selectedRows.value.length)
      return ElMessage.warning('请先勾选商品')
    if (secretForm.mode === 'category' && !secretForm.fenleiIds.length)
      return ElMessage.warning('请选择分类')
    const payload: Record<string, unknown> = {
      mode: secretForm.mode,
      uid,
      price: price.toFixed(2),
      dry_run: dryRun ? 1 : 0
    }
    if (secretForm.mode === 'rows') payload.cids = idsFromSelected()
    else payload.fenlei_ids = secretForm.fenleiIds
    try {
      const res = await fetchSpszSecret(payload)
      if (dryRun) showPreview('批量密价预览', res)
      else {
        secretVisible.value = false
        ElMessage.success('批量密价完成')
      }
    } catch (error) {
      ElMessage.error(errMsg(error, dryRun ? '预览失败' : '执行失败'))
    }
  }

  function openKeywordDialog() {
    keywordVisible.value = true
  }

  async function submitKeyword(dryRun: boolean) {
    if (keywordForm.scope === 'rows' && !selectedRows.value.length)
      return ElMessage.warning('请先勾选商品')
    if (keywordForm.scope === 'category' && !keywordForm.fenleiIds.length)
      return ElMessage.warning('请选择分类')
    if (keywordForm.mode === 'add' && !keywordForm.addText.trim())
      return ElMessage.warning('新增文本不能为空')
    if (keywordForm.mode === 'replace' && !keywordForm.findText.trim())
      return ElMessage.warning('查找文本不能为空')
    const payload: Record<string, unknown> = {
      scope: keywordForm.scope,
      field: keywordForm.field,
      mode: keywordForm.mode,
      add_where: keywordForm.addWhere,
      add_text: keywordForm.addText,
      find_text: keywordForm.findText,
      replace_text: keywordForm.replaceText,
      dry_run: dryRun ? 1 : 0
    }
    if (keywordForm.scope === 'rows') payload.cids = idsFromSelected()
    if (keywordForm.scope === 'category') payload.fenlei_ids = keywordForm.fenleiIds
    try {
      const res = await fetchSpszKeyword(payload)
      if (dryRun) showPreview('批量关键词预览', res)
      else {
        keywordVisible.value = false
        ElMessage.success('批量关键词完成')
        await loadList()
      }
    } catch (error) {
      ElMessage.error(errMsg(error, dryRun ? '预览失败' : '执行失败'))
    }
  }

  function openSmartSortDialog() {
    smartVisible.value = true
  }

  async function submitSmartSort(dryRun: boolean) {
    if (smartForm.scope === 'rows' && !selectedRows.value.length)
      return ElMessage.warning('请先勾选商品')
    if (smartForm.scope === 'category' && !smartForm.fenleiIds.length)
      return ElMessage.warning('请选择分类')
    if (smartForm.groupOrder === 'custom' && !smartForm.fenleiIdsOrder.length)
      return ElMessage.warning('自定义顺序不能为空')

    let key = smartForm.key
    let dir = smartForm.dir
    let groupByFenlei = smartForm.groupByFenlei
    if (smartForm.uiMode === 'simple') {
      const map: Record<string, { key: string; dir: 'asc' | 'desc'; group: boolean }> = {
        nameAsc: { key: 'name', dir: 'asc', group: true },
        nameDesc: { key: 'name', dir: 'desc', group: true },
        cidAsc: { key: 'cid', dir: 'asc', group: false },
        cidDesc: { key: 'cid', dir: 'desc', group: false },
        nounAsc: { key: 'noun', dir: 'asc', group: true }
      }
      const p = map[smartForm.preset] || map.nameAsc
      key = p.key
      dir = p.dir
      groupByFenlei = p.group
    }

    const payload: Record<string, unknown> = {
      scope: smartForm.scope,
      key,
      dir,
      group_by_fenlei: groupByFenlei ? 1 : 0,
      start_from: Number(smartForm.startFrom || 1),
      group_order: smartForm.groupOrder,
      dry_run: dryRun ? 1 : 0
    }
    if (smartForm.scope === 'rows') payload.cids = idsFromSelected()
    if (smartForm.scope === 'category') payload.fenlei_ids = smartForm.fenleiIds
    if (smartForm.groupOrder === 'custom') payload.fenlei_ids_order = smartForm.fenleiIdsOrder
    try {
      const res = await fetchSpszSmartSort(payload)
      if (dryRun) showPreview('智能排序预览', res)
      else {
        smartVisible.value = false
        ElMessage.success('智能排序完成')
        await loadList()
      }
    } catch (error) {
      ElMessage.error(errMsg(error, dryRun ? '预览失败' : '执行失败'))
    }
  }

  function showPreview(title: string, data: unknown) {
    previewTitle.value = title
    previewText.value = JSON.stringify(data, null, 2)
    previewVisible.value = true
  }

  function errMsg(error: unknown, fallback: string) {
    if (!isHttpError(error)) return fallback
    const msg = String(error.message || '').toLowerCase()
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限，仅管理员可操作商品管理'
    if (msg.includes('no static resource')) return '接口不存在，请确认后端已更新'
    if (error.code === 404) return '接口不存在，请确认后端已更新'
    if (error.code >= 500) return '后端服务异常，请稍后重试'
    return fallback
  }
</script>

<style scoped lang="scss">
  .spsz-page {
    padding-bottom: 8px;

    .search-card,
    .table-card {
      border-radius: 14px;
    }

    .search-card {
      margin-bottom: 12px;
    }

    .search-form {
      margin-bottom: -18px;
    }

    .w-240 {
      width: 240px;
    }

    .w-180 {
      width: 180px;
    }

    .w-140 {
      width: 140px;
    }

    .table-card {
      :deep(.el-card__body) {
        padding-top: 12px;
      }
    }

    .table-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }
    .table-title {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
    }
    .toolbar {
      margin-bottom: 10px;
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    .operation-group {
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .cell-number {
      width: 148px;

      :deep(.el-input__wrapper) {
        min-height: 38px;
        padding-top: 0;
        padding-bottom: 0;
      }

      :deep(.el-input-number__increase),
      :deep(.el-input-number__decrease) {
        width: 30px;
      }
    }

    .cell-number.dirty :deep(.el-input__wrapper) {
      box-shadow: 0 0 0 1px #e6a23c inset;
      background: #fff9eb;
    }

    :deep(td.num-op-col .cell) {
      overflow: visible;
      text-overflow: clip;
    }

    :deep(td.num-op-col .cell-number),
    :deep(td.num-op-col .el-input-number) {
      overflow: visible;
    }

    .dialog-form {
      :deep(.el-form-item__label) {
        font-weight: 600;
        color: var(--el-text-color-primary);
      }

      :deep(.el-input__wrapper),
      :deep(.el-textarea__inner),
      :deep(.el-select__wrapper),
      :deep(.el-input-number) {
        border-radius: 10px;
      }

      :deep(.el-input__wrapper),
      :deep(.el-textarea__inner),
      :deep(.el-select__wrapper) {
        transition:
          box-shadow 0.2s ease,
          border-color 0.2s ease;
      }

      :deep(.el-input__wrapper.is-focus),
      :deep(.el-select__wrapper.is-focused),
      :deep(.el-textarea__inner:focus) {
        box-shadow: 0 0 0 3px rgb(64 158 255 / 15%);
      }
    }

    :deep(.spsz-edit-dialog .el-dialog) {
      max-width: min(860px, 92vw);
      max-height: 88vh;
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    :deep(.spsz-edit-dialog .el-dialog__body) {
      max-height: calc(88vh - 130px);
      overflow: auto;
      padding-right: 8px;
    }

    .preview-text {
      margin: 0;
      max-height: 56vh;
      overflow: auto;
      padding: 12px;
      border-radius: 10px;
      background: #111827;
      color: #d1d5db;
      font-size: 12px;
      line-height: 1.6;
      white-space: pre-wrap;
      word-break: break-word;
    }
  }

  @media (max-width: 768px) {
    .spsz-page {
      .search-form :deep(.el-form-item) {
        margin-right: 0;
        width: 100%;
      }
      .w-240,
      .w-180,
      .w-140 {
        width: 100% !important;
      }
      .toolbar :deep(.el-button) {
        flex: 1;
        min-width: 120px;
      }

      :deep(.spsz-edit-dialog .el-dialog) {
        width: 94vw !important;
        max-width: 94vw;
        margin-top: 4vh !important;
      }

      :deep(.spsz-edit-dialog .el-dialog__body) {
        max-height: 70vh;
      }
    }
  }
</style>
