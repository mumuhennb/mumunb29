<template>
  <div class="gzt-page">
    <ArtBasicBanner
      class="gzt-banner mb-4"
      height="7rem"
      title="工作台"
      subtitle="查看订单核心数据并完成每日签到"
      boxStyle="!bg-[linear-gradient(120deg,#2f80ed_0%,#56ccf2_100%)]"
      :decoration="true"
    >
      <template #button>
        <div class="gzt-sign-wrap">
          <ElButton
            class="sign-btn"
            type="success"
            :loading="qdIng"
            :disabled="!qdEnabled || qdDoneToday"
            :title="qdBtnTip"
            @click.stop="doQd"
          >
            {{ qdBtnText }}
          </ElButton>
        </div>
      </template>
    </ArtBasicBanner>

    <Kapian :list="kpList" />

    <ElRow :gutter="20">
      <ElCol :sm="24" :md="12" :lg="10">
        <Gaikuang :ord="zb.ord" :xlab="xlab" :xval="xval" />
      </ElCol>
      <ElCol :sm="24" :md="12" :lg="14">
        <Qushi :xlab="xlab" :xval="xval" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :sm="24" :md="24" :lg="12">
        <Fenlei :list="zb.fltj" :period="zb.fltjMap" />
      </ElCol>
      <ElCol :sm="24" :md="12" :lg="6">
        <Rizhi :list="rzRows" />
      </ElCol>
      <ElCol :sm="24" :md="12" :lg="6">
        <Yichang :list="zb.bad" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :sm="24" :md="12" :lg="12">
        <Huodong :list="hdRows" @view="onView" @more="goMore" />
      </ElCol>
      <ElCol :sm="24" :md="12" :lg="12">
        <Paihang :list="zb.top" />
      </ElCol>
    </ElRow>

    <ElDialog v-model="hdVis" width="560px" title="活动详情">
      <div v-if="hdCur" class="hd-box">
        <ElDescriptions :column="1" border>
          <ElDescriptionsItem label="活动标题">{{ hdCur.title }}</ElDescriptionsItem>
          <ElDescriptionsItem label="活动类型">{{ hdCur.typeText || hdCur.type }}</ElDescriptionsItem>
          <ElDescriptionsItem label="进度">{{ toPct(hdCur.progress) }}%</ElDescriptionsItem>
          <ElDescriptionsItem label="状态">{{ hdCur.status }}</ElDescriptionsItem>
          <ElDescriptionsItem label="奖励">{{ hdCur.reward || '-' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="时间">{{ hdCur.timeText || '-' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="说明">{{ hdCur.desc || '-' }}</ElDescriptionsItem>
        </ElDescriptions>
      </div>
      <template #footer>
        <ElButton @click="hdVis = false">关闭</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useCfpzStore } from '@/store/modules/cfpz'
import Fenlei from './modules/fenlei.vue'
import Gaikuang from './modules/gaikuang.vue'
import Huodong from './modules/huodong.vue'
import Kapian from './modules/kapian.vue'
import Paihang from './modules/paihang.vue'
import Qushi from './modules/qushi.vue'
import Rizhi from './modules/rizhi.vue'
import Yichang from './modules/yichang.vue'
import { getHd, getRz, getZb, postQd, type HdRow, type RzRow, type ZbRes } from '@/api/ybp/gztapi'

defineOptions({ name: 'Gzt' })

const cfpzStore = useCfpzStore()
const router = useRouter()

const makeMonthLabels = () => {
  const now = new Date()
  const out: string[] = []
  for (let i = 11; i >= 0; i -= 1) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
    out.push(`${d.getMonth() + 1}月`)
  }
  return out
}

const mkZb = (): ZbRes => ({
  money: 0,
  charge: 0,
  qdTime: '',
  ord: { total: 0, today: 0, done: 0, run: 0, rate: 0 },
  agt: { total: 0, active7: 0 },
  fltj: [],
  fltjMap: {},
  trend: { labels: [], values: [] },
  bad: [],
  top: []
})

const ld = reactive({
  zb: false,
  rz: false,
  hd: false
})
const qdIng = ref(false)

const zb = ref<ZbRes>(mkZb())
const rzRows = ref<RzRow[]>([])
const hdRows = ref<HdRow[]>([])

const hdVis = ref(false)
const hdCur = ref<HdRow | null>(null)

const toNum = (v: unknown, d = 0) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : d
}

const toPct = (v: unknown) => {
  const n = toNum(v)
  if (n >= 0 && n <= 1) return (n * 100).toFixed(2)
  return n.toFixed(2)
}

const kpList = computed(() => [
  {
    title: '今日订单',
    val: toNum(zb.value.ord.today),
    tip: `总订单 ${toNum(zb.value.ord.total)}`,
    tag: `${toNum(zb.value.ord.done)}`,
    icon: 'ri:pie-chart-line',
    up: true
  },
  {
    title: '账户余额',
    val: toNum(zb.value.money),
    tip: '总充值',
    tag: `${toNum(zb.value.charge)}`,
    icon: 'ri:money-cny-circle-line',
    up: true
  },
  {
    title: '进行中',
    val: toNum(zb.value.ord.run),
    tip: '完成率',
    tag: `${toPct(zb.value.ord.rate)}%`,
    icon: 'ri:timer-line',
    up: true
  },
  {
    title: '7天新增代理',
    val: toNum(zb.value.agt.active7),
    tip: '总代理',
    tag: `${toNum(zb.value.agt.total)}`,
    icon: 'ri:group-line',
    up: true
  }
])

const xlab = computed(() => (zb.value.trend.labels.length ? zb.value.trend.labels : makeMonthLabels()))
const xval = computed(() => {
  const vals = zb.value.trend.values
  if (!vals.length) {
    return xlab.value.map(() => 0)
  }
  return xlab.value.map((_, idx) => toNum(vals[idx]))
})

const qdEnabled = computed(() => {
  const raw = String(cfpzStore.q('qiandao_kg', '1')).trim().toLowerCase()
  return !['0', 'false', 'off', 'close', 'no'].includes(raw)
})

const qdTip = computed(() => {
  const threshold = cfpzStore.q('qiandao_zdmoney', '0')
  const rewardRange = cfpzStore.q('qiandao_zs', '0.10-0.50')
  return `余额门槛: ${threshold}元；签到奖励: ${rewardRange}元`
})

const qdDoneToday = computed(() => {
  const qdTime = String(zb.value.qdTime || '').trim()
  if (!qdTime) return false
  const today = new Date()
  const yyyy = today.getFullYear()
  const mm = String(today.getMonth() + 1).padStart(2, '0')
  const dd = String(today.getDate()).padStart(2, '0')
  const todayText = `${yyyy}-${mm}-${dd}`
  return qdTime.slice(0, 10) === todayText
})

const qdBtnText = computed(() => (qdDoneToday.value ? '今日已签到' : '每日签到'))

const qdBtnTip = computed(() => {
  if (qdDoneToday.value) {
    return `今日已签到：${zb.value.qdTime || '-'}`
  }
  return qdTip.value
})

async function loadZb() {
  ld.zb = true
  try {
    zb.value = await getZb()
  } finally {
    ld.zb = false
  }
}

async function loadRz() {
  ld.rz = true
  try {
    rzRows.value = await getRz({
      page: 1,
      limit: 20
    })
  } finally {
    ld.rz = false
  }
}

async function loadHd() {
  ld.hd = true
  try {
    hdRows.value = await getHd(8)
  } finally {
    ld.hd = false
  }
}

async function loadAll() {
  await Promise.all([loadZb(), loadRz(), loadHd()])
}

async function doQd() {
  if (!qdEnabled.value) {
    ElMessage.warning('签到功能已关闭')
    return
  }
  if (qdDoneToday.value) {
    ElMessage.info('今日已签到，无需重复签到')
    return
  }

  qdIng.value = true
  try {
    const res = await postQd()
    const msg = res.msg || '签到成功'
    if (msg.includes('已签到')) {
      ElMessage.info(msg)
    } else {
      ElMessage.success(msg)
    }
    await loadZb()
  } finally {
    qdIng.value = false
  }
}

function onView(row: HdRow) {
  hdCur.value = row
  hdVis.value = true
}

function goMore() {
  router.push('/grzx/hdlq')
}

onMounted(() => {
  loadAll()
})
</script>

<style lang="scss" scoped>
  .gzt-page {
    min-height: 100%;
  }

  .gzt-banner {
    width: 100%;
  }

  .gzt-banner :deep(.basic-banner__content) {
    display: flex;
    flex-direction: column;
    justify-content: center;
    height: 100%;
    padding-right: 160px;
  }

  .gzt-banner :deep(.basic-banner__title) {
    margin-bottom: 4px;
    font-size: 24px;
  }

  .gzt-banner :deep(.basic-banner__subtitle) {
    margin-bottom: 12px;
    font-size: 14px;
    opacity: 0.95;
  }

  .gzt-sign-wrap {
    position: absolute;
    right: 24px;
    bottom: 16px;
    z-index: 2;
  }

  .sign-btn {
    min-width: 110px;
  }

  .hd-box {
    max-height: 60vh;
    overflow: auto;
    padding-right: 4px;
  }

  @media (max-width: 768px) {
    .gzt-banner :deep(.basic-banner__content) {
      padding-right: 128px;
    }

    .gzt-banner :deep(.basic-banner__title) {
      font-size: 20px;
    }

    .gzt-banner :deep(.basic-banner__subtitle) {
      margin-bottom: 10px;
      font-size: 13px;
    }

    .gzt-sign-wrap {
      right: 14px;
      bottom: 12px;
    }
  }
</style>


