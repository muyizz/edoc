<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage } from 'element-plus'

const files = ref<any[]>([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)

async function loadShared() {
  loading.value = true
  try {
    const res: any = await api.get('/files/shared-with-me', { params: { page: page.value, size: 20 } })
    files.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

function getPermissionTag(p: string) {
  const map: Record<string, string> = { owner: '所有者', edit: '可编辑', comment: '可评论', view: '可查看' }
  return map[p] || p
}

async function downloadFile(file: any) {
  try {
    const res: any = await api.get(`/files/${file.id}/download`, { responseType: 'blob' })
    const url = URL.createObjectURL(res)
    const a = document.createElement('a')
    a.href = url
    a.download = file.name
    a.click()
    URL.revokeObjectURL(url)
  } catch { ElMessage.error('下载失败') }
}

onMounted(loadShared)
</script>

<template>
  <div class="shared-page">
    <h2>与我共享</h2>
    <p class="subtitle">其他人与你共享的文件</p>
    <el-table :data="files" v-loading="loading" stripe>
      <el-table-column label="文件名" min-width="300" prop="name" />
      <el-table-column label="大小" width="120">
        <template #default="{ row }">
          {{ row.size > 1024*1024 ? (row.size/1024/1024).toFixed(1)+'MB' : (row.size/1024).toFixed(0)+'KB' }}
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="180" prop="updatedAt" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link type="primary" @click="downloadFile(row)">下载</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page" :total="total" :page-size="20" layout="prev, next" style="margin-top:16px" @current-change="loadShared" />
    <el-empty v-if="!loading && files.length === 0" description="暂无共享文件" />
  </div>
</template>

<style scoped>
.shared-page { max-width: 1200px; }
.shared-page h2 { color: #374151; font-weight: 500; }
.subtitle { color: #9ca3af; font-size: 13px; margin-bottom: 16px; }
</style>
