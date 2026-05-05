<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const roles = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const form = ref<any>({})
const isEdit = ref(false)
const menuVisible = ref(false)
const menus = ref<any[]>([])
const checkedMenuIds = ref<string[]>([])
const currentRoleId = ref('')

async function loadRoles() {
  loading.value = true
  try {
    const res: any = await api.get('/roles')
    roles.value = res.data
  } finally { loading.value = false }
}

async function openEdit(role?: any) {
  if (role) {
    isEdit.value = true
    form.value = { ...role }
  } else {
    isEdit.value = false
    form.value = { name: '', code: '', description: '' }
  }
  dialogVisible.value = true
}

async function handleSave() {
  try {
    if (isEdit.value) {
      await api.put(`/roles/${form.value.id}`, form.value)
    } else {
      await api.post('/roles', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadRoles()
  } catch {}
}

async function openMenuAssign(role: any) {
  currentRoleId.value = role.id
  try {
    const [menuRes, roleRes]: any[] = await Promise.all([
      api.get('/menus/tree'),
      api.get(`/roles/${role.id}`),
    ])
    menus.value = menuRes.data
    checkedMenuIds.value = roleRes.data.menuIds || []
    menuVisible.value = true
  } catch {}
}

async function handleAssignMenus() {
  try {
    await api.put(`/roles/${currentRoleId.value}/menus`, { menuIds: checkedMenuIds.value })
    ElMessage.success('权限分配成功')
    menuVisible.value = false
  } catch {}
}

async function handleDelete(role: any) {
  await ElMessageBox.confirm('确定删除此角色？', '确认', { type: 'warning' })
  try {
    await api.delete(`/roles/${role.id}`)
    ElMessage.success('已删除')
    loadRoles()
  } catch {}
}

onMounted(loadRoles)
</script>

<template>
  <div class="system-page">
    <div class="toolbar">
      <el-button type="primary" @click="openEdit()">新增角色</el-button>
    </div>
    <el-table :data="roles" v-loading="loading" stripe style="margin-top:12px">
      <el-table-column label="角色名称" prop="name" width="160" />
      <el-table-column label="角色编码" prop="code" width="160" />
      <el-table-column label="描述" prop="description" />
      <el-table-column label="操作" width="280">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="openMenuAssign(row)">分配权限</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isEdit?'编辑角色':'新增角色'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="角色名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="角色编码"><el-input v-model="form.code" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="menuVisible" title="分配菜单权限" width="500px">
      <el-tree :data="menus" show-checkbox node-key="id" v-model:default-checked-keys="checkedMenuIds"
               default-expand-all :props="{ label: 'name', children: 'children' }" />
      <template #footer>
        <el-button @click="menuVisible=false">取消</el-button>
        <el-button type="primary" @click="handleAssignMenus">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.system-page { max-width: 1200px; }
.toolbar { display: flex; align-items: center; gap: 12px; }
</style>
