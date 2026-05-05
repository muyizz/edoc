<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps<{ modelValue: boolean; fileId: string; fileName: string }>()
const emit = defineEmits(['update:modelValue', 'refresh'])

const visible = ref(props.modelValue)
const collaborators = ref<any[]>([])
const loading = ref(false)

// User search
const searchKeyword = ref('')
const searchResults = ref<any[]>([])
const searchLoading = ref(false)
const addPermission = ref('edit')

// Share link
const shareCode = ref('')
const sharePermission = ref('view')
const shareExpire = ref(7)
const shareLoading = ref(false)

watch(() => props.modelValue, v => { visible.value = v; if (v) loadData() })
watch(visible, v => emit('update:modelValue', v))

const permOptions = [
  { value: 'edit', label: '可编辑', desc: '可查看、编辑文件内容' },
  { value: 'comment', label: '可评论', desc: '可查看、添加评论' },
  { value: 'view', label: '可查看', desc: '仅可查看文件内容' },
]

const sharePermOptions = [
  { value: 'edit', label: '可编辑' },
  { value: 'view', label: '可查看' },
  { value: 'download', label: '可下载' },
]

const permLabels: Record<string, string> = { owner: '所有者', edit: '可编辑', comment: '可评论', view: '可查看' }

async function loadData() {
  loading.value = true
  try {
    const token = localStorage.getItem('token') || ''
    const res = await fetch(`/api/files/${props.fileId}/collaborators`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const json = await res.json()
    collaborators.value = json.data || []
  } catch (e) { console.error(e) } finally { loading.value = false }
}

// User search
let searchTimer: any = null
function onSearchInput() {
  clearTimeout(searchTimer)
  if (!searchKeyword.value.trim()) { searchResults.value = []; return }
  searchTimer = setTimeout(doSearch, 300)
}

async function doSearch() {
  searchLoading.value = true
  try {
    const token = localStorage.getItem('token') || ''
    const res = await fetch(`/api/users/search?keyword=${encodeURIComponent(searchKeyword.value)}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    const json = await res.json()
    searchResults.value = (json.data || []).filter((u: any) =>
      !collaborators.value.some(c => c.userId === u.id)
    )
  } catch (e) { console.error(e) } finally { searchLoading.value = false }
}

async function addCollaborator(user: any) {
  try {
    const token = localStorage.getItem('token') || ''
    await fetch(`/api/files/${props.fileId}/collaborators`, {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: user.id, permission: addPermission.value }),
    })
    ElMessage.success(`已添加 ${user.nickname || user.username}`)
    searchKeyword.value = ''
    searchResults.value = []
    loadData()
    emit('refresh')
  } catch (e: any) { ElMessage.error('添加失败') }
}

async function updatePerm(userId: string, perm: string) {
  try {
    const token = localStorage.getItem('token') || ''
    await fetch(`/api/files/${props.fileId}/collaborators/${userId}`, {
      method: 'PUT',
      headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ permission: perm }),
    })
    loadData()
  } catch (e) { ElMessage.error('更新失败') }
}

async function removeUser(userId: string) {
  try {
    const token = localStorage.getItem('token') || ''
    await fetch(`/api/files/${props.fileId}/collaborators/${userId}`, {
      method: 'DELETE',
      headers: { 'Authorization': `Bearer ${token}` },
    })
    ElMessage.success('已移除')
    loadData()
    emit('refresh')
  } catch (e) { ElMessage.error('移除失败') }
}

async function createShare() {
  shareLoading.value = true
  try {
    const token = localStorage.getItem('token') || ''
    const res = await fetch('/api/files/share', {
      method: 'POST',
      headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ fileId: props.fileId, password: '', expireDays: shareExpire.value, permission: sharePermission.value }),
    })
    const json = await res.json()
    if (json.code === 200) {
      shareCode.value = json.data.shareCode
      ElMessage.success('链接已生成')
    }
  } catch (e) { ElMessage.error('生成失败') } finally { shareLoading.value = false }
}

function copyLink() {
  const link = `${window.location.origin}/#/share/${shareCode.value}`
  navigator.clipboard.writeText(link).then(() => ElMessage.success('已复制'))
}
</script>

<template>
  <el-dialog v-model="visible" :title="`分享「${props.fileName}」`" width="560px" destroy-on-close>
    <!-- 添加协作者 -->
    <div class="section">
      <div class="section-title">添加协作者</div>
      <div style="display:flex;gap:8px">
        <div style="flex:1;position:relative">
          <el-input v-model="searchKeyword" placeholder="搜索用户名或邮箱..." @input="onSearchInput" />
          <div v-if="searchResults.length" class="search-dropdown">
            <div v-for="u in searchResults" :key="u.id" class="search-item" @click="addCollaborator(u)">
              <span>{{ u.nickname || u.username }}</span>
              <span style="color:#9ca3af;font-size:12px">{{ u.username }}</span>
            </div>
          </div>
        </div>
        <el-select v-model="addPermission" style="width:110px">
          <el-option v-for="p in permOptions" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
      </div>
    </div>

    <!-- 协作者列表 -->
    <div class="section" style="margin-top:16px">
      <div class="section-title">协作者 ({{ collaborators.length }})</div>
      <div v-if="collaborators.length === 0" style="color:#9ca3af;font-size:13px;padding:8px 0">暂未添加协作者</div>
      <div v-for="c in collaborators" :key="c.userId" class="collab-row">
        <div class="collab-user">
          <el-avatar :size="28" icon="UserFilled" />
          <span>{{ c.userId?.substring(0, 8) || c.userName || '用户' }}</span>
        </div>
        <div class="collab-actions">
          <template v-if="c.permission === 'owner'">
            <el-tag size="small" type="warning">所有者</el-tag>
          </template>
          <template v-else>
            <el-select :model-value="c.permission" size="small" style="width:100px" @change="(v: string) => updatePerm(c.userId, v)">
              <el-option v-for="p in permOptions.filter(x => x.value !== 'owner')" :key="p.value" :label="p.label" :value="p.value" />
            </el-select>
            <el-button link type="danger" size="small" @click="removeUser(c.userId)">移除</el-button>
          </template>
        </div>
      </div>
    </div>

    <!-- 链接分享 -->
    <div class="section" style="margin-top:16px">
      <div class="section-title">链接分享</div>
      <div style="display:flex;gap:8px;align-items:center;margin-bottom:8px">
        <el-select v-model="sharePermission" size="small" style="width:100px">
          <el-option v-for="p in sharePermOptions" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
        <el-input-number v-model="shareExpire" :min="1" :max="365" size="small" style="width:140px" />
        <span style="font-size:13px;color:#9ca3af">天后过期</span>
        <el-button size="small" type="primary" @click="createShare" :loading="shareLoading">生成链接</el-button>
      </div>
      <div v-if="shareCode" style="display:flex;gap:8px;align-items:center;background:#f0f9ff;padding:8px;border-radius:4px">
        <code style="flex:1;font-size:12px">{{ window.location.origin }}/#/share/{{ shareCode }}</code>
        <el-button size="small" @click="copyLink">复制</el-button>
      </div>
    </div>

    <!-- 权限说明 -->
    <div class="section" style="margin-top:16px;background:#f9fafb;padding:12px;border-radius:6px">
      <div class="section-title" style="margin-bottom:4px">权限说明</div>
      <div v-for="p in permOptions" :key="p.value" style="font-size:12px;color:#6b7280;margin:2px 0">
        · <b>{{ p.label }}</b> — {{ p.desc }}
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.section-title { font-size:14px; font-weight:500; margin-bottom:8px; color:#374151 }
.search-dropdown { position:absolute; top:100%; left:0; right:0; background:#fff; border:1px solid #e5e7eb; border-radius:4px; max-height:200px; overflow:auto; z-index:10; box-shadow:0 4px 12px rgba(0,0,0,.1) }
.search-item { padding:8px 12px; cursor:pointer; display:flex; justify-content:space-between; align-items:center; font-size:13px }
.search-item:hover { background:#f3f4f6 }
.collab-row { display:flex; justify-content:space-between; align-items:center; padding:8px 0; border-bottom:1px solid #f3f4f6 }
.collab-user { display:flex; align-items:center; gap:8px; font-size:13px }
.collab-actions { display:flex; align-items:center; gap:8px }
</style>
