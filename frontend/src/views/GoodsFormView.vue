<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ElMessage,
  type FormInstance,
  type FormRules,
  type UploadRawFile,
  type UploadRequestOptions,
} from 'element-plus'

import { uploadGoodsImage } from '@/api/files'
import { createGoods, fetchCategories, fetchManageGoodsDetail, updateGoods } from '@/api/goods'
import ImageWithFallback from '@/components/ImageWithFallback.vue'
import { useUserStore } from '@/stores/user'
import type { Category, GoodsDetail, GoodsPayload } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { demoCategories, getDemoGoodsDetail } from '@/data/demo'
import { isDemoMode } from '@/config/runtime'
import { getDemoUser, saveDemoPublishedGoods } from '@/data/demoStorage'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const categories = ref<Category[]>([])
const loading = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const manualImageUrl = ref('')
const editingId = computed(() => (route.name === 'goods-edit' ? String(route.params.id) : ''))
const form = reactive<GoodsPayload>({ title: '', description: '', price: 0, categoryId: '', images: [] })
const canAddImages = computed(() => form.images.length < 9)

function validatePrice(_rule: unknown, value: number, callback: (error?: Error) => void) {
  const price = Number(value)
  if (!Number.isFinite(price) || price <= 0) {
    callback(new Error('请输入正确的商品价格'))
    return
  }
  if (price > 99999999.99) {
    callback(new Error('商品价格不能超过 99999999.99 元'))
    return
  }
  if (!/^\d+(?:\.\d{1,2})?$/.test(String(value))) {
    callback(new Error('商品价格最多保留两位小数'))
    return
  }
  callback()
}

const rules: FormRules<GoodsPayload> = {
  title: [
    { required: true, message: '请输入商品标题', trigger: 'blur' },
    { min: 2, max: 100, message: '标题长度须为2-100个字符', trigger: 'blur' },
  ],
  description: [{ required: true, message: '请输入商品描述', trigger: 'blur' }],
  price: [
    { required: true, message: '请输入商品价格', trigger: 'blur' },
    { validator: validatePrice, trigger: ['blur', 'change'] },
  ],
  categoryId: [{ required: true, message: '请选择商品分类', trigger: 'change' }],
  images: [{
    validator: (_rule, value: string[], callback) => {
      if (!value.length) callback(new Error('请至少上传一张商品图片'))
      else if (value.length > 9) callback(new Error('商品图片最多上传 9 张'))
      else if (value.some((image) => !image.trim())) callback(new Error('请移除无效图片后重试'))
      else callback()
    },
    trigger: 'change',
  }],
}

function beforeImageUpload(file: UploadRawFile) {
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.warning('仅支持 JPG、PNG、WebP 图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('单张图片不能超过 5MB')
    return false
  }
  return true
}

function removeImage(index: number) {
  form.images.splice(index, 1)
  void formRef.value?.validateField('images')
}

function addManualImage() {
  if (uploading.value) return
  const image = manualImageUrl.value.trim()
  if (!image) {
    ElMessage.warning('请输入图片 URL')
    return
  }
  try {
    const url = new URL(image)
    if (!['http:', 'https:'].includes(url.protocol)) throw new Error('unsupported protocol')
  } catch {
    ElMessage.warning('请输入完整的 HTTP(S) 图片 URL')
    return
  }
  if (!canAddImages.value) {
    ElMessage.warning('商品图片最多上传 9 张')
    return
  }
  if (form.images.includes(image)) {
    ElMessage.warning('该图片已经添加')
    return
  }
  form.images.push(image)
  manualImageUrl.value = ''
  void formRef.value?.validateField('images')
}

async function uploadImage(options: UploadRequestOptions) {
  if (isDemoMode) {
    const previewUrl = URL.createObjectURL(options.file)
    if (form.images.length < 9) form.images.push(previewUrl)
    options.onSuccess({ objectName: previewUrl, url: previewUrl })
    await formRef.value?.validateField('images')
    ElMessage.success('图片添加成功')
    return
  }
  uploading.value = true
  try {
    const result = await uploadGoodsImage(options.file)
    if (form.images.length < 9) {
      form.images.push(result.objectName)
    }
    await formRef.value?.validateField('images')
    options.onSuccess(result)
    ElMessage.success('图片上传成功')
  } catch (error) {
    const message = getApiErrorMessage(error, '图片上传失败')
    const uploadError = new Error(message) as Parameters<UploadRequestOptions['onError']>[0]
    uploadError.status = 0
    uploadError.method = 'POST'
    uploadError.url = '/api/upload/image'
    options.onError(uploadError)
    ElMessage.error(message)
  } finally {
    uploading.value = false
  }
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  if (isDemoMode) {
    const now = new Date().toISOString()
    const category = demoCategories.find(item => item.id === form.categoryId) ?? demoCategories[0]!
    const user = getDemoUser()
    const goods: GoodsDetail = {
      id: editingId.value || `demo-published-${Date.now()}`,
      title: form.title.trim(),
      description: form.description.trim(),
      price: Number(form.price),
      status: 'ON_SALE',
      category,
      images: [...form.images],
      seller: { id: user.id, nickname: user.nickname, school: user.school },
      viewCount: 0,
      createTime: now,
      updateTime: now,
    }
    userStore.loginDemo(user)
    saveDemoPublishedGoods(goods)
    ElMessage.success('商品发布成功（演示）')
    await router.replace('/goods')
    return
  }
  submitting.value = true
  try {
    const payload = {
      ...form,
      price: Number(form.price),
      images: form.images.map((image) => image.trim()),
    }
    if (editingId.value) {
      await updateGoods(editingId.value, payload)
    } else {
      await createGoods(payload)
    }
    ElMessage.success(editingId.value ? '商品修改成功，已重新提交审核' : '商品已提交，等待管理员审核')
    await router.replace('/goods')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, editingId.value ? '商品修改失败' : '商品发布失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  loading.value = true
  if (isDemoMode) {
    categories.value = demoCategories
    if (editingId.value) {
      const goods = getDemoGoodsDetail(editingId.value)
      if (!goods) {
        ElMessage.warning('未找到对应的演示商品')
        await router.replace('/goods')
      } else {
        form.title = goods.title
        form.description = goods.description
        form.price = Number(goods.price)
        form.categoryId = goods.category.id
        form.images = [...goods.images]
      }
    }
    loading.value = false
    return
  }
  try {
    categories.value = await fetchCategories()
    if (editingId.value) {
      const goods = await fetchManageGoodsDetail(editingId.value)
      if (goods.seller.id !== userStore.user?.id) {
        ElMessage.error('只能编辑自己发布的商品')
        await router.replace(`/goods/${editingId.value}`)
        return
      }
      form.title = goods.title
      form.description = goods.description
      form.price = Number(goods.price)
      form.categoryId = goods.category.id
      form.images = [...goods.images]
    }
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品信息加载失败'))
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section v-loading="loading" class="goods-form-card publish-page" :aria-labelledby="editingId ? 'edit-title' : 'publish-title'">
    <div class="auth-heading publish-heading">
      <p class="eyebrow">{{ editingId ? '更新闲置信息' : '分享校园好物' }}</p>
      <h1 :id="editingId ? 'edit-title' : 'publish-title'">{{ editingId ? '编辑商品' : '发布闲置' }}</h1>
      <p>清晰的信息和真实图片，更容易促成一次愉快交易。</p>
    </div>
    <ElForm ref="formRef" class="publish-form" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <ElFormItem label="商品标题" prop="title"><ElInput v-model="form.title" maxlength="100" show-word-limit /></ElFormItem>
      <div class="form-grid">
        <ElFormItem label="商品分类" prop="categoryId">
          <ElSelect v-model="form.categoryId" placeholder="请选择分类">
            <ElOption v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="价格（元）" prop="price">
          <ElInputNumber v-model="form.price" :min="0.01" :max="99999999.99" :precision="2" :step="0.01" />
        </ElFormItem>
      </div>
      <ElFormItem class="description-field" label="商品描述" prop="description">
        <ElInput v-model="form.description" type="textarea" :rows="6" maxlength="2000" show-word-limit />
      </ElFormItem>
      <ElFormItem class="publish-images-form-item" label="商品图片（1-9张）" prop="images">
        <div class="image-section">
          <div class="image-upload-toolbar">
            <ElUpload
              accept="image/jpeg,image/png,image/webp"
              :before-upload="beforeImageUpload"
              :disabled="uploading || !canAddImages"
              :http-request="uploadImage"
              :show-file-list="false"
            >
              <ElButton class="upload-local-button" plain :loading="uploading" :disabled="uploading || !canAddImages">上传本地图片</ElButton>
            </ElUpload>
            <span>支持 JPG、PNG、WebP，单张不超过 5MB · 已上传 {{ form.images.length }} / 9</span>
          </div>
          <div class="publish-image-grid">
            <div v-for="(image, index) in form.images" :key="`${image}-${index}`" class="image-preview-item">
              <ImageWithFallback class="publish-image-preview" :src="image" :alt="`商品图片 ${index + 1}`" />
              <button class="image-remove-button" type="button" aria-label="移除图片" title="移除图片" @click="removeImage(index)">×</button>
            </div>
            <ElUpload
              v-if="canAddImages"
              class="image-add-upload"
              accept="image/jpeg,image/png,image/webp"
              :before-upload="beforeImageUpload"
              :disabled="uploading"
              :http-request="uploadImage"
              :show-file-list="false"
            >
              <div class="image-add-card" :class="{ 'is-uploading': uploading }">
                <span class="image-add-symbol" aria-hidden="true">＋</span>
                <strong>{{ uploading ? '正在上传…' : '添加图片' }}</strong>
                <small>最多 9 张</small>
              </div>
            </ElUpload>
          </div>
          <details v-if="canAddImages" class="manual-image-options">
            <summary>更多添加方式（图片 URL）</summary>
            <div class="manual-image-row">
              <ElInput v-model="manualImageUrl" placeholder="输入完整图片 URL" @keyup.enter.prevent="addManualImage" />
              <ElButton plain :disabled="uploading" @click="addManualImage">添加 URL</ElButton>
            </div>
          </details>
        </div>
      </ElFormItem>
      <div class="publish-actions">
        <ElButton class="publish-button" type="primary" native-type="submit" :loading="submitting" :disabled="submitting || uploading">
          {{ submitting ? (editingId ? '保存中…' : '正在发布…') : (editingId ? '保存修改' : '确认发布') }}
        </ElButton>
      </div>
    </ElForm>
  </section>
</template>
