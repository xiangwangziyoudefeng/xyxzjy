<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import BrandLogo from '@/components/BrandLogo.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

onMounted(() => {
  const notice = sessionStorage.getItem('campus-market-admin-auth-notice')
  if (!notice) return
  sessionStorage.removeItem('campus-market-admin-auth-notice')
  ElMessage.warning(notice)
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  loading.value = true
  try {
    await auth.signIn(form.username, form.password)
    ElMessage.success('欢迎进入管理系统')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/dashboard'
    await router.replace(redirect)
  } catch (error) {
    if (error instanceof Error && error.message.includes('管理员权限')) ElMessage.error(error.message)
  } finally { loading.value = false }
}
</script>

<template>
  <main class="admin-login-page">
    <section class="login-showcase">
      <div class="login-brand"><BrandLogo variant="admin" :size="56" show-subtitle /></div>
      <div><small>校园闲置交易平台</small><h1>清晰掌握平台动态，<br />守护每一次校园交易。</h1><p>统一处理用户、商品、订单与举报，让校园循环更可信。</p></div>
      <div class="login-metrics"><span><b>实时</b>数据概览</span><span><b>RBAC</b>权限防护</span><span><b>JWT</b>安全认证</span></div>
    </section>
    <section class="login-panel">
      <div class="login-card">
        <span class="login-eyebrow">ADMIN CONSOLE</span>
        <h2>管理员登录</h2>
        <p>使用已授权的管理员账号进入系统</p>
        <ElForm ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <ElFormItem label="管理员账号" prop="username"><ElInput v-model="form.username" size="large" autocomplete="username" placeholder="请输入账号" /></ElFormItem>
          <ElFormItem label="密码" prop="password"><ElInput v-model="form.password" size="large" type="password" show-password autocomplete="current-password" placeholder="请输入密码" @keyup.enter="submit" /></ElFormItem>
          <ElButton class="login-submit" size="large" type="primary" native-type="submit" :loading="loading">安全登录</ElButton>
        </ElForm>
        <a href="http://localhost:5173">← 返回 Campus Market 用户端</a>
      </div>
    </section>
  </main>
</template>
