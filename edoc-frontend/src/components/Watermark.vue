<script setup lang="ts">
import { onMounted, onBeforeUnmount } from 'vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

function createWatermark() {
  const canvas = document.createElement('canvas')
  canvas.width = 300
  canvas.height = 200
  const ctx = canvas.getContext('2d')!
  ctx.font = '14px "PingFang SC"'
  ctx.fillStyle = 'rgba(0,0,0,0.06)'
  ctx.rotate(-20 * Math.PI / 180)
  const name = userStore.userInfo?.nickname || userStore.userInfo?.username || ''
  const time = new Date().toLocaleString('zh-CN')
  ctx.fillText(name, 20, 80)
  ctx.fillText(time, 20, 100)

  const div = document.createElement('div')
  div.style.cssText = `position:fixed;top:0;left:0;width:100%;height:100%;pointer-events:none;z-index:9999;
    background-image:url(${canvas.toDataURL()});background-repeat:repeat;`
  div.id = 'watermark-overlay'
  document.body.appendChild(div)
}

function removeWatermark() {
  const el = document.getElementById('watermark-overlay')
  if (el) el.remove()
}

onMounted(createWatermark)
onBeforeUnmount(removeWatermark)
</script>

<template>
  <div></div>
</template>
