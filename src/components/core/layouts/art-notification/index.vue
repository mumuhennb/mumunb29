<template>
  <div
    class="art-notification-panel art-card-sm !shadow-xl"
    :style="{
      transform: show ? 'scaleY(1)' : 'scaleY(0.9)',
      opacity: show ? 1 : 0
    }"
    v-show="visible"
    @click.stop
  >
    <div class="flex-cb px-3.5 mt-3.5">
      <span class="text-base font-medium text-g-800">通知中心</span>
      <ElButton link size="small" :loading="currentLoading" @click="refreshCurrentTab"
        >刷新</ElButton
      >
    </div>

    <ul class="box-border flex items-end w-full h-12.5 px-3.5 border-b-d">
      <li
        v-for="item in tabList"
        :key="item.key"
        class="h-12 leading-12 mr-5 overflow-hidden text-[13px] text-g-700 c-p select-none"
        :class="{ 'bar-active': activeTab === item.key }"
        @click="changeTab(item.key)"
      >
        {{ item.label }} ({{ item.count }})
      </li>
    </ul>

    <div class="w-full h-[calc(100%-80px)]">
      <div class="h-full overflow-y-scroll scrollbar-thin">
        <div v-if="currentLoading" class="h-full flex-cc text-xs text-g-500">数据加载中...</div>

        <template v-else>
          <ul v-if="activeTab === 'system'">
            <li
              v-for="item in systemList"
              :key="`system-${item.id}`"
              class="box-border flex-c px-3.5 py-3.5 c-p last:border-b-0 hover:bg-g-200/60"
              @click="openReadDialog(item)"
            >
              <div class="size-9 leading-9 text-center rounded-lg flex-cc bg-theme/12 text-theme">
                <ArtSvgIcon class="text-lg !bg-transparent" icon="ri:notification-3-line" />
              </div>
              <div class="w-[calc(100%-45px)] ml-3.5">
                <h4 class="text-sm font-normal leading-5.5 text-g-900">{{ item.title }}</h4>
                <p class="mt-1.5 text-xs text-g-500">{{ item.time || '--' }}</p>
              </div>
            </li>
          </ul>

          <ul v-else-if="activeTab === 'superior'">
            <li
              v-for="item in superiorList"
              :key="`superior-${item.id}`"
              class="box-border flex-c px-3.5 py-3.5 c-p last:border-b-0 hover:bg-g-200/60"
              @click="openReadDialog(item)"
            >
              <div
                class="size-9 leading-9 text-center rounded-lg flex-cc bg-warning/12 text-warning"
              >
                <ArtSvgIcon class="text-lg !bg-transparent" icon="ri:megaphone-line" />
              </div>
              <div class="w-[calc(100%-45px)] ml-3.5">
                <h4 class="text-sm font-normal leading-5.5 text-g-900">{{ item.title }}</h4>
                <p class="mt-1.5 text-xs text-g-500 superior-preview">
                  {{ getContentPreview(item.content) }}
                </p>
              </div>
            </li>
          </ul>

          <ul v-else-if="activeTab === 'signin'">
            <li
              v-for="item in signInList"
              :key="`signin-${item.id}`"
              class="box-border px-3.5 py-3.5 last:border-b-0 hover:bg-g-200/60"
            >
              <h4 class="text-sm font-normal leading-5.5 text-g-900">{{ item.title }}</h4>
              <p class="mt-1.5 text-xs text-g-500">{{ item.time || '--' }}</p>
            </li>
          </ul>

          <div v-else class="warning-placeholder">
            <ArtSvgIcon icon="ri:alarm-warning-line" class="text-4xl text-warning" />
            <p class="mt-3 text-xs text-g-600">警告模块预留中，后续可接入告警通知。</p>
          </div>

          <div
            v-if="currentTabIsEmpty"
            class="relative top-25 h-full text-g-500 text-center !bg-transparent"
          >
            <ArtSvgIcon icon="system-uicons:inbox" class="text-5xl" />
            <p class="mt-3.5 text-xs !bg-transparent">{{ emptyText }}</p>
          </div>
        </template>
      </div>
    </div>

    <Teleport to="body">
      <TongzhiReadDialog
        v-model="readDialogVisible"
        :title="readDialogData.title"
        :content="readDialogData.content"
        :publish-time="readDialogData.time"
        :author="readDialogData.author"
      />
    </Teleport>
  </div>
</template>

<script setup lang="ts">
  import { computed, reactive, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { getSsggLatest } from '@/api/ybp/ssggapi'
  import { fetchZxczOverview } from '@/api/grzx/zxczapi'
  import { fetchCzrzList, type CzrzItem } from '@/api/grzx/czrzapi'
  import { useUserStore } from '@/store/modules/user'
  import TongzhiReadDialog from '@/views/grzx/tongzhi/TongzhiReadDialog.vue'

  defineOptions({ name: 'ArtNotification' })

  type TabKey = 'system' | 'superior' | 'signin' | 'warning'

  interface AnnouncementItem {
    id: number
    title: string
    content: string
    time: string
    author: string
  }

  interface SignInItem {
    id: number
    title: string
    time: string
  }

  const props = defineProps<{
    value: boolean
  }>()
  const emit = defineEmits<{
    'update:value': [value: boolean]
  }>()

  const userStore = useUserStore()

  const show = ref(false)
  const visible = ref(false)
  const activeTab = ref<TabKey>('system')

  const systemList = ref<AnnouncementItem[]>([])
  const superiorList = ref<AnnouncementItem[]>([])
  const signInList = ref<SignInItem[]>([])

  const loadingMap = reactive<Record<TabKey, boolean>>({
    system: false,
    superior: false,
    signin: false,
    warning: false
  })

  const loadedMap = reactive<Record<TabKey, boolean>>({
    system: false,
    superior: false,
    signin: false,
    warning: true
  })

  const readDialogVisible = ref(false)
  const readDialogData = reactive<AnnouncementItem>({
    id: 0,
    title: '',
    content: '',
    time: '',
    author: ''
  })

  const roleKeys = computed(() =>
    Array.isArray(userStore.info?.roles)
      ? userStore.info.roles.map((item) =>
          String(item || '')
            .trim()
            .toUpperCase()
        )
      : []
  )

  const currentUid = computed(() => {
    const profileUid = Number(userStore.info?.profile?.uid || 0)
    if (profileUid > 0) return profileUid
    return Number(userStore.info?.userId || 0)
  })

  const canViewAllSignin = computed(
    () =>
      roleKeys.value.includes('R_SUPER') ||
      roleKeys.value.includes('R_ADMIN') ||
      roleKeys.value.includes('SUPER') ||
      roleKeys.value.includes('ADMIN')
  )

  const tabList = computed(() => [
    { key: 'system' as TabKey, label: '系统', count: systemList.value.length },
    { key: 'superior' as TabKey, label: '上级', count: superiorList.value.length },
    { key: 'signin' as TabKey, label: '签到', count: signInList.value.length },
    { key: 'warning' as TabKey, label: '警告', count: 0 }
  ])

  const currentLoading = computed(() => loadingMap[activeTab.value])

  const currentTabIsEmpty = computed(() => {
    if (activeTab.value === 'warning') return false
    if (activeTab.value === 'system') return systemList.value.length === 0
    if (activeTab.value === 'superior') return superiorList.value.length === 0
    return signInList.value.length === 0
  })

  const emptyText = computed(() => {
    if (activeTab.value === 'system') return '暂无系统公告'
    if (activeTab.value === 'superior') return '暂无上级公告'
    if (activeTab.value === 'signin') return '暂无签到记录'
    return ''
  })

  const showNotice = (open: boolean) => {
    if (open) {
      visible.value = true
      setTimeout(() => {
        show.value = true
      }, 5)
    } else {
      show.value = false
      setTimeout(() => {
        visible.value = false
      }, 350)
    }
  }

  const parseTime = (value: unknown): number => {
    const text = String(value || '').trim()
    if (!text) return 0
    const time = new Date(text.replace(/-/g, '/')).getTime()
    return Number.isNaN(time) ? 0 : time
  }

  const formatPoint = (value: unknown): string => {
    const num = Number(value)
    if (!Number.isFinite(num)) return String(value ?? 0)
    const fixed = Math.abs(num).toFixed(2)
    return fixed.replace(/\.00$/, '').replace(/(\.\d)0$/, '$1')
  }

  const loadSystemAnnouncements = async (force = false) => {
    if (!force && loadedMap.system) return
    loadingMap.system = true
    try {
      const list = await getSsggLatest(20)
      systemList.value = (Array.isArray(list) ? list : []).map((item, index) => ({
        id: Number(item.id || index + 1),
        title: String(item.title || '未命名公告'),
        content: String(item.content || ''),
        time: String(item.addTime || item.updateTime || ''),
        author: String(item.author || '系统')
      }))
      loadedMap.system = true
    } catch {
      if (!loadedMap.system) systemList.value = []
      ElMessage.error('系统公告加载失败')
    } finally {
      loadingMap.system = false
    }
  }

  const loadSuperiorAnnouncements = async (force = false) => {
    if (!force && loadedMap.superior) return
    loadingMap.superior = true
    try {
      const overview = await fetchZxczOverview()
      const parentUid = Number(overview?.parent?.uid || 0)
      const notice = String(overview?.parent?.notice || '').trim()
      superiorList.value = notice
        ? [
            {
              id: parentUid || 1,
              title: parentUid > 0 ? `上级公告（UID ${parentUid}）` : '上级公告',
              content: notice,
              time: '',
              author: parentUid > 0 ? `UID ${parentUid}` : '上级'
            }
          ]
        : []
      loadedMap.superior = true
    } catch {
      if (!loadedMap.superior) superiorList.value = []
      ElMessage.error('上级公告加载失败')
    } finally {
      loadingMap.superior = false
    }
  }

  const buildSignTitle = (row: CzrzItem): string => {
    const uid = Number(row.uid || 0)
    const point = formatPoint(row.money)
    if (canViewAllSignin.value) {
      return `UID ${uid || '-'} 签到获取${point}积分`
    }
    return `签到获取${point}积分`
  }

  const loadSignInRecords = async (force = false) => {
    if (!force && loadedMap.signin) return
    loadingMap.signin = true
    try {
      const pageSize = canViewAllSignin.value ? 120 : 80
      const res = await fetchCzrzList({
        current: 1,
        size: pageSize,
        page: 1,
        limit: pageSize,
        type: '每日签到'
      })
      let rows = Array.isArray(res?.records) ? res.records : []
      rows = rows.filter((item) => {
        const type = String(item.type || '').trim()
        const text = String(item.text || '')
        return type === '每日签到' || text.includes('签到')
      })
      if (!canViewAllSignin.value && currentUid.value > 0) {
        rows = rows.filter((item) => Number(item.uid || 0) === currentUid.value)
      }
      rows.sort((a, b) => parseTime(b.addtime) - parseTime(a.addtime))
      signInList.value = rows.map((item, index) => ({
        id: Number(item.id || index + 1),
        title: buildSignTitle(item),
        time: String(item.addtime || '')
      }))
      loadedMap.signin = true
    } catch {
      if (!loadedMap.signin) signInList.value = []
      ElMessage.error('签到记录加载失败')
    } finally {
      loadingMap.signin = false
    }
  }

  const loadTabData = async (tab: TabKey, force = false) => {
    if (tab === 'system') {
      await loadSystemAnnouncements(force)
      return
    }
    if (tab === 'superior') {
      await loadSuperiorAnnouncements(force)
      return
    }
    if (tab === 'signin') {
      await loadSignInRecords(force)
    }
  }

  const loadAllTabsData = async (force = false) => {
    await Promise.all([
      loadSystemAnnouncements(force),
      loadSuperiorAnnouncements(force),
      loadSignInRecords(force)
    ])
  }

  const changeTab = (tab: TabKey) => {
    activeTab.value = tab
    void loadTabData(tab)
  }

  const refreshCurrentTab = () => {
    void loadTabData(activeTab.value, true)
  }

  const getContentPreview = (content: string) => {
    return String(content || '')
      .replace(/\r\n/g, '\n')
      .replace(/\r/g, '\n')
      .replace(/\n+/g, ' ')
      .trim()
  }

  const openReadDialog = (item: AnnouncementItem) => {
    emit('update:value', false)
    readDialogData.id = item.id
    readDialogData.title = item.title
    readDialogData.content = item.content
    readDialogData.time = item.time
    readDialogData.author = item.author
    readDialogVisible.value = true
  }

  watch(
    () => props.value,
    (open) => {
      showNotice(open)
      if (open) {
        // 仅在点击通知按钮展开后请求数据，避免首页首屏负担。
        // 展开时并行加载各 Tab 数据，确保用户不切换也能看到各分类数量。
        void loadAllTabsData(true)
      }
    }
  )
</script>

<style scoped>
  @reference '@styles/core/tailwind.css';

  .art-notification-panel {
    @apply absolute 
    top-14.5 
    right-5 
    w-90 
    h-125 
    overflow-hidden 
    transition-all 
    duration-300
    origin-top 
    will-change-[top,left] 
    max-[640px]:top-[65px]
    max-[640px]:right-0
    max-[640px]:w-full 
    max-[640px]:h-[80vh];
  }

  .bar-active {
    color: var(--theme-color) !important;
    border-bottom: 2px solid var(--theme-color);
  }

  .warning-placeholder {
    @apply h-full flex flex-col items-center justify-center text-center px-4;
  }

  .superior-preview {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .scrollbar-thin::-webkit-scrollbar {
    width: 5px !important;
  }

  .dark .scrollbar-thin::-webkit-scrollbar-track {
    background-color: var(--default-box-color);
  }

  .dark .scrollbar-thin::-webkit-scrollbar-thumb {
    background-color: #222 !important;
  }
</style>
