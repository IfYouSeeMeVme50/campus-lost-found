<template>
  <view class="page">
    <view class="switch">
      <view class="switch-item" :class="{ active: type === 'lost' }" @click="type = 'lost'">我丢失了</view>
      <view class="switch-item" :class="{ active: type === 'found' }" @click="type = 'found'">我拾到了</view>
    </view>

    <view class="form">
      <view class="field">
        <view class="label">标题</view>
        <input v-model="form.title" class="input" placeholder="简要描述物品" maxlength="120" />
      </view>

      <view class="field">
        <view class="label">物品分类</view>
        <picker :range="categories" range-key="name" @change="onCategory">
          <view class="input picker">{{ categoryName || '请选择分类' }}</view>
        </picker>
      </view>

      <view class="field">
        <view class="label">{{ type === 'lost' ? '丢失地点' : '拾得地点' }}</view>
        <picker :range="locations" range-key="name" @change="onLocation">
          <view class="input picker">{{ locationName || '请选择校园地点' }}</view>
        </picker>
      </view>

      <view class="field">
        <view class="label">{{ type === 'lost' ? '丢失时间' : '拾得时间' }}</view>
        <picker mode="date" :value="form.date" @change="onDate">
          <view class="input picker">{{ form.date }}</view>
        </picker>
      </view>

      <view class="field">
        <view class="label">联系方式</view>
        <input v-model="form.contact" class="input" placeholder="微信 / 手机 / QQ" />
      </view>

      <view class="field" v-if="type === 'found'">
        <view class="label">保管地点</view>
        <input v-model="form.storagePlace" class="input" placeholder="如：图书馆一楼服务台" />
      </view>

      <view class="field">
        <view class="label">物品描述</view>
        <textarea v-model="form.description" class="textarea" placeholder="颜色、品牌、外观特征、内含物品等" />
      </view>

      <button class="submit" @click="submit">发布信息</button>
      <view class="tips">发布后系统会自动运行时空筛选与多因素匹配</view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { catalogApi, itemApi } from '../../utils/request'

const type = ref('lost')
const categories = ref([])
const locations = ref([])
const categoryIndex = ref(-1)
const locationIndex = ref(-1)
const form = reactive({
  title: '',
  date: new Date().toISOString().slice(0, 10),
  description: '',
  contact: '',
  storagePlace: ''
})

const categoryName = computed(() => (categoryIndex.value >= 0 ? categories.value[categoryIndex.value]?.name : ''))
const locationName = computed(() => (locationIndex.value >= 0 ? locations.value[locationIndex.value]?.name : ''))

function onCategory(e) {
  categoryIndex.value = Number(e.detail.value)
}

function onLocation(e) {
  locationIndex.value = Number(e.detail.value)
}

function onDate(e) {
  form.date = e.detail.value
}

async function loadMeta() {
  categories.value = await catalogApi.categories()
  locations.value = await catalogApi.locations()
}

async function submit() {
  const token = uni.getStorageSync('token')
  if (!token) {
    uni.showModal({
      title: '需要登录',
      content: '登录后才能发布信息',
      success(res) {
        if (res.confirm) uni.navigateTo({ url: '/pages/login/login' })
      }
    })
    return
  }
  if (!form.title || categoryIndex.value < 0 || locationIndex.value < 0) {
    uni.showToast({ title: '请填写标题、分类和地点', icon: 'none' })
    return
  }
  const data = {
    title: form.title,
    categoryId: categories.value[categoryIndex.value].id,
    locationId: locations.value[locationIndex.value].id,
    description: form.description,
    time: form.date + 'T12:00:00',
    contact: form.contact,
    storagePlace: type.value === 'found' ? form.storagePlace : undefined,
    images: []
  }
  const created = await itemApi.create(type.value, data)
  uni.showToast({ title: '发布成功', icon: 'success' })
  setTimeout(() => {
    uni.redirectTo({ url: `/pages/detail/detail?type=${type.value}&id=${created.id}` })
  }, 600)
}

onLoad((options) => {
  type.value = options.type === 'found' ? 'found' : 'lost'
  loadMeta()
})
</script>

<style>
.page {
  padding: 24rpx 24rpx 70rpx;
}
.switch {
  display: flex;
  background: #fff;
  border-radius: 999rpx;
  padding: 8rpx;
}
.switch-item {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  font-size: 26rpx;
  color: #6b7280;
  border-radius: 999rpx;
}
.switch-item.active {
  background: #2563eb;
  color: #fff;
  font-weight: 600;
}
.form {
  margin-top: 24rpx;
  background: #fff;
  border-radius: 26rpx;
  padding: 28rpx;
}
.field {
  margin-bottom: 24rpx;
}
.label {
  font-size: 25rpx;
  color: #374151;
  font-weight: 600;
  margin-bottom: 10rpx;
}
.input {
  height: 76rpx;
  background: #f8fafc;
  border-radius: 16rpx;
  padding: 0 20rpx;
  font-size: 26rpx;
  box-sizing: border-box;
}
.picker {
  display: flex;
  align-items: center;
  color: #172033;
}
.textarea {
  width: 100%;
  height: 180rpx;
  background: #f8fafc;
  border-radius: 16rpx;
  padding: 18rpx 20rpx;
  font-size: 26rpx;
  box-sizing: border-box;
}
.submit {
  background: #2563eb;
  color: #fff;
  border-radius: 999rpx;
  font-size: 28rpx;
  padding: 8rpx 0;
}
.tips {
  text-align: center;
  font-size: 21rpx;
  color: #9ca3af;
  margin-top: 16rpx;
}
</style>
