<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { Picture, Document, Folder, VideoPlay } from '@element-plus/icons-vue'

const files = ref<any[]>([])
const loading = ref(false)

async function loadRecent() {
  loading.value = true
  try {
    const res: any = await api.get('/files/recent')
    files.value = res.data || []
  } finally { loading.value = false }
}

function getFileIcon(file: any) {
  if (file.type === 2) return Folder
  const ext = file.ext || ''
  if (['.jpg', '.jpeg', '.png', '.gif', '.webp'].includes(ext)) return Picture
  if (['.mp4', '.avi', '.mov'].includes(ext)) return VideoPlay
  return Document
}

function formatSize(size: number) {
  if (!size) return '-'
  if (size > 1024 * 1024) return (size / 1024 / 1024).toFixed(1) + ' MB'
  return (size / 1024).toFixed(0) + ' KB'
}

onMounted(loadRecent)
</script>

<template>
  <div class="recent-page">
    <h2>最近访问的文件</h2>
    <div class="file-grid" v-loading="loading">
      <div v-for="file in files" :key="file.id" class="file-card">
        <el-icon :size="40"><component :is="getFileIcon(file)" /></el-icon>
        <div class="file-name" :title="file.name">{{ file.name }}</div>
        <div class="file-size">{{ formatSize(file.size) }}</div>
      </div>
    </div>
    <el-empty v-if="!loading && files.length === 0" description="暂无最近访问的文件" />
  </div>
</template>

<style scoped>
.recent-page { max-width: 1200px; }
.recent-page h2 { color: #374151; font-weight: 500; margin-bottom: 16px; }
.file-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 16px; }
.file-card { background: #fff; border-radius: 8px; padding: 20px; text-align: center; box-shadow: 0 1px 3px rgba(0,0,0,.08); cursor: pointer; transition: box-shadow .2s; }
.file-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.12); }
.file-name { margin-top: 8px; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.file-size { margin-top: 4px; font-size: 12px; color: #9ca3af; }
</style>
