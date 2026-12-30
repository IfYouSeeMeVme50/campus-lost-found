<template>
  <view class="page">
    <view v-if="!hasToken" class="empty">
      <view class="empty-text">登录后查看站内私信与系统通知</view>
      <button class="primary" @click="goLogin">去登录</button>
    </view>

    <template v-else>
      <view class="tabs">
        <view class="tab" :class="{ active: tab === 'chat' }" @click="tab = 'chat'">私信</view>
        <view class="tab" :class="{ active: tab === 'notice' }" @click="tab = 'notice'">通知</view>
      </view>

      <template v-if="tab === 'chat'">
        <template v-if="!activeUser">
          <view v-if="conversations.length === 0" class="empty">
            <view class="empty-text">暂无私信，可在物品详情页联系对方</view>
          </view>
          <view v-for="c in conversations" :key="c.userId" class="card row" @click="openChat(c)">
            <view class="avatar">{{ (c.nickname || '用')[0] }}</view>
            <view class="row-body">
              <view class="row-head">
                <text class="row-title">{{ c.nickname || '用户' + c.userId }}</text>
                <text class="row-time">{{ formatTime(c.lastTime) }}</text>
              </view>
              <view class="row-sub">{{ c.lastContent }}</view>
            </view>
            <text v-if="c.unread > 0" class="badge">{{ c.unread }}</text>
          </view>
        </template>

        <template v-else>
          <view class="chat-head">
            <text class="back" @click="closeChat">‹ 返回</text>
            <text class="chat-name">{{ activeUser.nickname || '用户' + activeUser.userId }}</text>
            <text class="back placeholder" />
          </view>
          <view class="chat-list">
            <view v-for="m in messages" :key="m.id" class="bubble-row" :class="{ mine: m.fromUserId !== activeUser.userId }">
              <view class="bubble">{{ m.content }}</view>
            </view>
            <view v-if="messages.length === 0" class="empty">
              <view class="empty-text">还没有消息，打个招呼吧</view>
            </view>
          </view>
          <view class="composer">
            <input v-model="draft" class="composer-input" placeholder="输入消息内容" @confirm="send" />
            <button class="send" @click="send">发送</button>
          </view>
        </template>
      </template>

      <template v-else>
        <view class="notice-ops" v-if="notifications.length > 0">
          <text class="mark-all" @click="markAllRead">全部标为已读</text>
        </view>
        <view v-if="notifications.length === 0" class="empty">
          <view class="empty-text">暂无系统通知</view>
        </view>
        <view v-for="n in notifications" :key="n.id" class="card notice" @click="markRead(n)">
          <view class="row-head">
            <text class="row-title">
              <text v-if="!n.isRead" class="dot" />
              {{ n.title }}
            </text>
            <text class="row-time">{{ formatTime(n.createdAt) }}</text>
          </view>
          <view class="notice-content">{{ n.content }}</view>
        </view>
      </template>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { messageApi, notificationApi } from '../../utils/request'

const hasToken = ref(false)
const tab = ref('chat')
const conversations = ref([])
const notifications = ref([])
const activeUser = ref(null)
const messages = ref([])
const draft = ref('')
let pendingUser = null

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(5, 16)
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

async function loadConversations() {
  try {
    const rows = await messageApi.conversations()
    conversations.value = rows || []
  } catch (e) {
    conversations.value = []
  }
}

async function loadNotifications() {
  try {
    const rows = await notificationApi.mine()
    notifications.value = rows || []
  } catch (e) {
    notifications.value = []
  }
}

async function openChat(conversation) {
  activeUser.value = conversation
  try {
    const rows = await messageApi.withUser(conversation.userId)
    messages.value = rows || []
  } catch (e) {
    messages.value = []
  }
}

function closeChat() {
  activeUser.value = null
  messages.value = []
  loadConversations()
}

async function send() {
  if (!activeUser.value) return
  const content = draft.value.trim()
  if (!content) {
    uni.showToast({ title: '请输入消息内容', icon: 'none' })
    return
  }
  try {
    await messageApi.send({ toUserId: activeUser.value.userId, content })
    draft.value = ''
    const rows = await messageApi.withUser(activeUser.value.userId)
    messages.value = rows || []
  } catch (e) {
    // request 已统一提示
  }
}

async function markRead(n) {
  if (n.isRead) return
  try {
    await notificationApi.read(n.id)
    n.isRead = true
  } catch (e) {
    // ignore
  }
}

async function markAllRead() {
  try {
    await notificationApi.readAll()
    await loadNotifications()
  } catch (e) {
    // ignore
  }
}

onLoad((options) => {
  if (options && options.userId) {
    pendingUser = {
      userId: Number(options.userId),
      nickname: options.nickname ? decodeURIComponent(options.nickname) : ''
    }
  }
})

onShow(() => {
  hasToken.value = !!uni.getStorageSync('token')
  if (!hasToken.value) return
  loadConversations()
  loadNotifications()
  if (pendingUser && pendingUser.userId) {
    const target = pendingUser
    pendingUser = null
    openChat(target)
  }
})
</script>

<style>
.page {
  padding: 24rpx 24rpx 120rpx;
}
.tabs {
  display: flex;
  background: #e8eefc;
  border-radius: 999rpx;
  padding: 6rpx;
  margin-bottom: 24rpx;
}
.tab {
  flex: 1;
  text-align: center;
  font-size: 26rpx;
  color: #4b5563;
  padding: 14rpx 0;
  border-radius: 999rpx;
}
.tab.active {
  background: #fff;
  color: #2563eb;
  font-weight: 700;
}
.card {
  background: #fff;
  border-radius: 24rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
  box-shadow: 0 8rpx 24rpx rgba(23, 32, 51, 0.05);
}
.row {
  display: flex;
  align-items: center;
  gap: 18rpx;
}
.avatar {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
  background: #dbeafe;
  color: #2563eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 700;
  flex-shrink: 0;
}
.row-body {
  flex: 1;
  min-width: 0;
}
.row-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12rpx;
}
.row-title {
  font-size: 27rpx;
  font-weight: 600;
  color: #172033;
}
.row-time {
  font-size: 21rpx;
  color: #9ca3af;
  flex-shrink: 0;
}
.row-sub {
  font-size: 23rpx;
  color: #6b7280;
  margin-top: 6rpx;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.badge {
  min-width: 36rpx;
  height: 36rpx;
  line-height: 36rpx;
  text-align: center;
  border-radius: 999rpx;
  background: #ef4444;
  color: #fff;
  font-size: 21rpx;
  padding: 0 8rpx;
  flex-shrink: 0;
}
.chat-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18rpx;
}
.chat-name {
  font-size: 28rpx;
  font-weight: 700;
}
.back {
  font-size: 26rpx;
  color: #2563eb;
}
.back.placeholder {
  width: 90rpx;
}
.chat-list {
  padding-bottom: 20rpx;
}
.bubble-row {
  display: flex;
  margin-bottom: 16rpx;
}
.bubble-row.mine {
  justify-content: flex-end;
}
.bubble {
  max-width: 72%;
  background: #fff;
  border-radius: 20rpx;
  padding: 18rpx 22rpx;
  font-size: 26rpx;
  line-height: 1.6;
  color: #1f2937;
}
.bubble-row.mine .bubble {
  background: #2563eb;
  color: #fff;
}
.composer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 14rpx;
  align-items: center;
  padding: 16rpx 24rpx;
  background: #fff;
  box-shadow: 0 -6rpx 20rpx rgba(23, 32, 51, 0.06);
}
.composer-input {
  flex: 1;
  height: 72rpx;
  background: #f8fafc;
  border-radius: 999rpx;
  padding: 0 26rpx;
  font-size: 26rpx;
}
.send {
  margin: 0;
  width: 140rpx;
  height: 72rpx;
  line-height: 72rpx;
  border-radius: 999rpx;
  background: #2563eb;
  color: #fff;
  font-size: 26rpx;
  padding: 0;
}
.notice-ops {
  text-align: right;
  margin-bottom: 12rpx;
}
.mark-all {
  font-size: 23rpx;
  color: #2563eb;
}
.notice-content {
  font-size: 24rpx;
  color: #4b5563;
  line-height: 1.6;
  margin-top: 10rpx;
}
.dot {
  display: inline-block;
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #ef4444;
  margin-right: 8rpx;
  vertical-align: middle;
}
.empty {
  text-align: center;
  padding: 120rpx 0;
}
.empty-text {
  color: #9ca3af;
  font-size: 25rpx;
}
.primary {
  margin: 30rpx auto 0;
  width: 240rpx;
  border-radius: 999rpx;
  background: #2563eb;
  color: #fff;
  font-size: 26rpx;
}
</style>
