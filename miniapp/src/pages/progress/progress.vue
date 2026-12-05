<template>
  <view class="page">
    <view class="hero">
      <view class="overall">{{ overall }}%</view>
      <view class="overall-label">总体完成度</view>
      <view class="target">开题目标 {{ target }}% · 截止 {{ deadline }}</view>
    </view>

    <view class="section-title">阶段进度</view>
    <view class="card">
      <view v-for="p in phases" :key="p.id" class="row">
        <view class="row-head">
          <text>{{ p.name }}</text>
          <text class="percent">{{ p.percent }}%</text>
        </view>
        <view class="bar"><view class="bar-inner" :style="{ width: p.percent + '%' }"></view></view>
      </view>
    </view>

    <view class="section-title">功能模块</view>
    <view class="card">
      <view v-for="m in modules" :key="m.id" class="row">
        <view class="row-head">
          <text class="module-name">{{ m.id }} {{ m.name }}</text>
          <text class="percent">{{ m.percent }}%</text>
        </view>
        <view class="bar"><view class="bar-inner" :style="{ width: m.percent + '%' }"></view></view>
        <view class="note">权重 {{ m.weight }}% · {{ m.status }}</view>
      </view>
    </view>

    <view class="tips">
      数据与 Web 端 /progress 同步，完整看板（趋势图、里程碑、更新记录）请在 Web 端查看。
      每轮开发结束由 AI 更新并推送 GitHub。
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'

const overall = ref(60)
const target = ref(70)
const deadline = ref('2026-12-26')
const phases = ref([
  { id: 'P0', name: '需求与方案设计', percent: 85 },
  { id: 'P1', name: '后端核心框架', percent: 72 },
  { id: 'P2', name: 'Web 前端', percent: 58 },
  { id: 'P3', name: '小程序 / H5', percent: 25 },
  { id: 'P4', name: '匹配算法', percent: 58 },
  { id: 'P5', name: '部署与协作', percent: 65 },
  { id: 'P6', name: '测试与文档', percent: 40 }
])
const modules = ref([
  { id: 'M01', name: '身份核验与权限', weight: 8, percent: 75, status: '进行中' },
  { id: 'M02', name: '失物信息发布', weight: 8, percent: 85, status: '进行中' },
  { id: 'M03', name: '拾得物登记', weight: 8, percent: 85, status: '进行中' },
  { id: 'M04', name: '图像采集与处理', weight: 6, percent: 40, status: '进行中' },
  { id: 'M05', name: '分类与关键词检索', weight: 7, percent: 70, status: '进行中' },
  { id: 'M06', name: '时空候选筛选', weight: 6, percent: 70, status: '进行中' },
  { id: 'M07', name: '多因素匹配', weight: 10, percent: 60, status: '进行中' },
  { id: 'M08', name: '私密线索验证', weight: 6, percent: 30, status: '待完善' },
  { id: 'M09', name: '认领申请与审核', weight: 9, percent: 60, status: '进行中' },
  { id: 'M10', name: '交付预约与交接', weight: 7, percent: 55, status: '进行中' },
  { id: 'M11', name: '私信与通知', weight: 6, percent: 45, status: '进行中' },
  { id: 'M12', name: '争议与举报', weight: 5, percent: 40, status: '进行中' },
  { id: 'M13', name: '个人中心', weight: 6, percent: 65, status: '进行中' },
  { id: 'M14', name: '地图与统计', weight: 6, percent: 50, status: '进行中' }
])
</script>

<style>
.page {
  padding: 24rpx 24rpx 70rpx;
}
.hero {
  background: linear-gradient(135deg, #1d4ed8, #0d9488);
  border-radius: 32rpx;
  padding: 48rpx 36rpx;
  color: #fff;
  text-align: center;
}
.overall {
  font-size: 90rpx;
  font-weight: 800;
  line-height: 1.1;
}
.overall-label {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.8);
  letter-spacing: 2rpx;
}
.target {
  margin-top: 18rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.75);
}
.section-title {
  font-size: 29rpx;
  font-weight: 700;
  margin: 32rpx 4rpx 16rpx;
}
.card {
  background: #fff;
  border-radius: 26rpx;
  padding: 24rpx 28rpx;
}
.row {
  margin-bottom: 22rpx;
}
.row:last-child {
  margin-bottom: 0;
}
.row-head {
  display: flex;
  justify-content: space-between;
  font-size: 25rpx;
  margin-bottom: 10rpx;
}
.module-name {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  padding-right: 12rpx;
}
.percent {
  color: #2563eb;
  font-weight: 700;
  flex-shrink: 0;
}
.bar {
  height: 12rpx;
  background: #eef2f7;
  border-radius: 999rpx;
  overflow: hidden;
}
.bar-inner {
  height: 100%;
  background: linear-gradient(90deg, #2563eb, #0d9488);
  border-radius: 999rpx;
}
.note {
  font-size: 20rpx;
  color: #9ca3af;
  margin-top: 8rpx;
}
.tips {
  margin-top: 28rpx;
  font-size: 22rpx;
  color: #9ca3af;
  line-height: 1.8;
  text-align: center;
}
</style>
