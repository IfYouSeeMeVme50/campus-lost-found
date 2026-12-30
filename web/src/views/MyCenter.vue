<template>
  <div>
    <div class="section-head">
      <div>
        <h2 style="margin: 0">个人中心</h2>
        <span style="font-size: 13px; color: #6b7280">管理发布记录、认领审核、交接预约与校园认证</span>
      </div>
    </div>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="我的发布" name="posts">
          <div class="section-head" style="margin-top: 10px">
            <h3 style="margin: 0; font-size: 15px">失物记录</h3>
            <el-button size="small" @click="router.push({ path: '/publish', query: { type: 'lost' } })">+ 发布失物</el-button>
          </div>
          <el-table :data="myLost" size="small">
            <el-table-column label="物品">
              <template #default="{ row }">
                <a style="color: #2563eb; cursor: pointer" @click="router.push(`/item/lost/${row.id}`)">{{ row.title }}</a>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="时间" width="160">
              <template #default="{ row }">{{ formatTime(row.lostTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button size="small" type="danger" link @click="removeItem('lost', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="section-head" style="margin-top: 22px">
            <h3 style="margin: 0; font-size: 15px">拾得记录</h3>
            <el-button size="small" @click="router.push({ path: '/publish', query: { type: 'found' } })">+ 登记拾得</el-button>
          </div>
          <el-table :data="myFound" size="small">
            <el-table-column label="物品">
              <template #default="{ row }">
                <a style="color: #0d9488; cursor: pointer" @click="router.push(`/item/found/${row.id}`)">{{ row.title }}</a>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="时间" width="160">
              <template #default="{ row }">{{ formatTime(row.foundTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button size="small" type="danger" link @click="removeItem('found', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的认领" name="claims">
          <el-table :data="myClaims" size="small">
            <el-table-column label="拾得物">
              <template #default="{ row }">{{ row.foundItem?.title || '-' }}</template>
            </el-table-column>
            <el-table-column label="说明" show-overflow-tooltip>
              <template #default="{ row }">{{ row.claim.message }}</template>
            </el-table-column>
            <el-table-column label="凭证" width="130">
              <template #default="{ row }">
                <div v-if="row.evidence && row.evidence.length" style="display: flex; gap: 4px">
                  <el-image
                    v-for="(img, i) in row.evidence"
                    :key="img"
                    :src="img"
                    :preview-src-list="row.evidence"
                    :initial-index="i"
                    fit="cover"
                    style="width: 34px; height: 34px; border-radius: 6px"
                  />
                </div>
                <span v-else style="color: #cbd5e1">无</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.claim.status)">{{ claimStatusText(row.claim.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button
                  v-if="row.claim.status === 'APPROVED'"
                  size="small"
                  type="primary"
                  link
                  @click="openAppointment(row)"
                >
                  预约交接
                </el-button>
                <span v-else style="color: #cbd5e1">-</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="收到的认领" name="received">
          <el-table :data="receivedClaims" size="small">
            <el-table-column label="申请人">
              <template #default="{ row }">{{ row.claimant?.nickname || row.claimant?.username }}</template>
            </el-table-column>
            <el-table-column label="拾得物">
              <template #default="{ row }">
                <a style="color: #2563eb; cursor: pointer" @click="router.push(`/item/found/${row.foundItem?.id}`)">
                  {{ row.foundItem?.title }}
                </a>
              </template>
            </el-table-column>
            <el-table-column label="认领说明" show-overflow-tooltip>
              <template #default="{ row }">{{ row.claim.message }}</template>
            </el-table-column>
            <el-table-column label="凭证" width="130">
              <template #default="{ row }">
                <div v-if="row.evidence && row.evidence.length" style="display: flex; gap: 4px">
                  <el-image
                    v-for="(img, i) in row.evidence"
                    :key="img"
                    :src="img"
                    :preview-src-list="row.evidence"
                    :initial-index="i"
                    fit="cover"
                    style="width: 34px; height: 34px; border-radius: 6px"
                  />
                </div>
                <span v-else style="color: #cbd5e1">无</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.claim.status)">{{ claimStatusText(row.claim.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <template v-if="row.claim.status === 'PENDING'">
                  <el-button size="small" type="success" link @click="review(row, true)">通过</el-button>
                  <el-button size="small" type="danger" link @click="review(row, false)">驳回</el-button>
                </template>
                <span v-else style="color: #cbd5e1">已处理</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="交接预约" name="appointments">
          <el-table :data="appointments" size="small">
            <el-table-column label="物品">
              <template #default="{ row }">{{ row.foundItem?.title || '-' }}</template>
            </el-table-column>
            <el-table-column label="地点">
              <template #default="{ row }">{{ row.location?.name || '待定' }}</template>
            </el-table-column>
            <el-table-column label="预约时间" width="160">
              <template #default="{ row }">{{ formatTime(row.appointment.appointTime) }}</template>
            </el-table-column>
            <el-table-column label="交接码" width="90">
              <template #default="{ row }">{{ row.appointment.handoverCode || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.appointment.status)">
                  {{ appointmentStatusText(row.appointment.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <template v-if="row.appointment.status === 'PENDING'">
                  <el-button size="small" type="success" link @click="changeAppointment(row, 'CONFIRMED')">确认</el-button>
                  <el-button size="small" type="danger" link @click="changeAppointment(row, 'CANCELED')">取消</el-button>
                </template>
                <el-button
                  v-if="row.appointment.status !== 'DONE' && row.appointment.status !== 'CANCELED'"
                  size="small"
                  type="primary"
                  link
                  @click="openHandover(row)"
                >
                  完成交接
                </el-button>
                <span v-if="row.appointment.status === 'DONE'" style="color: #0d9488">已完成</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="校园认证" name="verify">
          <div style="max-width: 460px">
            <el-alert
              v-if="verification"
              :type="verification.status === 'APPROVED' ? 'success' : verification.status === 'REJECTED' ? 'error' : 'warning'"
              :closable="false"
              show-icon
              style="margin-bottom: 18px"
              :title="`当前认证状态：${verifyStatusText(verification.status)}`"
            />
            <el-form label-position="top">
              <el-form-item label="学号">
                <el-input v-model="verifyForm.studentNo" placeholder="如 20230001" />
              </el-form-item>
              <el-form-item label="真实姓名">
                <el-input v-model="verifyForm.realName" />
              </el-form-item>
              <el-form-item label="学院">
                <el-input v-model="verifyForm.college" placeholder="如 计算机学院" />
              </el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitVerify">提交认证</el-button>
            </el-form>
            <p style="font-size: 12px; color: #9ca3af; line-height: 1.8; margin-top: 14px">
              校园身份认证为模拟实现：提交后由管理员在后台审核，用于开题演示与认领可信度提升，不接入真实校园统一认证。
            </p>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="appointmentDialog" title="预约交接" width="460px">
      <el-form label-position="top">
        <el-form-item label="交接地点">
          <el-select v-model="appointmentForm.locationId" placeholder="选择校园地点" style="width: 100%">
            <el-option v-for="l in locations" :key="l.id" :label="l.name" :value="l.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="预约时间">
          <el-date-picker
            v-model="appointmentForm.appointTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="appointmentForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appointmentDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAppointment">提交预约</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handoverDialog" title="完成交接" width="420px">
      <p style="font-size: 13px; color: #6b7280">请与对方核对交接码后输入，确认后物品状态将更新为已交接。</p>
      <el-input v-model="handoverCode" placeholder="6 位交接码" maxlength="6" />
      <template #footer>
        <el-button @click="handoverDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitHandover">确认交接</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  appointmentApi,
  authApi,
  catalogApi,
  claimApi,
  foundApi,
  lostApi
} from '../api'

const router = useRouter()
const tab = ref('posts')
const submitting = ref(false)
const myLost = ref<any[]>([])
const myFound = ref<any[]>([])
const myClaims = ref<any[]>([])
const receivedClaims = ref<any[]>([])
const appointments = ref<any[]>([])
const locations = ref<any[]>([])
const verification = ref<any>(null)

const verifyForm = reactive({ studentNo: '', realName: '', college: '' })
const appointmentDialog = ref(false)
const appointmentForm = reactive({
  claimId: undefined as any,
  locationId: undefined as any,
  appointTime: '',
  remark: ''
})
const handoverDialog = ref(false)
const handoverCode = ref('')
const handoverId = ref<any>(null)

function formatTime(value: string) {
  if (!value) return '-'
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
  if (status === 'OPEN' || status === 'PENDING') return 'primary'
  if (status === 'APPROVED' || status === 'CLAIMED' || status === 'HANDED' || status === 'DONE' || status === 'COMPLETED') return 'success'
  if (status === 'REJECTED' || status === 'CANCELED') return 'danger'
  return 'info'
}

function claimStatusText(status: string) {
  const map: Record<string, string> = {
    PENDING: '待审核',
    APPROVED: '已通过',
    REJECTED: '已驳回',
    COMPLETED: '已完成',
    CANCELED: '已取消'
  }
  return map[status] || status
}

function appointmentStatusText(status: string) {
  const map: Record<string, string> = {
    PENDING: '待确认',
    CONFIRMED: '已确认',
    DONE: '已完成',
    CANCELED: '已取消'
  }
  return map[status] || status
}

function verifyStatusText(status: string) {
  const map: Record<string, string> = {
    PENDING: '待审核',
    APPROVED: '已通过',
    REJECTED: '已驳回'
  }
  return map[status] || status
}

async function loadAll() {
  const [lost, found, claims, received, appoints, locs, me] = await Promise.all([
    lostApi.mine({ page: 1, size: 50 }).catch(() => ({ records: [] })),
    foundApi.mine({ page: 1, size: 50 }).catch(() => ({ records: [] })),
    claimApi.mine().catch(() => []),
    claimApi.received().catch(() => []),
    appointmentApi.mine().catch(() => []),
    catalogApi.locations().catch(() => []),
    authApi.me().catch(() => null)
  ])
  myLost.value = (lost as any).records || []
  myFound.value = (found as any).records || []
  myClaims.value = claims as any[]
  receivedClaims.value = received as any[]
  appointments.value = appoints as any[]
  locations.value = locs as any[]
  const meData: any = me
  verification.value = meData?.verification || null
  if (verification.value) {
    verifyForm.studentNo = verification.value.studentNo || ''
    verifyForm.realName = verification.value.realName || ''
    verifyForm.college = verification.value.college || ''
  }
}

async function removeItem(type: string, row: any) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  if (type === 'lost') {
    await lostApi.remove(row.id)
  } else {
    await foundApi.remove(row.id)
  }
  ElMessage.success('已删除')
  loadAll()
}

async function review(row: any, approved: boolean) {
  let comment = ''
  try {
    const result = await ElMessageBox.prompt(
      approved ? '可填写审核说明（可选）' : '请填写驳回原因',
      approved ? '通过认领' : '驳回认领',
      { inputPlaceholder: '审核意见', inputValue: '' }
    )
    comment = result.value || ''
  } catch {
    return
  }
  await claimApi.review(row.claim.id, { result: approved ? 'APPROVED' : 'REJECTED', comment })
  ElMessage.success(approved ? '已通过认领' : '已驳回认领')
  loadAll()
}

function openAppointment(row: any) {
  appointmentForm.claimId = row.claim.id
  appointmentForm.locationId = undefined
  appointmentForm.appointTime = ''
  appointmentForm.remark = ''
  appointmentDialog.value = true
}

async function submitAppointment() {
  if (!appointmentForm.locationId || !appointmentForm.appointTime) {
    ElMessage.warning('请选择地点和时间')
    return
  }
  submitting.value = true
  try {
    await appointmentApi.create({ ...appointmentForm })
    ElMessage.success('预约已提交')
    appointmentDialog.value = false
    loadAll()
  } finally {
    submitting.value = false
  }
}

async function changeAppointment(row: any, status: string) {
  await appointmentApi.status(row.appointment.id, status)
  ElMessage.success('预约状态已更新')
  loadAll()
}

function openHandover(row: any) {
  handoverId.value = row.appointment.id
  handoverCode.value = row.appointment.handoverCode || ''
  handoverDialog.value = true
}

async function submitHandover() {
  if (!handoverCode.value) {
    ElMessage.warning('请输入交接码')
    return
  }
  submitting.value = true
  try {
    await appointmentApi.handover(handoverId.value, handoverCode.value)
    ElMessage.success('交接完成，感谢使用拾光')
    handoverDialog.value = false
    loadAll()
  } finally {
    submitting.value = false
  }
}

async function submitVerify() {
  if (!verifyForm.studentNo || !verifyForm.realName) {
    ElMessage.warning('请填写学号和姓名')
    return
  }
  submitting.value = true
  try {
    await authApi.verify(verifyForm)
    ElMessage.success('认证信息已提交，等待管理员审核')
    loadAll()
  } finally {
    submitting.value = false
  }
}

onMounted(loadAll)
</script>
