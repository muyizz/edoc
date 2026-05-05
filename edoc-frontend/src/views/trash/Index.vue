<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const files = ref<any[]>([])
const loading = ref(false)

async function loadTrash() {
  loading.value = true
  try {
    const res: any = await api.get('/trash')
    files.value = res.data
  } finally { loading.value = false }
}

async function restore(file: any) {
  try {
    await api.put(`/files/${file.id}/restore`)
    ElMessage.success('已恢复')
    loadTrash()
  } catch {}
}

async function permanentDelete(file: any) {
  await ElMessageBox.confirm('彻底删除后无法恢复，确定要删除吗？', '警告', { type: 'error', confirmButtonText: '彻底删除' })
  try {
    await api.delete(`/files/${file.id}/permanent`)
    ElMessage.success('已删除')
    loadTrash()
  } catch {}
}

onMounted(loadTrash)
</script>

<template>
  <div class="trash">
    <h2>回收站</h2>
    <el-table :data="files" v-loading="loading" stripe style="margin-top:12px">
      <el-table-column label="名称" min-width="300" prop="name" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ row.type === 2 ? '文件夹' : '文件' }}</template>
      </el-table-column>
      <el-table-column label="删除时间" width="180" prop="deletedAt" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link type="primary" @click="restore(row)">恢复</el-button>
          <el-button link type="danger" @click="permanentDelete(row)">彻底删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && files.length === 0" description="回收站为空" />
  </div>
</template>

<style scoped>
.trash { max-width: 1200px; }
.trash h2 { color: #374151; font-weight: 500; }
</style>
