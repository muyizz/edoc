<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '@/api'
import { ElMessage } from 'element-plus'

const depts = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})
const isEdit = ref(false)

async function loadDepts() {
  const res: any = await api.get('/depts/tree')
  depts.value = res.data
}

function openCreate(parentId?: string) {
  isEdit.value = false
  form.value = { parentId: parentId || '', name: '', leader: '', phone: '', sort: 0 }
  dialogVisible.value = true
}

function openEdit(dept: any) {
  isEdit.value = true
  form.value = { ...dept }
  dialogVisible.value = true
}

async function handleSave() {
  try {
    if (isEdit.value) {
      await api.put(`/depts/${form.value.id}`, form.value)
    } else {
      await api.post('/depts', form.value)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadDepts()
  } catch {}
}

async function handleDelete(dept: any) {
  try {
    await api.delete(`/depts/${dept.id}`)
    ElMessage.success('已删除')
    loadDepts()
  } catch {}
}

onMounted(loadDepts)
</script>

<template>
  <div class="system-page">
    <div class="toolbar">
      <el-button type="primary" @click="openCreate()">新增部门</el-button>
    </div>
    <el-table :data="depts" v-loading="false" stripe style="margin-top:12px" row-key="id"
              default-expand-all :tree-props="{ children: 'children' }">
      <el-table-column label="部门名称" prop="name" min-width="200" />
      <el-table-column label="负责人" prop="leader" width="120" />
      <el-table-column label="电话" prop="phone" width="140" />
      <el-table-column label="排序" prop="sort" width="80" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button link type="primary" @click="openCreate(row.id)">添加子部门</el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isEdit?'编辑部门':'新增部门'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="部门名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="form.leader" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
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
