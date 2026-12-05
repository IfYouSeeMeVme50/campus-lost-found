<template>
  <view class="page">
    <view class="topbar">
      <input v-model="keyword" class="search" placeholder="搜索标题或描述" confirm-type="search" @confirm="load" />
      <button class="publish-btn" @click="goPublish">+ 发布</button>
    </view>

    <view class="filters">
      <view class="chip" :class="{ active: !status }" @click="setStatus('')">全部</view>
      <view class="chip" :class="{ active: status === 'OPEN' }" @click="setStatus('OPEN')">进行中</view>
      <view class="chip" :class="{ active: status === 'CLAIMED' }" @click="setStatus('CLAIMED')">已认领</view>
      <view class="chip" :class="{ active: status === 'HANDED' }" @click="setStatus('HANDED')">已交接</view>
    </view>

    <view v-if="list.length === 0" class="empty">暂无记录，试试发布一条</view>
    <view v-for="item in list" :key="item.id" class="card" @click="goDetail(item.id)">
      <view class="card-head">
        <view class="title">{{ item.title }}</view>
        <view class="status">{{ statusText(item.status) }}</view>
      </view>
      <view class="desc">{{ item.description || '暂无描述' }}</view>
      <view class="meta">
        <text>{{ isLost ? '丢失' : '拾得' }}：{{ formatTime(isLost ? item.lostTime : item.foundTime) }}</text>
        <text class="link">查看匹配 ›</text>
      </view>
    </view>

    <view class="load-more" v-if="list.length > 0 && hasMore" @click="loadMore">加载更多</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { itemApi } from '../../utils/request'

const type = ref('lost')
const isLost = computed(() => type.value === 'lost')
const keyword = ref('')
const status = ref('')
const page = ref(1)
const size = 10
const total = ref(0)
const list = ref([])
const loading = ref(false)

const hasMore = computed(() => list.value.length < total.value)

function statusText(s) {
  const map = { OPEN: '进行中', MATCHED: '已匹配', CLAIMED: '已认领', HANDED: '已交接', CLOSED: '已关闭' }
  return map[s] || s
}

function formatTime(v) {
  if (!v) return '未填写'
  return String(v).replace('T', ' ').slice(0, 16)
}

function goDetail(id) {
  uni.navigateTo({ url: `/pages/detail/detail?type=${type.value}&id=${id}` })
}

function goPublish() {
  uni.navigateTo({ url: `/pages/publish/publish?type=${type.value}` })
}

function setStatus(s) {
  status.value = s
  page.value = 1
  load()
}

async function load() {
  if (loading.value) return
  loading.value = true
  try {
    const data = await itemApi.page(type.value, {
      page: page.value,
      size,
      keyword: keyword.value || undefined,
      status: status.value || undefined
    })
    list.value = page.value === 1 ? data.records || [] : list.value.concat(data.records || [])
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function loadMore() {
  page.value += 1
  load()
}

onLoad((options) => {
  type.value = options.type === 'found' ? 'found' : 'lost'
  uni.setNavigationBarTitle({ title: type.value === 'found' ? '拾物登记' : '失物招领' })
  load()
})
</script>

<style>
.page {
  padding: 22rpx 24rpx 60rpx;
}
.topbar {
  display: flex;
  gap: 14rpx;
}
.search {
  flex: 1;
  height: 72rpx;
  background: #fff;
  border-radius: 999rpx;
  padding: 0 28rpx;
  font-size: 26rpx;
}
.publish-btn {
  width: 140rpx;
  height: 72rpx;
  line-height: 72rpx;
  font-size: 24rpx;
  border-radius: 999rpx;
  background: #2563eb;
  color: #fff;
  padding: 0;
}
.filters {
  display: flex;
  gap: 14rpx;
  margin: 20rpx 0;
  flex-wrap: wrap;
}
.chip {
  padding: 10rpx 26rpx;
  border-radius: 999rpx;
  background: #fff;
  color: #6b7280;
  font-size: 23rpx;
}
.chip.active {
  background: #2563eb;
  color: #fff;
}
.card {
  background: #fff;
  border-radius: 24rpx;
  padding: 26rpx;
  margin-bottom: 18rpx;
  box-shadow: 0 8rpx 22rpx rgba(23, 32, 51, 0.05);
}
.card-head {
  display: flex;
  justify-content: space-between;
  gap: 16rpx;
  align-items: center;
}
.title {
  font-size: 29rpx;
  font-weight: 700;
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.status {
  font-size: 21rpx;
  color: #2563eb;
  background: #eff6ff;
  border-radius: 999rpx;
  padding: 4rpx 16rpx;
  flex-shrink: 0;
}
.desc {
  font-size: 24rpx;
  color: #6b7280;
  margin: 12rpx 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.meta {
  display: flex;
  justify-content: space-between;
  font-size: 22rpx;
  color: #9ca3af;
  margin-top: 10rpx;
}
.link {
  color: #0d9488;
}
.empty {
  text-align: center;
  color: #9ca3af;
  font-size: 24rpx;
  padding: 80rpx 0;
}
.load-more {
  text-align: center;
  color: #2563eb;
  font-size: 24rpx;
  padding: 20rpx 0;
}
</style>
