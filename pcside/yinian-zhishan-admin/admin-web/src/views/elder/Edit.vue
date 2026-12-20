<template>
  <div class="page">
    <el-card shadow="never">
      <template #header><span>{{ isEdit ? '编辑老人' : '新增老人' }}</span></template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" style="max-width:760px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="姓名" prop="name"><el-input v-model="form.name" placeholder="请输入姓名" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio value="male">男</el-radio>
                <el-radio value="female">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出生日期">
              <el-date-picker v-model="form.birthDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年龄"><el-input :model-value="computedAge" readonly placeholder="由出生日期自动计算" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话"><el-input v-model="form.phone" placeholder="手机号" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="身份证号"><el-input v-model="form.idCard" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属社区"><el-input v-model="form.community" placeholder="如：香港中路社区" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="助餐卡号"><el-input v-model="form.mealCardNo" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="居住地址"><el-input v-model="form.address" placeholder="详细居住地址" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监护人姓名"><el-input v-model="form.guardianName" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监护人电话"><el-input v-model="form.guardianPhone" placeholder="选填" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width:100%">
                <el-option label="在用" value="enabled" />
                <el-option label="停用" value="discarded" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" placeholder="选填" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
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
import { getElder, createElder, updateElder, type Elder } from '@/api/elder'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const saving = ref(false)
const formRef = ref()
const form = reactive<Elder>({
  name: '', gender: 'female', birthDate: undefined, phone: '', idCard: '',
  community: '', address: '', mealCardNo: '', guardianName: '', guardianPhone: '',
  status: 'enabled', remark: ''
})
const computedAge = computed(() => {
  if (!form.birthDate) return ''
  const b = new Date(form.birthDate)
  const now = new Date()
  let a = now.getFullYear() - b.getFullYear()
  const m = now.getMonth() - b.getMonth()
  if (m < 0 || (m === 0 && now.getDate() < b.getDate())) a--
  return String(a)
})
const rules = { name: [{ required: true, message: '请输入姓名', trigger: 'blur' }] }

onMounted(async () => {
  if (isEdit.value) {
    const data = await getElder(Number(route.params.id))
    Object.assign(form, data)
  }
})

async function onSave() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (isEdit.value) await updateElder(Number(route.params.id), form)
    else await createElder(form)
    ElMessage.success('保存成功')
    router.back()
  } finally { saving.value = false }
}
</script>
