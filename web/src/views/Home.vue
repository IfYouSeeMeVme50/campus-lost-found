<template>
  <div>
    <section class="hero">
      <h1>让每一件遗失，都有回家的方向</h1>
      <p>
        图像特征与时空信息融合匹配，向失主推荐疑似拾得物，也向拾得者推荐可能对应的失物记录。
        发布、检索、匹配、认领、交接，全流程在线闭环。
      </p>
      <div class="hero-actions">
        <el-button size="large" round @click="goPublish('lost')">发布失物信息</el-button>
        <el-button size="large" round type="success" @click="goPublish('found')">登记拾得物品</el-button>
        <el-button size="large" round text style="color: #fff" @click="router.push('/progress')">
          查看开发进度 →
        </el-button>
      </div>
    </section>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">失物记录</div>
        <div class="value">{{ overview.lostItems ?? 0 }}<small>条</small></div>
      </div>
      <div class="stat-card">
        <div class="label">拾得记录</div>
        <div class="value">{{ overview.foundItems ?? 0 }}<small>条</small></div>
      </div>
      <div class="stat-card">
        <div class="label">智能匹配</div>
        <div class="value">{{ overview.matches ?? 0 }}<small>对</small></div>
      </div>
      <div class="stat-card">
        <div class="label">成功交接率</div>
        <div class="value">{{ overview.successRate ?? 0 }}<small>%</small></div>
      </div>
    </div>

    <section class="section">
      <div class="section-head">
        <h2>最新失物</h2>
        <span>按发布时间排序 · 点击查看详情与匹配结果</span>
      </div>
      <div class="grid-2">
        <div class="card">
          <div class="card-title">
            <span>最近发布的失物</span>
            <el-button text type="primary" @click="router.push('/lost')">全部 →</el-button>
          </div>
          <div v-if="recentLost.length === 0" class="empty-state">暂无失物记录</div>
          <div v-for="item in recentLost" :key="item.id" class="match-row" @click="openItem('lost', item.id)">
            <div class="match-thumb">失</div>
            <div class="match-main">
              <div class="name">{{ item.title }}</div>
              <div class="sub">{{ categoryName(item.categoryId) }} · {{ locationName(item.locationId) }} · {{ formatTime(item.lostTime) }}</div>
            </div>
            <el-tag size="small" :type="statusType(item.status)">{{ statusText(item.status) }}</el-tag>
          </div>
        </div>
        <div class="card">
          <div class="card-title">
            <span>最近登记的拾得</span>
            <el-button text type="primary" @click="router.push('/found')">全部 →</el-button>
          </div>
          <div v-if="recentFound.length === 0" class="empty-state">暂无拾得记录</div>
          <div v-for="item in recentFound" :key="item.id" class="match-row" @click="openItem('found', item.id)">
            <div class="match-thumb">拾</div>
            <div class="match-main">
              <div class="name">{{ item.title }}</div>
              <div class="sub">{{ categoryName(item.categoryId) }} · {{ locationName(item.locationId) }} · {{ formatTime(item.foundTime) }}</div>
            </div>
            <el-tag size="small" :type="statusType(item.status)">{{ statusText(item.status) }}</el-tag>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>数据洞察</h2>
        <span>支撑开题与中期展示的运营数据</span>
      </div>
      <div class="grid-2">
        <div class="card">
          <div class="card-title">分类分布</div>
          <div ref="categoryChart" style="height: 320px"></div>
        </div>
        <div class="card">
          <div class="card-title">近 7 天发布趋势</div>
          <div ref="trendChart" style="height: 320px"></div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>高频遗失地点</h2>
        <span>基于已发布记录统计</span>
      </div>
      <div class="card">
        <div v-if="locations.length === 0" class="empty-state">暂无地点统计</div>
        <div v-for="(loc, index) in locations" :key="loc.locationId" class="module-row" style="grid-template-columns: 40px 1fr 2fr 80px">
          <span class="chip" :class="index === 0 ? 'teal' : 'gray'">#{{ index + 1 }}</span>
          <span style="font-weight: 600">{{ loc.name }}</span>
          <el-progress :percentage="locationPercent(loc.count)" :show-text="false" :stroke-width="8" />
          <span style="color: #6b7280">{{ loc.count }} 条</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { lostApi, foundApi, statApi, catalogApi } from '../api'

const router = useRouter()
const overview = ref<any>({})
const recentLost = ref<any[]>([])
const recentFound = ref<any[]>([])
const categories = ref<any[]>([])
const trend = ref<any[]>([])
const locations = ref<any[]>([])
const categoryList = ref<any[]>([])
const locationList = ref<any[]>([])
const categoryChart = ref<HTMLElement>()
const trendChart = ref<HTMLElement>()
let chart1: echarts.ECharts | null = null
let chart2: echarts.ECharts | null = null

function goPublish(type: string) {
  router.push({ path: '/publish', query: { type } })
}

function openItem(type: string, id: number) {
  router.push(`/item/${type}/${id}`)
}

function categoryName(id: number) {
  return categoryList.value.find((c) => c.id === id)?.name || '未分类'
}

function locationName(id: number) {
  return locationList.value.find((l) => l.id === id)?.name || '未填写'
}

function formatTime(value: string) {
  if (!value) return '未填写'
  return value.replace('T', ' ').slice(0, 16)
}

function statusText(status: string) {
  const map: Record<string, string> = {
    OPEN: '进行中',
    MATCHED: '已匹配',
    CLAIMED: '已认领',
    HANDED: '已交接',
    CLOSED: '已关闭'
  }
  return map[status] || status
}

function statusType(status: string) {
  if (status === 'OPEN') return 'primary'
  if (status === 'HANDED' || status === 'CLAIMED') return 'success'
  return 'info'
}

function locationPercent(count: number) {
  const max = Math.max(...locations.value.map((l) => l.count), 1)
  return Math.round((count / max) * 100)
}

function renderCharts() {
  if (categoryChart.value) {
    chart1 = chart1 || echarts.init(categoryChart.value)
    chart1.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, data: ['失物', '拾得'] },
      grid: { left: 40, right: 16, top: 42, bottom: 24 },
      xAxis: { type: 'category', data: categories.value.map((c) => c.name), axisLabel: { interval: 0, rotate: 20 } },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        { name: '失物', type: 'bar', stack: 'total', data: categories.value.map((c) => c.lost), itemStyle: { color: '#2563eb', borderRadius: [4, 4, 0, 0] } },
        { name: '拾得', type: 'bar', stack: 'total', data: categories.value.map((c) => c.found), itemStyle: { color: '#0d9488', borderRadius: [4, 4, 0, 0] } }
      ]
    })
  }
  if (trendChart.value) {
    chart2 = chart2 || echarts.init(trendChart.value)
    chart2.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, data: ['失物', '拾得'] },
      grid: { left: 40, right: 16, top: 42, bottom: 24 },
      xAxis: { type: 'category', data: trend.value.map((t) => t.date.slice(5)), boundaryGap: false },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        { name: '失物', type: 'line', smooth: true, data: trend.value.map((t) => t.lost), areaStyle: { opacity: 0.12 }, itemStyle: { color: '#2563eb' } },
        { name: '拾得', type: 'line', smooth: true, data: trend.value.map((t) => t.found), areaStyle: { opacity: 0.12 }, itemStyle: { color: '#0d9488' } }
      ]
    })
  }
}

function onResize() {
  chart1?.resize()
  chart2?.resize()
}

onMounted(async () => {
  const [ov, lost, found, cats, trendData, locs, categoryData, locationData] = await Promise.all([
    statApi.overview().catch(() => ({})),
    lostApi.page({ page: 1, size: 5 }).catch(() => ({ records: [] })),
    foundApi.page({ page: 1, size: 5 }).catch(() => ({ records: [] })),
    statApi.categories().catch(() => []),
    statApi.trend().catch(() => []),
    statApi.locations().catch(() => []),
    catalogApi.categories().catch(() => []),
    catalogApi.locations().catch(() => [])
  ])
  overview.value = ov
  recentLost.value = (lost as any).records || []
  recentFound.value = (found as any).records || []
  categories.value = cats as any[]
  trend.value = trendData as any[]
  locations.value = locs as any[]
  categoryList.value = categoryData as any[]
  locationList.value = locationData as any[]
  await nextTick()
  renderCharts()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  chart1?.dispose()
  chart2?.dispose()
})
</script>
