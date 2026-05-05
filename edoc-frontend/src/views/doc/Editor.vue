<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import api from '@/api'
import { ElMessage } from 'element-plus'
import { useEditor, EditorContent } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import Placeholder from '@tiptap/extension-placeholder'

const route = useRoute()
const docId = route.params.docId as string
const title = ref('')
const docVersion = ref(1)
const activeUsers = ref<{ userId: string; userName: string }[]>([])
let socket: WebSocket | null = null
let reconnecting = false

const editor = useEditor({
  extensions: [
    StarterKit,
    Placeholder.configure({ placeholder: '开始编辑文档...' }),
  ],
  content: '',
  editable: true,
  onUpdate() {
    if (socket && socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({ type: 'cursor', data: { cursorPosition: 0 } }))
    }
  },
})

async function loadDoc() {
  try {
    const res: any = await api.get(`/docs/${docId}`)
    title.value = res.data.title
    docVersion.value = res.data.version
    editor.value?.commands.setContent(res.data.content || '')
  } catch {
    ElMessage.error('加载文档失败')
  }
}

function connectWS() {
  const token = localStorage.getItem('token')
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const wsUrl = `${protocol}//${window.location.host}/ws/doc/${docId}?token=${token}`
  socket = new WebSocket(wsUrl)

  socket.onmessage = (event) => {
    const msg = JSON.parse(event.data)
    if (msg.type === 'init') {
      if (!editor.value?.getText()) {
        editor.value?.commands.setContent(msg.data.content || '')
      }
      docVersion.value = msg.data.version
    } else if (msg.type === 'users') {
      activeUsers.value = msg.data
    }
  }

  socket.onclose = () => {
    if (!reconnecting) {
      setTimeout(() => {
        reconnecting = true
        connectWS()
        reconnecting = false
      }, 3000)
    }
  }
}

let saveTimer: any = null

onMounted(() => {
  loadDoc()
  connectWS()
  saveTimer = setInterval(async () => {
    if (editor.value) {
      try {
        const content = editor.value.getHTML()
        await api.put(`/docs/${docId}`, { title: title.value })
        await api.put(`/docs/${docId}/content`, { content })
      } catch {}
    }
  }, 5000)
})

onBeforeUnmount(() => {
  socket?.close()
  clearInterval(saveTimer)
})

watch(() => title.value, (newTitle) => {
  document.title = newTitle + ' - eDoc'
})
</script>

<template>
  <div class="editor-page">
    <div class="editor-header">
      <input v-model="title" class="doc-title" placeholder="未命名文档" />
      <div class="editor-info">
        <span class="version">版本 {{ docVersion }}</span>
        <span v-if="activeUsers.length" class="active-users">
          在线：{{ activeUsers.map(u => u.userName).join('、') }}
        </span>
      </div>
    </div>
    <div class="editor-body">
      <div v-if="editor" class="tiptap-toolbar">
        <button @click="editor.chain().focus().toggleBold().run()" :class="{ active: editor.isActive('bold') }"><b>B</b></button>
        <button @click="editor.chain().focus().toggleItalic().run()" :class="{ active: editor.isActive('italic') }"><i>I</i></button>
        <button @click="editor.chain().focus().toggleStrike().run()" :class="{ active: editor.isActive('strike') }"><s>S</s></button>
        <button @click="editor.chain().focus().toggleHeading({ level: 1 }).run()" :class="{ active: editor.isActive('heading', { level: 1 }) }">H1</button>
        <button @click="editor.chain().focus().toggleHeading({ level: 2 }).run()" :class="{ active: editor.isActive('heading', { level: 2 }) }">H2</button>
        <button @click="editor.chain().focus().toggleBulletList().run()" :class="{ active: editor.isActive('bulletList') }">列表</button>
        <button @click="editor.chain().focus().toggleBlockquote().run()" :class="{ active: editor.isActive('blockquote') }">引用</button>
        <button @click="editor.chain().focus().toggleCodeBlock().run()" :class="{ active: editor.isActive('codeBlock') }">代码</button>
      </div>
      <editor-content :editor="editor" class="editor-content" />
    </div>
  </div>
</template>

<style scoped>
.editor-page { max-width: 900px; margin: 0 auto; }
.editor-header { margin-bottom: 16px; }
.doc-title {
  width: 100%; font-size: 28px; font-weight: bold; border: none;
  outline: none; padding: 8px 0; border-bottom: 2px solid #e5e7eb;
}
.editor-info { margin-top: 8px; font-size: 13px; color: #9ca3af; display: flex; gap: 16px; }
.active-users { color: #3b82f6; }
.editor-body { background: #fff; border-radius: 8px; box-shadow: 0 1px 3px rgba(0,0,0,.08); }
.tiptap-toolbar {
  border-bottom: 1px solid #e5e7eb; padding: 8px 16px;
  display: flex; gap: 4px; flex-wrap: wrap;
}
.tiptap-toolbar button {
  width: 32px; height: 32px; border: 1px solid #d1d5db; background: #fff;
  border-radius: 4px; cursor: pointer; font-size: 14px;
}
.tiptap-toolbar button.active { background: #e5e7eb; border-color: #9ca3af; }
.editor-content {
  padding: 24px; min-height: 500px;
}
.editor-content :focus { outline: none; }
.editor-content :deep(h1) { font-size: 24px; margin: 12px 0; }
.editor-content :deep(h2) { font-size: 20px; margin: 10px 0; }
.editor-content :deep(p) { line-height: 1.8; margin: 8px 0; }
.editor-content :deep(blockquote) {
  border-left: 3px solid #d1d5db; padding-left: 16px; margin: 8px 0; color: #6b7280;
}
.editor-content :deep(pre) { background: #1f2937; color: #e5e7eb; padding: 12px; border-radius: 6px; }
</style>
