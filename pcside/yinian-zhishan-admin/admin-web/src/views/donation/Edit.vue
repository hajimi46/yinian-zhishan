<template>
  <div class="page">
    <el-card shadow="never">
      <template #header><span>{{ isEdit ? '编辑捐赠' : '代录捐赠' }}</span></template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" style="max-width:760px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="捐赠人类型" prop="donorType">
              <el-select v-model="form.donorType" style="width:100%">
                <el-option label="个人" value="personal" />
                <el-option label="企业" value="enterprise" />
                <el-option label="社会人士" value="public" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="捐赠人姓名" prop="donorName"><el-input v-model="form.donorName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号"><el-input v-model="form.donorPhone" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="关联活动">
              <el-select v-model="form.activityId" clearable filterable placeholder="选填" style="width:100%">
                <el-option v-for="a in activities" :key="a.id" :label="a.title" :value="a.id!" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="捐赠物品"><el-input v-model="form.itemName" placeholder="如：棉被、大米" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="物品数量"><el-input-number v-model="form.itemQty" :min="1" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="捐赠金额(元)">
              <el-input-number v-model="form.amount" :min="0" :precision="2" :step="100" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发生时间">
              <el-date-picker v-model="form.occurredAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择时间" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="物品图片">
              <el-upload :file-list="fileList" :auto-upload="false" list-type="picture-card"
                accept="image/*" :limit="6" :on-change="onFileChange" :on-remove="onFileRemove">
                <el-icon><Plus /></el-icon>
              </el-upload>
              <div class="form-tip">最多 6 张。图片需先上传到Static资源目录后将URL填入（本期图片上传占位，可先留空）。</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" placeholder="选填" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="onSave">保存（状态自动设为待审核）</el-button>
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
import { Plus } from '@element-plus/icons-vue'
import { getDonation, createDonation, updateDonation, type Donation } from '@/api/content'
import { listActivities, type Activity } from '@/api/activity'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const saving = ref(false)
const formRef = ref()
const activities = ref<Activity[]>([])
const fileList = ref<any[]>([])
const form = reactive<Donation>({
  donorType: 'personal', donorName: '', donorPhone: '', activityId: null,
  itemName: '', itemQty: 1, amount: 0, occurredAt: new Date().toISOString().slice(0, 19).replace('T', ' '), remark: ''
})
const rules = {
  donorType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  donorName: [{ required: true, message: '请输入捐赠人姓名', trigger: 'blur' }]
}

onMounted(async () => {
  try { const res = await listActivities({ page: 1, pageSize: 200 }); activities.value = res.list } catch {}
  if (isEdit.value) {
    const d = await getDonation(Number(route.params.id))
    Object.assign(form, d)
    if (d.images) {
      try { fileList.value = JSON.parse(d.images).map((u: string, i: number) => ({ name: 'img' + i, url: u })) } catch {}
    }
  }
})

function onFileChange(_file: any, files: any[]) { fileList.value = files }
function onFileRemove(_file: any, files: any[]) { fileList.value = files }
async function onSave() {
  await formRef.value?.validate()
  saving.value = true
  try {
    // 图片上传暂用 URL 列表占位（从 fileList 里取已上传的 url，本期无上传端点故留空数组）
    form.images = JSON.stringify(fileList.value.map(f => f.url).filter(Boolean))
    if (isEdit.value) await updateDonation(Number(route.params.id), form)
    else await createDonation(form)
    ElMessage.success('保存成功，状态为待审核')
    router.back()
  } finally { saving.value = false }
}
</script>

<style scoped>
.form-tip { font-size: 12px; color: #909399; margin-top: 6px; }
</style>
