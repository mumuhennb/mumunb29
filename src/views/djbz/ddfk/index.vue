<template>
  <div
    class="ddfk-chat-page"
    :style="{ height: containerMinHeight, minHeight: containerMinHeight }"
  >
    <aside v-if="showLeftList" class="left-panel">
      <div class="left-head">
        <div class="profile-row">
          <ElAvatar :size="42" :src="activeTicket?.userAvatar || ''">
            {{ activeTicket ? displayUserName(activeTicket).slice(0, 1) : '工' }}
          </ElAvatar>
          <div class="profile-meta">
            <div class="profile-name">订单反馈工单</div>
            <div class="profile-sub">UID: {{ pageData.currentUid || '-' }} · 管理员</div>
          </div>
          <ElButton type="primary" :icon="Plus" plain @click="openCreateDialog">添加工单</ElButton>
        </div>
        <div class="search-row">
          <ElInput
            v-model.trim="searchKeyword"
            clearable
            placeholder="搜索标题 / 内容 / UID / 订单号"
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <ElIcon><Search /></ElIcon>
            </template>
          </ElInput>
          <ElButton type="primary" @click="handleSearch">搜索</ElButton>
        </div>
      </div>

      <div class="left-body" v-loading="loadingList">
        <ElScrollbar ref="listScrollRef" class="ticket-scroll" @scroll="handleListScroll">
          <div
            v-for="item in sortedTickets"
            :key="item.gid"
            class="ticket-card"
            :class="{ active: selectedGid === item.gid }"
            @click="handleSelectTicket(item.gid)"
          >
            <div class="ticket-main">
              <ElAvatar :size="34" :src="item.userAvatar || ''">
                {{ displayUserName(item).slice(0, 1) }}
              </ElAvatar>
              <div class="ticket-content">
                <div class="ticket-row">
                  <div class="ticket-name" :title="`#${item.gid} ${item.title || ''}`">{{
                    displayUserName(item)
                  }}</div>
                  <div class="ticket-time">{{
                    formatRelativeTime(item.lastMessageAt || item.addTime)
                  }}</div>
                </div>
                <div class="ticket-row ticket-row-sub">
                  <div class="ticket-uid">UID: {{ item.uid }}</div>
                  <span v-if="item.unreadCount > 0" class="unread-badge">{{
                    formatUnreadCount(item.unreadCount)
                  }}</span>
                  <span v-else class="ticket-state" :class="cardStateClass(item)">{{
                    cardStateText(item)
                  }}</span>
                </div>
              </div>
            </div>
          </div>
          <div v-if="!sortedTickets.length && !loadingList" class="list-hint">暂无工单</div>
          <div v-if="listLoadingMore" class="list-hint">正在加载更多工单...</div>
          <div v-else-if="!listHasMore && sortedTickets.length > 0" class="list-hint"
            >已加载全部工单</div
          >
        </ElScrollbar>
      </div>
    </aside>

    <section class="right-panel" :class="{ full: !showLeftList }" v-loading="loadingDetail">
      <template v-if="activeTicket && detail">
        <header class="chat-head">
          <div class="chat-head-main">
            <div class="chat-title">#{{ detail.gid }} {{ detail.title || '(未命名)' }}</div>
            <div class="chat-sub">
              UID: {{ detail.uid }} · {{ detail.region || '-' }} · {{ detail.state || '-' }} ·
              最后消息
              {{ detail.lastMessageAt || '-' }}
            </div>
            <div v-if="!showLeftList" class="chat-mode-hint"
              >当前账号为简化模式，不展示左侧聊天列表</div
            >
          </div>
          <div class="chat-actions">
            <ElButton size="small" @click="handleRefresh">刷新</ElButton>
            <ElButton size="small" @click="handleTicketAction('finish')">完结</ElButton>
            <ElButton size="small" type="warning" @click="handleTicketAction('close')"
              >关闭</ElButton
            >
            <ElButton
              v-if="detail.admin"
              size="small"
              type="danger"
              @click="handleTicketAction('ignore')"
            >
              不处理
            </ElButton>
            <ElButton size="small" type="danger" plain @click="handleDelete">删除</ElButton>
          </div>
        </header>

        <div class="chat-body">
          <ElScrollbar ref="messageScrollRef" class="message-scroll">
            <div
              v-for="(msg, idx) in detail.messages"
              :key="`${msg.addTime}-${idx}`"
              class="msg-row"
              :class="{ mine: msg.mine }"
            >
              <ElAvatar :size="34" :src="msg.avatar || ''">
                {{ (msg.fromName || msg.fromUid || 'U').slice(0, 1) }}
              </ElAvatar>
              <div class="msg-main" :class="{ mine: msg.mine }">
                <div class="msg-meta">
                  <span class="msg-name">{{ msg.fromName || msg.fromUid || '-' }}</span>
                  <span class="msg-time">{{ msg.addTime || '-' }}</span>
                </div>
                <div class="msg-bubble" :class="{ mine: msg.mine }">
                  <template
                    v-for="(seg, segIndex) in parseMessageSegments(msg.message)"
                    :key="segIndex"
                  >
                    <div v-if="seg.type === 'text'" class="msg-text">{{ seg.value }}</div>
                    <ElImage
                      v-else
                      :src="seg.value"
                      :preview-src-list="[seg.value]"
                      fit="cover"
                      class="msg-image"
                      preview-teleported
                    />
                  </template>
                </div>
              </div>
            </div>
            <div v-if="!detail.messages.length" class="empty-chat">暂无聊天消息</div>
          </ElScrollbar>
        </div>

        <footer class="chat-foot">
          <div class="tool-row">
            <ElButton
              circle
              :icon="Paperclip"
              :disabled="isClosedState || uploadingImage || !selectedGid"
              @click="triggerUpload"
            />
            <ElButton
              circle
              :icon="Picture"
              :loading="uploadingImage"
              :disabled="isClosedState || uploadingImage || !selectedGid"
              @click="triggerUpload"
            />
            <input
              ref="uploadInputRef"
              class="upload-input"
              type="file"
              accept="image/*"
              @change="handleUploadChange"
            />
            <div class="tool-tip">Enter 发送，Shift + Enter 换行</div>
          </div>

          <div v-if="showUploadStatus" class="upload-status">
            <ElProgress
              :percentage="uploadProgress"
              :stroke-width="6"
              :show-text="false"
              :status="uploadErrorTip ? 'exception' : undefined"
            />
            <div class="upload-status-row">
              <span>{{ uploadStatusText }}</span>
              <ElButton v-if="lastFailedUploadFile" link type="primary" @click="retryLastUpload">
                重试上传
              </ElButton>
            </div>
          </div>

          <ElInput
            v-model="messageText"
            type="textarea"
            :rows="3"
            resize="none"
            maxlength="5000"
            show-word-limit
            :disabled="sending || isClosedState || uploadingImage"
            :placeholder="isClosedState ? '当前工单已关闭/完结，不能继续回复' : '请输入消息内容'"
            @keydown="handleInputKeydown"
          />

          <div class="send-row">
            <div class="send-sub">状态：{{ detail.state || '-' }}</div>
            <div class="send-btns">
              <ElButton @click="openCreateDialog" plain>新建工单</ElButton>
              <ElButton
                type="primary"
                :loading="sending"
                :disabled="isClosedState || uploadingImage"
                @click="handleSend"
              >
                发送
              </ElButton>
            </div>
          </div>
        </footer>
      </template>

      <div v-else class="empty-panel">
        <ElEmpty description="暂无工单会话，可先创建工单" :image-size="90" />
        <ElButton type="primary" @click="openCreateDialog">添加工单</ElButton>
      </div>
    </section>

    <ElDialog v-model="createDialogVisible" title="添加工单" width="680px" destroy-on-close>
      <ElForm label-width="88px">
        <ElFormItem label="标题" required>
          <ElInput
            v-model.trim="createForm.title"
            maxlength="100"
            show-word-limit
            placeholder="请输入工单标题"
          />
        </ElFormItem>
        <ElFormItem label="分类" required>
          <ElSelect v-model="createForm.region" placeholder="请选择分类" class="w-full">
            <ElOption v-for="item in regionOptions" :key="item" :label="item" :value="item" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="优先级">
          <ElSelect v-model="createForm.priority" placeholder="请选择优先级" class="w-full">
            <ElOption label="低" value="低" />
            <ElOption label="中" value="中" />
            <ElOption label="高" value="高" />
            <ElOption label="紧急" value="紧急" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="订单号">
          <ElInput v-model.trim="createForm.oid" maxlength="64" placeholder="可选，关联订单号" />
        </ElFormItem>
        <ElFormItem label="内容" required>
          <ElInput
            v-model.trim="createForm.content"
            type="textarea"
            :rows="6"
            maxlength="5000"
            show-word-limit
            placeholder="请输入工单问题描述"
          />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="createDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="creating" @click="handleCreate">提交工单</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Paperclip, Picture, Plus, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox, ElScrollbar } from 'element-plus'
  import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
  import {
    closeDdfkTicket,
    createDdfkTicket,
    fetchDdfkDetail,
    fetchDdfkList,
    finishDdfkTicket,
    ignoreDdfkTicket,
    markDdfkRead,
    removeDdfkTicket,
    sendDdfkMessage,
    uploadDdfkImage,
    type DdfkCreatePayload,
    type DdfkPage,
    type DdfkTicketDetail,
    type DdfkTicketItem
  } from '@/api/djbz/ddfkapi'
  import { useAutoLayoutHeight } from '@/hooks/core/useLayoutHeight'

  defineOptions({ name: 'DjbzDdfk' })

  type TicketAction = 'finish' | 'close' | 'ignore'
  type MsgSegment = { type: 'text' | 'image'; value: string }
  type TicketPriority = '低' | '中' | '普通' | '高' | '紧急'

  const { containerMinHeight } = useAutoLayoutHeight()
  const regionOptions = ['申请收录', '订单问题', '充值问题', '代理问题', '提出意见', 'bug反馈']

  const loadingList = ref(false)
  const listLoadingMore = ref(false)
  const listHasMore = ref(true)
  const loadingDetail = ref(false)
  const creating = ref(false)
  const sending = ref(false)
  const uploadingImage = ref(false)

  const uploadProgress = ref(0)
  const uploadRetryTip = ref('')
  const uploadErrorTip = ref('')
  const lastFailedUploadFile = ref<File | null>(null)

  const listScrollRef = ref<InstanceType<typeof ElScrollbar> | null>(null)
  const messageScrollRef = ref<InstanceType<typeof ElScrollbar> | null>(null)
  const uploadInputRef = ref<HTMLInputElement | null>(null)

  const searchKeyword = ref('')
  const selectedGid = ref<number | null>(null)
  const query = reactive({ keyword: '', state: '', region: '' })

  const pageData = reactive<DdfkPage>({
    records: [],
    total: 0,
    current: 1,
    size: 20,
    currentUid: 0,
    admin: false
  })
  const detail = ref<DdfkTicketDetail | null>(null)
  const messageText = ref('')
  const createDialogVisible = ref(false)
  const createForm = reactive<DdfkCreatePayload>({
    title: '',
    region: '',
    content: '',
    oid: '',
    priority: '中'
  })

  let pollTimer: number | null = null

  const showLeftList = computed(() => pageData.admin)
  const activeTicket = computed(() =>
    selectedGid.value ? pageData.records.find((x) => x.gid === selectedGid.value) || null : null
  )
  const sortedTickets = computed(() =>
    [...pageData.records].sort(
      (a, b) => ts(b.lastMessageAt || b.addTime) - ts(a.lastMessageAt || a.addTime) || b.gid - a.gid
    )
  )
  const isClosedState = computed(() =>
    ['已关闭', '已完结', '已忽略'].includes(detail.value?.state || '')
  )
  const showUploadStatus = computed(
    () => uploadingImage.value || !!uploadRetryTip.value || !!uploadErrorTip.value
  )
  const uploadStatusText = computed(() => {
    if (uploadingImage.value) return uploadRetryTip.value || `图片上传中 ${uploadProgress.value}%`
    if (uploadErrorTip.value) return uploadErrorTip.value
    return ''
  })

  onMounted(async () => {
    await loadListInitial(false, false)
    startPoll()
  })

  onBeforeUnmount(() => {
    stopPoll()
  })

  async function loadListInitial(silent = false, keepSelection = true) {
    if (!silent) loadingList.value = true
    try {
      const result = await fetchDdfkList({
        offset: 0,
        size: 10,
        keyword: query.keyword,
        state: query.state,
        region: query.region
      })
      pageData.records = result.records
      pageData.total = result.total
      pageData.current = result.current
      pageData.size = result.size
      pageData.currentUid = result.currentUid
      pageData.admin = result.admin
      listHasMore.value = showLeftList.value && pageData.records.length < pageData.total
      await ensureSelection(keepSelection)
      await nextTick()
      tryLoadMoreWhenNotScrollable()
    } catch (e: unknown) {
      ElMessage.error(resolveErrorMessage(e, '加载工单列表失败'))
    } finally {
      if (!silent) loadingList.value = false
    }
  }

  async function loadMoreTickets() {
    if (!showLeftList.value || listLoadingMore.value || !listHasMore.value) return
    listLoadingMore.value = true
    try {
      const result = await fetchDdfkList({
        offset: pageData.records.length,
        size: 50,
        keyword: query.keyword,
        state: query.state,
        region: query.region
      })
      const ids = new Set(pageData.records.map((x) => x.gid))
      const appendList = result.records.filter((x) => !ids.has(x.gid))
      pageData.records = pageData.records.concat(appendList)
      pageData.total = result.total
      listHasMore.value = showLeftList.value && pageData.records.length < pageData.total
      await nextTick()
      tryLoadMoreWhenNotScrollable()
    } catch (e: unknown) {
      ElMessage.error(resolveErrorMessage(e, '加载更多工单失败'))
    } finally {
      listLoadingMore.value = false
    }
  }

  function handleListScroll() {
    const wrap = listScrollRef.value?.wrapRef
    if (!wrap || !showLeftList.value || listLoadingMore.value || !listHasMore.value) return
    if (wrap.scrollTop + wrap.clientHeight >= wrap.scrollHeight - 60) {
      loadMoreTickets()
    }
  }

  function tryLoadMoreWhenNotScrollable() {
    if (!showLeftList.value || !listHasMore.value || listLoadingMore.value) return
    const wrap = listScrollRef.value?.wrapRef
    if (!wrap) return
    if (wrap.scrollHeight <= wrap.clientHeight + 4) {
      loadMoreTickets()
    }
  }

  async function ensureSelection(keepSelection: boolean) {
    if (
      !keepSelection ||
      !selectedGid.value ||
      !pageData.records.some((item) => item.gid === selectedGid.value)
    ) {
      selectedGid.value = pageData.records[0]?.gid || null
    }
    if (selectedGid.value) {
      await loadDetail(selectedGid.value, true, false)
    } else {
      detail.value = null
    }
  }

  async function loadDetail(gid: number, silent = false, markAsRead = false) {
    if (!gid) return
    if (!silent) loadingDetail.value = true
    try {
      const info = await fetchDdfkDetail(gid)
      if (markAsRead) {
        const unread = info.admin ? info.unreadAgent : info.unreadUser
        if (unread > 0) {
          await markDdfkRead(gid)
          if (info.admin) info.unreadAgent = 0
          else info.unreadUser = 0
        }
      }
      detail.value = info
      patchTicketMetaFromDetail(info)
      await nextTick()
      scrollToBottom()
    } catch (e: unknown) {
      detail.value = null
      ElMessage.error(resolveErrorMessage(e, '加载工单详情失败'))
    } finally {
      if (!silent) loadingDetail.value = false
    }
  }

  function patchTicketMetaFromDetail(info: DdfkTicketDetail) {
    const item = pageData.records.find((x) => x.gid === info.gid)
    if (!item) return
    item.state = info.state || item.state
    item.lastMessageAt = info.lastMessageAt || item.lastMessageAt
    item.lastSnippet = info.lastSnippet || item.lastSnippet
    item.unreadCount = Math.max(0, info.admin ? info.unreadAgent : info.unreadUser)
  }

  async function handleSearch() {
    query.keyword = searchKeyword.value.trim()
    await loadListInitial(false, false)
  }

  async function handleSelectTicket(gid: number) {
    if (!gid || selectedGid.value === gid) return
    selectedGid.value = gid
    messageText.value = ''
    await loadDetail(gid, false, true)
  }

  function openCreateDialog() {
    createForm.title = ''
    createForm.region = ''
    createForm.content = ''
    createForm.oid = ''
    createForm.priority = '中'
    createDialogVisible.value = true
  }

  async function handleCreate() {
    const title = createForm.title.trim()
    const region = createForm.region.trim()
    const content = createForm.content.trim()
    const oid = String(createForm.oid || '').trim()
    const priority = normalizePriority(createForm.priority)
    const displayPriority = priority === '普通' ? '中' : priority
    const priorityForApi = toApiPriority(priority)
    if (!title || !region || !content) {
      ElMessage.warning('标题、分类、内容不能为空')
      return
    }
    const normalizedContent = [
      `标题：${title}`,
      `分类：${region}`,
      `优先级：${displayPriority}`,
      `订单号：${oid || '-'}`,
      `内容：${content}`
    ].join('\n')
    creating.value = true
    try {
      const gid = await createDdfkTicket({
        title,
        region,
        content: normalizedContent,
        oid,
        priority: priorityForApi
      })
      ElMessage.success('工单创建成功')
      createDialogVisible.value = false
      await loadListInitial(false, false)
      if (gid && gid > 0) {
        selectedGid.value = gid
        await loadDetail(gid, false, true)
      }
    } catch (e: unknown) {
      ElMessage.error(resolveErrorMessage(e, '创建工单失败'))
    } finally {
      creating.value = false
    }
  }

  async function handleSend() {
    const gid = selectedGid.value
    const message = messageText.value.trim()
    if (!gid) {
      ElMessage.warning('请先选择工单')
      return
    }
    if (!message) {
      ElMessage.warning('消息内容不能为空')
      return
    }
    if (uploadingImage.value) return
    sending.value = true
    try {
      await sendDdfkMessage(gid, message)
      messageText.value = ''
      await loadDetail(gid, false, false)
      ElMessage.success('发送成功')
    } catch (e: unknown) {
      ElMessage.error(resolveErrorMessage(e, '发送消息失败'))
    } finally {
      sending.value = false
    }
  }

  async function handleTicketAction(action: TicketAction) {
    if (!selectedGid.value) return
    const gid = selectedGid.value
    const label = action === 'finish' ? '完结' : action === 'close' ? '关闭' : '不处理'
    try {
      await ElMessageBox.confirm(`确认${label}工单 #${gid} 吗？`, '提示', { type: 'warning' })
      if (action === 'finish') await finishDdfkTicket(gid)
      if (action === 'close') await closeDdfkTicket(gid)
      if (action === 'ignore') await ignoreDdfkTicket(gid)
      ElMessage.success('操作成功')
      await loadDetail(gid, false, false)
      await loadListInitial(true, true)
    } catch (e: unknown) {
      if (!(e === 'cancel' || e === 'close')) {
        ElMessage.error(resolveErrorMessage(e, '工单操作失败'))
      }
    }
  }

  async function handleDelete() {
    if (!selectedGid.value) return
    const gid = selectedGid.value
    try {
      await ElMessageBox.confirm(`确认删除工单 #${gid} 吗？`, '危险操作', { type: 'warning' })
      await removeDdfkTicket(gid)
      ElMessage.success('删除成功')
      selectedGid.value = null
      detail.value = null
      await loadListInitial(false, false)
    } catch (e: unknown) {
      if (!(e === 'cancel' || e === 'close')) {
        ElMessage.error(resolveErrorMessage(e, '删除工单失败'))
      }
    }
  }

  async function handleRefresh() {
    await loadListInitial(false, true)
    if (selectedGid.value) {
      await loadDetail(selectedGid.value, true, false)
    }
  }

  function triggerUpload() {
    if (isClosedState.value) {
      ElMessage.warning('当前工单已关闭/完结，不能上传图片')
      return
    }
    if (!selectedGid.value) {
      ElMessage.warning('请先选择工单')
      return
    }
    uploadInputRef.value?.click()
  }

  async function handleUploadChange(event: Event) {
    const target = event.target as HTMLInputElement | null
    const file = target?.files?.[0]
    if (file) {
      await performUpload(file)
    }
    if (uploadInputRef.value) {
      uploadInputRef.value.value = ''
    }
  }

  async function retryLastUpload() {
    if (!lastFailedUploadFile.value) return
    await performUpload(lastFailedUploadFile.value)
  }

  async function performUpload(file: File) {
    const gid = selectedGid.value
    if (!gid) {
      ElMessage.warning('请先选择工单')
      return
    }
    const ext = (file.name.split('.').pop() || '').toLowerCase()
    if (!['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(ext)) {
      ElMessage.warning('仅支持 jpg/jpeg/png/gif/webp 图片')
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      ElMessage.warning('图片不能超过 5MB')
      return
    }

    uploadingImage.value = true
    uploadProgress.value = 1
    uploadRetryTip.value = ''
    uploadErrorTip.value = ''
    lastFailedUploadFile.value = null

    try {
      await uploadDdfkImage(gid, file, {
        retries: 2,
        retryDelayMs: 1000,
        onProgress: (percent) => {
          uploadProgress.value = Math.max(1, Math.min(100, percent))
        },
        onRetry: (attempt, maxRetries) => {
          uploadRetryTip.value = `上传失败，正在重试 (${attempt}/${maxRetries})`
        }
      })
      uploadProgress.value = 100
      uploadRetryTip.value = ''
      await loadDetail(gid, false, false)
      ElMessage.success('图片发送成功')
      window.setTimeout(() => {
        if (!uploadingImage.value && !uploadErrorTip.value) {
          uploadProgress.value = 0
        }
      }, 1200)
    } catch (e: unknown) {
      const uploadMessage = resolveUploadErrorMessage(e)
      uploadErrorTip.value = `上传失败：${uploadMessage}`
      lastFailedUploadFile.value = file
      ElMessage.error(uploadMessage)
    } finally {
      uploadingImage.value = false
    }
  }

  function handleInputKeydown(event: Event | KeyboardEvent) {
    if (event instanceof KeyboardEvent && event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault()
      handleSend()
    }
  }

  function parseMessageSegments(raw: string): MsgSegment[] {
    const text = String(raw || '')
    const reg = /\[img\](.*?)\[\/img\]/gi
    const result: MsgSegment[] = []
    let start = 0
    let match: RegExpExecArray | null = reg.exec(text)
    while (match) {
      if (match.index > start) {
        result.push({ type: 'text', value: text.slice(start, match.index) })
      }
      const url = String(match[1] || '').trim()
      if (url) {
        result.push({ type: 'image', value: url })
      }
      start = match.index + match[0].length
      match = reg.exec(text)
    }
    if (start < text.length || result.length === 0) {
      result.push({ type: 'text', value: text.slice(start) })
    }
    return result
  }

  function normalizePriority(priority: unknown): TicketPriority {
    if (
      priority === '低' ||
      priority === '中' ||
      priority === '普通' ||
      priority === '高' ||
      priority === '紧急'
    ) {
      return priority
    }
    return '中'
  }

  function toApiPriority(priority: TicketPriority): DdfkCreatePayload['priority'] {
    if (priority === '中') {
      return '普通' as DdfkCreatePayload['priority']
    }
    return priority as DdfkCreatePayload['priority']
  }

  function scrollToBottom() {
    const wrap = messageScrollRef.value?.wrapRef
    if (wrap) {
      wrap.scrollTop = wrap.scrollHeight
    }
  }

  const displayUserName = (item: DdfkTicketItem) => item.userName || `用户${item.uid}`

  const formatUnreadCount = (count: number) => {
    if (count <= 99) return String(count)
    return '99+'
  }

  const cardStateText = (item: DdfkTicketItem) => {
    if (item.state === '待回复') return '未回复'
    if (item.state === '已回复') return '已回复'
    if (item.state === '已关闭') return '已关闭'
    if (item.state === '已完结') return '已完结'
    if (item.state === '已忽略') return '已忽略'
    return '处理中'
  }

  const cardStateClass = (item: DdfkTicketItem) => {
    if (item.state === '待回复') return 'wait'
    if (item.state === '已回复') return 'replied'
    return 'other'
  }

  function formatRelativeTime(value: string) {
    const timestamp = ts(value)
    if (timestamp <= 0) return '-'
    const sec = Math.floor((Date.now() - timestamp) / 1000)
    if (sec < 60) return '刚刚'
    if (sec < 3600) return `${Math.floor(sec / 60)}分钟前`
    if (sec < 86400) return `${Math.floor(sec / 3600)}小时前`
    if (sec < 86400 * 7) return `${Math.floor(sec / 86400)}天前`
    const date = new Date(timestamp)
    return `${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  }

  function ts(value: string) {
    const date = new Date(String(value || '').replace(/-/g, '/'))
    return Number.isNaN(date.getTime()) ? 0 : date.getTime()
  }

  function resolveUploadErrorMessage(error: unknown) {
    const codeRaw = (error as { code?: unknown } | null)?.code
    const statusRaw = (error as { response?: { status?: unknown } } | null)?.response?.status
    const code =
      typeof codeRaw === 'number' ? codeRaw : typeof codeRaw === 'string' ? Number(codeRaw) : NaN
    const status =
      typeof statusRaw === 'number'
        ? statusRaw
        : typeof statusRaw === 'string'
          ? Number(statusRaw)
          : NaN
    const message =
      error instanceof Error
        ? error.message || ''
        : String((error as { message?: unknown } | null)?.message || '')

    if (
      code === 413 ||
      status === 413 ||
      /payload too large|request entity too large|max upload size|max request size|too large/i.test(
        message
      )
    ) {
      return '图片过大，请压缩到 5MB 以内后重试'
    }

    return resolveErrorMessage(error, '图片上传失败')
  }

  function resolveErrorMessage(error: unknown, fallback: string) {
    if (error instanceof Error && error.message) return error.message
    return fallback
  }

  function startPoll() {
    stopPoll()
    pollTimer = window.setInterval(async () => {
      if (document.visibilityState === 'hidden') return
      if (selectedGid.value) {
        await loadDetail(selectedGid.value, true, false)
      }
    }, 5000)
  }

  function stopPoll() {
    if (pollTimer) {
      window.clearInterval(pollTimer)
    }
    pollTimer = null
  }
</script>

<style scoped>
  .ddfk-chat-page {
    --dd-page-bg: transparent;
    --dd-panel-bg: var(--art-color);
    --dd-panel-border: var(--art-card-border);
    --dd-panel-shadow: none;
    --dd-panel-radius: 8px;
    --dd-card-radius: 6px;
    --dd-head-bg: var(--art-color);
    --dd-chat-bg: var(--art-color);
    --dd-card-bg: color-mix(in srgb, var(--art-active-color) 72%, var(--art-color) 28%);
    --dd-card-bg-active: color-mix(
      in srgb,
      var(--el-color-primary-light-9) 45%,
      var(--art-active-color) 55%
    );
    --dd-card-border-hover: color-mix(
      in srgb,
      var(--el-color-primary) 38%,
      var(--dd-panel-border) 62%
    );
    --dd-card-shadow: none;
    --dd-card-shadow-hover: none;
    --dd-text-primary: var(--art-gray-900);
    --dd-text-secondary: var(--art-gray-700);
    --dd-text-muted: var(--art-gray-600);
    --dd-text-faint: var(--art-gray-500);
    --dd-self-bubble-bg: color-mix(
      in srgb,
      var(--el-color-primary-light-9) 74%,
      var(--art-color) 26%
    );
    --dd-self-bubble-border: color-mix(in srgb, var(--el-color-primary) 22%, transparent);

    box-sizing: border-box;
    display: flex;
    gap: 12px;
    width: 100%;
    height: 100%;
    padding: 12px;
    overflow: hidden;
    background: var(--dd-page-bg);
  }

  .left-panel {
    display: flex;
    flex-direction: column;
    width: 360px;
    min-width: 320px;
    max-width: 380px;
    border: 1px solid var(--dd-panel-border);
    border-radius: var(--dd-panel-radius);
    background: var(--dd-panel-bg);
    box-shadow: var(--dd-panel-shadow);
    overflow: hidden;
    height: 100%;
  }

  .left-head {
    padding: 14px 14px 12px;
    border-bottom: 1px solid var(--dd-panel-border);
    background: var(--dd-head-bg);
  }

  .profile-row {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .profile-meta {
    flex: 1;
    min-width: 0;
  }

  .profile-name {
    font-size: 15px;
    font-weight: 700;
    color: var(--dd-text-primary);
    line-height: 1.2;
  }

  .profile-sub {
    margin-top: 4px;
    font-size: 12px;
    color: var(--dd-text-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .search-row {
    display: flex;
    gap: 8px;
    margin-top: 12px;
  }

  .left-body {
    flex: 1;
    min-height: 0;
    padding: 10px;
  }

  .ticket-scroll {
    height: 100%;
  }

  .ticket-card {
    padding: 9px 10px;
    margin-bottom: 8px;
    border: 1px solid var(--dd-panel-border);
    border-radius: var(--dd-card-radius);
    background: var(--dd-card-bg);
    box-shadow: var(--dd-card-shadow);
    cursor: pointer;
    transition:
      border-color 0.15s ease,
      box-shadow 0.15s ease,
      transform 0.15s ease;
  }

  .ticket-card:hover {
    border-color: var(--dd-card-border-hover);
    box-shadow: var(--dd-card-shadow-hover);
  }

  .ticket-card.active {
    border-color: color-mix(in srgb, var(--el-color-primary) 62%, transparent);
    background: var(--dd-card-bg-active);
    box-shadow: var(--dd-card-shadow-hover);
  }

  .ticket-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .ticket-main {
    display: flex;
    align-items: flex-start;
    gap: 10px;
  }

  .ticket-content {
    flex: 1;
    min-width: 0;
  }

  .ticket-row-sub {
    margin-top: 3px;
  }

  .ticket-name {
    min-width: 0;
    flex: 1;
    font-size: 13px;
    font-weight: 600;
    color: var(--dd-text-primary);
    line-height: 1.3;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .ticket-uid {
    font-size: 12px;
    color: var(--dd-text-faint);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .ticket-time {
    flex-shrink: 0;
    font-size: 12px;
    color: var(--dd-text-faint);
    line-height: 1;
  }

  .unread-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 18px;
    height: 18px;
    padding: 0 6px;
    border-radius: 999px;
    background: #f04438;
    color: #fff;
    font-size: 11px;
    font-weight: 700;
    line-height: 1;
  }

  .ticket-state {
    font-size: 12px;
    font-weight: 600;
    line-height: 1;
  }

  .ticket-state.wait {
    color: #f97316;
  }

  .ticket-state.replied {
    color: #16a34a;
  }

  .ticket-state.other {
    color: var(--dd-text-muted);
  }

  .ticket-preview {
    margin-top: 4px;
    font-size: 12px;
    color: var(--dd-text-muted);
    line-height: 1.2;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    display: none;
  }

  .list-hint {
    padding: 12px 0 8px;
    font-size: 12px;
    text-align: center;
    color: var(--dd-text-faint);
  }

  .right-panel {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-width: 0;
    border: 1px solid var(--dd-panel-border);
    border-radius: var(--dd-panel-radius);
    background: var(--dd-panel-bg);
    box-shadow: var(--dd-panel-shadow);
    overflow: hidden;
    height: 100%;
  }

  .right-panel.full {
    width: 100%;
  }

  .chat-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    padding: 14px 16px;
    border-bottom: 1px solid var(--dd-panel-border);
    background: var(--dd-head-bg);
  }

  .chat-head-main {
    min-width: 0;
  }

  .chat-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--dd-text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .chat-sub {
    margin-top: 6px;
    font-size: 12px;
    color: var(--dd-text-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .chat-mode-hint {
    margin-top: 6px;
    font-size: 12px;
    color: #2563eb;
  }

  .chat-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    justify-content: flex-end;
    flex-shrink: 0;
  }

  .chat-body {
    flex: 1;
    min-height: 0;
    padding: 10px 12px;
    background: var(--dd-chat-bg);
  }

  .message-scroll {
    height: 100%;
  }

  .msg-row {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    margin-bottom: 12px;
  }

  .msg-row.mine {
    flex-direction: row-reverse;
  }

  .msg-main {
    max-width: min(72%, 760px);
  }

  .msg-main.mine {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
  }

  .msg-meta {
    display: flex;
    gap: 8px;
    margin-bottom: 5px;
    font-size: 12px;
    color: var(--dd-text-faint);
  }

  .msg-main.mine .msg-meta {
    flex-direction: row-reverse;
  }

  .msg-name {
    font-weight: 600;
    color: var(--dd-text-secondary);
  }

  .msg-bubble {
    box-sizing: border-box;
    padding: 10px 12px;
    border: 1px solid var(--dd-panel-border);
    border-radius: 12px 12px 12px 6px;
    background: var(--dd-panel-bg);
    line-height: 1.55;
    color: var(--dd-text-primary);
    word-break: break-word;
  }

  .msg-bubble.mine {
    border-color: var(--dd-self-bubble-border);
    border-radius: 12px 12px 6px 12px;
    background: var(--dd-self-bubble-bg);
  }

  .msg-text {
    white-space: pre-wrap;
  }

  .msg-image {
    width: 220px;
    max-width: 100%;
    border-radius: var(--dd-card-radius);
    overflow: hidden;
    margin-top: 4px;
  }

  .empty-chat {
    padding: 40px 0;
    text-align: center;
    font-size: 13px;
    color: var(--dd-text-faint);
  }

  .chat-foot {
    padding: 12px;
    border-top: 1px solid var(--dd-panel-border);
    background: var(--dd-panel-bg);
  }

  .tool-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 10px;
  }

  .tool-tip {
    margin-left: 6px;
    font-size: 12px;
    color: var(--dd-text-faint);
  }

  .upload-input {
    display: none;
  }

  .upload-status {
    margin-bottom: 10px;
    padding: 8px 10px;
    border: 1px solid var(--dd-panel-border);
    border-radius: var(--dd-card-radius);
    background: color-mix(in srgb, var(--art-active-color) 66%, var(--art-color) 34%);
  }

  .upload-status-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 6px;
    font-size: 12px;
    color: var(--dd-text-muted);
  }

  .send-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-top: 10px;
  }

  .send-sub {
    font-size: 12px;
    color: var(--dd-text-muted);
  }

  .send-btns {
    display: flex;
    gap: 8px;
  }

  .empty-panel {
    display: flex;
    flex: 1;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
  }

  .w-full {
    width: 100%;
  }

  @media (max-width: 1100px) {
    .ddfk-chat-page {
      padding: 10px;
      gap: 10px;
    }

    .left-panel {
      width: 320px;
      min-width: 290px;
    }

    .chat-actions {
      max-width: 360px;
    }
  }

  @media (max-width: 880px) {
    .ddfk-chat-page {
      flex-direction: column;
      overflow: hidden;
    }

    .left-panel {
      width: 100%;
      max-width: none;
      min-width: 0;
      flex: 0 0 38%;
      height: auto;
      min-height: 220px;
    }

    .right-panel {
      flex: 1;
      min-height: 0;
    }

    .chat-head {
      flex-direction: column;
      align-items: flex-start;
    }

    .msg-main {
      max-width: 85%;
    }
  }
</style>
