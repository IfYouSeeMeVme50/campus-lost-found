<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="header-inner">
        <router-link to="/" class="brand">
          <div class="brand-mark">拾</div>
          <div>
            <div class="brand-title">拾光</div>
            <div class="brand-sub">CAMPUS LOST & FOUND</div>
          </div>
        </router-link>

        <nav class="nav">
          <router-link to="/">首页</router-link>
          <router-link to="/lost">失物招领</router-link>
          <router-link to="/found">拾物登记</router-link>
          <router-link to="/publish">发布信息</router-link>
          <router-link to="/progress">进度看板</router-link>
        </nav>

        <div class="header-right">
          <template v-if="auth.isLogin">
            <el-badge :value="unread" :hidden="unread === 0" :max="99">
              <el-button circle text @click="router.push('/messages')">
                <el-icon :size="18"><Bell /></el-icon>
              </el-button>
            </el-badge>
            <el-dropdown @command="onCommand">
              <span class="user-chip">
                {{ auth.user?.nickname || auth.user?.username }}
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="my">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="auth.isAdmin" command="admin">管理后台</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <el-button v-else type="primary" round @click="router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </header>

    <main class="app-main">
      <router-view />
    </main>

    <footer class="app-footer">
      拾光 · 校园失物招领系统 · 本科毕业设计（2026） · 图像特征与时空信息融合匹配
    </footer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { notificationApi } from '../api'

const auth = useAuthStore()
const router = useRouter()
const unread = ref(0)
let timer: any = null

async function loadUnread() {
  if (!auth.isLogin) return
  try {
    unread.value = (await notificationApi.unreadCount()) as unknown as number
  } catch {
    // ignore polling errors
  }
}

function onCommand(command: string) {
  if (command === 'logout') {
    auth.logout()
    router.push('/login')
    return
  }
  router.push('/' + command)
}

onMounted(() => {
  loadUnread()
  timer = setInterval(loadUnread, 60000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>
