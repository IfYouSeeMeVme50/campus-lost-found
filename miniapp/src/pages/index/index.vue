<template>
  <view class="page">
    <view class="hero">
      <view class="hero-title">让每一件遗失，都有回家的方向</view>
      <view class="hero-sub">图像特征与时空信息融合 · 双向智能匹配</view>
      <view class="hero-actions">
        <button class="btn light" @click="goPublish('lost')">发布失物</button>
        <button class="btn ghost" @click="goPublish('found')">登记拾得</button>
      </view>
    </view>

    <view class="stats">
      <view class="stat">
        <text class="num">{{ overview.lostItems || 0 }}</text>
        <text class="label">失物记录</text>
      </view>
      <view class="stat">
        <text class="num">{{ overview.foundItems || 0 }}</text>
        <text class="label">拾得记录</text>
      </view>
      <view class="stat">
        <text class="num">{{ overview.matches || 0 }}</text>
        <text class="label">智能匹配</text>
      </view>
      <view class="stat">
        <text class="num">{{ overview.successRate || 0 }}%</text>
        <text class="label">交接率</text>
      </view>
    </view>

    <view class="entries">
      <view class="entry" @click="goList('lost')">
        <view class="entry-icon blue">失</view>
        <view class="entry-body">
          <view class="entry-title">失物招领</view>
          <view class="entry-sub">查看丢失物品与疑似拾得物</view>
        </view>
        <text class="arrow">›</text>
      </view>
      <view class="entry" @click="goList('found')">
        <view class="entry-icon teal">拾</view>
        <view class="entry-body">
          <view class="entry-title">拾物登记</view>
          <view class="entry-sub">查看拾得物品与疑似失主</view>
        </view>
        <text class="arrow">›</text>
      </view>
      <view class="entry" @click="goAuthPage('/pages/claims/claims')">
        <view class="entry-icon blue">领</view>
        <view class="entry-body">
          <view class="entry-title">我的认领</view>
          <view class="entry-sub">查看申请、审核与交接预约</view>
        </view>
        <text class="arrow">›</text>
      </view>
      <view class="entry" @click="goAuthPage('/pages/messages/messages')">
        <view class="entry-icon teal">信</view>
        <view class="entry-body">
          <view class="entry-title">消息中心</view>
          <view class="entry-sub">站内私信与系统通知</view>
        </view>
        <text class="arrow">›</text>
      </view>
      <view class="entry" @click="goProgress">
        <view class="entry-icon amber">进</view>
        <view class="entry-body">
          <view class="entry-title">开发进度看板</view>
          <view class="entry-sub">14 个功能模块完成度</view>
        </view>
        <text class="arrow">›</text>
      </view>
    </view>

    <view class="section-title">
      <text>最新失物</text>
      <text class="more" @click="goList('lost')">全部 ›</text>
    </view>
    <view v-for="item in recentLost" :key="item.id" class="card" @click="goDetail('lost', item.id)">
      <view class="thumb">失</view>
      <view class="card-body">
        <view class="card-title">{{ item.title }}</view>
        <view class="card-sub">{{ formatTime(item.lostTime) }} · {{ item.status }}</view>
      </view>
    </view>

    <view class="section-title">
      <text>最新拾得</text>
      <text class="more" @click="goList('found')">全部 ›</text>
    </view>
    <view v-for="item in recentFound" :key="item.id" class="card" @click="goDetail('found', item.id)">
      <view class="thumb teal">拾</view>
      <view class="card-body">
        <view class="card-title">{{ item.title }}</view>
        <view class="card-sub">{{ formatTime(item.foundTime) }} · {{ item.status }}</view>
      </view>
    </view>

    <view class="footer">拾光 · 校园失物招领系统 · 2026</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { itemApi, statApi } from '../../utils/request'

const overview = ref({})
const recentLost = ref([])
const recentFound = ref([])

function formatTime(value) {
  if (!value) return '未填写'
  return String(value).replace('T', ' ').slice(0, 16)
}

function goList(type) {
  uni.navigateTo({ url: `/pages/list/list?type=${type}` })
}

function goDetail(type, id) {
  uni.navigateTo({ url: `/pages/detail/detail?type=${type}&id=${id}` })
}

function goPublish(type) {
  uni.navigateTo({ url: `/pages/publish/publish?type=${type}` })
}

function goProgress() {
  uni.navigateTo({ url: '/pages/progress/progress' })
}

function goAuthPage(url) {
  if (!uni.getStorageSync('token')) {
    uni.navigateTo({ url: '/pages/login/login' })
    return
  }
  uni.navigateTo({ url })
}

async function load() {
  try {
    overview.value = await statApi.overview()
    const lost = await itemApi.page('lost', { page: 1, size: 3 })
    const found = await itemApi.page('found', { page: 1, size: 3 })
    recentLost.value = lost.records || []
    recentFound.value = found.records || []
  } catch (e) {
    console.log('load failed', e)
  }
}

onShow(load)
</script>

<style>
.page {
  padding: 24rpx 24rpx 60rpx;
}
.hero {
  background: linear-gradient(135deg, #1d4ed8, #2563eb 55%, #0f766e);
  border-radius: 32rpx;
  padding: 48rpx 36rpx;
  color: #fff;
}
.hero-title {
  font-size: 44rpx;
  font-weight: 800;
  line-height: 1.35;
}
.hero-sub {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.8);
}
.hero-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 30rpx;
}
.btn {
  flex: 1;
  border-radius: 999rpx;
  font-size: 26rpx;
  padding: 2rpx 0;
  line-height: 2.4;
}
.btn.light {
  background: #fff;
  color: #1d4ed8;
  font-weight: 700;
}
.btn.ghost {
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  border: 1rpx solid rgba(255, 255, 255, 0.4);
}
.stats {
  display: flex;
  background: #fff;
  border-radius: 28rpx;
  margin-top: -24rpx;
  position: relative;
  padding: 26rpx 0;
  box-shadow: 0 16rpx 40rpx rgba(23, 32, 51, 0.08);
}
.stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}
.num {
  font-size: 36rpx;
  font-weight: 800;
  color: #172033;
}
.label {
  font-size: 22rpx;
  color: #6b7280;
}
.entries {
  margin-top: 28rpx;
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}
.entry {
  display: flex;
  align-items: center;
  gap: 20rpx;
  background: #fff;
  border-radius: 24rpx;
  padding: 26rpx 24rpx;
  box-shadow: 0 10rpx 26rpx rgba(23, 32, 51, 0.05);
}
.entry-icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 800;
  background: #dbeafe;
  color: #2563eb;
  flex-shrink: 0;
}
.entry-icon.teal {
  background: #ccfbf1;
  color: #0f766e;
}
.entry-icon.amber {
  background: #fef3c7;
  color: #b45309;
}
.entry-body {
  flex: 1;
}
.entry-title {
  font-size: 28rpx;
  font-weight: 700;
}
.entry-sub {
  font-size: 22rpx;
  color: #9ca3af;
  margin-top: 4rpx;
}
.arrow {
  color: #cbd5e1;
  font-size: 40rpx;
}
.section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 36rpx 4rpx 18rpx;
  font-size: 30rpx;
  font-weight: 700;
}
.more {
  font-size: 22rpx;
  color: #2563eb;
  font-weight: 500;
}
.card {
  display: flex;
  gap: 20rpx;
  background: #fff;
  border-radius: 22rpx;
  padding: 22rpx;
  margin-bottom: 16rpx;
}
.thumb {
  width: 88rpx;
  height: 88rpx;
  border-radius: 18rpx;
  background: #dbeafe;
  color: #2563eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 800;
  flex-shrink: 0;
}
.thumb.teal {
  background: #ccfbf1;
  color: #0f766e;
}
.card-body {
  flex: 1;
  min-width: 0;
}
.card-title {
  font-size: 28rpx;
  font-weight: 600;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.card-sub {
  font-size: 22rpx;
  color: #9ca3af;
  margin-top: 8rpx;
}
.footer {
  text-align: center;
  color: #9ca3af;
  font-size: 22rpx;
  margin-top: 40rpx;
}
</style>
