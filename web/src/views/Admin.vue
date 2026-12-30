<template>
  <div>
    <div class="section-head">
      <div>
        <h2 style="margin: 0">管理后台</h2>
        <span style="font-size: 13px; color: #6b7280">身份认证、认领审核、举报与争议处理</span>
      </div>
      <el-button size="small" @click="loadAll">刷新数据</el-button>
    </div>

    <div class="card">
      <el-tabs v-model="tab">
        <el-tab-pane label="身份认证" name="verify">
          <el-table :data="verifications" size="small">
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="realName" label="姓名" width="100" />
            <el-table-column prop="college" label="学院" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="170">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <el-button size="small" type="success" link @click="reviewVerification(row, 'APPROVED')">通过</el-button>
                  <el-button size="small" type="danger" link @click="reviewVerification(row, 'REJECTED')">驳回</el-button>
                </template>
                <span v-else style="color: #cbd5e1">已处理</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="认领审核" name="claims">
          <el-table :data="claims" size="small">
            <el-table-column label="申请人" width="120">
              <template #default="{ row }">{{ row.claimant?.nickname }}</template>
            </el-table-column>
            <el-table-column label="拾得物">
              <template #default="{ row }">{{ row.foundItem?.title }}</template>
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
                <el-tag size="small" :type="statusType(row.claim.status)">{{ row.claim.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <template v-if="row.claim.status === 'PENDING'">
                  <el-button size="small" type="success" link @click="reviewClaim(row, true)">通过</el-button>
                  <el-button size="small" type="danger" link @click="reviewClaim(row, false)">驳回</el-button>
                </template>
                <span v-else style="color: #cbd5e1">已处理</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="举报处理" name="reports">
          <el-table :data="reports" size="small">
            <el-table-column prop="itemType" label="类型" width="90" />
            <el-table-column prop="itemId" label="记录 ID" width="90" />
            <el-table-column prop="reason" label="原因" width="130" />
            <el-table-column prop="detail" label="补充说明" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <el-button size="small" type="success" link @click="handleReport(row, 'HANDLED')">处理</el-button>
                  <el-button size="small" type="danger" link @click="handleReport(row, 'REJECTED')">驳回</el-button>
                </template>
                <span v-else style="color: #cbd5e1">已处理</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="争议处理" name="disputes">
          <el-table :data="disputes" size="small">
            <el-table-column prop="claimId" label="认领 ID" width="100" />
            <el-table-column prop="reason" label="争议原因" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="处理结果" show-overflow-tooltip>
              <template #default="{ row }">{{ row.result || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <template v-if="row.status !== 'RESOLVED' && row.status !== 'REJECTED'">
                  <el-button size="small" type="success" link @click="handleDispute(row, 'RESOLVED')">解决</el-button>
                  <el-button size="small" type="danger" link @click="handleDispute(row, 'REJECTED')">驳回</el-button>
                </template>
                <span v-else style="color: #cbd5e1">已处理</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="用户列表" name="users">
          <el-table :data="users" size="small">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="username" label="用户名" width="140" />
            <el-table-column prop="nickname" label="昵称" width="140" />
            <el-table-column prop="role" label="角色" width="100" />
            <el-table-column prop="status" label="状态" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, claimApi } from '../api'

const tab = ref('verify')
const verifications = ref<any[]>([])
const claims = ref<any[]>([])
const reports = ref<any[]>([])
const disputes = ref<any[]>([])
const users = ref<any[]>([])

function statusType(status: string) {
  if (status === 'PENDING' || status === 'OPEN' || status === 'PROCESSING') return 'warning'
  if (status === 'APPROVED' || status === 'HANDLED' || status === 'RESOLVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'info'
}

async function loadAll() {
  const [v, c, r, d, u] = await Promise.all([
    adminApi.verifications().catch(() => []),
    adminApi.claims().catch(() => []),
    adminApi.reports().catch(() => []),
    adminApi.disputes().catch(() => []),
    adminApi.users().catch(() => [])
  ])
  verifications.value = v as any[]
  claims.value = c as any[]
  reports.value = r as any[]
  disputes.value = d as any[]
  users.value = u as any[]
}

async function reviewVerification(row: any, status: string) {
  let remark = ''
  try {
    const result = await ElMessageBox.prompt('审核说明（可选）', status === 'APPROVED' ? '通过认证' : '驳回认证', {
      inputValue: ''
    })
    remark = result.value || ''
  } catch {
    return
  }
  await adminApi.reviewVerification(row.id, { status, remark })
  ElMessage.success('认证状态已更新')
  loadAll()
}

async function reviewClaim(row: any, approved: boolean) {
  let comment = ''
  try {
    const result = await ElMessageBox.prompt('审核意见', approved ? '通过认领' : '驳回认领', { inputValue: '' })
    comment = result.value || ''
  } catch {
    return
  }
  await claimApi.review(row.claim.id, { result: approved ? 'APPROVED' : 'REJECTED', comment })
  ElMessage.success('认领已处理')
  loadAll()
}

async function handleReport(row: any, status: string) {
  const { value } = await ElMessageBox.prompt('处理说明', '举报处理', { inputValue: '' }).catch(() => ({ value: '' } as any))
  await adminApi.handleReport(row.id, { status, handleRemark: value })
  ElMessage.success('举报已处理')
  loadAll()
}

async function handleDispute(row: any, status: string) {
  const { value } = await ElMessageBox.prompt('处理结果说明', '争议处理', { inputValue: '' }).catch(() => ({ value: '' } as any))
  await adminApi.handleDispute(row.id, { status, result: value })
  ElMessage.success('争议已处理')
  loadAll()
}

onMounted(loadAll)
</script>
