<template>
  <div class="auth-page">
    <div class="auth-visual">
      <div>
        <div class="brand" style="margin-bottom: 46px">
          <div class="brand-mark" style="background: rgba(255, 255, 255, 0.16); box-shadow: none">拾</div>
          <div>
            <div class="brand-title" style="color: #fff">拾光</div>
            <div class="brand-sub" style="color: rgba(255, 255, 255, 0.7)">CAMPUS LOST & FOUND</div>
          </div>
        </div>
        <h1>让每一件遗失<br />都有回家的方向</h1>
        <p>
          基于图像特征与时空信息融合的双向智能匹配，连接失主与拾得者。<br />
          发布、检索、匹配、认领、交接，一个闭环完成。
        </p>
      </div>
      <div style="font-size: 13px; color: rgba(255, 255, 255, 0.66)">
        开题演示版本 · 2026
      </div>
    </div>

    <div class="auth-form-wrap">
      <div class="auth-card">
        <h2>{{ mode === 'login' ? '欢迎回来' : '创建校园账号' }}</h2>
        <div class="sub">
          {{ mode === 'login' ? '登录后可发布信息、查看匹配与认领进度' : '使用学号完成校园身份认证，可以提升认领可信度' }}
        </div>

        <el-form v-if="mode === 'login'" :model="loginForm" label-position="top" @submit.prevent="onLogin">
          <el-form-item label="用户名 / 学号">
            <el-input v-model="loginForm.username" size="large" placeholder="如 20230001" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="请输入密码" @keyup.enter="onLogin" />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="onLogin">
            登 录
          </el-button>
        </el-form>

        <el-form v-else :model="registerForm" label-position="top" @submit.prevent="onRegister">
          <el-form-item label="用户名">
            <el-input v-model="registerForm.username" size="large" placeholder="3-50 位字母或数字" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="registerForm.password" size="large" type="password" show-password placeholder="至少 6 位" />
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="registerForm.nickname" size="large" placeholder="展示名称" />
          </el-form-item>
          <el-form-item label="学号（可选）">
            <el-input v-model="registerForm.studentNo" size="large" placeholder="用于校园身份认证" />
          </el-form-item>
          <el-form-item label="真实姓名（可选）">
            <el-input v-model="registerForm.realName" size="large" />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="onRegister">
            注册并登录
          </el-button>
        </el-form>

        <div class="auth-switch">
          <template v-if="mode === 'login'">
            还没有账号？<a @click="mode = 'register'">立即注册</a>
          </template>
          <template v-else>
            已有账号？<a @click="mode = 'login'">返回登录</a>
          </template>
        </div>

        <el-alert
          v-if="mode === 'login'"
          type="info"
          :closable="false"
          show-icon
          style="margin-top: 24px"
          title="演示账号：admin / admin123（管理员），20230001 / 123456（学生）"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '', nickname: '', studentNo: '', realName: '', college: '' })

async function onLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const data: any = await authApi.login(loginForm)
    auth.setAuth(data)
    ElMessage.success('登录成功')
    router.push((route.query.redirect as string) || '/')
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  if (!registerForm.username || !registerForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const data: any = await authApi.register(registerForm)
    auth.setAuth(data)
    ElMessage.success('注册成功，已自动登录')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>
