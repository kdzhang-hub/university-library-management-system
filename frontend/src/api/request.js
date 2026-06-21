import axios from 'axios'
import { ElMessage, ElNotification } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/store/user'
import { resolveSessionTimeoutMs } from '@/utils/session'
import { isSessionExpiredStatus } from '@/utils/httpStatus'

const IDLE_EVENTS = ['mousemove', 'keydown', 'click', 'scroll', 'touchstart']

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000,
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN'
})

let idleTimer = null

function clearIdleTimer() {
  if (idleTimer) {
    clearTimeout(idleTimer)
    idleTimer = null
  }
}

function removeIdleListeners() {
  IDLE_EVENTS.forEach((eventName) => window.removeEventListener(eventName, resetIdleTimer))
}

import { getActivePinia } from 'pinia'

function resetIdleTimer() {
  clearIdleTimer()
  if (!getActivePinia()) return
  const store = useUserStore()
  if (!store.isLoggedIn) return
  const timeoutMs = resolveSessionTimeoutMs(store.user?.expiresInSeconds)
  idleTimer = setTimeout(() => {
    if (store.isLoggedIn) {
      store.logout()
      ElNotification.warning({ title: '会话超时', message: '长时间未操作，已自动退出登录' })
      router.replace('/login')
    }
  }, timeoutMs)
}

function startIdleMonitor() {
  removeIdleListeners()
  IDLE_EVENTS.forEach((eventName) => window.addEventListener(eventName, resetIdleTimer, { passive: true }))
  resetIdleTimer()
}

startIdleMonitor()
export { clearIdleTimer, removeIdleListeners, resetIdleTimer, startIdleMonitor }

request.interceptors.request.use((config) => {
  if ((config.method || 'get').toLowerCase() === 'get') {
    config.headers['Cache-Control'] = 'no-cache'
    config.headers.Pragma = 'no-cache'
    config.params = { ...(config.params || {}), _t: Date.now() }
  }
  resetIdleTimer()
  return config
})

request.interceptors.response.use(
  (response) => {
    resetIdleTimer()
    const res = response.data
    if (res && typeof res.code !== 'undefined') {
      if (Number(res.code) === 200) return res.data
      if (!response.config?.silentAuth) ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  (error) => {
    resetIdleTimer()
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    const silent = Boolean(error.config?.silentAuth)
    if (isSessionExpiredStatus(status)) {
      const store = useUserStore()
      store.clearSession()
      if (!silent) {
        ElMessage.warning('登录已过期，请重新登录')
        if (router.currentRoute.value.path !== '/login') router.replace('/login')
      }
    } else if (status === 403) {
      if (!silent) ElMessage.warning(message || '权限不足')
    } else if (!silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export default request
