<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'

import { updateCurrentUser, uploadCurrentUserAvatar } from '@/api/user'
import { useUserStore } from '@/stores/user'
import type { UpdateProfilePayload } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { resolveImageUrl } from '@/utils/image'
import { isDemoMode } from '@/config/runtime'
import { getDemoFavoriteIds, getDemoOrders } from '@/data/demoStorage'

const MAX_AVATAR_SIZE = 5 * 1024 * 1024
const ALLOWED_AVATAR_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp'])
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const avatarInput = ref<HTMLInputElement>()
const loading = ref(true)
const submitting = ref(false)
const avatarUploading = ref(false)
const avatarLoadFailed = ref(false)
const avatarPreview = ref<string | null>(null)
const demoFavoriteCount = ref(0)
const demoOrderCount = ref(0)
const form = reactive<UpdateProfilePayload>({ nickname: '', school: '', email: '', avatarUrl: '', bio: '' })
const rules: FormRules<UpdateProfilePayload> = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  school: [{ required: true, message: '请输入学校', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
  ],
}

const avatarSrc = computed(() => avatarPreview.value || resolveImageUrl(userStore.user?.avatarUrl))
const avatarInitial = computed(() => userStore.user?.nickname?.trim().slice(0, 1) || '校')

watch(() => userStore.user?.avatarUrl, () => { avatarLoadFailed.value = false })

function syncForm() {
  if (!userStore.user) return
  form.nickname = userStore.user.nickname
  form.school = userStore.user.school
  form.email = userStore.user.email
  form.avatarUrl = userStore.user.avatarUrl ?? ''
  form.bio = userStore.user.bio ?? ''
}

function releasePreview() {
  if (avatarPreview.value) URL.revokeObjectURL(avatarPreview.value)
  avatarPreview.value = null
}

onMounted(async () => {
  try {
    await userStore.loadProfile()
    syncForm()
    if (isDemoMode) {
      demoFavoriteCount.value = getDemoFavoriteIds().length
      demoOrderCount.value = getDemoOrders().length
    }
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '个人资料加载失败'))
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(releasePreview)

function openAvatarSelector() {
  if (!avatarUploading.value) avatarInput.value?.click()
}

async function changeAvatar(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!ALLOWED_AVATAR_TYPES.has(file.type)) {
    ElMessage.warning('仅支持 JPG、PNG、WEBP 图片')
    return
  }
  if (file.size > MAX_AVATAR_SIZE) {
    ElMessage.warning('头像图片不能超过 5MB')
    return
  }

  releasePreview()
  avatarPreview.value = URL.createObjectURL(file)
  avatarLoadFailed.value = false
  if (isDemoMode) {
    ElMessage.success('头像修改成功')
    return
  }
  avatarUploading.value = true
  try {
    const profile = await uploadCurrentUserAvatar(file)
    userStore.setProfile(profile)
    syncForm()
    ElMessage.success('头像修改成功')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '头像上传失败，请重试'))
  } finally {
    releasePreview()
    avatarUploading.value = false
  }
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    if (isDemoMode) {
      if (userStore.user) {
        userStore.setProfile({
          ...userStore.user,
          nickname: form.nickname,
          school: form.school,
          email: form.email,
          bio: form.bio ?? '',
          updateTime: new Date().toISOString(),
        })
      }
      ElMessage.success('个人资料已保存')
      return
    }
    const profile = await updateCurrentUser({
      nickname: form.nickname,
      school: form.school,
      email: form.email,
      bio: form.bio,
    })
    userStore.setProfile(profile)
    syncForm()
    ElMessage.success('个人资料已保存')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '保存失败，请稍后重试'))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="user-center-shell">
    <aside class="user-center-nav">
      <div class="user-center-avatar">
        <img v-if="avatarSrc && !avatarLoadFailed" :src="avatarSrc" alt="当前用户头像" @error="avatarLoadFailed = true" />
        <span v-else>{{ avatarInitial }}</span>
      </div>
      <strong>{{ userStore.user?.nickname || '校园用户' }}</strong>
      <small>{{ userStore.user?.school || '校园交易平台' }}</small>
      <div v-if="isDemoMode" class="demo-profile-stats"><span><strong>{{ demoFavoriteCount }}</strong><small>收藏</small></span><span><strong>{{ demoOrderCount }}</strong><small>订单</small></span></div>
      <nav><RouterLink class="active" to="/profile">个人资料</RouterLink><RouterLink to="/profile/goods">我的商品</RouterLink><RouterLink to="/profile/favorites">我的收藏</RouterLink><RouterLink to="/orders">我的订单</RouterLink><RouterLink to="/chat">消息中心</RouterLink></nav>
    </aside>

    <section v-loading="loading" class="profile-card user-center-content profile-editor" aria-labelledby="profile-title">
      <div class="profile-hero">
        <button class="profile-avatar-button" type="button" :disabled="avatarUploading" aria-label="点击更换头像" @click="openAvatarSelector">
          <img v-if="avatarSrc && !avatarLoadFailed" :src="avatarSrc" alt="个人头像" @error="avatarLoadFailed = true" />
          <span v-else class="profile-avatar-fallback">{{ avatarInitial }}</span>
          <span class="profile-avatar-overlay">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8.4 4.5 9.7 3h4.6l1.3 1.5H19A2.5 2.5 0 0 1 21.5 7v10A2.5 2.5 0 0 1 19 19.5H5A2.5 2.5 0 0 1 2.5 17V7A2.5 2.5 0 0 1 5 4.5h3.4ZM12 8a4.25 4.25 0 1 0 0 8.5A4.25 4.25 0 0 0 12 8Zm0 2a2.25 2.25 0 1 1 0 4.5A2.25 2.25 0 0 1 12 10Z" /></svg>
            {{ avatarUploading ? '上传中...' : '更换头像' }}
          </span>
        </button>
        <input ref="avatarInput" type="file" accept="image/jpeg,image/png,image/webp" hidden @change="changeAvatar" />
        <div class="profile-identity">
          <p class="eyebrow">账号资料</p>
          <h1 id="profile-title">{{ userStore.user?.nickname || '个人资料' }}</h1>
          <p class="account-name">@{{ userStore.user?.username }}</p>
          <p class="profile-school">{{ userStore.user?.school || '校园用户' }} <span>· 校园闲置交易用户</span></p>
          <small>编辑你的个人资料和校园信息</small>
        </div>
      </div>

      <ElForm ref="formRef" class="profile-form" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <header class="profile-section-heading">
          <div><h2>基本资料</h2><p>完善你的校园账号信息</p></div>
        </header>
        <div class="profile-form-grid">
          <ElFormItem label="昵称" prop="nickname"><ElInput v-model="form.nickname" /></ElFormItem>
          <ElFormItem label="学校" prop="school"><ElInput v-model="form.school" /></ElFormItem>
          <ElFormItem class="profile-field-wide" label="邮箱" prop="email"><ElInput v-model="form.email" /></ElFormItem>
        </div>

        <div class="profile-bio-section">
          <div class="profile-bio-heading"><div><h2>个人简介</h2><p>让同学们更快了解你</p></div><span>{{ form.bio?.length || 0 }} / 255</span></div>
          <ElFormItem prop="bio">
            <ElInput v-model="form.bio" type="textarea" :maxlength="255" :rows="5" resize="vertical" placeholder="写几句话介绍一下自己吧，例如专业、兴趣或常交易的闲置物品……" />
          </ElFormItem>
        </div>

        <div class="profile-actions"><ElButton type="primary" native-type="submit" :loading="submitting" :disabled="submitting">{{ submitting ? '保存中...' : '保存修改' }}</ElButton></div>
      </ElForm>
    </section>
  </div>
</template>
