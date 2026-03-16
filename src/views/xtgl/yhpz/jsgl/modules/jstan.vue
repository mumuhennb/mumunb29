<template>
  <ElDialog
    v-model="visible"
    :title="dialogType === 'add' ? '新增角色' : '编辑角色'"
    width="30%"
    align-center
    @close="handleClose"
  >
    <ElForm ref="formRef" :model="form" :rules="rules" label-width="120px">
      <ElFormItem label="角色名称" prop="roleName">
        <ElInput v-model="form.roleName" placeholder="请输入角色名称" />
      </ElFormItem>
      <ElFormItem label="角色编码" prop="roleCode">
        <ElInput v-model="form.roleCode" placeholder="请输入角色编码" />
      </ElFormItem>
      <ElFormItem label="描述" prop="description">
        <ElInput
          v-model="form.description"
          type="textarea"
          :rows="3"
          placeholder="请输入角色描述"
        />
      </ElFormItem>
      <ElFormItem label="启用">
        <ElSwitch v-model="form.enabled" />
      </ElFormItem>
    </ElForm>

    <template #footer>
      <ElButton @click="handleClose">取消</ElButton>
      <ElButton type="primary" :loading="loading" @click="handleSubmit">提交</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import type { FormInstance, FormRules } from 'element-plus'
  import {
    createJsgl,
    updateJsgl,
    type JsglRow,
    type JsglSavePayload
  } from '@/api/xtgl/yhpz/jsglapi'

  interface Props {
    modelValue: boolean
    dialogType: 'add' | 'edit'
    roleData?: JsglRow
  }

  interface Emits {
    (e: 'update:modelValue', value: boolean): void
    (e: 'success'): void
  }

  const props = withDefaults(defineProps<Props>(), {
    modelValue: false,
    dialogType: 'add',
    roleData: undefined
  })

  const emit = defineEmits<Emits>()

  const formRef = ref<FormInstance>()
  const loading = ref(false)

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const rules = reactive<FormRules>({
    roleName: [
      { required: true, message: '请输入角色名称', trigger: 'blur' },
      { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
    ],
    roleCode: [
      { required: true, message: '请输入角色编码', trigger: 'blur' },
      { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
    ],
    description: [{ required: true, message: '请输入角色描述', trigger: 'blur' }]
  })

  const form = reactive<JsglRow>({
    roleId: 0,
    roleName: '',
    roleCode: '',
    description: '',
    createTime: '',
    enabled: true
  })

  const initForm = () => {
    if (props.dialogType === 'edit' && props.roleData) {
      Object.assign(form, props.roleData)
      return
    }

    Object.assign(form, {
      roleId: 0,
      roleName: '',
      roleCode: '',
      description: '',
      createTime: '',
      enabled: true
    })
  }

  watch(
    () => props.modelValue,
    (value) => {
      if (value) {
        initForm()
      }
    }
  )

  watch(
    () => props.roleData,
    () => {
      if (props.modelValue) {
        initForm()
      }
    },
    { deep: true }
  )

  const handleClose = () => {
    visible.value = false
    formRef.value?.resetFields()
  }

  const handleSubmit = async () => {
    if (!formRef.value || loading.value) {
      return
    }

    try {
      loading.value = true
      await formRef.value.validate()

      const payload: JsglSavePayload = {
        roleName: form.roleName.trim(),
        roleCode: form.roleCode.trim(),
        description: form.description?.trim() || '',
        enabled: !!form.enabled
      }

      if (props.dialogType === 'edit') {
        if (!form.roleId) {
          ElMessage.error('角色ID不存在，无法更新')
          return
        }
        await updateJsgl(form.roleId, payload)
      } else {
        await createJsgl(payload)
      }

      ElMessage.success(props.dialogType === 'add' ? '新增成功' : '修改成功')
      emit('success')
      handleClose()
    } catch (error) {
      console.error('save role failed:', error)
    } finally {
      loading.value = false
    }
  }
</script>
