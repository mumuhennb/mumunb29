<template>
  <div>
    <ElDrawer v-model="isDrawerVisible" :size="isMobile ? '100%' : '480px'" :with-header="false">
      <div class="mb-5 flex-cb">
        <div>
          <span class="text-base font-medium">{{ headerTitle }}</span>
          <div class="mt-1.5 flex-c gap-1">
            <div
              class="h-2 w-2 rounded-full"
              :class="isOnline ? 'bg-success/100' : 'bg-danger/100'"
            ></div>
            <span class="text-xs text-g-600">{{ isOnline ? '在线' : '离线' }}</span>
          </div>
        </div>
        <div>
          <ElIcon class="c-p" :size="20" @click="closeChat">
            <Close />
          </ElIcon>
        </div>
      </div>
      <div class="flex h-[calc(100%-70px)] flex-col">
        <div
          ref="messageContainer"
          class="flex-1 overflow-y-auto border-t-d px-4 py-7.5 [&::-webkit-scrollbar]:!w-1"
          @scroll="handleMessageScroll"
        >
          <div v-if="loadingDetail" class="pb-4 text-center text-xs text-g-500">会话加载中...</div>
          <div v-else-if="hasMoreHistory" class="pb-4 text-center text-xs text-g-500"
            >上滑加载历史消息</div
          >

          <template
            v-for="(message, index) in visibleMessages"
            :key="`${message.addTime}-${index}`"
          >
            <div
              :class="[
                'mb-7.5 flex w-full items-start gap-2',
                message.isMe ? 'flex-row-reverse' : 'flex-row'
              ]"
            >
              <ElAvatar :size="32" :src="message.avatar || ''" class="shrink-0">
                {{ (message.sender || 'U').slice(0, 1) }}
              </ElAvatar>
              <div
                :class="['flex max-w-[70%] flex-col', message.isMe ? 'items-end' : 'items-start']"
              >
                <div
                  :class="[
                    'mb-1 flex gap-2 text-xs',
                    message.isMe ? 'flex-row-reverse' : 'flex-row'
                  ]"
                >
                  <span class="font-medium">{{ message.sender || '-' }}</span>
                  <span class="text-g-600">{{ message.time || '-' }}</span>
                </div>
                <div
                  :class="[
                    'rounded-md px-3.5 py-2.5 text-sm leading-[1.4] text-g-900',
                    message.isMe ? 'message-right bg-theme/15' : 'message-left bg-g-300/50'
                  ]"
                >
                  <template
                    v-for="(seg, segIndex) in parseMessageSegments(message.content)"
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
                      class="chat-msg-image"
                      preview-teleported
                    />
                  </template>
                </div>
              </div>
            </div>
          </template>

          <div
            v-if="!visibleMessages.length && !loadingDetail"
            class="text-center text-xs text-g-500"
          >
            暂无聊天消息，开始发送第一条消息吧
          </div>
        </div>

        <div class="px-4 pt-4">
          <ElInput
            ref="messageInputRef"
            v-model="messageText"
            type="textarea"
            :rows="3"
            :placeholder="isSessionClosed ? '当前会话已关闭，不能继续回复' : '输入消息'"
            resize="none"
            :disabled="sending || uploading || isSessionClosed"
            @keydown="handleInputKeydown"
          >
            <template #append>
              <div class="flex gap-2 py-2">
                <ElButton
                  :icon="Paperclip"
                  circle
                  plain
                  :disabled="isSessionClosed || uploading"
                  @click="triggerUpload"
                />
                <ElButton
                  :icon="Picture"
                  circle
                  plain
                  :loading="uploading"
                  :disabled="isSessionClosed || uploading"
                  @click="triggerUpload"
                />
                <ElButton
                  type="primary"
                  :loading="sending"
                  :disabled="isSessionClosed"
                  @click="sendMessage"
                  v-ripple
                >
                  发送
                </ElButton>
              </div>
            </template>
          </ElInput>
          <div class="mt-3 flex-cb">
            <div class="flex-c">
              <button
                type="button"
                class="icon-action-btn mr-5"
                :disabled="isSessionClosed || uploading"
                @click.stop.prevent="triggerUpload"
              >
                <ArtSvgIcon icon="ri:image-line" class="text-g-600 text-lg" />
              </button>
              <ElPopover
                v-model:visible="emojiPopoverVisible"
                trigger="click"
                placement="top-start"
                width="320"
                popper-class="chat-emoji-popover"
              >
                <template #reference>
                  <button type="button" class="icon-action-btn mr-5" :disabled="isSessionClosed">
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
              :disabled="isSessionClosed"
              @click="sendMessage"
              v-ripple
              class="min-w-20"
            >
              发送
            </ElButton>
          </div>
          <div class="mt-2 text-xs text-g-500">Enter 发送，Shift + Enter 换行</div>
          <div v-if="uploading" class="mt-1 text-xs text-primary">图片上传中，请稍候...</div>
        </div>
      </div>
    </ElDrawer>
    <input
      ref="uploadInputRef"
      class="upload-input"
      type="file"
      accept="image/*"
      @change="handleUploadChange"
    />
  </div>
</template>

<script setup lang="ts">
  import { Close, Paperclip, Picture } from '@element-plus/icons-vue'
  import { useWindowSize } from '@vueuse/core'
  import { ElMessage, type InputInstance } from 'element-plus'
  import { useUserStore } from '@/store/modules/user'
  import { mittBus } from '@/utils/sys'
  import {
    createDdfkTicket,
    fetchDdfkDetail,
    fetchDdfkList,
    markDdfkRead,
    sendDdfkMessage,
    uploadDdfkImage
  } from '@/api/djbz/ddfkapi'

  defineOptions({ name: 'ArtChatWindow' })

  interface ChatMessage {
    sender: string
    content: string
    time: string
    isMe: boolean
    avatar: string
  }

  type MsgSegment = { type: 'text' | 'image'; value: string }
  interface LoadDetailOptions {
    silent?: boolean
    resetWindow?: boolean
    forceScrollBottom?: boolean
  }

  const SERVICE_REGION = '在线客服'
  const SERVICE_TITLE = '在线客服'
  const SERVICE_INIT_MESSAGE = '会话已创建，欢迎咨询。'
  const DEFAULT_PAGE_SIZE = 40
  const LOAD_MORE_SIZE = 30
  const POLL_MS = 5000
  const CLOSED_STATES = new Set(['已关闭', '已完结', '已忽略'])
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
    '❌'
  ]

  const { width } = useWindowSize()
  const isMobile = computed(() => width.value < 640)
  const userStore = useUserStore()

  const isDrawerVisible = ref(false)
  const isOnline = ref(true)
  const loadingDetail = ref(false)
  const sending = ref(false)
  const uploading = ref(false)
  const emojiPopoverVisible = ref(false)

  const currentGid = ref<number | null>(null)
  const currentState = ref('')
  const currentUid = ref<number>(0)
  const messages = ref<ChatMessage[]>([])
  const messageText = ref('')
  const displayStartIndex = ref(0)
  const autoFollowBottom = ref(true)

  const messageContainer = ref<HTMLElement | null>(null)
  const messageInputRef = ref<InputInstance | null>(null)
  const uploadInputRef = ref<HTMLInputElement | null>(null)

  let pollTimer: number | null = null

  const roles = computed(() => {
    const list = Array.isArray(userStore.info?.roles) ? userStore.info.roles : []
    return list.map((item) => String(item || '').toUpperCase())
  })

  const isAdmin = computed(() =>
    roles.value.some((key) => key === 'R_SUPER' || key === 'R_ADMIN' || key.includes('ADMIN'))
  )

  const headerTitle = computed(() => {
    if (!currentGid.value) return '在线客服'
    if (isAdmin.value) return `在线客服会话 #${currentGid.value}`
    return '在线客服'
  })

  const isSessionClosed = computed(() => CLOSED_STATES.has(String(currentState.value || '')))

  const visibleMessages = computed(() => {
    if (!messages.value.length) return []
    const safeStart = Math.max(0, Math.min(displayStartIndex.value, messages.value.length))
    return messages.value.slice(safeStart)
  })

  const hasMoreHistory = computed(() => displayStartIndex.value > 0)

  onMounted(() => {
    mittBus.on('openChat', openChat)
  })

  onUnmounted(() => {
    mittBus.off('openChat', openChat)
    stopPolling()
  })

  async function openChat() {
    isDrawerVisible.value = true
    autoFollowBottom.value = true
    await ensureSessionAndLoad(true)
    startPolling()
  }

  function closeChat() {
    isDrawerVisible.value = false
    stopPolling()
  }

  async function ensureSessionAndLoad(markRead = false) {
    if (!currentGid.value) {
      currentGid.value = await ensureServiceSession()
    }
    if (!currentGid.value) return
    await loadDetail(currentGid.value, markRead)
  }

  async function ensureServiceSession(): Promise<number | null> {
    try {
      const page = await fetchDdfkList({
        offset: 0,
        size: 1,
        region: SERVICE_REGION
      })
      const gid = page.records?.[0]?.gid
      if (gid) return Number(gid)

      const created = await createDdfkTicket({
        title: SERVICE_TITLE,
        region: SERVICE_REGION,
        content: SERVICE_INIT_MESSAGE,
        priority: '普通'
      } as any)
      return Number(created || 0) || null
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '初始化客服会话失败'))
      return null
    }
  }

  async function loadDetail(gid: number, markAsRead = false, options: LoadDetailOptions = {}) {
    const silent = Boolean(options.silent)
    const resetWindow = options.resetWindow ?? !silent
    const forceScrollBottom = Boolean(options.forceScrollBottom)
    if (!silent) {
      loadingDetail.value = true
    }

    const prevMessages = messages.value
    const hadMessages = prevMessages.length > 0
    const el = messageContainer.value
    const nearBottomBefore = isNearBottom(el)
    const prevScrollTop = el?.scrollTop ?? 0
    const prevScrollHeight = el?.scrollHeight ?? 0

    try {
      const detail = await fetchDdfkDetail(gid)
      isOnline.value = true
      currentUid.value = Number(detail.currentUid || 0)
      currentState.value = String(detail.state || '')

      const nextMessages = (detail.messages || []).map((item) => ({
        sender: item.fromName || item.fromUid || '-',
        content: String(item.message || ''),
        time: String(item.addTime || ''),
        isMe: Boolean(item.mine),
        avatar: String(item.avatar || '')
      }))

      const changed = !isSameMessageList(prevMessages, nextMessages)
      if (changed) {
        messages.value = nextMessages
        if (resetWindow || !hadMessages) {
          resetHistoryWindow()
        }
      }

      if (markAsRead) {
        const unread = detail.admin
          ? Number(detail.unreadAgent || 0)
          : Number(detail.unreadUser || 0)
        if (unread > 0) {
          await markDdfkRead(gid)
        }
      }

      if (changed) {
        await nextTick()
        if (
          forceScrollBottom ||
          (!silent && (resetWindow || !hadMessages || nearBottomBefore)) ||
          (silent && autoFollowBottom.value)
        ) {
          scrollToBottom()
          return
        }

        if (silent && displayStartIndex.value > 0 && el) {
          const newHeight = el.scrollHeight
          el.scrollTop = Math.max(0, prevScrollTop + (newHeight - prevScrollHeight))
        }
      }
    } catch (error: unknown) {
      isOnline.value = false
      if (!silent) {
        ElMessage.error(resolveErrorMessage(error, '加载聊天详情失败'))
      }
    } finally {
      if (!silent) {
        loadingDetail.value = false
      }
    }
  }

  function resetHistoryWindow() {
    const all = messages.value
    if (!all.length) {
      displayStartIndex.value = 0
      return
    }

    const firstToday = all.findIndex((item) => isToday(item.time))
    if (firstToday >= 0) {
      displayStartIndex.value = firstToday
      return
    }

    displayStartIndex.value = Math.max(0, all.length - DEFAULT_PAGE_SIZE)
  }

  function handleMessageScroll() {
    const el = messageContainer.value
    if (!el) return

    autoFollowBottom.value = isNearBottom(el, 64)
    if (el.scrollTop > 20 || !hasMoreHistory.value) return

    const oldHeight = el.scrollHeight
    const nextStart = Math.max(0, displayStartIndex.value - LOAD_MORE_SIZE)
    if (nextStart === displayStartIndex.value) return
    displayStartIndex.value = nextStart

    nextTick(() => {
      const newHeight = el.scrollHeight
      el.scrollTop = Math.max(0, newHeight - oldHeight)
    })
  }

  async function sendMessage() {
    if (!currentGid.value) {
      ElMessage.warning('会话未初始化，请稍后重试')
      return
    }
    if (isSessionClosed.value) {
      ElMessage.warning('当前会话已关闭，不能继续回复')
      return
    }

    const text = messageText.value.trim()
    if (!text || sending.value) return

    sending.value = true
    try {
      await sendDdfkMessage(currentGid.value, text)
      messageText.value = ''
      await loadDetail(currentGid.value, true, {
        silent: true,
        resetWindow: false,
        forceScrollBottom: true
      })
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '发送失败'))
    } finally {
      sending.value = false
    }
  }

  function triggerUpload() {
    if (!currentGid.value) {
      ElMessage.warning('会话未初始化，请稍后重试')
      return
    }
    if (isSessionClosed.value) {
      ElMessage.warning('当前会话已关闭，不能继续回复')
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
    if (!file || !currentGid.value) return

    const ext = (file.name.split('.').pop() || '').toLowerCase()
    if (!['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(ext)) {
      ElMessage.warning('仅支持 jpg/jpeg/png/gif/webp 图片')
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      ElMessage.warning('图片不能超过 5MB')
      return
    }

    uploading.value = true
    try {
      await uploadDdfkImage(currentGid.value, file)
      await loadDetail(currentGid.value, true, {
        silent: true,
        resetWindow: false,
        forceScrollBottom: true
      })
      ElMessage.success('图片发送成功')
    } catch (error: unknown) {
      ElMessage.error(resolveErrorMessage(error, '上传失败'))
    } finally {
      uploading.value = false
      if (uploadInputRef.value) {
        uploadInputRef.value.value = ''
      }
    }
  }

  function handlePickEmoji(emoji: string) {
    if (isSessionClosed.value) {
      ElMessage.warning('当前会话已关闭，不能继续回复')
      return
    }
    insertAtCursor(emoji)
    emojiPopoverVisible.value = false
  }

  function insertAtCursor(content: string) {
    const textarea = (messageInputRef.value as any)?.textarea as HTMLTextAreaElement | undefined
    if (!textarea) {
      messageText.value += content
      return
    }
    const start = textarea.selectionStart ?? messageText.value.length
    const end = textarea.selectionEnd ?? start
    const raw = messageText.value
    messageText.value = `${raw.slice(0, start)}${content}${raw.slice(end)}`
    nextTick(() => {
      const pos = start + content.length
      textarea.focus()
      textarea.setSelectionRange(pos, pos)
    })
  }

  function handleInputKeydown(event: Event | KeyboardEvent) {
    if (event instanceof KeyboardEvent && event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault()
      sendMessage()
    }
  }

  function startPolling() {
    stopPolling()
    pollTimer = window.setInterval(async () => {
      if (!isDrawerVisible.value || document.visibilityState === 'hidden' || !currentGid.value)
        return
      await loadDetail(currentGid.value, false, {
        silent: true,
        resetWindow: false,
        forceScrollBottom: false
      })
    }, POLL_MS)
  }

  function stopPolling() {
    if (pollTimer) {
      window.clearInterval(pollTimer)
      pollTimer = null
    }
  }

  function scrollToBottom(retries = 2) {
    const el = messageContainer.value
    if (!el) return
    el.scrollTop = el.scrollHeight
    if (retries > 0) {
      requestAnimationFrame(() => scrollToBottom(retries - 1))
    }
  }

  function isNearBottom(el: HTMLElement | null, threshold = 36) {
    if (!el) return true
    return el.scrollHeight - (el.scrollTop + el.clientHeight) <= threshold
  }

  function isSameMessageList(a: ChatMessage[], b: ChatMessage[]) {
    if (a.length !== b.length) return false
    for (let i = 0; i < a.length; i += 1) {
      const left = a[i]
      const right = b[i]
      if (
        left.sender !== right.sender ||
        left.content !== right.content ||
        left.time !== right.time ||
        left.isMe !== right.isMe ||
        left.avatar !== right.avatar
      ) {
        return false
      }
    }
    return true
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
    if (result.length === 1 && result[0].type === 'text' && isImageUrl(result[0].value)) {
      return [{ type: 'image', value: result[0].value.trim() }]
    }
    return result
  }

  function isImageUrl(input: string) {
    const value = String(input || '').trim()
    if (!value) return false
    if (/^data:image\//i.test(value)) return true
    return /^(https?:\/\/|\/).+\.(png|jpe?g|gif|webp|bmp|svg)(\?.*)?$/i.test(value)
  }

  function isToday(dateText: string) {
    const ts = toTs(dateText)
    if (ts <= 0) return false
    const now = new Date()
    const date = new Date(ts)
    return (
      now.getFullYear() === date.getFullYear() &&
      now.getMonth() === date.getMonth() &&
      now.getDate() === date.getDate()
    )
  }

  function toTs(value: string) {
    const date = new Date(String(value || '').replace(/-/g, '/'))
    return Number.isNaN(date.getTime()) ? 0 : date.getTime()
  }

  function resolveErrorMessage(error: unknown, fallback: string) {
    if (error instanceof Error && error.message) return error.message
    return fallback
  }
</script>

<style scoped lang="scss">
  .chat-msg-image {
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

  :deep(.chat-emoji-popover) {
    padding: 10px;
  }
</style>
