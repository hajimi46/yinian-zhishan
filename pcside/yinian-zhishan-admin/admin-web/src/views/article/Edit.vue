<template>
  <div class="page">
    <el-card shadow="never">
      <template #header><span>{{ isEdit ? '编辑资讯' : '新建资讯' }}</span></template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" style="max-width:880px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" placeholder="请输入标题" /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :rows="2" placeholder="列表页展示的摘要，选填" /></el-form-item>
        <el-form-item label="封面图">
          <el-input v-model="form.cover" placeholder="封面图片 URL（本期手工填写 URL）" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="作者"><el-input v-model="form.author" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源类型" prop="sourceType">
              <el-radio-group v-model="form.sourceType">
                <el-radio value="original">原创</el-radio>
                <el-radio value="wechat_mp">公众号转载</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="form.sourceType === 'wechat_mp'" label="文章链接" prop="mpUrl">
          <el-input v-model="form.mpUrl" placeholder="https://mp.weixin.qq.com/s/..." />
          <div class="form-tip">转载时必填，需为 http/https 链接。本期不做公众号自动抓取，请手工粘贴链接并填写正文。</div>
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="12" placeholder="正文内容（支持 HTML 富文本）" />
          <div class="form-tip">本期提供 HTML 文本框，可直接粘贴富文本 HTML。</div>
        </el-form-item>
        <el-form-item label="置顶">
          <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="onSave">保存草稿</el-button>
          <el-button @click="router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getArticle, createArticle, updateArticle, type Article } from '@/api/content'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const saving = ref(false)
const formRef = ref()
const form = reactive<Article>({
  title: '', summary: '', cover: '', author: '', sourceType: 'original', mpUrl: '', content: '', isTop: 0
})
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  sourceType: [{ required: true, message: '请选择来源类型', trigger: 'change' }],
  mpUrl: [
    {
      validator: (_r: any, value: string, cb: any) => {
        if (form.sourceType === 'wechat_mp' && (!value || !/^https?:\/\/.+/i.test(value))) {
          cb(new Error('转载必须填写有效的 http/https 文章链接'))
        } else cb()
      },
      trigger: 'blur'
    }
  ]
}

onMounted(async () => {
  if (isEdit.value) {
    const a = await getArticle(Number(route.params.id))
    Object.assign(form, a)
  }
})

async function onSave() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (isEdit.value) await updateArticle(Number(route.params.id), form)
    else await createArticle(form)
    ElMessage.success('已保存为草稿，可在列表页发布')
    router.back()
  } finally { saving.value = false }
}
</script>

<style scoped>
.form-tip { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
