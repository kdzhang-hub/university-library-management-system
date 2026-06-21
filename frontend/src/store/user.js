import { defineStore } from 'pinia'
import { getSession, login as loginApi, logout as logoutApi } from '@/api/auth'

/**
 * 用户状态只保存在内存中。认证 JWT 由后端写入 HttpOnly Cookie，
 * JavaScript 无法读取，因此 XSS 不能直接窃取凭证。
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    user: null,
    initialized: false
  }),
  getters: {
    roleName: (state) => state.user?.roleName || '',
    permissions: (state) => state.user?.permissions || [],
    hasPermission: (state) => (permission) => (state.user?.permissions || []).includes(permission),
    username: (state) => state.user?.username || '',
    readerCardNo: (state) => state.user?.linkedReaderCardNo || '',
    isLoggedIn: (state) => Boolean(state.user),
    mustChangePassword: (state) => Boolean(state.user?.mustChangePassword)
  },
  actions: {
    setSession(data) {
      this.user = {
        userId: data.userId,
        username: data.username,
        roleName: data.roleName,
        permissions: data.permissions || [],
        linkedReaderCardNo: data.linkedReaderCardNo,
        expiresInSeconds: data.expiresInSeconds,
        mustChangePassword: Boolean(data.mustChangePassword)
      }
    },
    async restoreSession() {
      if (this.initialized) return this.user
      try {
        const data = await getSession()
        this.setSession(data)
      } catch {
        this.user = null
      } finally {
        this.initialized = true
      }
      return this.user
    },
    async login(payload) {
      const data = await loginApi(payload)
      this.setSession(data)
      this.initialized = true
      return data
    },
    async logout() {
      try {
        await logoutApi()
      } catch {
        /* 本地会话仍需清理 */
      }
      this.clearSession()
    },
    markPasswordChanged() {
      if (this.user) this.user.mustChangePassword = false
    },
    clearSession() {
      this.user = null
      this.initialized = true
    }
  }
})
