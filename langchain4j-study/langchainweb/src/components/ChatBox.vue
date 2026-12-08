<template>
  <div class="chat-box">
    <header class="chat-header">
      <el-icon class="title-icon">
        <ChatDotRound/>
      </el-icon>
      <span class="title">AI 对话助手</span>
      <el-button
          class="clear-btn"
          text
          :icon="Delete"
          :disabled="messages.length === 0"
          @click="clear"
      >
        清空
      </el-button>
    </header>

    <div ref="scrollRef" class="chat-body">
      <div v-if="messages.length === 0" class="empty-tip">
        <el-icon :size="42">
          <ChatDotRound/>
        </el-icon>
        <p>你好，我是 AI 助手，有什么可以帮你的吗？</p>
      </div>

      <div
          v-for="(msg, index) in messages"
          :key="index"
          class="msg-row"
          :class="msg.role"
      >
        <div class="avatar">{{ msg.role === 'user' ? '我' : 'AI' }}</div>
        <div class="bubble">
          <span class="content">{{ msg.content }}</span>
          <span
              v-if="msg.role === 'assistant' && loading && index === messages.length - 1"
              class="cursor"
          ></span>
        </div>
      </div>
    </div>

    <footer class="chat-footer">
      <el-input
          v-model="input"
          type="textarea"
          :rows="2"
          resize="none"
          placeholder="输入消息，Enter 发送 / Shift+Enter 换行"
          @keydown="onKeydown"
      />
      <el-button
          v-if="!loading"
          type="primary"
          :icon="Promotion"
          :disabled="!input.trim()"
          @click="send"
      >
        发送
      </el-button>
      <el-button v-else type="danger" :icon="VideoPause" @click="stop">
        停止
      </el-button>
    </footer>
  </div>
</template>

<script setup lang="ts">
import {nextTick, ref} from 'vue'
import {Promotion, Delete, VideoPause, ChatDotRound} from '@element-plus/icons-vue'
import {streamChat, type ChatMessage} from '../api/chat'

/** 对话消息列表 */
const messages = ref<ChatMessage[]>([])
/** 输入框内容 */
const input = ref('')
/** 是否正在接收回复 */
const loading = ref(false)
/** 当前流式请求控制器，用于中途停止 */
let controller: AbortController | null = null
/** 消息滚动容器 */
const scrollRef = ref<HTMLElement | null>(null)

/** 滚动到底部 */
async function scrollToBottom() {
  await nextTick()
  const el = scrollRef.value
  if (el) el.scrollTop = el.scrollHeight
}

/** 发送消息 */
function send() {
  const text = input.value.trim()
  if (!text || loading.value) return

  // 记录历史（不含本次输入），随后追加用户消息
  const history = messages.value.map((m) => ({role: m.role, content: m.content}))
  messages.value.push({role: 'user', content: text})
  input.value = ''
  loading.value = true

  // 占位的助手消息，流式内容持续追加到这里
  const assistant = {role: 'assistant' as const, content: ''}
  messages.value.push(assistant)
  scrollToBottom()

  controller = streamChat(
      {message: text, history},
      (chunk) => {
        assistant.content += chunk
        scrollToBottom()
      },
      (error) => {
        assistant.content ||= `⚠️ 请求失败：${error.message}`
        loading.value = false
        controller = null
        scrollToBottom()
      },
      () => {
        // 若助手无任何内容，给出提示，避免出现空气泡
        if (!assistant.content) assistant.content = '（无回复内容）'
        loading.value = false
        controller = null
        scrollToBottom()
      }
  )
}

/** 停止接收 */
function stop() {
  controller?.abort()
  controller = null
  loading.value = false
}

/** 清空对话 */
function clear() {
  if (loading.value) stop()
  messages.value = []
}

/** 键盘事件：Enter 发送，Shift+Enter 换行 */
function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}
</script>

<style scoped>
.chat-box {
  display: flex;
  flex-direction: column;
  height: 100svh;
  width: 100%;
  box-sizing: border-box;
  background: var(--el-bg-color, #fff);
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 20px;
  border-bottom: 1px solid var(--el-border-color-light, #e5e4e7);
  flex-shrink: 0;
}

.chat-header .title-icon {
  color: var(--el-color-primary, #aa3bff);
  font-size: 20px;
}

.chat-header .title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary, #08060d);
}

.chat-header .clear-btn {
  margin-left: auto;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-tip {
  margin: auto;
  text-align: center;
  color: var(--el-text-color-secondary, #909399);
}

.empty-tip p {
  margin-top: 12px;
  font-size: 14px;
}

.msg-row {
  display: flex;
  gap: 10px;
  max-width: 100%;
}

.msg-row.user {
  flex-direction: row-reverse;
}

.avatar {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #fff;
  background: var(--el-color-primary, #aa3bff);
}

.msg-row.user .avatar {
  background: #909399;
}

.bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 10px;
  line-height: 1.6;
  font-size: 14px;
  white-space: pre-wrap;
  word-break: break-word;
  text-align: left;
  background: var(--el-fill-color-light, #f4f4f5);
  color: var(--el-text-color-primary, #303133);
}

.msg-row.user .bubble {
  background: var(--el-color-primary, #aa3bff);
  color: #fff;
}

.cursor {
  display: inline-block;
  width: 6px;
  height: 14px;
  margin-left: 2px;
  vertical-align: text-bottom;
  background: currentColor;
  animation: blink 1s step-start infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

.chat-footer {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 12px 20px;
  border-top: 1px solid var(--el-border-color-light, #e5e4e7);
  flex-shrink: 0;
}

.chat-footer .el-textarea {
  flex: 1;
}
</style>
