<template>
  <div class="install-page">
    <ElCard class="install-card" shadow="never">
      <template #header>
        <div class="header">
          <h2>安装向导</h2>
          <ElTag :type="statusInstalled ? 'success' : 'warning'" effect="light">
            {{ statusInstalled ? '已安装' : '未安装' }}
          </ElTag>
        </div>
      </template>

      <ElSteps :active="step" align-center>
        <ElStep title="环境检测" />
        <ElStep title="配置填写" />
        <ElStep title="安装完成" />
      </ElSteps>

      <div v-if="step === 0" class="step-box">
        <div class="actions">
          <ElButton @click="loadEnv" :loading="loadingEnv">重新检测</ElButton>
          <ElButton type="primary" :disabled="hasEnvError" @click="step = 1">下一步</ElButton>
        </div>
        <ElAlert
          v-if="hasEnvError"
          type="error"
          :closable="false"
          title="存在未通过的环境检查项，请先修复后继续。"
          class="mb-3"
        />
        <ElTable :data="envList" border>
          <ElTableColumn prop="name" label="环境" width="140" />
          <ElTableColumn prop="need" label="要求" width="120" />
          <ElTableColumn label="当前">
            <template #default="{ row }">
              <span v-if="row.ok">{{ row.now || '-' }}</span>
              <span v-else class="text-red">{{ row.msg || '未通过' }}</span>
            </template>
          </ElTableColumn>
          <ElTableColumn label="状态" width="90" align="center">
            <template #default="{ row }">
              <ElTag :type="row.ok ? 'success' : 'danger'" effect="light">
                {{ row.ok ? '通过' : '失败' }}
              </ElTag>
            </template>
          </ElTableColumn>
        </ElTable>
      </div>

      <div v-if="step === 1" class="step-box">
        <ElForm label-width="120px" :model="form">
          <ElDivider content-position="left">数据库配置</ElDivider>
          <ElFormItem label="数据库服务器">
            <ElInput v-model.trim="form.db.host" placeholder="127.0.0.1" />
          </ElFormItem>
          <ElFormItem label="数据库端口">
            <ElInputNumber v-model="form.db.port" :min="1" :max="65535" />
          </ElFormItem>
          <ElFormItem label="数据库名">
            <ElInput v-model.trim="form.db.dbName" placeholder="coursex" />
          </ElFormItem>
          <ElFormItem label="数据库用户名">
            <ElInput v-model.trim="form.db.user" placeholder="root" />
          </ElFormItem>
          <ElFormItem label="数据库密码">
            <ElInput v-model="form.db.password" type="password" show-password />
          </ElFormItem>

          <ElDivider content-position="left">站点配置</ElDivider>
          <ElFormItem label="站点名称">
            <ElInput v-model.trim="form.site.siteName" placeholder="木木牛逼" />
          </ElFormItem>
          <ElFormItem label="管理员账户">
            <ElInput v-model.trim="form.site.adminUser" placeholder="admin" />
          </ElFormItem>
          <ElFormItem label="管理员密码">
            <ElInput v-model="form.site.adminPassword" type="password" show-password />
          </ElFormItem>

          <ElFormItem label="安装模式">
            <ElRadioGroup v-model="form.mode">
              <ElRadio label="incremental">增量安装（查漏补缺）</ElRadio>
              <ElRadio label="full">全新安装（重建表结构和关键数据）</ElRadio>
            </ElRadioGroup>
          </ElFormItem>

          <div class="actions actions-compact">
            <ElButton @click="checkDb" :loading="checkingDb">检测数据库连通性</ElButton>
            <ElButton @click="loadSchemaPreview" :loading="previewingSchema" :disabled="form.mode !== 'incremental'">
              一键对齐字段检测
            </ElButton>
            <ElButton
              type="warning"
              @click="calibrateNow"
              :loading="calibrating"
              :disabled="form.mode !== 'incremental'"
            >
              一键校准数据库
            </ElButton>
            <ElButton type="primary" :loading="installing" @click="installNow">开始安装</ElButton>
          </div>

          <ElAlert
            v-if="form.mode === 'incremental'"
            class="mb-3"
            type="info"
            :closable="false"
            title="增量安装将自动按目标结构补齐缺失字段，并尽量按基线顺序对齐字段位置。"
          />

          <ElCard v-if="dbCheckResult" shadow="never" class="db-check-card">
            <template #header>
              <div class="section-title">数据库检测结果</div>
            </template>
            <ElDescriptions :column="2" border>
              <ElDescriptionsItem label="MySQL 版本">
                {{ dbCheckResult.mysqlVersion || '-' }}
              </ElDescriptionsItem>
              <ElDescriptionsItem label="数据库存在">
                <ElTag :type="dbCheckResult.databaseExists ? 'success' : 'warning'" effect="light">
                  {{ dbCheckResult.databaseExists ? '是' : '否' }}
                </ElTag>
              </ElDescriptionsItem>
              <ElDescriptionsItem label="可连接数据库">
                <ElTag :type="dbCheckResult.dbConnect ? 'success' : 'warning'" effect="light">
                  {{ dbCheckResult.dbConnect ? '是' : '否' }}
                </ElTag>
              </ElDescriptionsItem>
              <ElDescriptionsItem label="核心表状态">
                config={{ dbCheckResult.configTable ? 'ok' : 'missing' }} / user={{ dbCheckResult.userTable ? 'ok' : 'missing' }}
              </ElDescriptionsItem>
            </ElDescriptions>
          </ElCard>

          <ElCard v-if="schemaPreview" shadow="never" class="schema-preview-card">
            <template #header>
              <div class="section-title">字段对齐检测预览</div>
            </template>
            <ElDescriptions :column="4" border size="small">
              <ElDescriptionsItem label="缺失表">{{ schemaSummary?.missingTables || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="缺失字段">{{ schemaSummary?.missingColumns || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="顺序漂移表">{{ schemaSummary?.orderDriftTables || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="已存在表">{{ schemaSummary?.existingTables || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="菜单基线数">{{ schemaSummary?.menuSeedRows || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="菜单库内数">{{ schemaSummary?.menuDbRows || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="菜单缺失ID">{{ schemaSummary?.menuMissingById || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="菜单变更ID">{{ schemaSummary?.menuChangedById || 0 }}</ElDescriptionsItem>
              <ElDescriptionsItem label="菜单多余ID">{{ schemaSummary?.menuExtraById || 0 }}</ElDescriptionsItem>
            </ElDescriptions>

            <ElAlert
              class="mt-3"
              :type="schemaHasAnyChanges ? 'warning' : 'success'"
              :closable="false"
              :title="schemaHasAnyChanges ? '检测到可对齐项，安装时将自动补齐/对齐。' : '当前结构与基线兼容良好，无需额外对齐。'"
            />

            <div class="preview-section mt-3" v-if="schemaMenuHasAnyChanges">
              <div class="preview-label">菜单差异样本（ID）</div>
              <ElDescriptions :column="1" border size="small">
                <ElDescriptionsItem label="缺失ID">
                  {{ (schemaMenuDiff?.missingIdsSample || []).join(', ') || '-' }}
                </ElDescriptionsItem>
                <ElDescriptionsItem label="变更ID">
                  {{ (schemaMenuDiff?.changedIdsSample || []).join(', ') || '-' }}
                </ElDescriptionsItem>
                <ElDescriptionsItem label="多余ID">
                  {{ (schemaMenuDiff?.extraIdsSample || []).join(', ') || '-' }}
                </ElDescriptionsItem>
              </ElDescriptions>
            </div>

            <ElCollapse v-model="previewOpenTables" class="mt-3">
              <ElCollapseItem
                v-for="table in schemaTables"
                :key="table.table"
                :name="table.table"
              >
                <template #title>
                  <div class="preview-table-title">
                    <span class="mono">{{ table.table }}</span>
                    <ElTag v-if="table.missingTable" type="danger" effect="light">缺失整表</ElTag>
                    <ElTag v-else-if="table.missingColumnCount > 0" type="warning" effect="light">
                      缺失字段 {{ table.missingColumnCount }}
                    </ElTag>
                    <ElTag v-else-if="table.orderDrift" type="info" effect="light">
                      顺序漂移 {{ table.orderDriftCount }}
                    </ElTag>
                    <ElTag v-else type="success" effect="light">正常</ElTag>
                  </div>
                </template>

                <div class="preview-section" v-if="table.missingColumns?.length">
                  <div class="preview-label">缺失字段补齐 SQL</div>
                  <ElInput
                    :model-value="table.planSqlPreview.join('\n')"
                    type="textarea"
                    :rows="Math.min(12, Math.max(3, table.planSqlPreview.length + 1))"
                    readonly
                  />
                </div>

                <div class="preview-section" v-if="table.orderDriftSamples?.length">
                  <div class="preview-label">顺序漂移样本</div>
                  <ElTable :data="table.orderDriftSamples" border size="small">
                    <ElTableColumn prop="position" label="#" width="70" />
                    <ElTableColumn prop="expected" label="基线列" min-width="160" />
                    <ElTableColumn prop="current" label="当前列" min-width="160" />
                  </ElTable>
                </div>
              </ElCollapseItem>
            </ElCollapse>
          </ElCard>
        </ElForm>
      </div>

      <div v-if="step === 2" class="step-box done">
        <ElResult icon="success" title="安装完成" sub-title="数据库和基础权限已初始化，请使用管理员账号登录。">
          <template #extra>
            <ElButton type="primary" @click="goLogin">前往登录</ElButton>
          </template>
        </ElResult>
      </div>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { useRouter } from 'vue-router'
  import {
    fetchInstallCalibrate,
    fetchInstallDbCheck,
    fetchInstallEnvCheck,
    fetchInstallExecute,
    fetchInstallSchemaPreview,
    fetchInstallStatus,
    type InstallEnvItem,
    type InstallExecuteParams,
    type InstallSchemaPreviewResult,
    type InstallSchemaPreviewTableItem
  } from '@/api/install'

  defineOptions({ name: 'InstallPage' })

  const router = useRouter()
  const step = ref(0)
  const loadingEnv = ref(false)
  const checkingDb = ref(false)
  const previewingSchema = ref(false)
  const calibrating = ref(false)
  const installing = ref(false)
  const envList = ref<InstallEnvItem[]>([])
  const statusInstalled = ref(false)
  const dbCheckResult = ref<Record<string, any> | null>(null)
  const schemaPreview = ref<InstallSchemaPreviewResult | null>(null)
  const previewOpenTables = ref<string[]>([])

  const form = reactive<InstallExecuteParams>({
    mode: 'incremental',
    db: {
      host: '127.0.0.1',
      port: 3306,
      dbName: '',
      user: '',
      password: ''
    },
    site: {
      siteName: '木木牛逼',
      adminUser: 'admin',
      adminPassword: '123456'
    }
  })

  const hasEnvError = computed(() => envList.value.some((item) => !item.ok))
  const schemaSummary = computed(() => schemaPreview.value?.summary || null)
  const schemaMenuDiff = computed(() => schemaPreview.value?.menuDiff || null)
  const schemaTables = computed<InstallSchemaPreviewTableItem[]>(
    () => schemaPreview.value?.tables || []
  )
  const schemaMenuHasAnyChanges = computed(() => {
    const summary = schemaSummary.value
    if (!summary) return false
    return (
      Number(summary.menuMissingById || 0) > 0 ||
      Number(summary.menuChangedById || 0) > 0 ||
      Number(summary.menuExtraById || 0) > 0
    )
  })
  const schemaHasAnyChanges = computed(() => {
    const summary = schemaSummary.value
    if (!summary) return false
    return (
      Number(summary.missingTables || 0) > 0 ||
      Number(summary.missingColumns || 0) > 0 ||
      Number(summary.orderDriftTables || 0) > 0 ||
      Number(summary.menuMissingById || 0) > 0 ||
      Number(summary.menuChangedById || 0) > 0 ||
      Number(summary.menuExtraById || 0) > 0
    )
  })

  onMounted(async () => {
    await Promise.all([loadStatus(), loadEnv()])
    if (statusInstalled.value) {
      step.value = 2
    }
  })

  async function loadStatus() {
    const data = await fetchInstallStatus()
    statusInstalled.value = Boolean(data?.installed)
  }

  async function loadEnv() {
    loadingEnv.value = true
    try {
      envList.value = (await fetchInstallEnvCheck()) || []
    } finally {
      loadingEnv.value = false
    }
  }

  async function checkDb() {
    if (!ensureDbFields()) return
    checkingDb.value = true
    try {
      const ret = await fetchInstallDbCheck(form.db)
      dbCheckResult.value = ret || null
      if (ret?.dbConnect) {
        ElMessage.success('数据库连接正常')
      } else if (ret?.databaseExists === false) {
        ElMessage.info('数据库不存在，安装时会自动创建')
      } else {
        ElMessage.warning('数据库检查完成，请确认配置')
      }
    } finally {
      checkingDb.value = false
    }
  }

  async function loadSchemaPreview() {
    if (!ensureDbFields()) return
    previewingSchema.value = true
    try {
      const ret = await fetchInstallSchemaPreview({
        mode: form.mode,
        db: form.db
      })
      schemaPreview.value = ret || null
      const changedTables = (ret?.tables || [])
        .filter(
          (item) =>
            item.missingTable ||
            Number(item.missingColumnCount || 0) > 0 ||
            Number(item.orderDriftCount || 0) > 0
        )
        .map((item) => item.table)
      previewOpenTables.value = changedTables.slice(0, 12)
      ElMessage.success('结构/菜单对齐预览已更新')
    } finally {
      previewingSchema.value = false
    }
  }

  async function installNow() {
    if (!ensureDbFields()) return
    installing.value = true
    try {
      await fetchInstallExecute(form)
      ElMessage.success('安装成功')
      step.value = 2
      statusInstalled.value = true
    } finally {
      installing.value = false
    }
  }

  async function calibrateNow() {
    if (!ensureDbFields()) return
    calibrating.value = true
    try {
      await fetchInstallCalibrate({
        mode: 'incremental',
        db: form.db
      })
      ElMessage.success('数据库校准完成')
      await loadSchemaPreview()
    } finally {
      calibrating.value = false
    }
  }

  function ensureDbFields(): boolean {
    if (!form.db.host || !form.db.dbName || !form.db.user) {
      ElMessage.warning('请先完整填写数据库配置')
      return false
    }
    return true
  }

  function goLogin() {
    router.replace('/auth/login')
  }
</script>

<style scoped lang="scss">
  .install-page {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 16px;
    background: linear-gradient(135deg, #f7fbff, #eef5ff 55%, #f5f9f7);
  }

  .install-card {
    width: 100%;
    max-width: 920px;
  }

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .step-box {
    margin-top: 20px;
  }

  .actions {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;
    flex-wrap: wrap;
  }

  .actions-compact {
    margin-bottom: 12px;
  }

  .section-title {
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .db-check-card,
  .schema-preview-card {
    margin-top: 12px;
    border: 1px solid var(--el-border-color-lighter);
  }

  .preview-table-title {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .preview-section + .preview-section {
    margin-top: 10px;
  }

  .preview-label {
    margin-bottom: 8px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .mono {
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    font-size: 13px;
  }

  .mt-3 {
    margin-top: 12px;
  }

  .done {
    padding-top: 30px;
  }

  .text-red {
    color: #f56c6c;
  }

  .mb-3 {
    margin-bottom: 12px;
  }
</style>
