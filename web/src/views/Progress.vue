<template>
  <div>
    <div class="section-head">
      <div>
        <h2 style="margin: 0">开发进度看板</h2>
        <span style="font-size: 13px; color: #6b7280">
          数据源 web/public/progress.json · 每轮编程结束自动更新并推送
        </span>
      </div>
      <div style="text-align: right; font-size: 12px; color: #9ca3af">
        最近更新<br />{{ formatTime(data.updatedAt) }}
      </div>
    </div>

    <el-alert v-if="error" type="error" :closable="false" show-icon :title="error" style="margin-bottom: 16px" />

    <div class="card">
      <div class="progress-hero">
        <el-progress type="dashboard" :percentage="data.overall || 0" :width="190" :stroke-width="14" :color="progressColor">
          <template #default>
            <div style="font-size: 38px; font-weight: 800; color: #172033">{{ data.overall || 0 }}%</div>
            <div style="font-size: 12px; color: #6b7280; letter-spacing: 1px">总体完成度</div>
          </template>
        </el-progress>
        <div>
          <h3 style="margin: 0 0 8px">
            开题版本目标 {{ data.target || 67 }}% · 答辩时间 {{ data.deadline || '2026-12-26 至 2027-01-02' }}
          </h3>
          <p style="color: #6b7280; font-size: 13px; line-height: 1.8; margin-top: 0">
            总体完成度 = Σ（模块完成度 × 权重）。进度值在每轮编程结束由 AI 依据实际交付更新，随代码一起提交，
            异地电脑 <code>git pull</code> 后刷新本页即可看到最新进度。
          </p>
          <div class="grid-3" style="grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px">
            <div v-for="p in data.phases" :key="p.id" style="background: #f8fafc; border-radius: 12px; padding: 12px 14px">
              <div style="display: flex; justify-content: space-between; font-size: 12px; margin-bottom: 6px">
                <span>{{ p.name }}</span>
                <b>{{ p.percent }}%</b>
              </div>
              <el-progress :percentage="p.percent" :show-text="false" :stroke-width="6" :color="progressColor" />
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="card" style="margin-top: 20px">
      <div class="card-title">
        <span>功能模块进度</span>
        <span class="chip">权重合计 100%</span>
      </div>
      <div class="module-row" style="font-size: 12px; color: #9ca3af; font-weight: 600">
        <span>编号</span>
        <span>模块 / 说明</span>
        <span class="module-bar">进度</span>
        <span>完成度</span>
        <span class="module-status">状态</span>
      </div>
      <div v-for="m in data.modules" :key="m.id" class="module-row">
        <span class="chip" :class="m.percent >= 80 ? 'teal' : m.percent < 40 ? 'amber' : ''">{{ m.id }}</span>
        <div>
          <div style="font-weight: 600">{{ m.name }}</div>
          <div style="font-size: 11px; color: #9ca3af; margin-top: 2px">权重 {{ m.weight }}% · {{ m.note }}</div>
        </div>
        <div class="module-bar">
          <el-progress :percentage="m.percent" :show-text="false" :stroke-width="8" :color="progressColor" />
        </div>
        <b>{{ m.percent }}%</b>
        <span class="module-status">
          <el-tag size="small" :type="tagType(m.status)">{{ m.status }}</el-tag>
        </span>
      </div>
    </div>

    <div class="grid-2" style="margin-top: 20px">
      <div class="card">
        <div class="card-title">里程碑</div>
        <el-timeline style="padding-left: 4px">
          <el-timeline-item
            v-for="ms in data.milestones"
            :key="ms.id"
            :timestamp="ms.date"
            placement="top"
            :color="ms.percent >= 100 ? '#0d9488' : ms.percent > 0 ? '#2563eb' : '#cbd5e1'"
          >
            <div style="display: flex; justify-content: space-between; align-items: center; gap: 10px">
              <b style="font-size: 14px">{{ ms.name }}</b>
              <el-tag size="small" :type="tagType(ms.status)">{{ ms.percent }}%</el-tag>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
      <div class="card">
        <div class="card-title">完成度趋势</div>
        <div ref="historyChart" style="height: 320px"></div>
      </div>
    </div>

    <div class="grid-2" style="margin-top: 20px">
      <div class="card">
        <div class="card-title">下一轮任务</div>
        <div v-for="(task, i) in data.next" :key="i" style="display: flex; gap: 10px; padding: 10px 0; border-bottom: 1px dashed #eef2f7">
          <span class="chip">{{ i + 1 }}</span>
          <span style="font-size: 13px; line-height: 1.7">{{ task }}</span>
        </div>
      </div>
      <div class="card">
        <div class="card-title">更新记录</div>
        <div v-for="(log, i) in data.changelog" :key="i" style="display: flex; gap: 10px; padding: 10px 0; border-bottom: 1px dashed #eef2f7">
          <el-icon color="#0d9488"><CircleCheck /></el-icon>
          <span style="font-size: 13px; line-height: 1.7">{{ log }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'

const data = ref<any>({ phases: [], modules: [], milestones: [], history: [], next: [], changelog: [] })
const error = ref('')
const historyChart = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

function progressColor(percentage: number) {
  if (percentage >= 80) return '#0d9488'
  if (percentage >= 50) return '#2563eb'
  if (percentage >= 25) return '#f59e0b'
  return '#ef4444'
}

function tagType(status: string) {
  if (status === '已完成' || status === '已通过') return 'success'
  if (status === '进行中') return 'primary'
  if (status === '待完善') return 'warning'
  return 'info'
}

function formatTime(value: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

function renderHistory() {
  if (!historyChart.value) return
  chart = chart || echarts.init(historyChart.value)
  chart.setOption({
    tooltip: { trigger: 'axis', formatter: '{b}<br/>总体进度：{c}%' },
    grid: { left: 44, right: 20, top: 24, bottom: 30 },
    xAxis: { type: 'category', data: data.value.history.map((h: any) => h.date) },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
    series: [
      {
        type: 'line',
        smooth: true,
        data: data.value.history.map((h: any) => h.overall),
        symbolSize: 9,
        lineStyle: { width: 3, color: '#2563eb' },
        itemStyle: { color: '#2563eb' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(37,99,235,0.28)' },
            { offset: 1, color: 'rgba(37,99,235,0.02)' }
          ])
        }
      }
    ]
  })
}

function onResize() {
  chart?.resize()
}

onMounted(async () => {
  try {
    const response = await fetch(`${import.meta.env.BASE_URL}progress.json?t=${Date.now()}`)
    if (!response.ok) throw new Error('progress.json 加载失败')
    data.value = await response.json()
  } catch (e: any) {
    error.value = '进度数据加载失败：' + (e?.message || '未知错误')
  }
  await nextTick()
  renderHistory()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  chart?.dispose()
})
</script>
