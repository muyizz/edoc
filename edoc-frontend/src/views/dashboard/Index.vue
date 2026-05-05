<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const fileCount = ref(0)
const docCount = ref(0)

onMounted(async () => {
  try {
    const files: any = await api.get('/files', { params: { page: 1, size: 1 } })
    fileCount.value = files.data.total
  } catch {}
  try {
    const docs: any = await api.get('/docs', { params: { page: 1, size: 1 } })
    docCount.value = docs.data.total
  } catch {}
})
</script>

<template>
  <div class="dashboard">
    <h2>欢迎回来，{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</h2>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="文件数量" :value="fileCount" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="文档数量" :value="docCount" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="用户身份" :value="userStore.userInfo?.isAdmin ? '管理员' : '普通用户'">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-statistic>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.dashboard { max-width: 1200px; }
.dashboard h2 { color: #374151; font-weight: 500; }
</style>
