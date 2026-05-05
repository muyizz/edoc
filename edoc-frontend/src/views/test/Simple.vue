<script setup lang="ts">
import { ref, onMounted } from 'vue'

const rawJson = ref('')
const count = ref(0)
const names = ref<string[]>([])

onMounted(async () => {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/files?spaceType=personal&size=50', {
    headers: { 'Authorization': `Bearer ${token}` },
  })
  const json = await res.json()
  rawJson.value = JSON.stringify(json, null, 2)
  count.value = json.data?.records?.length || 0
  names.value = json.data?.records?.map((f: any) => f.name) || []
})
</script>

<template>
  <div style="padding:20px">
    <h2>调试：文件列表</h2>
    <p>文件数量: {{ count }}</p>
    <ul>
      <li v-for="(name, i) in names" :key="i">{{ name }}</li>
    </ul>
    <pre style="background:#eee;padding:12px;max-height:400px;overflow:auto">{{ rawJson }}</pre>
  </div>
</template>
