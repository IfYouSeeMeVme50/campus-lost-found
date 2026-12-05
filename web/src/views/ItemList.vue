<template>
  <div>
    <div class="section-head">
      <div>
        <h2 style="margin: 0">{{ isLost ? '失物招领' : '拾物登记' }}</h2>
        <span style="font-size: 13px; color: #6b7280">
          {{ isLost ? '失主发布的丢失信息，系统会自动匹配疑似拾得物' : '拾得者登记的物品，系统会自动推荐疑似失主' }}
        </span>
      </div>
      <el-button type="primary" round @click="router.push({ path: '/publish', query: { type: isLost ? 'lost' : 'found' } })">
        + 发布{{ isLost ? '失物' : '拾得' }}
      </el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索标题或描述关键词" clearable style="max-width: 280px" @keyup.enter="search">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 160px" @change="search">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px" @change="search">
        <el-option label="进行中" value="OPEN" />
        <el-option v-if="isLost" label="已匹配" value="MATCHED" />
        <el-option v-if="isLost" label="已认领" value="CLAIMED" />
        <el-option v-if="!isLost" label="已认领" value="CLAIMED" />
        <el-option v-if="!isLost" label="已交接" value="HANDED" />
      </el-select>
      <el-button @click="search">搜索</el-button>
      <span style="margin-left: auto; color: #9ca3af; font-size: 13px">共 {{ total }} 条</span>
    </div>

    <div v-if="loading" style="padding: 40px">
      <el-skeleton :rows="6" animated />
    </div>
    <div v-else-if="records.length === 0" class="card empty-state">
      <el-icon :size="42"><Box /></el-icon>
      <p>暂无符合条件的记录，换个关键词试试</p>
    </div>
    <div v-else class="grid-3">
      <div v-for="item in records" :key="item.id" class="item-card" @click="open(item)">
        <div class="item-cover">
          <img v-if="item.coverUrl" :src="item.coverUrl" :alt="item.title" />
          <span v-else>{{ isLost ? '失' : '拾' }}</span>
        </div>
        <div class="item-body">
          <div class="item-title">{{ item.title }}</div>
          <div class="item-desc">{{ item.description || '暂无详细描述' }}</div>
          <div style="display: flex; gap: 6px; flex-wrap: wrap">
            <el-tag size="small" effect="plain">{{ categoryName(item.categoryId) }}</el-tag>
            <el-tag size="small" effect="plain" type="info">{{ locationName(item.locationId) }}</el-tag>
          </div>
          <div class="item-meta">
            <span>{{ formatTime(isLost ? item.lostTime : item.foundTime) }}</span>
            <el-tag size="small" :type="statusType(item.status)">{{ statusText(item.status) }}</el-tag>
          </div>
        </div>
      </div>
    </div>

    <div class="pagination-row">
      <el-pagination
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { catalogApi, foundApi, lostApi } from '../api'

const props = defineProps<{ type: string }>()
const router = useRouter()
const isLost = computed(() => props.type !== 'found')
const loading = ref(false)
const records = ref<any[]>([])
const total = ref(0)
const categories = ref<any[]>([])
const locations = ref<any[]>([])
const query = reactive({ page: 1, size: 9, keyword: '', categoryId: undefined as any, status: '' })

function categoryName(id: number) {
  return categories.value.find((c) => c.id === id)?.name || '未分类'
}

function locationName(id: number) {
  return locations.value.find((l) => l.id === id)?.name || '未填写'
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
  if (status === 'CLAIMED' || status === 'HANDED') return 'success'
  return 'info'
}

function open(item: any) {
  router.push(`/item/${isLost.value ? 'lost' : 'found'}/${item.id}`)
}

async function load() {
  loading.value = true
  try {
    const api = isLost.value ? lostApi : foundApi
    const data: any = await api.page({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId || undefined,
      status: query.status || undefined
    })
    records.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

async function loadMeta() {
  const [cats, locs] = await Promise.all([catalogApi.categories(), catalogApi.locations()])
  categories.value = cats as any[]
  locations.value = locs as any[]
}

onMounted(async () => {
  await loadMeta()
  await load()
})

watch(
  () => props.type,
  async () => {
    query.page = 1
    query.keyword = ''
    query.categoryId = undefined
    query.status = ''
    await load()
  }
)
</script>
