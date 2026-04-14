<template>
  <div class="app" :data-theme="theme">
    <!-- 澶撮儴鏍囬 -->
    <div class="app-header">
      <input
        ref="fileInput"
        class="hidden-file-input"
        type="file"
        @change="handleFileSelected"
      />
      <button
        class="header-action upload-toggle"
        type="button"
        @click="openFilePicker"
        aria-label="选择本地文件上传"
        title="选择本地文件上传"
      >
        <svg class="upload-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path
            d="M11.25 15.75a.75.75 0 0 0 1.5 0V8.56l2.47 2.47a.75.75 0 1 0 1.06-1.06l-3.75-3.75a.75.75 0 0 0-1.06 0l-3.75 3.75a.75.75 0 0 0 1.06 1.06l2.47-2.47v7.19Z"
          />
          <path
            d="M4.5 15a.75.75 0 0 1 .75.75v1.5c0 .83.67 1.5 1.5 1.5h10.5c.83 0 1.5-.67 1.5-1.5v-1.5a.75.75 0 0 1 1.5 0v1.5a3 3 0 0 1-3 3H6.75a3 3 0 0 1-3-3v-1.5A.75.75 0 0 1 4.5 15Z"
          />
        </svg>
      </button>
      <button
        class="header-action theme-toggle"
        type="button"
        @click="toggleTheme"
        :aria-label="isDark ? '切换到明亮模式' : '切换到黑暗模式'"
        :title="isDark ? '切换到明亮模式' : '切换到黑暗模式'"
      >
        <svg v-if="isDark" class="theme-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path
            d="M12 4.5a1 1 0 0 1 1 1V7a1 1 0 1 1-2 0V5.5a1 1 0 0 1 1-1Zm0 11.5a4 4 0 1 1 0-8 4 4 0 0 1 0 8Zm7-4a1 1 0 0 1 1-1h1.5a1 1 0 1 1 0 2H20a1 1 0 0 1-1-1Zm-16 0a1 1 0 0 1 1-1H5.5a1 1 0 1 1 0 2H4a1 1 0 0 1-1-1Zm13.364-5.364a1 1 0 0 1 1.414 0l1.06 1.06a1 1 0 1 1-1.414 1.414l-1.06-1.06a1 1 0 0 1 0-1.414Zm-11.728 0a1 1 0 0 1 0 1.414l-1.06 1.06A1 1 0 1 1 2.162 7.696l1.06-1.06a1 1 0 0 1 1.414 0Zm12.788 9.728a1 1 0 0 1 0 1.414l-1.06 1.06a1 1 0 1 1-1.414-1.414l1.06-1.06a1 1 0 0 1 1.414 0Zm-11.728 0a1 1 0 0 1 1.414 0l1.06 1.06a1 1 0 1 1-1.414 1.414l-1.06-1.06a1 1 0 0 1 0-1.414ZM12 17a1 1 0 0 1 1 1v1.5a1 1 0 1 1-2 0V18a1 1 0 0 1 1-1Z"
          />
        </svg>
        <svg v-else class="theme-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path
            d="M21 14.5A9.5 9.5 0 0 1 9.5 3a.75.75 0 0 0-.9.9A7.5 7.5 0 1 0 20.1 15.4a.75.75 0 0 0 .9-.9Z"
          />
        </svg>
      </button>
      <h1 class="app-title">Ai-Code-Helper</h1>
      <div class="app-subtitle">帮助开发者高效管理知识文档并实现代码复用</div>
    </div>

    <!-- 鑱婂ぉ鍖哄煙 -->
    <div class="chat-container">
      <!-- 娑堟伅鍒楄〃 -->
      <div class="messages-container" ref="messagesContainer">
        <div v-if="messages.length === 0" class="welcome-message">
          <div class="welcome-content">
            <div class="welcome-icon">🤖</div>
            <h2>Ai-Code-Helper</h2>
            <p>我可以帮助您：</p>
            <ul>
              <li>解答编程技术问题</li>
              <li>提供代码示例和讲解</li>
              <li>协助求职面试准备</li>
              <li>分享编程学习建议</li>
            </ul>
            <p>请随时向我提问吧！</p>
          </div>
        </div>

        <!-- 鍘嗗彶娑堟伅 -->
        <ChatMessage
          v-for="message in messages"
          :key="message.id"
          :message="message.content"
          :is-user="message.isUser"
          :timestamp="message.timestamp"
        />

        <!-- AI 姝ｅ湪鍥炲鐨勬秷鎭?-->
        <div v-if="isAiTyping" class="chat-message ai-message">
          <div class="message-avatar">
            <div class="avatar ai-avatar">AI</div>
          </div>
          <div class="message-content">
            <div class="message-bubble">
              <div class="ai-typing-content">
                <div class="ai-response-text message-markdown" v-html="currentAiResponseRendered"></div>
                <LoadingDots v-if="isStreaming" />
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 杈撳叆妗?-->
      <ChatInput
        :disabled="isAiTyping"
        @send-message="sendMessage"
        placeholder="请输入您的编程问题..."
      />
    </div>

    <!-- 杩炴帴鐘舵€佹彁绀?-->
    <div v-if="connectionError" class="connection-error">
      <div class="error-content">
        <span class="error-icon">⚠️</span>
        <span>连接服务失败，请检查后端服务是否已启动</span>
      </div>
    </div>
  </div>
</template>

<script>
import ChatMessage from './components/ChatMessage.vue'
import ChatInput from './components/ChatInput.vue'
import LoadingDots from './components/LoadingDots.vue'
import { chatWithSSE, uploadKnowledgeFile } from './api/chatApi.js'
import { generateMemoryId } from './utils/index.js'
import { renderMarkdown } from './utils/markdown.js'

export default {
  name: 'App',
  components: {
    ChatMessage,
    ChatInput,
    LoadingDots
  },
  data() {
    return {
      messages: [],
      memoryId: null,
      isAiTyping: false,
      isStreaming: false,
      currentAiResponse: '',
      currentEventSource: null,
      connectionError: false,
      theme: 'dark',
      selectedFile: null
    }
  },
  computed: {
    isDark() {
      return this.theme === 'dark'
    },
    currentAiResponseRendered() {
      if (!this.currentAiResponse) return ''
      return renderMarkdown(this.currentAiResponse)
    }
  },
  methods: {
    initializeTheme() {
      const savedTheme = localStorage.getItem('theme')
      if (savedTheme === 'light' || savedTheme === 'dark') {
        this.theme = savedTheme
      } else {
        this.theme = 'dark'
      }
    },
    
    toggleTheme() {
      this.theme = this.theme === 'dark' ? 'light' : 'dark'
      localStorage.setItem('theme', this.theme)
    },
    openFilePicker() {
      const input = this.$refs.fileInput
      if (input) {
        input.click()
      }
    },

    async handleFileSelected(event) {
      const files = event?.target?.files
      if (!files || files.length === 0) {
        return
      }

      this.selectedFile = files[0]
      try {
        const result = await uploadKnowledgeFile(this.selectedFile)
        console.log('upload result:', result)
        this.addMessage(
          `文件上传成功：${result.fileName || this.selectedFile.name}，切分 ${result.segmentCount || 0} 段并完成向量化入库。`,
          false
        )
      } catch (error) {
        console.error('文件上传失败:', error)
        const message = error?.response?.data?.message || '文件上传失败，请稍后重试'
        this.addMessage(message, false)
      } finally {
        if (this.$refs.fileInput) {
          this.$refs.fileInput.value = ''
        }
      }
    },

    sendMessage(message) {
      // 添加用户消息
      this.addMessage(message, true)

      // 开始 AI 回复
      this.startAiResponse(message)
    },

    addMessage(content, isUser = false) {
      const message = {
        id: Date.now() + Math.random(),
        content,
        isUser,
        timestamp: new Date()
      }
      this.messages.push(message)
      this.scrollToBottom()
    },

    startAiResponse(userMessage) {
      this.isAiTyping = true
      this.isStreaming = true
      this.currentAiResponse = ''
      this.connectionError = false

      // 关闭之前的连接
      if (this.currentEventSource) {
        this.currentEventSource.close()
      }

      // 开始 SSE 连接
      this.currentEventSource = chatWithSSE(
        this.memoryId,
        userMessage,
        this.handleAiMessage,
        this.handleAiError,
        this.handleAiClose
      )
    },

    handleAiMessage(data) {
      this.currentAiResponse += data
      this.scrollToBottom()
    },

    handleAiError(error) {
      console.error('AI 回复出错:', error)
      this.connectionError = true
      this.finishAiResponse()

      // 5 秒后自动隐藏错误提示
      setTimeout(() => {
        this.connectionError = false
      }, 5000)
    },

    handleAiClose() {
      this.finishAiResponse()
    },

    finishAiResponse() {
      this.isStreaming = false

      // 如果有内容，添加到消息列表
      if (this.currentAiResponse.trim()) {
        this.addMessage(this.currentAiResponse.trim(), false)
      }

      // 重置状态
      this.isAiTyping = false
      this.currentAiResponse = ''

      // 重置连接错误状态（确保正常结束时清除错误提示）
      this.connectionError = false

      // 关闭连接
      if (this.currentEventSource) {
        this.currentEventSource.close()
        this.currentEventSource = null
      }
    },

    scrollToBottom() {
      this.$nextTick(() => {
        const container = this.$refs.messagesContainer
        if (container) {
          container.scrollTop = container.scrollHeight
        }
      })
    },

    initializeChat() {
      this.memoryId = generateMemoryId()
      console.log('聊天记忆 ID:', this.memoryId)
    }
  },

  mounted() {
    this.initializeChat()
    this.initializeTheme()
  },

  beforeUnmount() {
    // 组件销毁前关闭连接
    if (this.currentEventSource) {
      this.currentEventSource.close()
    }
  }
}
</script>

<style scoped>
.app[data-theme='light'] {
  color-scheme: light;
  --bg-page: #f0f0f0;
  --bg-surface: #ffffff;
  --bg-surface-alt: #f7f7f8;
  --text-primary: #222;
  --text-muted: #666;
  --border: #e1e5e9;
  --accent: #2d6bff;
  --accent-hover: #1f57d8;
  --accent-contrast: #ffffff;
  --bubble-ai: #dbe0e8;
  --bubble-ai-text: #333;
  --bubble-user: #2d6bff;
  --bubble-user-text: #ffffff;
  --input-bg: #ffffff;
  --input-text: #222;
  --input-border: #d6d9de;
  --placeholder: #999;
  --code-inline-bg: rgba(0, 0, 0, 0.08);
  --code-block-bg: rgba(0, 0, 0, 0.08);
  --blockquote-border: #ccc;
  --link-color: #2d6bff;
  --hr-color: #ddd;
  --scrollbar-track: #f1f1f1;
  --scrollbar-thumb: #c1c1c1;
  --scrollbar-thumb-hover: #a8a8a8;
  --avatar-ai: #6c757d;
}

.app[data-theme='dark'] {
  color-scheme: dark;
  --bg-page: #0f1115;
  --bg-surface: #151922;
  --bg-surface-alt: #1c2230;
  --text-primary: #e6e9ef;
  --text-muted: #9aa4b2;
  --border: #2a3142;
  --accent: #4c7dff;
  --accent-hover: #3f6cf2;
  --accent-contrast: #ffffff;
  --bubble-ai: #1f2533;
  --bubble-ai-text: #e6e9ef;
  --bubble-user: #3b6cff;
  --bubble-user-text: #ffffff;
  --input-bg: #121722;
  --input-text: #e6e9ef;
  --input-border: #2a3142;
  --placeholder: #7d8799;
  --code-inline-bg: rgba(255, 255, 255, 0.1);
  --code-block-bg: rgba(255, 255, 255, 0.08);
  --blockquote-border: #3b4254;
  --link-color: #8bb4ff;
  --hr-color: #2a3142;
  --scrollbar-track: #141926;
  --scrollbar-thumb: #2a3142;
  --scrollbar-thumb-hover: #3b465e;
  --avatar-ai: #8a96a8;
}

.app {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: var(--bg-page);
  color: var(--text-primary);
  transition: background-color 0.3s ease, color 0.3s ease;
}

.app-header {
  position: relative;
  background-color: #fff;
  padding: 20px;
  border-bottom: 1px solid var(--border);
  text-align: center;
  background-color: var(--bg-surface);
  transition: background-color 0.3s ease, border-color 0.3s ease;
}

.hidden-file-input {
  display: none;
}

.header-action {
  position: absolute;
  top: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 1px solid var(--border);
  background-color: var(--bg-surface-alt);
  color: var(--text-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.3s ease, border-color 0.3s ease, color 0.3s ease, transform 0.2s ease;
}

.header-action:hover {
  transform: translateY(-1px);
}

.theme-icon {
  width: 20px;
  height: 20px;
  fill: currentColor;
}

.upload-icon {
  width: 20px;
  height: 20px;
  fill: currentColor;
}

.theme-toggle {
  right: 20px;
}

.upload-toggle {
  right: 68px;
}

.app-title {
  font-size: 24px;
  font-weight: bold;
  color: var(--text-primary);
  margin: 0;
}

.app-subtitle {
  font-size: 14px;
  color: var(--text-muted);
  margin-top: 5px;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px 0;
}

.welcome-message {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  padding: 0 20px;
}

.welcome-content {
  text-align: center;
  max-width: 400px;
  color: var(--text-muted);
}

.welcome-icon {
  font-size: 48px;
  margin-bottom: 20px;
}

.welcome-content h2 {
  font-size: 20px;
  margin-bottom: 15px;
  color: var(--text-primary);
}

.welcome-content p {
  margin-bottom: 10px;
  line-height: 1.5;
}

.welcome-content ul {
  text-align: left;
  margin: 15px 0;
}

.welcome-content li {
  margin-bottom: 5px;
}

/* AI 姝ｅ湪鍥炲鏃剁殑娑堟伅鏍峰紡 */
.chat-message {
  display: flex;
  margin-bottom: 20px;
  padding: 0 20px;
}

.ai-message {
  justify-content: flex-start;
  flex-direction: row;
}

.message-avatar {
  display: flex;
  align-items: flex-start;
  margin: 0 10px;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: bold;
  color: white;
}

.ai-avatar {
  background-color: var(--avatar-ai);
}

.message-content {
  max-width: 70%;
  min-width: 100px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 18px;
  position: relative;
  word-wrap: break-word;
  word-break: break-word;
  background-color: var(--bubble-ai);
  color: var(--bubble-ai-text);
  border-bottom-left-radius: 4px;
  transition: background-color 0.3s ease, color 0.3s ease;
}

.ai-typing-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-response-text {
  font-size: 14px;
  line-height: 1.5;
}

/* AI瀹炴椂鍥炲鐨凪arkdown鏍峰紡 */
.ai-response-text.message-markdown h1,
.ai-response-text.message-markdown h2,
.ai-response-text.message-markdown h3,
.ai-response-text.message-markdown h4,
.ai-response-text.message-markdown h5,
.ai-response-text.message-markdown h6 {
  margin: 0.5em 0;
  font-weight: bold;
}

.ai-response-text.message-markdown h1 { font-size: 1.5em; }
.ai-response-text.message-markdown h2 { font-size: 1.3em; }
.ai-response-text.message-markdown h3 { font-size: 1.2em; }
.ai-response-text.message-markdown h4 { font-size: 1.1em; }
.ai-response-text.message-markdown h5 { font-size: 1em; }
.ai-response-text.message-markdown h6 { font-size: 0.9em; }

.ai-response-text.message-markdown p {
  margin: 0.5em 0;
}

.ai-response-text.message-markdown ul,
.ai-response-text.message-markdown ol {
  margin: 0.5em 0;
  padding-left: 1.5em;
}

.ai-response-text.message-markdown li {
  margin: 0.2em 0;
}

.ai-response-text.message-markdown code {
  background-color: var(--code-inline-bg);
  padding: 0.2em 0.4em;
  border-radius: 3px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 0.9em;
}

.ai-response-text.message-markdown pre {
  background-color: var(--code-block-bg);
  padding: 1em;
  border-radius: 5px;
  overflow-x: auto;
  margin: 0.5em 0;
}

.ai-response-text.message-markdown pre code {
  background-color: transparent;
  padding: 0;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 0.9em;
}

.ai-response-text.message-markdown blockquote {
  border-left: 4px solid var(--blockquote-border);
  padding-left: 1em;
  margin: 0.5em 0;
  font-style: italic;
  color: var(--text-muted);
}

.ai-response-text.message-markdown a {
  color: var(--link-color);
  text-decoration: underline;
}

.ai-response-text.message-markdown table {
  border-collapse: collapse;
  width: 100%;
  margin: 0.5em 0;
}

.ai-response-text.message-markdown th,
.ai-response-text.message-markdown td {
  border: 1px solid var(--border);
  padding: 0.5em;
  text-align: left;
}

.ai-response-text.message-markdown th {
  background-color: var(--bg-surface-alt);
  font-weight: bold;
}

.ai-response-text.message-markdown hr {
  border: none;
  border-top: 1px solid var(--hr-color);
  margin: 1em 0;
}

.connection-error {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  background-color: #ff4444;
  color: #ffffff;
  padding: 10px 20px;
  border-radius: 5px;
  z-index: 1000;
  animation: slideDown 0.3s ease-out;
}

.error-content {
  display: flex;
  align-items: center;
  gap: 8px;
}

.error-icon {
  font-size: 16px;
}

@keyframes slideDown {
  from {
    transform: translateX(-50%) translateY(-100%);
    opacity: 0;
  }
  to {
    transform: translateX(-50%) translateY(0);
    opacity: 1;
  }
}

/* 婊氬姩鏉℃牱寮?*/
.messages-container::-webkit-scrollbar {
  width: 6px;
}

.messages-container::-webkit-scrollbar-track {
  background: var(--scrollbar-track);
}

.messages-container::-webkit-scrollbar-thumb {
  background: var(--scrollbar-thumb);
  border-radius: 3px;
}

.messages-container::-webkit-scrollbar-thumb:hover {
  background: var(--scrollbar-thumb-hover);
}

@media (max-width: 768px) {
  .app-header {
    padding: 15px;
  }
  
  .app-title {
    font-size: 20px;
  }
  
  .messages-container {
    padding: 15px 0;
  }
  
  .welcome-content {
    padding: 0 10px;
  }
  
  .message-content {
    max-width: 85%;
  }
  
  .chat-message {
    padding: 0 10px;
  }

  .theme-toggle {
    right: 12px;
    top: 12px;
  }

  .upload-toggle {
    right: 60px;
    top: 12px;
  }
}
</style> 

