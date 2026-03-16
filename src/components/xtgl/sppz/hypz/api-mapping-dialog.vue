<template>
  <ElDialog
    v-model="visible"
    :title="title"
    width="860px"
    class="mapping-dialog"
    :close-on-click-modal="false"
    :before-close="handleBeforeClose"
    destroy-on-close
  >
    <section class="mapping-section">
      <h4 class="section-title">请求参数映射</h4>
      <ElTable :data="draftReqMap" border size="small">
        <ElTableColumn label="上游参数名" min-width="220">
          <template #default="{ row }">
            <ElInput v-model.trim="row.upstream" placeholder="例如 uid / key / oid" />
          </template>
        </ElTableColumn>
        <ElTableColumn label="本地参数" min-width="240">
          <template #default="{ row }">
            <ElSelect
              v-model="row.local"
              class="w-full"
              filterable
              clearable
              allow-create
              default-first-option
            >
              <ElOption
                v-for="option in requestLocalOptions"
                :key="`req-${option.value}`"
                :label="option.label"
                :value="option.value"
              />
            </ElSelect>
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="90" align="center">
          <template #default="{ $index }">
            <ElButton link type="danger" @click="removeReqRow($index)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>
      <ElButton type="primary" plain class="mt-10" @click="addReqRow">+ 添加参数映射</ElButton>
    </section>

    <section class="mapping-section">
      <h4 class="section-title">响应字段映射</h4>
      <ElTable :data="draftRespMap" border size="small">
        <ElTableColumn label="上游字段名" min-width="220">
          <template #default="{ row }">
            <ElInput v-model.trim="row.upstream" placeholder="例如 text / msg / status" />
          </template>
        </ElTableColumn>
        <ElTableColumn label="本地字段" min-width="240">
          <template #default="{ row }">
            <ElSelect
              v-model="row.local"
              class="w-full"
              filterable
              clearable
              allow-create
              default-first-option
            >
              <ElOption
                v-for="option in responseLocalOptions"
                :key="`resp-${option.value}`"
                :label="option.label"
                :value="option.value"
              />
            </ElSelect>
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="90" align="center">
          <template #default="{ $index }">
            <ElButton link type="danger" @click="removeRespRow($index)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>
      <ElButton type="primary" plain class="mt-10" @click="addRespRow">+ 添加字段映射</ElButton>
    </section>

    <template #footer>
      <div class="dialog-footer">
        <ElButton type="danger" plain @click="requestClose">取消</ElButton>
        <ElButton type="primary" @click="submit">确定</ElButton>
      </div>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { computed, ref, watch } from 'vue'
  import type { MapRow, SelectOption } from '@/views/xtgl/sppz/hypz/constants/hypz-template'
  import { cloneMapRows } from '@/views/xtgl/sppz/hypz/constants/hypz-template'

  interface MappingValue {
    reqMap: MapRow[]
    respMap: MapRow[]
  }

  const props = defineProps<{
    modelValue: boolean
    title: string
    value: MappingValue
    defaultValue?: MappingValue
    requestLocalOptions: SelectOption[]
    responseLocalOptions: SelectOption[]
  }>()

  const emit = defineEmits<{
    'update:modelValue': [value: boolean]
    confirm: [value: MappingValue]
  }>()

  const visible = computed({
    get: () => props.modelValue,
    set: (value: boolean) => emit('update:modelValue', value)
  })

  const draftReqMap = ref<MapRow[]>([])
  const draftRespMap = ref<MapRow[]>([])
  const snapshot = ref('')

  watch(
    () => props.modelValue,
    (open) => {
      if (!open) return
      const hasCurrent =
        (props.value.reqMap?.length || 0) > 0 || (props.value.respMap?.length || 0) > 0
      if (!hasCurrent && props.defaultValue) {
        draftReqMap.value = cloneMapRows(props.defaultValue.reqMap || [])
        draftRespMap.value = cloneMapRows(props.defaultValue.respMap || [])
      } else {
        draftReqMap.value = cloneMapRows(props.value.reqMap || [])
        draftRespMap.value = cloneMapRows(props.value.respMap || [])
      }
      snapshot.value = makeSnapshot()
    },
    { immediate: true }
  )

  function makeSnapshot() {
    return JSON.stringify({ reqMap: draftReqMap.value, respMap: draftRespMap.value })
  }

  function hasChanged() {
    return makeSnapshot() !== snapshot.value
  }

  function emptyRow(): MapRow {
    return { upstream: '', local: '' }
  }

  function addReqRow() {
    draftReqMap.value.push(emptyRow())
  }

  function removeReqRow(index: number) {
    draftReqMap.value.splice(index, 1)
  }

  function addRespRow() {
    draftRespMap.value.push(emptyRow())
  }

  function removeRespRow(index: number) {
    draftRespMap.value.splice(index, 1)
  }

  function normalizeRows(rows: MapRow[], typeLabel: string) {
    const result: MapRow[] = []
    for (const row of rows) {
      const upstream = String(row.upstream || '').trim()
      const local = String(row.local || '').trim()
      if (!upstream && !local) continue
      if (!upstream || !local) {
        throw new Error(`${typeLabel}存在未填写完整的映射行`)
      }
      result.push({ upstream, local })
    }
    return result
  }

  async function requestClose() {
    if (!hasChanged()) {
      visible.value = false
      return
    }
    try {
      await ElMessageBox.confirm('映射已修改，确认放弃本次编辑吗？', '提示', {
        type: 'warning',
        confirmButtonText: '放弃修改',
        cancelButtonText: '继续编辑'
      })
      visible.value = false
    } catch {
      // keep open
    }
  }

  async function handleBeforeClose(done: () => void) {
    if (!hasChanged()) {
      done()
      return
    }
    try {
      await ElMessageBox.confirm('映射已修改，确认放弃本次编辑吗？', '提示', {
        type: 'warning',
        confirmButtonText: '放弃修改',
        cancelButtonText: '继续编辑'
      })
      done()
    } catch {
      // keep open
    }
  }

  function submit() {
    try {
      const reqMap = normalizeRows(draftReqMap.value, '请求参数映射')
      const respMap = normalizeRows(draftRespMap.value, '响应字段映射')
      emit('confirm', { reqMap, respMap })
      visible.value = false
    } catch (error) {
      ElMessage.warning(error instanceof Error ? error.message : '映射校验失败')
    }
  }
</script>

<style scoped lang="scss">
  .mapping-section {
    margin-bottom: 16px;
  }

  .section-title {
    margin: 0 0 10px;
    font-size: 15px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .w-full {
    width: 100%;
  }

  .mt-10 {
    margin-top: 10px;
  }

  .dialog-footer {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
  }

  .mapping-dialog {
    :deep(.el-dialog__body) {
      max-height: 62vh;
      overflow-y: auto;
    }

    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper) {
      min-height: 36px;
    }
  }
</style>

