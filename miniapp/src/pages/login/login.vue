<template>
  <view class="page">
    <view class="hero">
      <view class="brand">拾光</view>
      <view class="sub">校园失物招领 · 移动端</view>
    </view>

    <view class="form">
      <view class="field">
        <view class="label">用户名 / 学号</view>
        <input v-model="username" class="input" placeholder="如 20230001" />
      </view>
      <view class="field">
        <view class="label">密码</view>
        <input v-model="password" class="input" password placeholder="请输入密码" />
      </view>
      <button class="submit" :loading="loading" @click="login">登 录</button>
      <view class="hint">演示账号：20230001 / 123456</view>
      <view class="hint">管理员：admin / admin123</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { authApi } from '../../utils/request'

const username = ref('')
const password = ref('')
const loading = ref(false)

async function login() {
  if (!username.value || !password.value) {
    uni.showToast({ title: '请输入用户名和密码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const data = await authApi.login({ username: username.value, password: password.value })
    uni.setStorageSync('token', data.token)
    uni.setStorageSync('user', data.user)
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 500)
  } finally {
    loading.value = false
  }
}
</script>

<style>
.page {
  padding: 40rpx 36rpx;
}
.hero {
  padding: 60rpx 0 40rpx;
  text-align: center;
}
.brand {
  font-size: 64rpx;
  font-weight: 800;
  color: #2563eb;
  letter-spacing: 6rpx;
}
.sub {
  font-size: 24rpx;
  color: #9ca3af;
  margin-top: 10rpx;
}
.form {
  background: #fff;
  border-radius: 28rpx;
  padding: 36rpx 30rpx;
}
.field {
  margin-bottom: 26rpx;
}
.label {
  font-size: 25rpx;
  color: #374151;
  font-weight: 600;
  margin-bottom: 10rpx;
}
.input {
  height: 80rpx;
  background: #f8fafc;
  border-radius: 16rpx;
  padding: 0 22rpx;
  font-size: 26rpx;
}
.submit {
  background: #2563eb;
  color: #fff;
  border-radius: 999rpx;
  font-size: 28rpx;
  padding: 8rpx 0;
  margin-top: 10rpx;
}
.hint {
  text-align: center;
  font-size: 21rpx;
  color: #9ca3af;
  margin-top: 14rpx;
}
</style>
