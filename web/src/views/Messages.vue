<template>
  <div>
    <div class="section-head">
      <div>
        <h2 style="margin: 0">站内消息</h2>
        <span style="font-size: 13px; color: #6b7280">与失主或拾得者直接沟通，避免公开联系方式</span>
      </div>
      <el-button size="small" @click="loadConversations">刷新</el-button>
    </div>

    <div class="chat-shell">
      <div class="chat-list">
        <div v-if="conversations.length === 0" class="empty-state" style="padding: 40px 16px">
          暂无会话<br />
          <span style="font-size: 12px">在物品详情页联系对方即可开始</span>
        </div>
        <div
          v-for="c in conversations"
          :key="c.userId"
          class="chat-item"
          :class="{ active: activeUser?.userId === c.userId }"
          @click="select(c)"
        >
          <div class="name">
            <span>{{ c.nickname }}</span>
            <el-badge v-if="c.unread > 0" :value="c.unread" />
          </div>
          <div class="preview">{{ c.lastContent }}</div>
        </div>
      </div>

      <div class="chat-panel">
        <div class="chat-head">
          {{ activeUser ? activeUser.nickname : '选择会话' }}
        </div>
        <div ref="chatBody" class="chat-body">
          <div v-if="!activeUser" class="empty-state" style="margin: auto">
            暂无会话，请从物品详情发起沟通
          </div>
          <div
            v-for="m in messages"
            :key="m.id"
            class="bubble"
            :class="{ mine: m.fromUserId === auth.user?.id, other: m.fromUserId !== auth.user?.id }"
          >
            {{ m.content }}
          </div>
        </div>
        <div class="chat-input">
          <el-input
            v-model="content"
            placeholder="输入消息，Enter 发送"
            :disabled="!activeUser"
            @keyup.enter="send"
          />
          <el-button type="primary" :disabled="!activeUser" @click="send">发送</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { messageApi } from '../api'
import { useAuthStore } from '../store/auth'

const auth = useAuthStore()
const conversations = ref<any[]>([])
const activeUser = ref<any>(null)
const messages = ref<any[]>([])
const content = ref('')
const chatBody = ref<HTMLElement>()

async function loadConversations() {
  conversations.value = (await messageApi.conversations()) as any[]
}

async function select(c: any) {
  activeUser.value = c
  messages.value = (await messageApi.withUser(c.userId)) as any[]
  c.unread = 0
  await nextTick()
  if (chatBody.value) {
    chatBody.value.scrollTop = chatBody.value.scrollHeight
  }
}

async function send() {
  if (!content.value.trim() || !activeUser.value) return
  await messageApi.send({ toUserId: activeUser.value.userId, content: content.value.trim() })
  content.value = ''
  await select(activeUser.value)
  await loadConversations()
}

onMounted(async () => {
  try {
    await loadConversations()
    if (conversations.value.length > 0) {
      await select(conversations.value[0])
    }
  } catch {
    ElMessage.error('消息加载失败')
  }
})
</script>
