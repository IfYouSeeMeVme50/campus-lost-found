<template>
  <div v-loading="loading">
    <el-button text @click="router.back()">← 返回列表</el-button>

    <div v-if="item" class="detail-layout" style="margin-top: 12px">
      <div>
        <div class="card">
          <div class="detail-cover">
            <el-carousel v-if="images.length > 0" height="340px" :interval="5000" indicator-position="outside">
              <el-carousel-item v-for="img in images" :key="img.id">
                <img :src="img.url" :alt="item.title" />
              </el-carousel-item>
            </el-carousel>
            <span v-else>{{ isLost ? '失' : '拾' }}</span>
          </div>

          <div class="detail-title">{{ item.title }}</div>
          <div style="display: flex; gap: 8px; flex-wrap: wrap">
            <el-tag>{{ categoryName(item.categoryId) }}</el-tag>
            <el-tag type="info" effect="plain">{{ locationName(item.locationId) }}</el-tag>
            <el-tag :type="statusType(item.status)">{{ statusText(item.status) }}</el-tag>
          </div>

          <div class="meta-list">
            <div class="meta-item">发布时间<b>{{ formatTime(item.createdAt) }}</b></div>
            <div class="meta-item">{{ isLost ? '丢失时间' : '拾得时间' }}<b>{{ formatTime(isLost ? item.lostTime : item.foundTime) }}</b></div>
            <div class="meta-item">浏览量<b>{{ item.viewCount ?? 0 }}</b></div>
            <div v-if="!isLost" class="meta-item">保管地点<b>{{ item.storagePlace || '未填写' }}</b></div>
            <div class="meta-item">联系方式<b>{{ auth.isLogin ? item.contact || '未填写' : '登录后可见' }}</b></div>
          </div>

          <h3 style="font-size: 15px; margin: 18px 0 8px">物品描述</h3>
          <p style="line-height: 1.9; color: #4b5563; margin: 0">{{ item.description || '暂无详细描述' }}</p>

          <div style="display: flex; gap: 10px; margin-top: 22px; flex-wrap: wrap">
            <el-button v-if="canClaim" type="primary" size="large" round @click="openClaim">发起认领</el-button>
            <el-button v-if="isOwner" type="warning" plain round @click="questionDialog = true">设置私密验证问题</el-button>
            <el-button v-if="auth.isLogin" plain round @click="reportDialog = true">举报信息</el-button>
            <el-button v-if="!auth.isLogin" type="primary" plain round @click="router.push('/login')">登录后联系</el-button>
          </div>
        </div>

        <div v-if="questions.length > 0 || isOwner" class="card" style="margin-top: 20px">
          <div class="card-title">
            <span>私密线索验证</span>
            <span class="chip teal">降低冒领风险</span>
          </div>
          <p style="color: #6b7280; font-size: 13px; margin-top: 0">
            通过物品隐藏特征提问，答案仅做哈希校验，不对外展示。
          </p>
          <div v-for="q in questions" :key="q.id" style="margin-bottom: 16px">
            <div style="font-size: 14px; font-weight: 600; margin-bottom: 8px">
              {{ q.question }}
              <span v-if="q.locked" style="color: #dc2626; font-weight: 400; font-size: 12px; margin-left: 8px">
                已锁定{{ q.lockedUntil ? '，' + String(q.lockedUntil).replace('T', ' ').slice(11, 16) + ' 后解锁' : '' }}
              </span>
              <span v-else style="color: #6b7280; font-weight: 400; font-size: 12px; margin-left: 8px">
                剩余 {{ q.remainingAttempts ?? q.maxAttempts }} 次
              </span>
            </div>
            <div style="display: flex; gap: 10px; max-width: 440px">
              <el-input v-model="answers[q.id]" :disabled="q.locked" placeholder="输入你的答案" @keyup.enter="verify(q)" />
              <el-button :disabled="q.locked" @click="verify(q)">验证</el-button>
            </div>
          </div>
          <el-alert
            v-if="questions.length === 0"
            type="info"
            :closable="false"
            title="尚未设置验证问题，建议拾得者设置隐藏特征问题。"
          />
        </div>
      </div>

      <div>
        <div class="card">
          <div class="card-title">
            <span>智能匹配</span>
            <span class="chip">双向推荐</span>
          </div>
          <div v-if="matches.length === 0" class="empty-state" style="padding: 30px 10px">
            暂无匹配结果
            <br />
            <span style="font-size: 12px">系统会根据类别、文本、时间与地点自动计算</span>
          </div>
          <div v-for="row in matches" :key="row.match.id" class="match-row">
            <div class="match-thumb">
              <img v-if="row.item.coverUrl" :src="row.item.coverUrl" :alt="row.item.title" />
              <span v-else>{{ isLost ? '拾' : '失' }}</span>
            </div>
            <div class="match-main">
              <div class="name" @click="goCounterpart(row.item.id)">{{ row.item.title }}</div>
              <div class="sub">
                {{ formatTime(isLost ? row.item.foundTime : row.item.lostTime) }} ·
                {{ locationName(row.item.locationId) }}
              </div>
              <div class="progress-block">
                <div class="progress-head">
                  <span>综合匹配度</span>
                  <b>{{ row.scorePercent }}%</b>
                </div>
                <el-progress
                  :percentage="Number(row.scorePercent)"
                  :show-text="false"
                  :stroke-width="8"
                  :color="scoreColor(row.scorePercent)"
                />
                <div style="font-size: 11px; color: #9ca3af; margin-top: 4px">
                  类别 {{ pct(row.match.categoryScore) }} · 文本 {{ pct(row.match.textScore) }} ·
                  时间 {{ pct(row.match.timeScore) }} · 地点 {{ pct(row.match.geoScore) }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-if="!isLost && auth.isLogin && !isOwner && item.status === 'OPEN'" class="card" style="margin-top: 20px">
          <div class="card-title">这是你的物品？</div>
          <p style="font-size: 13px; color: #6b7280; line-height: 1.8">
            提交认领申请后，拾得者会收到通知并在核实隐藏特征后审核。请勿虚假认领。
          </p>
          <el-button type="primary" style="width: 100%" @click="openClaim">提交认领申请</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="claimDialog" title="发起认领" width="460px">
      <el-form label-position="top">
        <el-form-item label="关联我的失物记录（可选）">
          <el-select v-model="claimForm.lostItemId" clearable placeholder="选择一条我发布的失物" style="width: 100%">
            <el-option v-for="l in myLost" :key="l.id" :label="l.title" :value="l.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="认领说明">
          <el-input
            v-model="claimForm.message"
            type="textarea"
            :rows="4"
            placeholder="描述物品隐藏特征或回答验证问题，帮助对方确认"
          />
        </el-form-item>
        <el-form-item label="凭证材料（可选，最多 3 张，单张不超过 5MB）">
          <div style="display: flex; gap: 12px; flex-wrap: wrap; align-items: center">
            <div v-for="(img, index) in claimEvidence" :key="img" style="position: relative">
              <img :src="img" style="width: 76px; height: 76px; object-fit: cover; border-radius: 10px; border: 1px solid #e5e7eb" />
              <el-button
                circle
                size="small"
                type="danger"
                style="position: absolute; top: -8px; right: -8px"
                @click="claimEvidence.splice(index, 1)"
              >
                ×
              </el-button>
            </div>
            <el-upload
              v-if="claimEvidence.length < 3"
              :show-file-list="false"
              :http-request="handleEvidenceUpload"
              accept="image/*"
              multiple
            >
              <div style="width: 76px; height: 76px; border: 1px dashed #cbd5e1; border-radius: 10px; display: grid; place-items: center; color: #94a3b8; cursor: pointer">
                <el-icon :size="20"><Plus /></el-icon>
              </div>
            </el-upload>
          </div>
          <div style="font-size: 12px; color: #9ca3af; margin-top: 6px">
            可上传购买凭证、物品细节照片或能证明归属的材料，仅审核双方可见。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="claimDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitClaim">提交申请</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="questionDialog" title="设置私密验证问题" width="460px">
      <el-form label-position="top">
        <el-form-item label="验证问题">
          <el-input v-model="questionForm.question" placeholder="如：物品里面有什么？" />
        </el-form-item>
        <el-form-item label="标准答案">
          <el-input v-model="questionForm.answer" placeholder="答案不对外展示，仅做哈希校验" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="questionDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitQuestion">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportDialog" title="举报信息" width="440px">
      <el-form label-position="top">
        <el-form-item label="举报原因">
          <el-select v-model="reportForm.reason" style="width: 100%">
            <el-option label="虚假信息" value="虚假信息" />
            <el-option label="涉嫌冒领" value="涉嫌冒领" />
            <el-option label="联系方式无效" value="联系方式无效" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportForm.detail" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  catalogApi,
  claimApi,
  foundApi,
  lostApi,
  questionApi,
  reportApi,
  uploadApi
} from '../api'
import { useAuthStore } from '../store/auth'

const props = defineProps<{ type: string; id: string }>()
const router = useRouter()
const auth = useAuthStore()

const isLost = computed(() => props.type !== 'found')
const loading = ref(false)
const submitting = ref(false)
const item = ref<any>(null)
const images = ref<any[]>([])
const matches = ref<any[]>([])
const questions = ref<any[]>([])
const answers = reactive<Record<string, string>>({})
const categories = ref<any[]>([])
const locations = ref<any[]>([])

const claimDialog = ref(false)
const questionDialog = ref(false)
const reportDialog = ref(false)
const myLost = ref<any[]>([])
const claimEvidence = ref<string[]>([])
const claimForm = reactive({ lostItemId: undefined as any, message: '' })
const questionForm = reactive({ question: '', answer: '' })
const reportForm = reactive({ reason: '虚假信息', detail: '' })

const isOwner = computed(() => !!item.value && auth.user?.id === item.value.userId)
const canClaim = computed(
  () => !isLost.value && auth.isLogin && !isOwner.value && item.value?.status === 'OPEN'
)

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

function pct(value: number) {
  return Math.round((value || 0) * 100) + '%'
}

function scoreColor(score: number) {
  if (score >= 70) return '#0d9488'
  if (score >= 45) return '#2563eb'
  return '#f59e0b'
}

function goCounterpart(id: number) {
  router.push(`/item/${isLost.value ? 'found' : 'lost'}/${id}`)
}

async function load() {
  loading.value = true
  try {
    const [detail, cats, locs] = await Promise.all([
      isLost.value ? lostApi.detail(props.id) : foundApi.detail(props.id),
      catalogApi.categories(),
      catalogApi.locations()
    ])
    const data: any = detail
    item.value = data.item
    images.value = data.images || []
    matches.value = data.matches || []
    categories.value = cats as any[]
    locations.value = locs as any[]
    try {
      questions.value = (await questionApi.list(isLost.value ? 'LOST' : 'FOUND', props.id)) as any[]
    } catch {
      questions.value = []
    }
  } finally {
    loading.value = false
  }
}

async function openClaim() {
  if (!auth.isLogin) {
    router.push('/login')
    return
  }
  claimForm.message = ''
  claimForm.lostItemId = undefined
  claimEvidence.value = []
  try {
    const data: any = await lostApi.mine({ page: 1, size: 50 })
    myLost.value = data.records || []
  } catch {
    myLost.value = []
  }
  claimDialog.value = true
}

async function handleEvidenceUpload(options: any) {
  try {
    const data: any = await uploadApi.upload(options.file)
    if (claimEvidence.value.length >= 3) {
      ElMessage.warning('最多上传 3 张凭证图片')
      return
    }
    claimEvidence.value.push(data.url)
  } catch {
    // 上传错误已由请求拦截器提示
  }
}

async function submitClaim() {
  submitting.value = true
  try {
    await claimApi.create({
      foundItemId: Number(props.id),
      lostItemId: claimForm.lostItemId || null,
      message: claimForm.message,
      evidenceImages: claimEvidence.value
    })
    ElMessage.success('认领申请已提交，等待拾得者审核')
    claimDialog.value = false
    router.push('/my')
  } finally {
    submitting.value = false
  }
}

async function verify(question: any) {
  const answer = answers[question.id]
  if (!answer) {
    ElMessage.warning('请输入答案')
    return
  }
  const result: any = await questionApi.answer(question.id, answer)
  question.remainingAttempts = result.remainingAttempts
  question.locked = result.locked
  question.lockedUntil = result.lockedUntil
  if (result.correct) {
    ElMessage.success('验证通过，请继续提交认领申请')
  } else if (result.locked) {
    ElMessage.error(result.message || '验证已锁定，请稍后再试')
  } else {
    ElMessage.error(result.message || '答案不正确，请再试一次')
  }
}

async function submitQuestion() {
  if (!questionForm.question || !questionForm.answer) {
    ElMessage.warning('请填写问题和答案')
    return
  }
  submitting.value = true
  try {
    await questionApi.create({
      itemType: isLost.value ? 'LOST' : 'FOUND',
      itemId: Number(props.id),
      question: questionForm.question,
      answer: questionForm.answer
    })
    ElMessage.success('验证问题已保存')
    questionDialog.value = false
    questionForm.question = ''
    questionForm.answer = ''
    questions.value = (await questionApi.list(isLost.value ? 'LOST' : 'FOUND', props.id)) as any[]
  } finally {
    submitting.value = false
  }
}

async function submitReport() {
  submitting.value = true
  try {
    await reportApi.create({
      itemType: isLost.value ? 'LOST' : 'FOUND',
      itemId: Number(props.id),
      reason: reportForm.reason,
      detail: reportForm.detail
    })
    ElMessage.success('举报已提交，管理员会尽快处理')
    reportDialog.value = false
    reportForm.detail = ''
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
