<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const users = ref<any[]>([])
const loading = ref(false)
const keyword = ref('')
const total = ref(0)
const page = ref(1)
const dialogVisible = ref(false)
const form = ref<any>({})
const isEdit = ref(false)

async function loadUsers() {
  loading.value = true
  try {
    const res: any = await api.get('/users', { params: { page: page.value, keyword: keyword.value } })
    users.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

function openCreate() {
  isEdit.value = false
  form.value = { username: '', nickname: '', password: '', email: '', phone: '', status: 1 }
  dialogVisible.value = true
}

function openEdit(user: any) {
  isEdit.value = true
  form.value = { ...user, password: '' }
  dialogVisible.value = true
}

async function handleSave() {
  try {
    if (isEdit.value) {
      await api.put(`/users/${form.value.id}`, form.value)
    } else {
      await api.post('/users', form.value)
    }
    ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
    dialogVisible.value = false
    loadUsers()
  } catch {}
}

async function handleDelete(user: any) {
  await ElMessageBox.confirm('确定禁用此用户？', '确认', { type: 'warning' })
  try {
    await api.delete(`/users/${user.id}`)
    ElMessage.success('已禁用')
    loadUsers()
  } catch {}
}

onMounted(loadUsers)
</script>

<template>
  <div class="system-page">
    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增用户</el-button>
      <el-input v-model="keyword" placeholder="搜索用户" style="width:240px;margin-left:auto" @change="loadUsers" />
    </div>
    <el-table :data="users" v-loading="loading" stripe style="margin-top:12px">
      <el-table-column label="用户名" prop="username" width="140" />
      <el-table-column label="昵称" prop="nickname" width="140" />
      <el-table-column label="邮箱" prop="email" width="200" />
      <el-table-column label="手机" prop="phone" width="140" />
      <el-table-column label="状态" width="80">
        <template #default="{ row }"><el-tag :type="row.status===1?'success':'danger'" size="small">{{ row.status===1?'正常':'禁用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row)">禁用</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page" :total="total" :page-size="10" style="margin-top:16px" @current-change="loadUsers" />

    <el-dialog v-model="dialogVisible" :title="isEdit?'编辑用户':'新增用户'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名" required><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
        <el-form-item label="密码" :required="!isEdit"><el-input v-model="form.password" type="password" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.system-page { max-width: 1200px; }
.toolbar { display: flex; align-items: center; gap: 12px; }
</style>
