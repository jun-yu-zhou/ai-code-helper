import axios from 'axios'

const API_BASE_URL = 'http://localhost:8081/api'

export function chatWithSSE(memoryId, message, onMessage, onError, onClose) {
  const params = new URLSearchParams({
    memoryId,
    message
  })

  const eventSource = new EventSource(`${API_BASE_URL}/ai/chat?${params}`)

  eventSource.onmessage = function(event) {
    try {
      const data = event.data
      if (data && data.trim() !== '') {
        onMessage(data)
      }
    } catch (error) {
      console.error('解析消息失败:', error)
      onError && onError(error)
    }
  }

  eventSource.onerror = function(error) {
    if (eventSource.readyState !== EventSource.CLOSED) {
      console.error('SSE 连接错误:', error)
      onError && onError(error)
      eventSource.close()
    } else {
      onClose && onClose()
    }
  }

  return eventSource
}

export async function checkServiceHealth() {
  try {
    const response = await axios.get(`${API_BASE_URL}/health`, {
      timeout: 5000
    })
    return response.status === 200
  } catch (error) {
    console.error('服务健康检查失败:', error)
    return false
  }
}

export async function uploadKnowledgeFile(file) {
  const formData = new FormData()
  formData.append('file', file)

  const response = await axios.post(`${API_BASE_URL}/ai/upload`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    },
    timeout: 120000
  })

  return response.data
}
