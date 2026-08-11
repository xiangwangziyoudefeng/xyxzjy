<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'

import { registerUser } from '@/api/user'
import type { RegisterPayload } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { isDemoMode } from '@/config/runtime'
import { useUserStore } from '@/stores/user'
import type { UserProfile } from '@/types/api'

interface RegisterForm extends RegisterPayload {
  confirmPassword: string
}

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive<RegisterForm>({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  school: '',
  email: '',
})

const rules: FormRules<RegisterForm> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{4,32}$/, message: '须为4-32位字母、数字或下划线', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 64, message: '密码长度须为8-64位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur',
    },
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  school: [{ required: true, message: '请输入学校', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
  ],
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    if (isDemoMode) {
      const now = new Date().toISOString()
      const profile: UserProfile = {
        id: `demo-user-${Date.now()}`,
        username: form.username,
        nickname: form.nickname,
        school: form.school,
        email: form.email,
        avatarUrl: null,
        bio: '校园二手交易平台体验用户',
        role: 'USER',
        createTime: now,
        updateTime: now,
      }
      userStore.loginDemo(profile)
      ElMessage.success('账号创建成功')
      await router.replace('/profile')
      return
    }
    const { confirmPassword: _confirmPassword, ...payload } = form
    await registerUser(payload)
    ElMessage.success('注册成功，请登录')
    await router.replace('/login')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '注册失败，请稍后重试'))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="auth-shell auth-shell-wide" aria-labelledby="register-title">
    <aside class="auth-story">
      <span class="auth-story-badge">JOIN YOUR CAMPUS</span>
      <h2>一件闲置，<br />开启一次友好的相遇。</h2>
      <p>完善校园信息，让每一次沟通更真诚、更高效。</p>
      <ul><li>同校好物快速搜索</li><li>发布与订单一站管理</li><li>JWT 保护账号安全</li></ul>
    </aside>
    <div class="auth-card auth-card-wide">
      <div class="auth-heading">
        <p class="eyebrow">加入校园循环</p>
        <h1 id="register-title">创建账号</h1>
        <p>使用真实校园信息，建立可信的交易身份。</p>
      </div>
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <div class="form-grid">
        <ElFormItem label="用户名" prop="username">
          <ElInput v-model="form.username" autocomplete="username" placeholder="4-32位字母、数字或下划线" />
        </ElFormItem>
        <ElFormItem label="昵称" prop="nickname">
          <ElInput v-model="form.nickname" placeholder="交易时展示的名称" />
        </ElFormItem>
        <ElFormItem label="密码" prop="password">
          <ElInput v-model="form.password" autocomplete="new-password" show-password type="password" />
        </ElFormItem>
        <ElFormItem label="确认密码" prop="confirmPassword">
          <ElInput v-model="form.confirmPassword" autocomplete="new-password" show-password type="password" />
        </ElFormItem>
        <ElFormItem label="学校" prop="school">
          <ElInput v-model="form.school" placeholder="请输入学校全称" />
        </ElFormItem>
        <ElFormItem label="邮箱" prop="email">
          <ElInput v-model="form.email" autocomplete="email" placeholder="name@example.com" />
        </ElFormItem>
        </div>
        <ElButton class="submit-button" type="primary" native-type="submit" :loading="submitting">
          创建校园账号
        </ElButton>
      </ElForm>
      <p class="auth-switch">已有账号？<RouterLink to="/login">返回登录</RouterLink></p>
    </div>
  </section>
</template>
