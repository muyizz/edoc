<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const fileId = route.params.fileId as string
const loading = ref(true)
const docTitle = ref('')
let editorInstance: any = null

onMounted(async () => {
  const token = localStorage.getItem('token') || ''
  const infoRes = await fetch(`/api/files/${fileId}`, {
    headers: { 'Authorization': `Bearer ${token}` }
  })
  const info = await infoRes.json()
  docTitle.value = info.data?.name || 'Document'

  const ext = (info.data?.ext || '').toLowerCase()
  let docType = 'word'
  if (['.xlsx','.xls'].includes(ext)) docType = 'cell'
  else if (['.pptx','.ppt'].includes(ext)) docType = 'slide'

  const config = {
    document: {
      fileType: ext.replace('.', ''),
      key: `${fileId}-${Date.now()}`,
      title: docTitle.value,
      url: `http://host.docker.internal:8090/api/office/document/${fileId}${ext}`,
    },
    documentType: docType,
    editorConfig: {
      mode: 'edit' as const,
      callbackUrl: `http://host.docker.internal:8090/api/office/callback/${fileId}`,
      lang: 'zh-CN',
      user: { id: 'admin', name: '管理员' },
    },
    height: '100%',
    width: '100%',
  }

  loading.value = false
  await nextTick()
  // Extra delay to ensure DOM is rendered
  await new Promise(r => setTimeout(r, 200))

  initEditor(config)
})

function initEditor(config: any) {
  // Destroy previous instance
  if (editorInstance) {
    try { editorInstance.destroyEditor() } catch {}
    editorInstance = null
  }

  const el = document.getElementById('editor-placeholder')
  if (!el) {
    console.error('editor-placeholder not found')
    // Retry
    setTimeout(() => initEditor(config), 500)
    return
  }
  el.innerHTML = ''

  function create() {
    try {
      // @ts-ignore
      editorInstance = new DocsAPI.DocEditor('editor-placeholder', config)
    } catch (e: any) {
      console.error('DocEditor error:', e)
    }
  }

  if (typeof (window as any).DocsAPI !== 'undefined') {
    create()
  } else {
    // Load script
    const old = document.getElementById('oo-script')
    if (old) old.remove()

    const script = document.createElement('script')
    script.id = 'oo-script'
    script.src = 'http://localhost:8088/web-apps/apps/api/documents/api.js'
    script.onload = create
    script.onerror = () => setTimeout(() => initEditor(config), 2000)
    document.head.appendChild(script)
  }
}

onBeforeUnmount(() => {
  if (editorInstance) {
    try { editorInstance.destroyEditor() } catch {}
  }
})
</script>

<template>
  <div style="height:calc(100vh - 80px);display:flex;flex-direction:column">
    <div style="padding:12px 20px;background:#fff;border-bottom:1px solid #e5e7eb">
      <h2 style="margin:0;font-size:18px">{{ docTitle }}</h2>
    </div>
    <div v-if="loading" style="flex:1;display:flex;align-items:center;justify-content:center;color:#9ca3af">
      正在加载编辑器...
    </div>
    <div v-else id="editor-placeholder" style="flex:1;min-height:400px"></div>
  </div>
</template>
