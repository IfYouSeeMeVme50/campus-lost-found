<template>
  <view class="page">
    <view v-if="!hasToken" class="empty">
      <view class="empty-text">登录后可查看认领申请与审核</view>
      <button class="primary" @click="goLogin">去登录</button>
    </view>

    <template v-else>
      <view class="tabs">
        <view class="tab" :class="{ active: tab === 'mine' }" @click="switchTab('mine')">我发起的</view>
        <view class="tab" :class="{ active: tab === 'received' }" @click="switchTab('received')">收到的</view>
      </view>

      <view v-if="currentList.length === 0" class="empty">
        <view class="empty-text">{{ tab === 'mine' ? '还没有发起过认领' : '还没有收到认领申请' }}</view>
      </view>

      <view v-for="row in currentList" :key="row.claim.id" class="card">
        <view class="card-head">
          <text class="card-title" @click="goItem(row)">{{ row.foundItem ? row.foundItem.title : '物品 #' + row.claim.foundItemId }}</text>
          <text class="status" :class="statusClass(row.claim.status)">{{ statusText(row.claim.status) }}</text>
        </view>
        <view class="card-sub">
          <text v-if="tab === 'received'">申请人：{{ row.claimant ? (row.claimant.nickname || row.claimant.username) : '用户' + row.claim.claimantId }}</text>
          <text v-else>拾得者审核中，请耐心等待</text>
        </view>
        <view class="message">{{ row.claim.message || '未填写认领说明' }}</view>
        <view v-if="row.evidence && row.evidence.length" class="evidence">
          <image
            v-for="(img, index) in row.evidence"
            :key="img"
            :src="imageUrl(img)"
            mode="aspectFill"
            class="evidence-img"
            @click="previewEvidence(row.evidence, index)"
          />
        </view>

        <view v-if="tab === 'received' && row.claim.status === 'PENDING'" class="actions">
          <button class="btn reject" @click="review(row, 'REJECTED')">驳回</button>
          <button class="btn approve" @click="review(row, 'APPROVED')">通过</button>
        </view>

        <view v-if="tab === 'mine' && row.claim.status === 'APPROVED' && !hasAppointment(row.claim.id)" class="actions">
          <button class="btn approve" @click="createAppointment(row)">预约交接</button>
        </view>
      </view>

      <template v-if="appointments.length > 0">
        <view class="section-title">交接预约</view>
        <view v-for="row in appointments" :key="row.appointment.id" class="card">
          <view class="card-head">
            <text class="card-title">{{ row.foundItem ? row.foundItem.title : '物品 #' + (row.claim ? row.claim.foundItemId : '') }}</text>
            <text class="status" :class="statusClass(row.appointment.status)">{{ appointStatusText(row.appointment.status) }}</text>
          </view>
          <view class="card-sub">预约时间：{{ formatTime(row.appointment.appointTime) }}</view>
          <view class="card-sub">交接地点：{{ row.location ? row.location.name : '双方自行约定' }}</view>
          <view class="code-row" v-if="row.appointment.handoverCode">
            <text class="code-label">交接码</text>
            <text class="code-value">{{ row.appointment.handoverCode }}</text>
          </view>
          <view v-if="row.appointment.status !== 'DONE' && row.appointment.status !== 'CANCELED'" class="actions">
            <button class="btn approve" @click="confirmHandover(row)">确认交接</button>
          </view>
        </view>
      </template>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { appointmentApi, claimApi, imageUrl } from '../../utils/request'

const hasToken = ref(false)
const tab = ref('mine')
const mine = ref([])
const received = ref([])
const appointments = ref([])

const currentList = computed(() => (tab.value === 'mine' ? mine.value : received.value))

function statusText(status) {
  return {
    PENDING: '待审核',
    APPROVED: '已通过',
    REJECTED: '已驳回',
    COMPLETED: '已完成'
  }[status] || status
}

function appointStatusText(status) {
  return {
    PENDING: '待确认',
    CONFIRMED: '已确认',
    CANCELED: '已取消',
    DONE: '已完成'
  }[status] || status
}

function statusClass(status) {
  return {
    'status-pending': status === 'PENDING',
    'status-ok': status === 'APPROVED' || status === 'CONFIRMED' || status === 'DONE',
    'status-bad': status === 'REJECTED' || status === 'CANCELED'
  }
}

function formatTime(value) {
  if (!value) return '未填写'
  return String(value).replace('T', ' ').slice(0, 16)
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function goItem(row) {
  if (!row.foundItem) return
  uni.navigateTo({ url: `/pages/detail/detail?type=found&id=${row.foundItem.id}` })
}

function switchTab(value) {
  tab.value = value
}

function previewEvidence(urls, index) {
  const full = urls.map(imageUrl)
  uni.previewImage({ urls: full, current: full[index] })
}

function hasAppointment(claimId) {
  return appointments.value.some((row) => row.appointment && row.appointment.claimId === claimId)
}

async function review(row, result) {
  const label = result === 'APPROVED' ? '通过' : '驳回'
  try {
    await claimApi.review(row.claim.id, { result, comment: `小程序审核：${label}` })
    uni.showToast({ title: `已${label}`, icon: 'success' })
    await load()
  } catch (e) {
    // request 已统一提示
  }
}

function defaultAppointTime() {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T10:00:00`
}

async function createAppointment(row) {
  try {
    await appointmentApi.create({
      claimId: row.claim.id,
      appointTime: defaultAppointTime(),
      remark: '小程序预约交接'
    })
    uni.showToast({ title: '预约已创建', icon: 'success' })
    await load()
  } catch (e) {
    // request 已统一提示
  }
}

async function confirmHandover(row) {
  uni.showModal({
    title: '确认交接',
    editable: true,
    placeholderText: '请输入对方提供的 6 位交接码',
    success: async (res) => {
      if (!res.confirm || !res.content) return
      try {
        await appointmentApi.handover(row.appointment.id, res.content.trim())
        uni.showToast({ title: '交接完成', icon: 'success' })
        await load()
      } catch (e) {
        // request 已统一提示
      }
    }
  })
}

async function load() {
  if (!hasToken.value) return
  try {
    const [mineRows, receivedRows, appointmentRows] = await Promise.all([
      claimApi.mine(),
      claimApi.received(),
      appointmentApi.mine()
    ])
    mine.value = mineRows || []
    received.value = receivedRows || []
    appointments.value = appointmentRows || []
  } catch (e) {
    // 未登录或无数据时保持空列表
  }
}

onShow(() => {
  hasToken.value = !!uni.getStorageSync('token')
  load()
})
</script>

<style>
.page {
  padding: 24rpx 24rpx 80rpx;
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
  padding: 26rpx;
  margin-bottom: 18rpx;
  box-shadow: 0 8rpx 24rpx rgba(23, 32, 51, 0.05);
}
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16rpx;
}
.card-title {
  font-size: 28rpx;
  font-weight: 700;
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.status {
  font-size: 22rpx;
  flex-shrink: 0;
}
.status-pending {
  color: #b45309;
}
.status-ok {
  color: #0f766e;
}
.status-bad {
  color: #dc2626;
}
.card-sub {
  font-size: 23rpx;
  color: #6b7280;
  margin-top: 10rpx;
}
.message {
  margin-top: 14rpx;
  font-size: 25rpx;
  color: #374151;
  background: #f8fafc;
  border-radius: 14rpx;
  padding: 16rpx;
  line-height: 1.6;
}
.evidence {
  display: flex;
  gap: 12rpx;
  margin-top: 14rpx;
  flex-wrap: wrap;
}
.evidence-img {
  width: 120rpx;
  height: 120rpx;
  border-radius: 14rpx;
  background: #f1f5f9;
}
.actions {
  display: flex;
  gap: 16rpx;
  margin-top: 20rpx;
}
.btn {
  flex: 1;
  margin: 0;
  border-radius: 999rpx;
  font-size: 25rpx;
  line-height: 2.2;
  padding: 0;
}
.btn.approve {
  background: #2563eb;
  color: #fff;
}
.btn.reject {
  background: #fff;
  color: #dc2626;
  border: 1rpx solid #fca5a5;
}
.code-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16rpx;
  background: #eff6ff;
  border-radius: 14rpx;
  padding: 16rpx 20rpx;
}
.code-label {
  font-size: 23rpx;
  color: #6b7280;
}
.code-value {
  font-size: 32rpx;
  font-weight: 800;
  color: #1d4ed8;
  letter-spacing: 4rpx;
}
.section-title {
  font-size: 30rpx;
  font-weight: 700;
  margin: 34rpx 4rpx 16rpx;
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
