import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref<any>(null)
  const permissions = ref<string[]>([])
  const menus = ref<any[]>([])

  async function login(username: string, password: string) {
    const res: any = await api.post('/auth/login', { username, password })
    token.value = res.data.token
    localStorage.setItem('token', res.data.token)
    await fetchUserInfo()
  }

  async function fetchUserInfo() {
    const res: any = await api.get('/auth/user-info')
    userInfo.value = res.data.user
    permissions.value = res.data.permissions || []
    menus.value = res.data.menus || []
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    permissions.value = []
    menus.value = []
    localStorage.removeItem('token')
  }

  function hasPermission(code: string): boolean {
    if (userInfo.value?.isAdmin) return true
    return permissions.value.includes(code)
  }

  return { token, userInfo, permissions, menus, login, fetchUserInfo, logout, hasPermission }
})
