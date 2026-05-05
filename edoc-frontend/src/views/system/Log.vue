<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'

const logs = ref<any[]>([])
const loading = ref(false)
const total = ref(0)
const page = ref(1)

async function loadLogs() {
  loading.value = true
  try {
    const res: any = await api.get('/logs', { params: { page: page.value } })
    logs.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

onMounted(loadLogs)
</script>

<template>
  <div class="system-page">
    <h2>操作日志</h2>
    <el-table :data="logs" v-loading="loading" stripe style="margin-top:12px">
      <el-table-column label="操作人" prop="username" width="120" />
      <el-table-column label="模块" prop="module" width="100" />
      <el-table-column label="操作" prop="action" min-width="200" />
      <el-table-column label="结果" width="80">
        <template #default="{ row }"><el-tag :type="row.result===1?'success':'danger'" size="small">{{ row.result===1?'成功':'失败' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="IP" prop="ip" width="150" />
      <el-table-column label="操作时间" prop="createdAt" width="180" />
    </el-table>
    <el-pagination v-model:current-page="page" :total="total" :page-size="15" style="margin-top:16px" @current-change="loadLogs" />
  </div>
</template>

<style scoped>
.system-page { max-width: 1200px; }
.system-page h2 { color: #374151; font-weight: 500; }
</style>
