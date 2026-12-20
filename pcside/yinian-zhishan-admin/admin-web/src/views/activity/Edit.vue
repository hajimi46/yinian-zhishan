<template>
  <div class="page">
    <el-card shadow="never" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>{{ isEdit ? '编辑活动' : '新建活动' }}</span>
          <el-button @click="router.back()">返回</el-button>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" style="max-width:860px">
        <el-form-item label="活动标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入活动标题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="封面图">
          <div class="cover-upload">
            <el-upload class="cover-uploader" v-loading="uploading" :show-file-list="false" :auto-upload="false"
              accept="image/jpeg,image/png,image/gif,image/webp" :on-change="onCoverChange">
              <img v-if="form.cover" :src="form.cover" class="cover-preview" />
              <div v-else class="cover-placeholder">
                <el-icon size="28"><Plus /></el-icon>
                <span>点击上传封面</span>
              </div>
            </el-upload>
            <div class="cover-tip">
              <span>支持 JPG/PNG/GIF/WEBP，≤5MB</span>
              <el-input v-model="form.cover" placeholder="也可直接填写图片URL" size="small" />
            </div>
          </div>
        </el-form-item>
        <el-form-item label="活动内容">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="请输入活动内容（纯文本）" />
        </el-form-item>
        <el-form-item label="活动意义">
          <el-input v-model="form.meaning" type="textarea" :rows="3" placeholder="请输入活动意义（纯文本）" />
        </el-form-item>
        <el-form-item label="活动地点" prop="place">
          <el-input v-model="form.place" placeholder="如：市南区社区服务中心" />
        </el-form-item>
        <el-form-item label="详细地址">
          <el-input v-model="form.address" placeholder="详细地址（供导航使用）" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startAt">
              <el-date-picker v-model="form.startAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="开始时间" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="endAt">
              <el-date-picker v-model="form.endAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="结束时间" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="报名截止" prop="deadline">
          <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="报名截止时间（须早于开始时间）" style="width:100%" />
        </el-form-item>
        <el-form-item label="招募名额" prop="quota">
          <el-input-number v-model="form.quota" :min="1" :max="999" />
        </el-form-item>
        <el-form-item label="首页推荐">
          <el-switch v-model="form.isRecommend" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="排序权重">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
          <el-button @click="router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, type UploadFile, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getActivity, createActivity, updateActivity, uploadImage, type Activity } from '@/api/activity'

const router = useRouter()
const route = useRoute()
const id = computed(() => route.params.id ? Number(route.params.id) : null)
const isEdit = computed(() => !!id.value)
const loading = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const form = reactive<Activity>({
  title: '', cover: '', content: '', meaning: '', place: '', address: '',
  startAt: '', endAt: '', deadline: '', quota: 30, isRecommend: 0, sort: 0
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
  place: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  startAt: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endAt: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  deadline: [{ required: true, message: '请选择报名截止时间', trigger: 'change' }],
  quota: [{ required: true, message: '请输入招募名额', trigger: 'blur' }]
}

onMounted(async () => {
  if (!id.value) return
  loading.value = true
  try {
    const data = await getActivity(id.value!)
    Object.assign(form, data)
    // 兜底：历史数据若残留 HTML 标签，编辑框按纯文本显示
    form.content = stripTags(form.content)
    form.meaning = stripTags(form.meaning)
  } finally {
    loading.value = false
  }
})

function stripTags(s?: string) {
  return s ? s.replace(/<[^>]*>/g, '').replace(/&nbsp;/g, ' ').trim() : s
}

const uploading = ref(false)
async function onCoverChange(file: UploadFile) {
  const raw = file.raw
  if (!raw) return
  if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(raw.type)) {
    ElMessage.warning('仅支持 JPG/PNG/GIF/WEBP 图片')
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const res = await uploadImage(raw)
    form.cover = res.url
    ElMessage.success('封面已上传')
  } catch {
    ElMessage.error('上传失败，请重试')
  } finally {
    uploading.value = false
  }
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    ElMessage.warning('请检查标红字段')
    return
  }
  // Front-end time validation (backend also validates).
  if (new Date(form.deadline.replace(' ', 'T')) >= new Date(form.startAt.replace(' ', 'T'))) {
    ElMessage.error('报名截止时间必须早于开始时间')
    return
  }
  if (new Date(form.startAt.replace(' ', 'T')) >= new Date(form.endAt.replace(' ', 'T'))) {
    ElMessage.error('开始时间必须早于结束时间')
    return
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await updateActivity(id.value!, form)
      ElMessage.success('已保存')
    } else {
      await createActivity(form)
      ElMessage.success('已创建草稿')
    }
    router.back()
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.cover-upload { display: flex; align-items: flex-start; gap: 16px; }
.cover-uploader { flex-shrink: 0; }
.cover-preview { width: 160px; height: 100px; object-fit: cover; border-radius: 6px; display: block; }
.cover-placeholder { width: 160px; height: 100px; border: 1px dashed #dcdfe6; border-radius: 6px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; color: #909399; }
.cover-placeholder:hover { border-color: var(--yn-primary, #F26522); color: var(--yn-primary, #F26522); }
.cover-tip { display: flex; flex-direction: column; gap: 8px; font-size: 12px; color: #909399; }
.cover-tip :deep(.el-input) { width: 340px; }
</style>
