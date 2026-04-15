<template>
  <div class="btzy-page" v-loading="loading">
    <ElCard shadow="never" class="art-card-xs">
      <div class="summary-head">
        <div class="summary-left">
          <h3 class="m-0">系统监控</h3>
          <ElTag type="success" effect="light">本机采集</ElTag>
          <ElTag :type="connTagType" effect="light">{{ connText }}</ElTag>
          <ElTag type="info" effect="light">{{ stats.sys.hostname || '未知主机' }}</ElTag>
          <span class="summary-text">{{ summaryText }}</span>
        </div>
        <ElSpace wrap>
          <ElSwitch v-model="autoRefresh" active-text="自动刷新" inactive-text="手动刷新" />
          <ElButton :icon="RefreshRight" @click="refreshStats(true)">立即刷新</ElButton>
        </ElSpace>
      </div>
    </ElCard>

    <ElRow :gutter="12">
      <ElCol :xs="24" :sm="12" :lg="6">
        <ElCard shadow="never" class="metric-card">
          <template #header>
            <div class="metric-header">
              <span class="metric-title">CPU使用率</span>
              <i class="ri-cpu-line metric-icon text-blue" />
            </div>
          </template>
          <div class="metric-value text-blue">{{ formatPercent(stats.cpu) }}</div>
          <ElProgress :percentage="safePercent(stats.cpu)" :stroke-width="12" />
          <div class="metric-sub">
            <span>Load: {{ formatLoad(stats.load) }}</span>
            <span>{{ stats.load.cores || 1 }}核</span>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :sm="12" :lg="6">
        <ElCard shadow="never" class="metric-card">
          <template #header>
            <div class="metric-header">
              <span class="metric-title">内存使用</span>
              <i class="ri-ram-2-line metric-icon text-green" />
            </div>
          </template>
          <div class="metric-value text-green">{{ formatPercent(stats.mem.percent) }}</div>
          <ElProgress
            :percentage="safePercent(stats.mem.percent)"
            :stroke-width="12"
            status="success"
          />
          <div class="metric-sub">
            <span>已用: {{ formatBytes(stats.mem.used) }}</span>
            <span>总计: {{ formatBytes(stats.mem.total) }}</span>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :sm="12" :lg="6">
        <ElCard shadow="never" class="metric-card">
          <template #header>
            <div class="metric-header">
              <span class="metric-title">负载率</span>
              <i class="ri-line-chart-line metric-icon text-orange" />
            </div>
          </template>
          <div class="metric-value text-orange">{{ formatPercent(stats.fz) }}</div>
          <ElProgress :percentage="safePercent(stats.fz)" :stroke-width="12" status="warning" />
          <div class="metric-sub">
            <span>1分钟负载: {{ fixedNum(stats.load.load1) }}</span>
            <span>5分钟: {{ fixedNum(stats.load.load5) }}</span>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :sm="12" :lg="6">
        <ElCard shadow="never" class="metric-card">
          <template #header>
            <div class="metric-header">
              <span class="metric-title">磁盘使用</span>
              <i class="ri-hard-drive-2-line metric-icon text-purple" />
            </div>
          </template>
          <div class="metric-value text-purple">{{ formatPercent(stats.disk.percent) }}</div>
          <ElProgress
            :percentage="safePercent(stats.disk.percent)"
            :stroke-width="12"
            color="#8b5cf6"
          />
          <div class="metric-sub">
            <span>已用: {{ formatBytes(stats.disk.used) }}</span>
            <span>剩余: {{ formatBytes(stats.disk.free) }}</span>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElRow :gutter="12">
      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>网络流量</span>
              <ElTag effect="light">{{ stats.net.iface || 'unknown' }}</ElTag>
            </div>
          </template>
          <div class="grid-two">
            <div class="metric-mini">
              <div class="label">发送总量</div>
              <div class="value text-blue">{{ formatBytes(stats.net.tx_total) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">接收总量</div>
              <div class="value text-green">{{ formatBytes(stats.net.rx_total) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">上行速率</div>
              <div class="value">{{ formatSpeed(stats.net.tx_speed) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">下行速率</div>
              <div class="value">{{ formatSpeed(stats.net.rx_speed) }}</div>
            </div>
          </div>
          <div class="panel-foot">
            <span>已建立: {{ stats.net.established }}</span>
            <span>监听中: {{ stats.net.listening }}</span>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>数据库连接池</span>
              <ElTag :type="stats.mysql.healthy ? 'success' : 'danger'" effect="light">
                {{ stats.mysql.healthy ? '健康' : '异常' }}
              </ElTag>
            </div>
          </template>
          <div class="grid-two">
            <div class="metric-mini">
              <div class="label">池大小</div>
              <div class="value">{{ stats.mysql.pool }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">空闲连接</div>
              <div class="value text-green">{{ stats.mysql.idle }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">使用中</div>
              <div class="value text-orange">{{ stats.mysql.used }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">溢出连接</div>
              <div class="value text-red">{{ stats.mysql.overflow }}</div>
            </div>
          </div>
          <div class="panel-foot">
            <span>Threads_running: {{ stats.mysql.threads_running }}</span>
            <span>Aborted_connects: {{ stats.mysql.aborted_connects }}</span>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElRow :gutter="12">
      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>Redis 缓存</span>
              <ElTag :type="stats.redis.connected ? 'success' : 'info'" effect="light">
                {{ stats.redis.connected ? '已连接' : '未连接' }}
              </ElTag>
            </div>
          </template>
          <div class="grid-two">
            <div class="metric-mini">
              <div class="label">Keys</div>
              <div class="value text-red">{{ compactNumber(stats.redis.keys) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">内存占用</div>
              <div class="value text-blue">{{ formatBytes(stats.redis.used_memory) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">命中率</div>
              <div class="value text-green">{{ formatPercent(stats.redis.hit_rate) }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">客户端</div>
              <div class="value">{{ stats.redis.clients }}</div>
            </div>
          </div>
          <div class="panel-foot">
            <span>版本: {{ stats.redis.version || '未知' }}</span>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>应用进程</span>
              <ElTag effect="light">PID: {{ stats.app.pid || '-' }}</ElTag>
            </div>
          </template>
          <div class="grid-two">
            <div class="metric-mini">
              <div class="label">线程数</div>
              <div class="value">{{ stats.app.threads ?? '-' }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">文件句柄</div>
              <div class="value">{{ stats.app.files ?? '-' }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">连接数</div>
              <div class="value">{{ stats.app.connections ?? '-' }}</div>
            </div>
            <div class="metric-mini">
              <div class="label">内存占比</div>
              <div class="value text-green">{{ formatNullablePercent(stats.app.mem_percent) }}</div>
            </div>
          </div>
          <div class="panel-foot">
            <span>公网IP: {{ stats.ip.public || '-' }}</span>
            <span>客户端IP: {{ stats.ip.client || '-' }}</span>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElRow :gutter="12">
      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>实时趋势 · CPU / 内存</span>
            </div>
          </template>
          <div class="chart-title">CPU / 内存 (%)</div>
          <ArtLineChart
            :data="trendLines.cpuMem"
            :xAxisData="trend.labels"
            :showLegend="true"
            :realtimeMode="true"
            symbol="none"
          />
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :lg="12">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>实时趋势 · 网络速率</span>
            </div>
          </template>
          <div class="chart-title">网络速率 (B/s)</div>
          <ArtLineChart
            :data="trendLines.net"
            :xAxisData="trend.labels"
            :showLegend="true"
            :realtimeMode="true"
            symbol="none"
          />
        </ElCard>
      </ElCol>
    </ElRow>

    <ElRow :gutter="12">
      <ElCol :xs="24">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title">
              <span>系统信息</span>
              <ElTag effect="light">{{ stats.sys.uptime || '-' }}</ElTag>
            </div>
          </template>
          <ElDescriptions :column="2" border size="small" class="sys-desc">
            <ElDescriptionsItem label="CPU型号">{{
              stats.sys.cpu_model || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="内核版本">{{ stats.sys.kernel || '-' }}</ElDescriptionsItem>
            <ElDescriptionsItem label="操作系统">{{ stats.sys.os || '-' }}</ElDescriptionsItem>
            <ElDescriptionsItem label="系统架构">{{ stats.sys.arch || '-' }}</ElDescriptionsItem>
            <ElDescriptionsItem label="Java版本">{{
              stats.sys.java_version || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="MySQL版本">{{
              stats.sys.mysql_version || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="Redis版本">{{
              stats.sys.redis_version || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="Nginx版本">{{
              stats.sys.nginx_version || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="内存总量">{{
              stats.sys.mem_total || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="主机名">{{ stats.sys.hostname || '-' }}</ElDescriptionsItem>
            <ElDescriptionsItem label="路由源IP">{{
              stats.ip.route_src || '-'
            }}</ElDescriptionsItem>
            <ElDescriptionsItem label="本地IP">{{ stats.ip.local || '-' }}</ElDescriptionsItem>
          </ElDescriptions>
        </ElCard>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
  import { RefreshRight } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import { fetchBtzyStats, type BtzyStats } from '@/api/xtgl/xtxx/btzyapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglXtxxBtzy' })

  const loading = ref(false)
  const autoRefresh = ref(true)
  const lastRefreshText = ref('-')
  const lastErrorMessage = ref('')
  const connStatus = ref<'checking' | 'ok' | 'error'>('checking')
  const refreshMs = 1000
  const trendMax = 120
  const trendSmoothAlpha = 0.45
  const isRefreshing = ref(false)
  let refreshTimer: ReturnType<typeof setTimeout> | null = null

  const stats = reactive<BtzyStats>(createEmptyStats())
  const trend = reactive({
    labels: [] as string[],
    cpu: [] as number[],
    mem: [] as number[],
    rx: [] as number[],
    tx: [] as number[]
  })

  const trendLines = computed(() => ({
    cpuMem: [
      { name: 'CPU', data: trend.cpu },
      { name: '内存', data: trend.mem }
    ],
    net: [
      { name: '下行', data: trend.rx },
      { name: '上行', data: trend.tx }
    ]
  }))

  const connText = computed(() => {
    if (connStatus.value === 'ok') return '连接正常'
    if (connStatus.value === 'error') return '连接异常'
    return '检测中'
  })

  const connTagType = computed(() => {
    if (connStatus.value === 'ok') return 'success'
    if (connStatus.value === 'error') return 'danger'
    return 'info'
  })

  const summaryText = computed(() => {
    if (connStatus.value === 'error') {
      return lastErrorMessage.value || '后端连接异常'
    }
    return `最后刷新：${lastRefreshText.value}`
  })

  onMounted(async () => {
    await refreshStats(false)
    startAutoRefresh()
  })

  onUnmounted(() => {
    stopAutoRefresh()
  })

  watch(autoRefresh, (enabled) => {
    if (enabled) {
      startAutoRefresh()
      return
    }
    stopAutoRefresh()
  })

  async function refreshStats(showToast: boolean) {
    if (isRefreshing.value) {
      return
    }
    isRefreshing.value = true
    if (!stats.ts) {
      loading.value = true
    }
    try {
      const data = await fetchBtzyStats()
      assignStats(data)
      pushTrend(data)
      lastRefreshText.value = formatDateTime(data.ts)
      connStatus.value = 'ok'
      lastErrorMessage.value = ''
      if (showToast) {
        ElMessage.success('刷新成功')
      }
    } catch (error) {
      connStatus.value = 'error'
      lastErrorMessage.value = resolveError(error, '监控数据获取失败')
      if (showToast) {
        ElMessage.error(resolveError(error, '监控数据获取失败'))
      }
    } finally {
      isRefreshing.value = false
      loading.value = false
    }
  }

  function startAutoRefresh() {
    stopAutoRefresh()
    scheduleNextRefresh()
  }

  function scheduleNextRefresh() {
    if (!autoRefresh.value) {
      return
    }
    refreshTimer = setTimeout(async () => {
      await refreshStats(false)
      scheduleNextRefresh()
    }, refreshMs)
  }

  function stopAutoRefresh() {
    if (refreshTimer) {
      clearTimeout(refreshTimer)
      refreshTimer = null
    }
  }

  function assignStats(data: BtzyStats) {
    stats.cpu = num(data.cpu)
    stats.load = {
      load1: num(data.load?.load1),
      load5: num(data.load?.load5),
      load15: num(data.load?.load15),
      cores: Math.max(1, num(data.load?.cores))
    }
    stats.fz = num(data.fz)
    stats.mem = {
      total: num(data.mem?.total),
      used: num(data.mem?.used),
      avail: num(data.mem?.avail),
      percent: num(data.mem?.percent)
    }
    stats.disk = {
      total: num(data.disk?.total),
      used: num(data.disk?.used),
      free: num(data.disk?.free),
      percent: num(data.disk?.percent)
    }
    stats.net = {
      iface: text(data.net?.iface),
      rx_total: num(data.net?.rx_total),
      tx_total: num(data.net?.tx_total),
      rx_speed: num(data.net?.rx_speed),
      tx_speed: num(data.net?.tx_speed),
      established: num(data.net?.established),
      listening: num(data.net?.listening)
    }
    stats.mysql = {
      healthy: Boolean(data.mysql?.healthy),
      pool: num(data.mysql?.pool),
      idle: num(data.mysql?.idle),
      used: num(data.mysql?.used),
      overflow: num(data.mysql?.overflow),
      threads_running: num(data.mysql?.threads_running),
      threads_connected: num(data.mysql?.threads_connected),
      aborted_connects: num(data.mysql?.aborted_connects),
      note: text(data.mysql?.note)
    }
    stats.redis = {
      connected: Boolean(data.redis?.connected),
      keys: num(data.redis?.keys),
      used_memory: num(data.redis?.used_memory),
      hit_rate: num(data.redis?.hit_rate),
      clients: num(data.redis?.clients),
      version: text(data.redis?.version)
    }
    stats.app = {
      pid: num(data.app?.pid),
      threads: num(data.app?.threads),
      connections: nullableNum(data.app?.connections),
      files: nullableNum(data.app?.files),
      mem_percent: nullableNum(data.app?.mem_percent)
    }
    stats.sys = {
      cpu_model: text(data.sys?.cpu_model),
      kernel: text(data.sys?.kernel),
      os: text(data.sys?.os),
      arch: text(data.sys?.arch),
      java_version: text(data.sys?.java_version),
      mysql_version: text(data.sys?.mysql_version),
      redis_version: text(data.sys?.redis_version),
      nginx_version: text(data.sys?.nginx_version),
      mem_total: text(data.sys?.mem_total),
      hostname: text(data.sys?.hostname),
      uptime: text(data.sys?.uptime)
    }
    stats.ip = {
      public: text(data.ip?.public),
      client: text(data.ip?.client),
      route_src: text(data.ip?.route_src),
      local: text(data.ip?.local)
    }
    stats.ts = num(data.ts)
  }

  function pushTrend(data: BtzyStats) {
    const label = new Date().toLocaleTimeString('zh-CN', {
      hour12: false,
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
    trend.labels.push(label)
    pushSmoothed(trend.cpu, num(data.cpu), trendSmoothAlpha)
    pushSmoothed(trend.mem, num(data.mem?.percent), trendSmoothAlpha)
    pushSmoothed(trend.rx, num(data.net?.rx_speed), trendSmoothAlpha)
    pushSmoothed(trend.tx, num(data.net?.tx_speed), trendSmoothAlpha)
    trimTrend(trendMax)
  }

  function trimTrend(max: number) {
    while (trend.labels.length > max) {
      trend.labels.shift()
      trend.cpu.shift()
      trend.mem.shift()
      trend.rx.shift()
      trend.tx.shift()
    }
  }

  function pushSmoothed(target: number[], next: number, alpha = 0.5) {
    if (!target.length) {
      target.push(next)
      return
    }
    const prev = target[target.length - 1]
    const value = prev + (next - prev) * alpha
    target.push(Number(value.toFixed(3)))
  }

  function createEmptyStats(): BtzyStats {
    return {
      cpu: 0,
      load: { load1: 0, load5: 0, load15: 0, cores: 1 },
      fz: 0,
      mem: { total: 0, used: 0, avail: 0, percent: 0 },
      disk: { total: 0, used: 0, free: 0, percent: 0 },
      net: {
        iface: '',
        rx_total: 0,
        tx_total: 0,
        rx_speed: 0,
        tx_speed: 0,
        established: 0,
        listening: 0
      },
      mysql: {
        healthy: false,
        pool: 0,
        idle: 0,
        used: 0,
        overflow: 0,
        threads_running: 0,
        threads_connected: 0,
        aborted_connects: 0,
        note: ''
      },
      redis: { connected: false, keys: 0, used_memory: 0, hit_rate: 0, clients: 0, version: '' },
      app: { pid: 0, threads: 0, connections: null, files: null, mem_percent: null },
      sys: {
        cpu_model: '',
        kernel: '',
        os: '',
        arch: '',
        java_version: '',
        mysql_version: '',
        redis_version: '',
        nginx_version: '',
        mem_total: '',
        hostname: '',
        uptime: ''
      },
      ip: { public: '', client: '', route_src: '', local: '' },
      ts: 0
    }
  }

  function formatDateTime(ts: number) {
    if (!ts) {
      return '-'
    }
    const d = new Date(ts * 1000)
    return d.toLocaleString('zh-CN', { hour12: false })
  }

  function safePercent(v: number) {
    const n = num(v)
    if (n < 0) return 0
    if (n > 100) return 100
    return Number(n.toFixed(2))
  }

  function fixedNum(v: number) {
    return num(v).toFixed(2)
  }

  function formatLoad(load: BtzyStats['load']) {
    return `${fixedNum(load.load1)}, ${fixedNum(load.load5)}, ${fixedNum(load.load15)}`
  }

  function formatPercent(v: number) {
    return `${num(v).toFixed(2)}%`
  }

  function formatNullablePercent(v: number | null) {
    if (v === null || Number.isNaN(Number(v))) {
      return '--'
    }
    return `${Number(v).toFixed(2)}%`
  }

  function formatBytes(bytes: number) {
    const size = num(bytes)
    if (size <= 0) return '0 B'
    const units = ['B', 'KB', 'MB', 'GB', 'TB', 'PB']
    let value = size
    let idx = 0
    while (value >= 1024 && idx < units.length - 1) {
      value /= 1024
      idx++
    }
    return `${idx === 0 ? value.toFixed(0) : value.toFixed(2)} ${units[idx]}`
  }

  function formatSpeed(speed: number) {
    return `${formatBytes(speed)}/s`
  }

  function compactNumber(v: number) {
    const n = num(v)
    if (n >= 1000000) return `${(n / 1000000).toFixed(2)}M`
    if (n >= 1000) return `${(n / 1000).toFixed(1)}K`
    return `${Math.round(n)}`
  }

  function num(v: unknown) {
    const n = Number(v ?? 0)
    return Number.isFinite(n) ? n : 0
  }

  function nullableNum(v: unknown) {
    if (v === null || v === undefined || v === '') return null
    const n = Number(v)
    return Number.isFinite(n) ? n : null
  }

  function text(v: unknown) {
    return String(v ?? '').trim()
  }

  function resolveError(error: unknown, fallback: string) {
    if (!isHttpError(error)) return fallback
    return error.message || fallback
  }
</script>

<style scoped lang="scss">
  .btzy-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 10px;
  }

  .summary-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .summary-left {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .summary-text {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .metric-card,
  .panel-card {
    border: 1px solid var(--el-border-color-lighter);
  }

  .metric-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .metric-title {
    font-size: 15px;
    font-weight: 600;
  }

  .metric-icon {
    font-size: 20px;
  }

  .metric-value {
    margin: 4px 0 10px;
    font-size: 28px;
    line-height: 1;
    font-weight: 700;
  }

  .metric-sub {
    margin-top: 8px;
    display: flex;
    justify-content: space-between;
    gap: 8px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .panel-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-weight: 600;
    font-size: 15px;
  }

  .grid-two {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .metric-mini {
    padding: 8px 10px;
    border-radius: 10px;
    background: var(--el-fill-color-light);
  }

  .metric-mini .label {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .metric-mini .value {
    margin-top: 6px;
    font-size: 18px;
    line-height: 1.2;
    font-weight: 700;
    word-break: break-all;
  }

  .panel-foot {
    margin-top: 10px;
    display: flex;
    flex-wrap: wrap;
    gap: 14px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .chart-block + .chart-block {
    margin-top: 12px;
  }

  .chart-title {
    margin-bottom: 6px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .sys-desc {
    margin-top: 4px;
  }

  .text-blue {
    color: #1677ff;
  }

  .text-green {
    color: #16a34a;
  }

  .text-orange {
    color: #d97706;
  }

  .text-purple {
    color: #8b5cf6;
  }

  .text-red {
    color: #ef4444;
  }

  @media (max-width: 768px) {
    .grid-two {
      grid-template-columns: 1fr;
    }
  }
</style>
