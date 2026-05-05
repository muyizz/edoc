<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessageBox } from 'element-plus'
import { Monitor, Folder, Document, Setting, Delete, SwitchButton, Clock, Share } from '@element-plus/icons-vue'
import Watermark from '@/components/Watermark.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const iconMap: Record<string, any> = {
  'Monitor': Monitor, 'Folder': Folder, 'Document': Document,
  'Setting': Setting, 'Delete': Delete, 'Clock': Clock, 'Share': Share,
}

function getIcon(iconName: string) {
  return iconMap[iconName] || Folder
}

function buildMenuTree(allMenus: any[]): any[] {
  // Filter only menu type and enabled
  const menus = allMenus
    .filter((m: any) => m.type === 'menu' && m.status === 1)
    .sort((a: any, b: any) => (a.sort || 0) - (b.sort || 0))

  // Find roots and build tree recursively
  function buildNode(parent: any): any {
    const children = menus.filter((m: any) => m.parentId === parent.id)
    return {
      index: parent.path || parent.id,
      title: parent.name,
      icon: parent.icon,
      children: children.length > 0 ? children.map(buildNode) : undefined,
    }
  }

  return menus.filter((m: any) => !m.parentId).map(buildNode)
}

const menuItems = computed(() => {
  return buildMenuTree(userStore.menus)
})

function handleMenuClick(path: string) {
  router.push(path)
}

async function handleLogout() {
  await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
  userStore.logout()
  router.push('/login')
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <span class="logo-text">eDoc</span>
        <span class="logo-sub">企业文件管理</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        background-color="#1f2937"
        text-color="#c9cdd4"
        active-text-color="#fff"
        @select="handleMenuClick"
      >
        <template v-for="item in menuItems" :key="item.index">
          <el-sub-menu v-if="item.children && item.children.length > 0" :index="item.index">
            <template #title>
              <el-icon><component :is="getIcon(item.icon)" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item v-for="child in item.children" :key="child.index" :index="child.index">
              {{ child.title }}
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.index">
            <el-icon><component :is="getIcon(item.icon)" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="route.meta.title">{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <span class="user-info">
              <el-avatar :size="32" icon="UserFilled" />
              <span class="username">{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <Watermark />
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside { background: #1f2937; overflow-y: auto; }
.logo { padding: 20px; text-align: center; border-bottom: 1px solid #374151; }
.logo-text { color: #fff; font-size: 24px; font-weight: bold; display: block; }
.logo-sub { color: #9ca3af; font-size: 12px; }
.header { background: #fff; border-bottom: 1px solid #e5e7eb; display: flex; align-items: center; justify-content: space-between; }
.header-left { display: flex; align-items: center; }
.header-right { display: flex; align-items: center; }
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.username { font-size: 14px; }
.main { background: #f3f4f6; padding: 20px; }
</style>
