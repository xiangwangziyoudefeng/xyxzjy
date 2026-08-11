<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { Delete, Top } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { categories, goodsDetail, updateAdminGoods, uploadAdminGoodsImage } from '@/api/admin'
import { resolveImageUrl } from '@/utils/image'
import type { AdminCategory, AdminGoodsUpdatePayload } from '@/types/api'

interface EditableImage {
  key: string
  reference: string
  previewUrl: string
  file?: File
}

const props = defineProps<{ modelValue: boolean; goodsId: string | null }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; updated: [] }>()

const formRef = ref<FormInstance>()
const loading = ref(false)
const saving = ref(false)
const categoryRows = ref<AdminCategory[]>([])
const images = ref<EditableImage[]>([])
const form = reactive<AdminGoodsUpdatePayload>({ title: '', description: '', price: 0, categoryId: '', images: [] })
const rules: FormRules<AdminGoodsUpdatePayload> = {
  title: [{ required: true, message: '商品名称不能为空', trigger: 'blur' }],
  description: [{ required: true, message: '商品描述不能为空', trigger: 'blur' }],
  categoryId: [{ required: true, message: '商品分类不能为空', trigger: 'change' }],
  price: [{ required: true, type: 'number', min: 0.01, message: '价格必须大于 0', trigger: 'change' }],
}
const previewList = computed(() => images.value.map(item => item.previewUrl || resolveImageUrl(item.reference)))

function releasePreview(item: EditableImage) {
  if (item.file && item.previewUrl.startsWith('blob:')) URL.revokeObjectURL(item.previewUrl)
}
function resetImages() {
  images.value.forEach(releasePreview)
  images.value = []
}
function close() {
  emit('update:modelValue', false)
}
async function load() {
  if (!props.goodsId) return
  loading.value = true
  resetImages()
  try {
    const [detail, categoryList] = await Promise.all([goodsDetail(props.goodsId), categories()])
    categoryRows.value = categoryList
    form.title = detail.title
    form.description = detail.description
    form.price = Number(detail.price)
    form.categoryId = detail.categoryId
    images.value = detail.images.map((reference, index) => ({
      key: `stored-${index}-${reference}`,
      reference,
      previewUrl: resolveImageUrl(reference),
    }))
  } catch {
    ElMessage.error('商品信息加载失败')
    close()
  } finally {
    loading.value = false
  }
}
function queueUpload(uploadFile: UploadFile) {
  const file = uploadFile.raw
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.error('仅支持 JPG、JPEG、PNG、WEBP 图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('单张图片不能超过 5MB')
    return
  }
  if (images.value.length >= 9) {
    ElMessage.warning('每个商品最多 9 张图片')
    return
  }
  images.value.push({ key: `${uploadFile.uid}`, reference: '', previewUrl: URL.createObjectURL(file), file })
}
function removeImage(index: number) {
  releasePreview(images.value[index])
  images.value.splice(index, 1)
}
function makeCover(index: number) {
  if (index <= 0) return
  const [image] = images.value.splice(index, 1)
  images.value.unshift(image)
}
function move(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= images.value.length) return
  const [image] = images.value.splice(index, 1)
  images.value.splice(target, 0, image)
}
async function save() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  if (!images.value.length) {
    ElMessage.error('商品至少需要一张图片')
    return
  }
  if (!props.goodsId) return
  saving.value = true
  try {
    for (const image of images.value) {
      if (!image.file) continue
      const result = await uploadAdminGoodsImage(image.file)
      releasePreview(image)
      image.reference = result.objectName
      image.previewUrl = result.url
      image.file = undefined
    }
    await updateAdminGoods(props.goodsId, {
      title: form.title.trim(),
      description: form.description.trim(),
      price: Number(form.price),
      categoryId: form.categoryId,
      images: images.value.map(image => image.reference),
    })
    ElMessage.success('商品修改成功')
    emit('updated')
    close()
  } catch {
    ElMessage.error('商品修改失败，请检查图片和表单后重试')
  } finally {
    saving.value = false
  }
}

watch(() => props.modelValue, value => { if (value) void load(); else resetImages() })
onBeforeUnmount(resetImages)
</script>

<template>
  <ElDialog :model-value="modelValue" title="编辑商品" width="min(780px, 94vw)" destroy-on-close @close="close">
    <ElForm ref="formRef" v-loading="loading" :model="form" :rules="rules" label-position="top">
      <div class="admin-goods-edit-grid">
        <ElFormItem label="商品名称" prop="title"><ElInput v-model="form.title" maxlength="100" show-word-limit /></ElFormItem>
        <ElFormItem label="商品分类" prop="categoryId">
          <ElSelect v-model="form.categoryId" placeholder="请选择商品分类">
            <ElOption v-for="item in categoryRows" :key="item.id" :label="item.name" :value="item.id" :disabled="!item.enabled" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="商品价格（元）" prop="price"><ElInputNumber v-model="form.price" :min="0.01" :precision="2" :step="1" /></ElFormItem>
      </div>
      <ElFormItem label="商品描述" prop="description"><ElInput v-model="form.description" type="textarea" :rows="5" maxlength="2000" show-word-limit /></ElFormItem>
      <ElFormItem label="商品图片（第一张为主图，最多 9 张）">
        <div class="admin-goods-image-editor">
          <div class="admin-goods-image-list">
            <div v-for="(image, index) in images" :key="image.key" class="admin-goods-image-item">
              <ElImage :src="image.previewUrl || resolveImageUrl(image.reference)" fit="cover" :preview-src-list="previewList" :initial-index="index" preview-teleported />
              <span v-if="index === 0" class="cover-badge">主图</span>
              <ElButton class="image-delete" type="danger" circle size="small" :icon="Delete" :aria-label="`删除第 ${index + 1} 张图片`" @click="removeImage(index)" />
              <div class="image-order-actions">
                <ElButton v-if="index > 0" link type="primary" :icon="Top" @click="makeCover(index)">设为主图</ElButton>
                <ElButton link :disabled="index === 0" @click="move(index, -1)">前移</ElButton>
                <ElButton link :disabled="index === images.length - 1" @click="move(index, 1)">后移</ElButton>
              </div>
            </div>
          </div>
          <ElUpload
            multiple
            accept="image/jpeg,image/png,image/webp"
            :auto-upload="false"
            :show-file-list="false"
            :disabled="images.length >= 9"
            :on-change="queueUpload"
          >
            <ElButton type="primary" plain :disabled="images.length >= 9">选择本地图片</ElButton>
          </ElUpload>
          <small>支持 JPG、JPEG、PNG、WEBP，单张不超过 5MB；点击缩略图可预览。</small>
        </div>
      </ElFormItem>
    </ElForm>
    <template #footer><ElButton :disabled="saving" @click="close">取消</ElButton><ElButton type="primary" :loading="saving" @click="save">保存</ElButton></template>
  </ElDialog>
</template>
