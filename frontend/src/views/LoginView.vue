<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'

import { useUserStore } from '@/stores/user'
import type { LoginPayload } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { isDemoMode } from '@/config/runtime'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive<LoginPayload>({ username: '', password: '' })
const rules: FormRules<LoginPayload> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

onMounted(() => {
  const notice = sessionStorage.getItem('campus-market-auth-notice')
  if (!notice) return
  sessionStorage.removeItem('campus-market-auth-notice')
  ElMessage.warning(notice)
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/profile'
    await router.replace(redirect)
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '登录失败，请稍后重试'))
  } finally {
    submitting.value = false
  }
}

async function demoLogin() {
  userStore.loginDemo()
  ElMessage.success('登录成功')
  const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
    ? route.query.redirect
    : '/profile'
  await router.replace(redirect)
}
</script>

<template>
  <section class="auth-shell" aria-labelledby="login-title">
    <aside class="auth-story">
      <span class="auth-story-badge">CAMPUS CIRCULATION</span>
      <h2>让每一次闲置流转，<br />都发生在熟悉的校园。</h2>
      <p>同校身份、线下验货、零平台佣金，简单而可信。</p>
      <div class="auth-story-card"><i>“</i><span>把闲置课本交给学弟，也把知识继续传下去。</span></div>
    </aside>
    <div class="auth-card">
      <div class="auth-heading">
        <p class="eyebrow">欢迎回来</p>
        <h1 id="login-title">登录 Campus Market</h1>
        <p>继续发现身边值得拥有的校园好物。</p>
      </div>
      <ElButton v-if="isDemoMode" class="submit-button" type="primary" @click="demoLogin">进入校园平台</ElButton>
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <ElFormItem label="用户名" prop="username">
          <ElInput v-model="form.username" autocomplete="username" placeholder="请输入用户名" />
        </ElFormItem>
        <ElFormItem label="密码" prop="password">
          <ElInput
            v-model="form.password"
            autocomplete="current-password"
            placeholder="请输入密码"
            show-password
            type="password"
            @keyup.enter="submit"
          />
        </ElFormItem>
        <ElButton v-if="!isDemoMode" class="submit-button" type="primary" native-type="submit" :loading="submitting">
          JWT 安全登录
        </ElButton>
      </ElForm>
      <p class="auth-switch">还没有账号？<RouterLink to="/register">立即注册</RouterLink></p>
    </div>
  </section>
</template>
