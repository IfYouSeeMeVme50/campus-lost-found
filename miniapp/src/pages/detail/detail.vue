<template>
  <view class="page" v-if="item">
    <view class="cover">{{ isLost ? '失' : '拾' }}</view>
    <view class="title">{{ item.title }}</view>
    <view class="tags">
      <text class="tag">{{ isLost ? '失物' : '拾得' }}</text>
      <text class="tag teal">{{ item.status }}</text>
    </view>

    <view class="info">
      <view class="info-row"><text>发布时间</text><text>{{ formatTime(item.createdAt) }}</text></view>
      <view class="info-row"><text>{{ isLost ? '丢失时间' : '拾得时间' }}</text><text>{{ formatTime(isLost ? item.lostTime : item.foundTime) }}</text></view>
      <view class="info-row" v-if="!isLost"><text>保管地点</text><text>{{ item.storagePlace || '未填写' }}</text></view>
      <view class="info-row"><text>联系方式</text><text>{{ item.contact || '站内联系' }}</text></view>
    </view>

    <view class="section-title">物品描述</view>
    <view class="desc">{{ item.description || '暂无详细描述' }}</view>

    <view class="section-title">智能匹配</view>
    <view v-if="matches.length === 0" class="empty">暂无匹配结果</view>
    <view v-for="row in matches" :key="row.match.id" class="match" @click="goCounterpart(row.item.id)">
      <view class="match-head">
        <text class="match-name">{{ row.item.title }}</text>
        <text class="score">{{ row.scorePercent }}%</text>
      </view>
      <view class="bar"><view class="bar-inner" :style="{ width: row.scorePercent + '%' }"></view></view>
      <view class="match-sub">类别 {{ pct(row.match.categoryScore) }} · 文本 {{ pct(row.match.textScore) }} · 图像 {{ pct(row.match.imageScore) }} · 时间 {{ pct(row.match.timeScore) }} · 地点 {{ pct(row.match.geoScore) }}</view>
    </view>

    <view class="section-title">私密线索验证</view>
    <view v-if="!hasToken" class="empty">登录后可回答私密验证问题</view>
    <view v-else-if="questions.length === 0" class="empty">发布者暂未设置验证问题</view>
    <view v-for="q in questions" :key="q.id" class="question">
      <view class="question-head">
        <text class="question-text">{{ q.question }}</text>
        <text class="question-state" :class="{ danger: q.locked }">{{ q.locked ? '已锁定' : '剩余 ' + remain(q) + ' 次' }}</text>
      </view>
      <view class="question-row">
        <input v-model="answers[q.id]" class="answer-input" :disabled="q.locked" placeholder="输入你的答案" @confirm="verify(q)" />
        <button class="verify" :disabled="q.locked" @click="verify(q)">验证</button>
      </view>
      <view v-if="q.locked && q.lockedUntil" class="question-tip">锁定至 {{ formatTime(q.lockedUntil) }}，到期后可重新尝试</view>
    </view>

    <view class="claim-box" v-if="showClaim">
      <textarea v-model="claimMessage" class="textarea" placeholder="描述物品隐藏特征，帮助对方确认" />
      <view class="evidence-title">凭证材料（可选，最多 3 张）</view>
      <view class="evidence-row">
        <view v-for="(img, index) in claimEvidence" :key="img" class="evidence-item">
          <image :src="imageUrl(img)" mode="aspectFill" class="evidence-img" @click="previewEvidence(index)" />
          <text class="evidence-remove" @click="removeEvidence(index)">×</text>
        </view>
        <view v-if="claimEvidence.length < 3" class="evidence-add" @click="chooseEvidence">+</view>
      </view>
      <button class="claim" :disabled="claimSubmitting" @click="submitClaim">{{ claimSubmitting ? '提交中...' : '提交认领申请' }}</button>
    </view>
    <button v-else-if="canClaim" class="claim" @click="openClaim">发起认领</button>
    <button v-else-if="!hasToken" class="claim ghost" @click="goLogin">登录后发起认领</button>
    <button v-if="hasToken && item.userId !== currentUserId" class="claim ghost" @click="goChat">私信对方</button>
  </view>
  <view v-else class="empty">加载中...</view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { claimApi, imageUrl, itemApi, questionApi, uploadImage } from '../../utils/request'

const type = ref('lost')
const item = ref(null)
const matches = ref([])
const questions = ref([])
const answers = reactive({})
const token = ref('')
const currentUserId = ref(null)
const showClaim = ref(false)
const claimMessage = ref('')
const claimEvidence = ref([])
const claimSubmitting = ref(false)

function remain(q) {
  return q.remainingAttempts == null ? q.maxAttempts : q.remainingAttempts
}

async function verify(q) {
  const answer = answers[q.id]
  if (!answer || !String(answer).trim()) {
    uni.showToast({ title: '请输入答案', icon: 'none' })
    return
  }
  try {
    const result = await questionApi.answer(q.id, String(answer).trim())
    q.remainingAttempts = result.remainingAttempts
    q.locked = result.locked
    q.lockedUntil = result.lockedUntil
    if (result.correct) {
      answers[q.id] = ''
      uni.showToast({ title: '验证通过', icon: 'success' })
    } else {
      uni.showToast({ title: result.message || '答案不正确', icon: 'none' })
    }
  } catch (e) {
    // 锁定等业务错误已由 request 统一提示
  }
}

async function loadQuestions() {
  if (!token.value) {
    questions.value = []
    return
  }
  try {
    const list = await questionApi.list(type.value === 'lost' ? 'LOST' : 'FOUND', item.value.id)
    questions.value = Array.isArray(list) ? list : []
  } catch (e) {
    questions.value = []
  }
}

const isLost = computed(() => type.value === 'lost')
const hasToken = computed(() => !!token.value)
const canClaim = computed(() => {
  if (isLost.value || !item.value || !token.value) return false
  return item.value.userId !== currentUserId.value && item.value.status === 'OPEN'
})

function formatTime(v) {
  if (!v) return '未填写'
  return String(v).replace('T', ' ').slice(0, 16)
}

function pct(v) {
  return Math.round((v || 0) * 100) + '%'
}

function goCounterpart(id) {
  const other = isLost.value ? 'found' : 'lost'
  uni.navigateTo({ url: `/pages/detail/detail?type=${other}&id=${id}` })
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function goChat() {
  if (!item.value) return
  uni.navigateTo({
    url: `/pages/messages/messages?userId=${item.value.userId}&nickname=${encodeURIComponent(item.value.nickname || '')}`
  })
}

function openClaim() {
  if (!hasToken.value) {
    goLogin()
    return
  }
  claimEvidence.value = []
  showClaim.value = true
}

function chooseEvidence() {
  uni.chooseImage({
    count: 3 - claimEvidence.value.length,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (res) => {
      const files = res.tempFilePaths || []
      for (const filePath of files) {
        if (claimEvidence.value.length >= 3) break
        try {
          uni.showLoading({ title: '上传中...' })
          const data = await uploadImage(filePath)
          if (data && data.url) {
            claimEvidence.value.push(data.url)
          }
        } catch (e) {
          // request 已提示
          break
        } finally {
          uni.hideLoading()
        }
      }
    }
  })
}

function removeEvidence(index) {
  claimEvidence.value.splice(index, 1)
}

function previewEvidence(index) {
  const urls = claimEvidence.value.map(imageUrl)
  uni.previewImage({ urls, current: urls[index] })
}

async function submitClaim() {
  if (!claimMessage.value.trim()) {
    uni.showToast({ title: '请填写认领说明', icon: 'none' })
    return
  }
  if (claimSubmitting.value) return
  claimSubmitting.value = true
  try {
    await claimApi.create({
      foundItemId: item.value.id,
      message: claimMessage.value.trim(),
      evidenceImages: claimEvidence.value
    })
    uni.showToast({ title: '认领申请已提交', icon: 'success' })
    showClaim.value = false
    claimEvidence.value = []
  } catch (e) {
    // request 已统一提示
  } finally {
    claimSubmitting.value = false
  }
}

async function load(id) {
  const data = await itemApi.detail(type.value, id)
  item.value = data.item
  matches.value = data.matches || []
  await loadQuestions()
}

onLoad((options) => {
  type.value = options.type === 'found' ? 'found' : 'lost'
  token.value = uni.getStorageSync('token') || ''
  const user = uni.getStorageSync('user')
  currentUserId.value = user ? user.id : null
  load(options.id)
})
</script>

<style>
.page {
  padding: 24rpx 24rpx 80rpx;
}
.cover {
  height: 320rpx;
  border-radius: 28rpx;
  background: linear-gradient(135deg, #dbeafe, #ccfbf1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 90rpx;
  font-weight: 800;
  color: #2563eb;
}
.title {
  font-size: 38rpx;
  font-weight: 800;
  margin: 26rpx 0 14rpx;
  line-height: 1.4;
}
.tags {
  display: flex;
  gap: 12rpx;
}
.tag {
  font-size: 21rpx;
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
  background: #eff6ff;
  color: #2563eb;
}
.tag.teal {
  background: #ccfbf1;
  color: #0f766e;
}
.info {
  background: #fff;
  border-radius: 24rpx;
  padding: 10rpx 26rpx;
  margin-top: 22rpx;
}
.info-row {
  display: flex;
  justify-content: space-between;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #f1f5f9;
  font-size: 25rpx;
  color: #6b7280;
}
.info-row:last-child {
  border-bottom: none;
}
.section-title {
  font-size: 30rpx;
  font-weight: 700;
  margin: 34rpx 4rpx 16rpx;
}
.desc {
  background: #fff;
  border-radius: 24rpx;
  padding: 26rpx;
  font-size: 26rpx;
  color: #4b5563;
  line-height: 1.8;
}
.match {
  background: #fff;
  border-radius: 24rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
}
.match-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.match-name {
  font-size: 26rpx;
  font-weight: 600;
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.score {
  color: #0d9488;
  font-size: 26rpx;
  font-weight: 700;
}
.bar {
  height: 12rpx;
  background: #eef2f7;
  border-radius: 999rpx;
  margin-top: 14rpx;
  overflow: hidden;
}
.bar-inner {
  height: 100%;
  background: linear-gradient(90deg, #2563eb, #0d9488);
  border-radius: 999rpx;
}
.match-sub {
  font-size: 21rpx;
  color: #9ca3af;
  margin-top: 10rpx;
}
.empty {
  text-align: center;
  color: #9ca3af;
  font-size: 24rpx;
  padding: 60rpx 0;
}
.claim {
  margin-top: 30rpx;
  background: #2563eb;
  color: #fff;
  border-radius: 999rpx;
  font-size: 28rpx;
  padding: 8rpx 0;
}
.claim.ghost {
  background: #fff;
  color: #2563eb;
  border: 1rpx solid #2563eb;
}
.claim-box {
  margin-top: 26rpx;
  background: #fff;
  border-radius: 24rpx;
  padding: 24rpx;
}
.textarea {
  width: 100%;
  height: 150rpx;
  background: #f8fafc;
  border-radius: 16rpx;
  padding: 18rpx;
  font-size: 25rpx;
  box-sizing: border-box;
}
.evidence-title {
  margin-top: 18rpx;
  font-size: 23rpx;
  color: #6b7280;
}
.evidence-row {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-top: 12rpx;
}
.evidence-item {
  position: relative;
  width: 120rpx;
  height: 120rpx;
}
.evidence-img {
  width: 120rpx;
  height: 120rpx;
  border-radius: 14rpx;
  background: #f1f5f9;
}
.evidence-remove {
  position: absolute;
  top: -12rpx;
  right: -12rpx;
  width: 36rpx;
  height: 36rpx;
  line-height: 32rpx;
  text-align: center;
  border-radius: 50%;
  background: #ef4444;
  color: #fff;
  font-size: 26rpx;
}
.evidence-add {
  width: 120rpx;
  height: 120rpx;
  border-radius: 14rpx;
  border: 2rpx dashed #cbd5e1;
  color: #94a3b8;
  font-size: 52rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.question {
  background: #fff;
  border-radius: 24rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
}
.question-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16rpx;
}
.question-text {
  font-size: 27rpx;
  font-weight: 600;
  flex: 1;
  line-height: 1.5;
}
.question-state {
  font-size: 22rpx;
  color: #0f766e;
  flex-shrink: 0;
}
.question-state.danger {
  color: #dc2626;
}
.question-row {
  display: flex;
  gap: 16rpx;
  margin-top: 18rpx;
  align-items: center;
}
.answer-input {
  flex: 1;
  height: 68rpx;
  background: #f8fafc;
  border-radius: 14rpx;
  padding: 0 20rpx;
  font-size: 25rpx;
}
.verify {
  margin: 0;
  width: 140rpx;
  height: 68rpx;
  line-height: 68rpx;
  font-size: 25rpx;
  border-radius: 999rpx;
  background: #2563eb;
  color: #fff;
  padding: 0;
}
.verify[disabled] {
  opacity: 0.45;
}
.question-tip {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #dc2626;
}
</style>
