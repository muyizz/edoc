<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api from '@/api'
import { ElMessage } from 'element-plus'

const route = useRoute()
const shareCode = route.params.code as string
const file = ref<any>(null)
const share = ref<any>(null)
const needPassword = ref(false)
const password = ref('')
const loading = ref(true)
const error = ref('')

async function loadShare() {
  loading.value = true
  try {
    const res: any = await api.get(`/share/${shareCode}`)
    share.value = res.data.share
    file.value = res.data.file
    needPassword.value = !!share.value.password
    if (!needPassword.value) {
      // 无需密码直接获取文件信息
      const vr: any = await api.post(`/share/${shareCode}/verify`, {})
      file.value = vr.data.file
    }
  } catch (e: any) {
    error.value = e.response?.data?.message || '分享不存在或已失效'
  } finally { loading.value = false }
}

async function verifyPassword() {
  try {
    const res: any = await api.post(`/share/${shareCode}/verify`, { password: password.value })
    file.value = res.data.file
    needPassword.value = false
  } catch {}
}

async function handlePreview() {
  try {
    const res: any = await api.get(`/share/${shareCode}/preview`, { responseType: 'blob' })
    const url = URL.createObjectURL(res)
    window.open(url)
  } catch { ElMessage.error('预览失败') }
}

async function handleDownload() {
  try {
    const res: any = await api.get(`/share/${shareCode}/download`, { responseType: 'blob' })
    const url = URL.createObjectURL(res)
    const a = document.createElement('a')
    a.href = url; a.download = file.value.name; a.click()
    URL.revokeObjectURL(url)
  } catch { ElMessage.error('下载失败') }
}

onMounted(loadShare)
</script>

<template>
  <div class="share-page">
    <div class="share-card" v-if="needPassword">
      <h2>此文件需要提取密码</h2>
      <el-input v-model="password" placeholder="请输入提取密码" style="margin:16px 0" />
      <el-button type="primary" @click="verifyPassword">提取文件</el-button>
    </div>

    <div class="share-card" v-else-if="file">
      <el-icon :size="48" color="#3b82f6"><Document /></el-icon>
      <h2 style="margin-top:12px">{{ file.name }}</h2>
      <p class="meta">大小：{{ file.size > 1024*1024 ? (file.size/1024/1024).toFixed(1)+'MB' : (file.size/1024).toFixed(0)+'KB' }}</p>
      <p class="meta">类型：{{ file.ext }}</p>
      <div class="actions" style="margin-top:16px;display:flex;gap:12px;justify-content:center">
        <el-button type="primary" @click="handlePreview">预览</el-button>
        <el-button @click="handleDownload">下载</el-button>
      </div>
    </div>

    <div class="share-card" v-else-if="loading">
      <el-skeleton :rows="3" animated />
    </div>

    <div class="share-card error" v-else>
      <h2>{{ error }}</h2>
    </div>
  </div>
</template>

<style scoped>
.share-page { height: 100vh; display: flex; align-items: center; justify-content: center; background: #f3f4f6; }
.share-card { background: #fff; padding: 40px; border-radius: 8px; width: 480px; text-align: center; box-shadow: 0 4px 12px rgba(0,0,0,.1); }
.meta { color: #9ca3af; font-size: 14px; margin: 4px 0; }
.error { color: #ef4444; }
</style>
