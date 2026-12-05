<template>
  <div style="max-width: 860px; margin: 0 auto">
    <div class="section-head">
      <div>
        <h2 style="margin: 0">发布信息</h2>
        <span style="font-size: 13px; color: #6b7280">发布后系统会立即运行时空筛选与多因素匹配</span>
      </div>
    </div>

    <div class="card">
      <el-radio-group v-model="form.type" size="large" style="margin-bottom: 22px" @change="onTypeChange">
        <el-radio-button label="lost">我丢失了物品</el-radio-button>
        <el-radio-button label="found">我拾到了物品</el-radio-button>
      </el-radio-group>

      <el-form label-position="top">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="120" show-word-limit :placeholder="form.type === 'lost' ? '如：校园卡丢失（李同学）' : '如：图书馆捡到校园卡'" />
        </el-form-item>

        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px">
          <el-form-item label="物品分类" required>
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item :label="form.type === 'lost' ? '丢失地点' : '拾得地点'" required>
            <el-select v-model="form.locationId" placeholder="请选择校园地点" style="width: 100%">
              <el-option v-for="l in locations" :key="l.id" :label="l.name" :value="l.id" />
            </el-select>
          </el-form-item>
        </div>

        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px">
          <el-form-item :label="form.type === 'lost' ? '丢失时间' : '拾得时间'" required>
            <el-date-picker
              v-model="form.time"
              type="datetime"
              placeholder="选择时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item :label="form.type === 'lost' ? '联系方式' : '保管地点'">
            <el-input
              v-if="form.type === 'lost'"
              v-model="form.contact"
              placeholder="微信 / 手机 / QQ"
            />
            <el-input v-else v-model="form.storagePlace" placeholder="如：图书馆一楼服务台" />
          </el-form-item>
        </div>

        <el-form-item v-if="form.type === 'found'" label="联系方式">
          <el-input v-model="form.contact" placeholder="微信 / 手机 / QQ，或提示通过站内私信联系" />
        </el-form-item>

        <el-form-item label="物品描述">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="800"
            show-word-limit
            placeholder="描述颜色、品牌、外观特征、内含物品等。建议保留一个隐藏特征用于认领验证。"
          />
        </el-form-item>

        <el-form-item label="物品图片（可选，最多 4 张，单张不超过 5MB）">
          <div style="display: flex; gap: 12px; flex-wrap: wrap; align-items: center">
            <div v-for="(img, index) in images" :key="img" style="position: relative">
              <img :src="img" style="width: 96px; height: 96px; object-fit: cover; border-radius: 12px; border: 1px solid #e5e7eb" />
              <el-button
                circle
                size="small"
                type="danger"
                style="position: absolute; top: -8px; right: -8px"
                @click="images.splice(index, 1)"
              >
                ×
              </el-button>
            </div>
            <el-upload
              v-if="images.length < 4"
              :show-file-list="false"
              :http-request="handleUpload"
              accept="image/*"
              multiple
            >
              <div style="width: 96px; height: 96px; border: 1px dashed #cbd5e1; border-radius: 12px; display: grid; place-items: center; color: #94a3b8; cursor: pointer">
                <el-icon :size="22"><Plus /></el-icon>
              </div>
            </el-upload>
          </div>
        </el-form-item>

        <el-alert
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 18px"
          title="隐私提示：公开信息请勿填写物品的全部隐藏特征，可在发布后设置私密验证问题。"
        />

        <div style="display: flex; gap: 12px">
          <el-button type="primary" size="large" :loading="submitting" @click="submit">立即发布</el-button>
          <el-button size="large" @click="router.back()">取消</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { catalogApi, foundApi, lostApi, uploadApi } from '../api'

const route = useRoute()
const router = useRouter()
const categories = ref<any[]>([])
const locations = ref<any[]>([])
const images = ref<string[]>([])
const submitting = ref(false)

function nowString() {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}:00`
}

const form = reactive({
  type: (route.query.type as string) === 'found' ? 'found' : 'lost',
  title: '',
  categoryId: undefined as any,
  locationId: undefined as any,
  time: nowString(),
  description: '',
  contact: '',
  storagePlace: ''
})

function onTypeChange() {
  form.storagePlace = ''
}

async function handleUpload(options: any) {
  try {
    const data: any = await uploadApi.upload(options.file)
    if (images.value.length >= 4) {
      ElMessage.warning('最多上传 4 张图片')
      return
    }
    images.value.push(data.url)
  } catch {
    // interceptor already shows error
  }
}

async function submit() {
  if (!form.title || !form.categoryId || !form.locationId || !form.time) {
    ElMessage.warning('请填写标题、分类、地点和时间')
    return
  }
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      categoryId: form.categoryId,
      locationId: form.locationId,
      description: form.description,
      time: form.time,
      contact: form.contact,
      storagePlace: form.type === 'found' ? form.storagePlace : undefined,
      images: images.value
    }
    const data: any = form.type === 'lost' ? await lostApi.create(payload) : await foundApi.create(payload)
    ElMessage.success('发布成功，已自动运行智能匹配')
    router.push(`/item/${form.type}/${data.id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const [cats, locs] = await Promise.all([catalogApi.categories(), catalogApi.locations()])
  categories.value = cats as any[]
  locations.value = locs as any[]
})
</script>
