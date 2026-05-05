<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const router = useRouter()
const docs = ref<any[]>([])
const loading = ref(false)

async function loadDocs() {
  loading.value = true
  try {
    const res: any = await api.get('/docs', { params: { size: 50 } })
    docs.value = res.data.records
  } finally {
    loading.value = false
  }
}

async function createDoc() {
  try {
    const res: any = await api.post('/docs', { title: '未命名文档' })
    router.push(`/doc/editor/${res.data.id}`)
  } catch {}
}

async function deleteDoc(doc: any) {
  await ElMessageBox.confirm('确定删除此文档？', '确认', { type: 'warning' })
  try {
    await api.delete(`/docs/${doc.id}`)
    ElMessage.success('已删除')
    loadDocs()
  } catch {}
}

onMounted(loadDocs)
</script>

<template>
  <div class="doc-list">
    <div class="toolbar">
      <el-button type="primary" @click="createDoc"><el-icon><Plus /></el-icon> 新建文档</el-button>
    </div>

    <el-table :data="docs" v-loading="loading" stripe style="margin-top:12px">
      <el-table-column label="文档标题" min-width="300">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/doc/editor/${row.id}`)">{{ row.title }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="版本" width="80" prop="version" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 2 ? 'success' : ''" size="small">{{ row.status === 2 ? '已发布' : '草稿' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="180" prop="updatedAt" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/doc/editor/${row.id}`)">编辑</el-button>
          <el-button link type="warning" @click="deleteDoc(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.doc-list { max-width: 1200px; }
.toolbar { display: flex; gap: 12px; }
</style>
