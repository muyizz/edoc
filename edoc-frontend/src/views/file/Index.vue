<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Upload, Plus, Edit, Picture, Document, Folder } from '@element-plus/icons-vue'
import CollaboratorDialog from '@/components/CollaboratorDialog.vue'

const route = useRoute()
const router = useRouter()
const files = ref<any[]>([])
const loading = ref(true)
const keyword = ref('')
const parentId = ref('')
const breadcrumb = ref<{ id: string; name: string }[]>([])

const spaceType = computed(() => route.path.startsWith('/space/team') ? 'team' : 'personal')
const deptId = computed(() => route.params.deptId as string || '')

const permVisible = ref(false)
const permFileId = ref('')
const permFileName = ref('')
const collaboratorCounts = ref<Record<string, number>>({})

async function loadCollabCounts() {
  const counts: Record<string,number> = {}
  for (const f of files.value) {
    if (f.type===1) {
      try {
        const token = localStorage.getItem('token') || ''
        const res = await fetch(`/api/files/${f.id}/collaborators`, { headers:{'Authorization':`Bearer ${token}`} })
        const json = await res.json()
        const len = Array.isArray(json.data) ? json.data.length : 0
        if (len > 1) counts[f.id] = len
      } catch { counts[f.id] = 0 }
    }
  }
  collaboratorCounts.value = counts
}

function openPerm(f: any) { permFileId.value = f.id; permFileName.value = f.name; permVisible.value = true }

// Multi-select
const selectedIds = ref<string[]>([])
function handleSelectionChange(rows: any[]) { selectedIds.value = rows.map(r => r.id) }

async function batchDelete() {
  if (selectedIds.value.length === 0) return
  try { await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 个文件？`, '批量删除', { type: 'warning' }) } catch { return }
  const token = localStorage.getItem('token') || ''
  let ok = 0
  for (const id of selectedIds.value) {
    try { await fetch(`/api/files/${id}`, { method:'DELETE', headers:{'Authorization':`Bearer ${token}`} }); ok++ } catch {}
  }
  ElMessage.success(`已删除 ${ok} 个文件`)
  selectedIds.value = []
  load()
}

async function batchDownload() {
  const token = localStorage.getItem('token') || ''
  for (const id of selectedIds.value) {
    const f = files.value.find(x => x.id === id)
    if (!f || f.type !== 1) continue
    const res = await fetch(`/api/files/${id}/download`, { headers:{'Authorization':`Bearer ${token}`} })
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href = url; a.download = f.name; a.click()
    URL.revokeObjectURL(url)
  }
}

async function load() {
  loading.value = true
  try {
    const token = localStorage.getItem('token') || ''
    const p: Record<string, string> = { size: '200', spaceType: spaceType.value }
    if (parentId.value) p.parentId = parentId.value
    if (keyword.value) p.keyword = keyword.value
    let url = spaceType.value === 'team' && deptId.value
      ? `/api/files/team/${deptId.value}?${new URLSearchParams(p)}`
      : `/api/files?${new URLSearchParams(p)}`
    const res = await fetch(url, { headers: { 'Authorization': `Bearer ${token}` } })
    const json = await res.json()
    files.value = json.data?.records || []
    loadCollabCounts()
  } catch (e) { console.error(e) } finally { loading.value = false }
}

function enterFolder(f: any) {
  breadcrumb.value.push({ id: f.id, name: f.name })
  parentId.value = f.id
  load()
}
function backTo(idx: number) {
  if (idx < 0) { breadcrumb.value = []; parentId.value = '' }
  else { breadcrumb.value = breadcrumb.value.slice(0, idx + 1); parentId.value = breadcrumb.value[idx].id }
  load()
}

async function uploadFile(opt: any) {
  const fd = new FormData()
  fd.append('file', opt.file); fd.append('spaceType', spaceType.value)
  if (parentId.value) fd.append('parentId', parentId.value)
  if (deptId.value) fd.append('deptId', deptId.value)
  const token = localStorage.getItem('token') || ''
  const res = await fetch('/api/files/upload', { method: 'POST', headers: { 'Authorization': `Bearer ${token}` }, body: fd })
  if (res.ok) { ElMessage.success('上传成功'); load() } else ElMessage.error('上传失败')
}

async function createDoc() {
  const token = localStorage.getItem('token') || ''
  const res = await fetch('/api/docs', { method: 'POST', headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' }, body: JSON.stringify({ title: '未命名文档', content: '' }) })
  const json = await res.json()
  if (json.code === 200) router.push(`/doc/editor/${json.data.id}`)
}

async function createFolder() {
  const name = prompt('文件夹名称：')
  if (!name) return
  const token = localStorage.getItem('token') || ''
  await fetch('/api/files/folder', { method: 'POST', headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' }, body: JSON.stringify({ name, parentId: parentId.value || null, spaceType: spaceType.value, deptId: deptId.value }) })
  ElMessage.success('创建成功'); load()
}

async function doDelete(f: any) {
  try { await ElMessageBox.confirm(`确定删除「${f.name}」？`, '确认删除', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }) } catch { return }
  const token = localStorage.getItem('token') || ''
  await fetch(`/api/files/${f.id}`, { method: 'DELETE', headers: { 'Authorization': `Bearer ${token}` } })
  ElMessage.success('已移入回收站')
  load()
}

async function downloadFile(f: any) {
  const token = localStorage.getItem('token') || ''
  const res = await fetch(`/api/files/${f.id}/download`, { headers: { 'Authorization': `Bearer ${token}` } })
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href = url; a.download = f.name; a.click()
  URL.revokeObjectURL(url)
}

function openFile(f: any) {
  const ext = (f.ext || '').toLowerCase()
  if (['.docx', '.xlsx', '.pptx', '.doc', '.xls', '.ppt'].includes(ext)) router.push(`/office/${f.id}`)
  else if (['.txt', '.md', '.html', '.csv', '.json'].includes(ext)) router.push(`/doc/editor?fileId=${f.id}`)
  else downloadFile(f)
}

function icon(f: any) {
  if (f.type === 2) return Folder
  if (['.jpg', '.jpeg', '.png', '.gif', '.webp'].includes(f.ext || '')) return Picture
  return Document
}
function fmtSize(s: number) {
  if (!s) return '-'
  return s > 1048576 ? (s / 1048576).toFixed(1) + 'MB' : (s / 1024).toFixed(0) + 'KB'
}

onMounted(load)
</script>

<template>
  <div style="max-width:1200px">
    <div style="display:flex;gap:12px;margin-bottom:12px;flex-wrap:wrap">
      <el-upload :http-request="uploadFile" :show-file-list="false">
        <el-button type="primary"><el-icon><Upload /></el-icon>上传文件</el-button>
      </el-upload>
      <el-button @click="createDoc"><el-icon><Edit /></el-icon>新建文档</el-button>
      <el-button @click="createFolder"><el-icon><Plus /></el-icon>新建文件夹</el-button>
      <el-button @click="router.push('/doc')" style="margin-left:auto">文档列表</el-button>
    </div>

    <!-- breadcrumb -->
    <div v-if="breadcrumb.length" style="margin-bottom:8px;display:flex;align-items:center;font-size:14px">
      <el-button link @click="backTo(-1)">根目录</el-button>
      <template v-for="(b, i) in breadcrumb" :key="b.id">
        <span style="margin:0 4px;color:#9ca3af">/</span>
        <el-button link @click="backTo(i)">{{ b.name }}</el-button>
      </template>
    </div>

    <div v-if="loading" style="text-align:center;padding:60px;color:#9ca3af">加载中...</div>

    <template v-else-if="files.length>0">
      <div v-if="selectedIds.length" style="display:flex;gap:12px;align-items:center;background:#eef2ff;padding:8px 16px;border-radius:6px;margin-bottom:12px">
        <span style="font-size:14px">已选 <b>{{ selectedIds.length }}</b> 项</span>
        <el-button size="small" @click="batchDownload">批量下载</el-button>
        <el-button size="small" type="danger" @click="batchDelete">批量删除</el-button>
        <el-button size="small" @click="selectedIds=[]">取消选择</el-button>
      </div>

    <el-table :data="files" stripe @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="40" />
      <el-table-column label="名称" min-width="300">
        <template #default="{ row }">
          <div :style="{display:'flex',alignItems:'center',cursor:row.type===2?'pointer':'pointer'}"
               @click="row.type===2 ? enterFolder(row) : openFile(row)">
            <el-icon :size="20" :color="row.type===2?'#f59e0b':'#3b82f6'"><component :is="icon(row)" /></el-icon>
            <span style="margin-left:8px;color:#3b82f6">{{ row.name }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="大小" width="100">
        <template #default="{ row }">{{ fmtSize(row.size) }}</template>
      </el-table-column>
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ row.type===2?'文件夹':(row.ext||'文件') }}</template>
      </el-table-column>
      <el-table-column label="更新时间" width="170" prop="updatedAt" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <template v-if="row.type===1">
            <el-button link type="primary" size="small" @click="downloadFile(row)">下载</el-button>
            <el-button link type="primary" size="small" @click="openPerm(row)">
              共享<span v-if="collaboratorCounts[row.id]" style="color:#9ca3af">({{collaboratorCounts[row.id]}})</span>
            </el-button>
          </template>
          <el-button link type="danger" size="small" @click="doDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </template>

    <div v-else style="text-align:center;padding:60px;color:#9ca3af">暂无文件</div>

    <CollaboratorDialog v-model="permVisible" :file-id="permFileId" :file-name="permFileName" @refresh="load" />
  </div>
</template>
