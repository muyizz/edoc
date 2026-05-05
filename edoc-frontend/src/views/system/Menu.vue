<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage } from 'element-plus'

const menus = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})
const isEdit = ref(false)

async function loadMenus() {
  const res: any = await api.get('/menus/tree')
  menus.value = res.data
}

function openCreate(parentId?: string) {
  isEdit.value = false
  form.value = { parentId: parentId || '', name: '', type: 'menu', path: '', component: '', icon: '', permissionCode: '', sort: 0 }
  dialogVisible.value = true
}

function openEdit(menu: any) {
  isEdit.value = true
  form.value = { ...menu }
  dialogVisible.value = true
}

async function handleSave() {
  try {
    if (isEdit.value) {
      await api.put(`/menus/${form.value.id}`, form.value)
    } else {
      await api.post('/menus', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadMenus()
  } catch {}
}

async function handleDelete(menu: any) {
  try {
    await api.delete(`/menus/${menu.id}`)
    ElMessage.success('已删除')
    loadMenus()
  } catch {}
}

onMounted(loadMenus)
</script>

<template>
  <div class="system-page">
    <div class="toolbar">
      <el-button type="primary" @click="openCreate()">新增菜单</el-button>
    </div>
    <el-table :data="menus" stripe style="margin-top:12px" row-key="id"
              default-expand-all :tree-props="{ children: 'children' }">
      <el-table-column label="菜单名称" prop="name" min-width="200" />
      <el-table-column label="类型" width="80">
        <template #default="{ row }"><el-tag :type="row.type==='menu'?'':'info'" size="small">{{ row.type==='menu'?'菜单':'按钮' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="路由" prop="path" width="180" />
      <el-table-column label="组件" prop="component" width="220" />
      <el-table-column label="权限码" prop="permissionCode" width="160" />
      <el-table-column label="排序" prop="sort" width="70" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link type="primary" @click="openCreate(row.id)">添加子项</el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isEdit?'编辑菜单':'新增菜单'" width="550px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio value="menu">菜单</el-radio>
            <el-radio value="button">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="路由" v-if="form.type==='menu'"><el-input v-model="form.path" /></el-form-item>
        <el-form-item label="组件" v-if="form.type==='menu'"><el-input v-model="form.component" /></el-form-item>
        <el-form-item label="图标"><el-input v-model="form.icon" /></el-form-item>
        <el-form-item label="权限码"><el-input v-model="form.permissionCode" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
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
