<template>
  <div
    class="page-content ddfk-chat-template flex !p-0 max-md:flex-col"
    :style="{ height: containerMinHeight }"
  >
    <div
      class="left-pane box-border h-full border-r border-g-300 p-5 max-md:h-42 max-md:w-full max-md:border-r-0"
    >
      <div class="pb-5 max-md:!hidden">
        <div class="flex-c gap-3">
          <ElAvatar :size="50" :src="selectedTicket?.userAvatar || ''">
            {{ displayTicketName(selectedTicket).charAt(0) || '工' }}
          </ElAvatar>
          <div>
            <div class="text-base font-medium">{{ displayTicketName(selectedTicket) }}</div>
            <div class="mt-1 text-xs text-g-500">{{ ticketProfileText }}</div>
          </div>
        </div>
        <div class="mt-3">
          <ElInput
            v-model.trim="searchQuery"
            placeholder="搜索标题 / 内容 / UID / 订单号"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #prefix>
              <ElIcon><Search /></ElIcon>
            </template>
          </ElInput>
        </div>
        <div class="mt-4 flex-cb">
          <ElDropdown trigger="click" placement="bottom-start" @command="handleSortCommand">
            <span class="c-p text-xs text-g-600">
              排序方式
              <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
            </span>
            <template #dropdown>
              <ElDropdownMenu>
                <ElDropdownItem command="time">按时间排序</ElDropdownItem>
                <ElDropdownItem command="unread">按未读排序</ElDropdownItem>
                <ElDropdownItem command="name">按名称排序</ElDropdownItem>
              </ElDropdownMenu>
            </template>
          </ElDropdown>
          <ElButton text type="primary" size="small" @click="handleMarkLoadedRead"
            >全部标为已读</ElButton
          >
        </div>
      </div>

      <ElScrollbar class="h-[calc(100%-155px)] max-md:h-full" v-loading="loadingList">
        <div
          v-for="item in sortedTickets"
          :key="item.gid"
          class="mb-1 flex-c cursor-pointer rounded-lg p-3 tad-200 hover:bg-active-color/30"
          :class="{ 'bg-active-color': selectedGid === item.gid }"
          @click="handleSelectTicket(item)"
        >
          <div class="relative mr-3">
            <ElAvatar :size="40" :src="item.userAvatar || ''">
              {{ displayTicketName(item).charAt(0) }}
            </ElAvatar>
            <div
              class="absolute bottom-1 right-1 size-2 rounded-full"
              :class="isTicketOpen(item.state) ? 'bg-success/100' : 'bg-error/100'"
            ></div>
          </div>
          <div class="min-w-0 flex-1">
            <div class="mb-1 flex-cb">
              <span class="overflow-hidden text-ellipsis whitespace-nowrap text-sm font-medium">
                {{ displayTicketName(item) }}
              </span>
              <span class="text-xs text-g-600">{{
                formatRelativeTime(item.lastMessageAt || item.addTime)
              }}</span>
            </div>
            <div class="flex-cb gap-2">
              <span class="line-clamp-1 text-xs text-g-600">{{
                item.lastSnippet || `#${item.gid} ${item.state || ''}`
              }}</span>
              <span v-if="item.unreadCount > 0" class="contact-unread">{{
                formatUnread(item.unreadCount)
              }}</span>
            </div>
          </div>
        </div>

        <div
          v-if="!sortedTickets.length && !loadingList"
          class="pt-8 text-center text-xs text-g-500"
          >暂无工单会话</div
        >
      </ElScrollbar>

      <div class="mt-3 flex-cb">
        <ElButton type="primary" size="small" plain :icon="Plus" @click="openCreateDialog"
          >新建工单</ElButton
        >
        <ElButton size="small" :icon="RefreshRight" @click="handleSearch">刷新</ElButton>
      </div>
    </div>

    <div class="box-border flex-1 h-full max-md:h-[calc(70%-30px)]" v-loading="loadingDetail">
      <div class="mb-5 flex-cb px-4 pb-0 pt-4">
        <div>
          <span class="text-base font-medium">{{ headerTitle }}</span>
          <div class="mt-1.5 flex-c gap-1">
            <div
              class="h-2 w-2 rounded-full"
              :class="isClosedState ? 'bg-danger/100' : 'bg-success/100'"
            ></div>
            <span class="text-xs text-g-600">{{ headerSubText }}</span>
          </div>
        </div>
        <div class="flex-c gap-2">
          <ArtIconButton
            icon="ri:refresh-line"
            circle
            class="size-11 text-g-600"
            @click="refreshCurrent"
          />
          <ArtIconButton
            icon="ri:add-line"
            circle
            class="size-11 text-g-600"
            @click="openCreateDialog"
          />
          <ElDropdown trigger="click" @command="handleActionCommand">
            <ArtIconButton icon="ri:more-2-fill" circle class="size-11 text-g-600" />
            <template #dropdown>
              <ElDropdownMenu>
                <ElDropdownItem command="finish">完结工单</ElDropdownItem>
                <ElDropdownItem command="close">关闭工单</ElDropdownItem>
                <ElDropdownItem v-if="detail?.admin" command="ignore">不处理</ElDropdownItem>
                <ElDropdownItem command="remove" divided>删除工单</ElDropdownItem>
              </ElDropdownMenu>
            </template>
          </ElDropdown>
        </div>
      </div>

      <div class="flex h-[calc(100%-85px)] flex-col">
        <div
          ref="messageContainer"
          class="flex-1 overflow-y-auto border-t-d px-4 py-7.5 [&::-webkit-scrollbar]:!w-1"
        >
          <template v-if="detail && detail.messages.length">
            <template v-for="(message, idx) in detail.messages" :key="`${message.addTime}-${idx}`">
              <div
                :class="[
                  'mb-7.5 flex w-full items-start gap-2',
                  message.mine ? 'flex-row-reverse' : 'flex-row justify-start'
                ]"
              >
                <ElAvatar :size="32" :src="message.avatar || ''" class="shrink-0">
                  {{ (message.fromName || message.fromUid || 'U').slice(0, 1) }}
                </ElAvatar>
                <div
                  class="flex max-w-[70%] flex-col"
                  :class="message.mine ? 'items-end' : 'items-start'"
                >
                  <div
                    class="mb-1 flex gap-2 text-xs"
                    :class="message.mine ? 'flex-row-reverse' : 'flex-row'"
                  >
                    <span class="font-medium">{{
                      message.fromName || message.fromUid || '-'
                    }}</span>
                    <span class="text-g-600">{{ message.addTime || '-' }}</span>
                  </div>
                  <div
                    class="msg-bubble rounded-md px-3.5 py-2.5 text-sm leading-[1.4]"
                    :class="message.mine ? '!bg-theme/15' : '!bg-active-color'"
                  >
                    <template
                      v-for="(seg, segIndex) in parseMessageSegments(message.message)"
                      :key="segIndex"
                    >
                      <div v-if="seg.type === 'text'" class="whitespace-pre-wrap">{{
                        seg.value
                      }}</div>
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
            </template>
          </template>
          <div v-else class="pt-12 text-center text-xs text-g-500"
            >暂无聊天消息，开始发送第一条消息吧</div
          >
        </div>

        <div class="p-4">
          <ElInput
            ref="messageInputRef"
            v-model="messageText"
            type="textarea"
            :rows="3"
            :placeholder="isClosedState ? '当前工单已关闭/完结，不能继续回复' : '输入消息'"
            resize="none"
            :disabled="sending || uploadingImage || isClosedState"
            @keydown="handleInputKeydown"
          >
            <template #append>
              <div class="flex gap-2 py-2">
                <ElButton
                  :icon="Paperclip"
                  circle
                  plain
                  :disabled="isClosedState || uploadingImage"
                  @click="triggerUpload"
                />
                <ElButton
                  :icon="Picture"
                  circle
                  plain
                  :loading="uploadingImage"
                  :disabled="isClosedState || uploadingImage"
                  @click="triggerUpload"
                />
                <ElButton
                  type="primary"
                  :loading="sending"
                  :disabled="isClosedState"
                  @click="handleSend"
                  v-ripple
                  >发送</ElButton
                >
              </div>
            </template>
          </ElInput>
          <div class="mt-3 flex-cb">
            <div class="flex-c">
              <button
                type="button"
                class="icon-action-btn mr-5"
                :disabled="isClosedState || uploadingImage"
                @click.stop.prevent="triggerUpload"
              >
                <ArtSvgIcon icon="ri:image-line" class="text-g-600 text-lg" />
              </button>
              <ElPopover
                v-model:visible="emojiPopoverVisible"
                trigger="click"
                placement="top-start"
                width="320"
                popper-class="ddfk-emoji-popover"
              >
                <template #reference>
                  <button type="button" class="icon-action-btn mr-5" :disabled="isClosedState">
                    <ArtSvgIcon icon="ri:emotion-happy-line" class="text-g-600 text-lg" />
                  </button>
                </template>
                <div class="emoji-panel">
                  <button
                    v-for="emoji in emojiList"
                    :key="emoji"
                    type="button"
                    class="emoji-btn"
                    @click="handlePickEmoji(emoji)"
                  >
                    {{ emoji }}
                  </button>
                </div>
              </ElPopover>
            </div>
            <ElButton
              type="primary"
              :loading="sending"
              :disabled="isClosedState"
              @click="handleSend"
              v-ripple
              class="min-w-20"
              >发送</ElButton
            >
          </div>
          <div class="mt-2 text-xs text-g-500">Enter 发送，Shift + Enter 换行</div>
          <div v-if="uploadingImage" class="mt-1 text-xs text-primary">图片上传中，请稍候...</div>
        </div>
      </div>
    </div>

    <input
      ref="uploadInputRef"
      class="upload-input"
      type="file"
      accept="image/*"
      @change="handleUploadChange"
    />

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
  import {
    ArrowDown,
    Paperclip,
    Picture,
    Plus,
    RefreshRight,
    Search
  } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox, type InputInstance } from 'element-plus'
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
    type DdfkTicketDetail,
    type DdfkTicketItem
  } from '@/api/djbz/ddfkapi'
  import { useAutoLayoutHeight } from '@/hooks/core/useLayoutHeight'

  defineOptions({ name: 'DjbzDdfk' })

  type SortType = 'time' | 'unread' | 'name'
  type MsgSegment = { type: 'text' | 'image'; value: string }
  type TicketAction = 'finish' | 'close' | 'ignore' | 'remove'

  const { containerMinHeight } = useAutoLayoutHeight()

  const loadingList = ref(false)
  const loadingDetail = ref(false)
  const sending = ref(false)
  const uploadingImage = ref(false)
  const creating = ref(false)

  const sortType = ref<SortType>('time')
  const searchQuery = ref('')
  const selectedGid = ref<number | null>(null)
  const detail = ref<DdfkTicketDetail | null>(null)
  const messageText = ref('')
  const createDialogVisible = ref(false)
  const emojiPopoverVisible = ref(false)

  const uploadInputRef = ref<HTMLInputElement | null>(null)
  const messageInputRef = ref<InputInstance | null>(null)
  const messageContainer = ref<HTMLElement | null>(null)

  const tickets = ref<DdfkTicketItem[]>([])

  const createForm = reactive({
    title: '',
    region: '订单问题',
    content: '',
    oid: '',
    priority: '中'
  })

  const regionOptions = ['申请收录', '订单问题', '充值问题', '代理问题', '提出意见', 'bug反馈']
  const closedStates = new Set(['已关闭', '已完结', '已忽略'])
  const emojiList = [
    '😀',
    '😁',
    '😂',
    '🤣',
    '😊',
    '😎',
    '😍',
    '😘',
    '😜',
    '🤔',
    '😴',
    '😡',
    '😭',
    '👍',
    '👎',
    '🙏',
    '👏',
    '🎉',
    '🔥',
    '💯',
    '❤️',
    '💡',
    '✅',
    '❌',
    '⚠️',
    '📌',
    '📷',
    '💬',
    '⏳',
    '🚀'
  ]

  let pollTimer: number | null = null

  const selectedTicket = computed(() =>
    selectedGid.value ? tickets.value.find((item) => item.gid === selectedGid.value) || null : null
  )

  const sortedTickets = computed(() => {
    const list = [...tickets.value]
    if (sortType.value === 'name') {
      return list.sort((a, b) => displayTicketName(a).localeCompare(displayTicketName(b), 'zh-CN'))
    }
    if (sortType.value === 'unread') {
      return list.sort((a, b) => Number(b.unreadCount || 0) - Number(a.unreadCount || 0))
    }
    return list.sort(
      (a, b) => toTs(b.lastMessageAt || b.addTime) - toTs(a.lastMessageAt || a.addTime)
    )
  })

  const isClosedState = computed(() => closedStates.has(String(detail.value?.state || '')))

  const headerTitle = computed(() => {
    if (!detail.value) return '订单反馈工单'
    return `#${detail.value.gid} ${detail.value.title || '(未命名)'}`
  })

  const headerSubText = computed(() => {
    if (!detail.value) return '未选择会话'
    const status = detail.value.state || '处理中'
    return `${status} · UID ${detail.value.uid}`
  })

  const ticketProfileText = computed(() => {
    if (!selectedTicket.value) return '选择会话后可继续聊天'
    return `UID: ${selectedTicket.value.uid} · ${selectedTicket.value.state || '处理中'}`
  })

  onMounted(async () => {
    await loadList(false, false)
    startPoll()
  })

  onBeforeUnmount(() => {
    stopPoll()
  })

  async function loadList(silent = false, keepSelection = true) {
    if (!silent) loadingList.value = true
    try {
      const result = await fetchDdfkList({
        offset: 0,
        size: 200,
        keyword: searchQuery.value || undefined
      })
      tickets.value = result.records || []

      const exists =
        keepSelection && selectedGid.value != null
          ? tickets.value.some((item) => item.gid === selectedGid.value)
          : false

      if (!exists) {
        selectedGid.value = tickets.value[0]?.gid ?? null
      }

      if (selectedGid.value) {
        await loadDetail(selectedGid.value, true, false)
      } else {
        detail.value = null
      }
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '加载工单列表失败'))
    } finally {
      if (!silent) loadingList.value = false
    }
  }

  async function loadDetail(gid: number, silent = false, markRead = false) {
    if (!gid) return
    if (!silent) loadingDetail.value = true
    try {
      const info = await fetchDdfkDetail(gid)
      detail.value = info

      if (markRead) {
        const unread = info.admin ? info.unreadAgent : info.unreadUser
        if (unread > 0) {
          await markDdfkRead(gid)
          patchUnreadCount(gid, 0)
        }
      }

      await nextTick()
      scrollToBottom()
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '加载工单详情失败'))
    } finally {
      if (!silent) loadingDetail.value = false
    }
  }

  async function handleSearch() {
    await loadList(false, false)
  }

  async function handleSelectTicket(item: DdfkTicketItem) {
    if (!item?.gid) return
    if (selectedGid.value === item.gid) return
    selectedGid.value = item.gid
    messageText.value = ''
    await loadDetail(item.gid, false, true)
  }

  function handleSortCommand(command: string | number | object) {
    const value = String(command || '') as SortType
    if (value === 'time' || value === 'unread' || value === 'name') {
      sortType.value = value
    }
  }

  async function handleMarkLoadedRead() {
    const list = tickets.value.filter((item) => Number(item.unreadCount || 0) > 0)
    if (!list.length) {
      ElMessage.info('当前没有未读消息')
      return
    }

    try {
      await Promise.all(list.map((item) => markDdfkRead(item.gid)))
      for (const item of tickets.value) {
        item.unreadCount = 0
      }
      if (selectedGid.value) {
        await loadDetail(selectedGid.value, true, false)
      }
      ElMessage.success('已标记为已读')
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '标记已读失败'))
    }
  }

  function openCreateDialog() {
    createForm.title = ''
    createForm.region = '订单问题'
    createForm.content = ''
    createForm.oid = ''
    createForm.priority = '中'
    createDialogVisible.value = true
  }

  async function handleCreate() {
    const title = createForm.title.trim()
    const region = createForm.region.trim()
    const content = createForm.content.trim()

    if (!title || !region || !content) {
      ElMessage.warning('请填写标题、分类和内容')
      return
    }

    creating.value = true
    try {
      const gid = await createDdfkTicket({
        title,
        region,
        content,
        oid: createForm.oid.trim() || undefined,
        priority: toApiPriority(createForm.priority)
      } as any)
      createDialogVisible.value = false
      await loadList(false, false)
      if (gid) {
        selectedGid.value = Number(gid)
        await loadDetail(Number(gid), false, true)
      }
      ElMessage.success('工单创建成功')
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '创建工单失败'))
    } finally {
      creating.value = false
    }
  }

  async function handleSend() {
    if (!selectedGid.value) {
      ElMessage.warning('请先选择工单')
      return
    }
    if (isClosedState.value) {
      ElMessage.warning('当前工单已关闭/完结，不能继续回复')
      return
    }

    const text = messageText.value.trim()
    if (!text || sending.value) return

    sending.value = true
    try {
      await sendDdfkMessage(selectedGid.value, text)
      messageText.value = ''
      await loadDetail(selectedGid.value, true, false)
      await loadList(true, true)
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '发送失败'))
    } finally {
      sending.value = false
    }
  }

  async function refreshCurrent() {
    if (!selectedGid.value) {
      await loadList(false, false)
      return
    }
    await loadDetail(selectedGid.value, false, false)
    await loadList(true, true)
  }

  async function handleActionCommand(command: string | number | object) {
    const action = String(command || '') as TicketAction
    if (!selectedGid.value) {
      ElMessage.warning('请先选择工单')
      return
    }

    try {
      if (action === 'finish') {
        await ElMessageBox.confirm('确认完结当前工单？', '提示', { type: 'warning' })
        await finishDdfkTicket(selectedGid.value)
      } else if (action === 'close') {
        await ElMessageBox.confirm('确认关闭当前工单？', '提示', { type: 'warning' })
        await closeDdfkTicket(selectedGid.value)
      } else if (action === 'ignore') {
        await ElMessageBox.confirm('确认标记为不处理？', '提示', { type: 'warning' })
        await ignoreDdfkTicket(selectedGid.value)
      } else if (action === 'remove') {
        await ElMessageBox.confirm('确认删除当前工单？删除后不可恢复。', '危险操作', {
          type: 'warning'
        })
        await removeDdfkTicket(selectedGid.value)
        selectedGid.value = null
      }
      await loadList(false, false)
    } catch (error: unknown) {
      if (!(error === 'cancel' || error === 'close')) {
        ElMessage.error(resolveErrorMessage(error, '工单操作失败'))
      }
    }
  }

  function triggerUpload() {
    if (!selectedGid.value) {
      ElMessage.warning('请先选择工单')
      return
    }
    if (isClosedState.value) {
      ElMessage.warning('当前工单已关闭/完结，不能上传图片')
      return
    }
    if (uploadInputRef.value) {
      uploadInputRef.value.value = ''
      uploadInputRef.value.click()
    }
  }

  async function handleUploadChange(event: Event) {
    const target = event.target as HTMLInputElement
    const file = target.files?.[0]
    if (!file) return

    try {
      await performUpload(file)
    } finally {
      if (uploadInputRef.value) {
        uploadInputRef.value.value = ''
      }
    }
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
    try {
      const beforeSignature = getLastMessageSignature(detail.value)
      const uploadRes = await uploadDdfkImage(gid, file)
      const uploadedImageUrl = extractImageUrlFromUploadResult(uploadRes)

      await loadDetail(gid, true, false)

      const afterSignature = getLastMessageSignature(detail.value)
      const hasNewImageMessage = beforeSignature !== afterSignature && hasImageMessage(detail.value)

      if (!hasNewImageMessage && uploadedImageUrl) {
        await sendDdfkMessage(gid, `[img]${uploadedImageUrl}[/img]`)
        await loadDetail(gid, true, false)
      }

      await loadList(true, true)
      ElMessage.success('图片发送成功')
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '上传失败'))
    } finally {
      uploadingImage.value = false
    }
  }

  function handlePickEmoji(emoji: string) {
    if (isClosedState.value) {
      ElMessage.warning('当前工单已关闭/完结，不能继续回复')
      return
    }
    insertMessageAtCursor(emoji)
    emojiPopoverVisible.value = false
  }

  function insertMessageAtCursor(content: string) {
    if (!content) return
    const textarea = (messageInputRef.value as any)?.textarea as HTMLTextAreaElement | undefined

    if (!textarea) {
      messageText.value += content
      return
    }

    const start = textarea.selectionStart ?? messageText.value.length
    const end = textarea.selectionEnd ?? start
    const value = messageText.value
    messageText.value = `${value.slice(0, start)}${content}${value.slice(end)}`

    nextTick(() => {
      const pos = start + content.length
      textarea.focus()
      textarea.setSelectionRange(pos, pos)
    })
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

    if (result.length === 1 && result[0].type === 'text') {
      const onlyText = result[0].value.trim()
      if (isImageUrl(onlyText)) {
        return [{ type: 'image', value: onlyText }]
      }
    }

    return result
  }

  function getLastMessageSignature(info: DdfkTicketDetail | null) {
    const list = info?.messages || []
    const last = list[list.length - 1]
    if (!last) return ''
    return `${last.addTime || ''}|${last.fromUid || ''}|${last.message || ''}`
  }

  function hasImageMessage(info: DdfkTicketDetail | null) {
    const list = info?.messages || []
    const last = list[list.length - 1]
    if (!last) return false
    const text = String(last.message || '').trim()
    return /\[img\].*?\[\/img\]/i.test(text) || isImageUrl(text)
  }

  function extractImageUrlFromUploadResult(result: unknown) {
    if (typeof result !== 'string') return ''
    const raw = result.trim()
    if (!raw) return ''

    const tagMatched = raw.match(/\[img\](.*?)\[\/img\]/i)
    if (tagMatched?.[1]) {
      return String(tagMatched[1]).trim()
    }

    if (raw.startsWith('{') && raw.endsWith('}')) {
      try {
        const parsed = JSON.parse(raw) as Record<string, unknown>
        const candidate = String(parsed.url || parsed.src || parsed.path || '').trim()
        return isImageUrl(candidate) ? candidate : ''
      } catch {
        return ''
      }
    }

    return raw
  }

  function isImageUrl(value: string) {
    const text = String(value || '').trim()
    if (!text) return false
    if (/^data:image\//i.test(text)) return true
    return /^(https?:\/\/|\/).+\.(png|jpe?g|gif|webp|bmp|svg)(\?.*)?$/i.test(text)
  }

  function patchUnreadCount(gid: number, unread: number) {
    const item = tickets.value.find((x) => x.gid === gid)
    if (item) {
      item.unreadCount = Math.max(0, unread)
    }
  }

  function displayTicketName(item?: DdfkTicketItem | null) {
    if (!item) return '订单反馈工单'
    return item.userName || `用户${item.uid}`
  }

  function isTicketOpen(state?: string) {
    return !closedStates.has(String(state || ''))
  }

  function formatUnread(count: number) {
    if (count <= 99) return String(count)
    return '99+'
  }

  function formatRelativeTime(value: string) {
    const timestamp = toTs(value)
    if (timestamp <= 0) return '-'
    const sec = Math.floor((Date.now() - timestamp) / 1000)
    if (sec < 60) return '刚刚'
    if (sec < 3600) return `${Math.floor(sec / 60)}分钟前`
    if (sec < 86400) return `${Math.floor(sec / 3600)}小时前`
    if (sec < 86400 * 7) return `${Math.floor(sec / 86400)}天前`
    const date = new Date(timestamp)
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${m}-${d}`
  }

  function toTs(value: string) {
    const date = new Date(String(value || '').replace(/-/g, '/'))
    return Number.isNaN(date.getTime()) ? 0 : date.getTime()
  }

  function toApiPriority(priority: string) {
    if (priority === '中') return '普通'
    if (priority === '低' || priority === '高' || priority === '紧急' || priority === '普通') {
      return priority
    }
    return '普通'
  }

  function scrollToBottom() {
    if (messageContainer.value) {
      messageContainer.value.scrollTop = messageContainer.value.scrollHeight
    }
  }

  function resolveErrorMessage(error: unknown, fallback: string) {
    if (error instanceof Error && error.message) return error.message
    return fallback
  }

  function startPoll() {
    stopPoll()
    pollTimer = window.setInterval(async () => {
      if (document.visibilityState === 'hidden') return
      await loadList(true, true)
    }, 5000)
  }

  function stopPoll() {
    if (pollTimer) {
      window.clearInterval(pollTimer)
      pollTimer = null
    }
  }
</script>

<style scoped lang="scss">
  .ddfk-chat-template {
    .left-pane {
      width: 360px;
      min-width: 320px;
    }

    .contact-unread {
      display: inline-flex;
      min-width: 18px;
      height: 18px;
      align-items: center;
      justify-content: center;
      border-radius: 999px;
      padding: 0 6px;
      background: var(--el-color-danger);
      color: #fff;
      font-size: 11px;
      line-height: 1;
      font-weight: 600;
      flex-shrink: 0;
    }

    .msg-bubble {
      max-width: 100%;
      word-break: break-word;
    }

    .msg-image {
      width: 220px;
      max-width: 100%;
      border-radius: 8px;
      margin-top: 4px;
      overflow: hidden;
      display: block;
    }

    .upload-input {
      display: none;
    }

    .icon-action-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      border: 0;
      background: transparent;
      padding: 0;
      cursor: pointer;
      color: inherit;
      line-height: 1;
    }

    .icon-action-btn:disabled {
      cursor: not-allowed;
      opacity: 0.5;
    }

    .emoji-panel {
      display: grid;
      grid-template-columns: repeat(8, minmax(0, 1fr));
      gap: 6px;
      max-height: 180px;
      overflow-y: auto;
      padding-right: 4px;
    }

    .emoji-btn {
      border: 0;
      background: transparent;
      border-radius: 6px;
      font-size: 20px;
      line-height: 1;
      height: 32px;
      cursor: pointer;
      transition: background-color 0.15s ease;
    }

    .emoji-btn:hover {
      background: var(--el-fill-color-light);
    }
  }

  :deep(.ddfk-emoji-popover) {
    padding: 10px;
  }

  @media (max-width: 768px) {
    .ddfk-chat-template {
      .left-pane {
        width: 100%;
        min-width: 0;
      }
    }
  }
</style>
