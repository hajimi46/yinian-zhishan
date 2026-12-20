<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-select v-model="query.elderId" placeholder="全部老人" clearable filterable style="width:170px">
          <el-option v-for="e in elders" :key="e.id" :label="e.name" :value="e.id!" />
        </el-select>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD"
          start-placeholder="开始日期" end-placeholder="结束日期" style="width:250px" />
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button @click="onExport">导出</el-button>
          <el-button type="success" @click="openAdd">录入用餐</el-button>
          <el-button @click="downloadTemplate">模板下载</el-button>
          <el-button @click="openImport">批量导入</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column prop="elderName" label="老人" width="120" />
        <el-table-column prop="mealDate" label="用餐日期" width="120" />
        <el-table-column label="餐次" width="90">
          <template #default="{ row }"><el-tag size="small" :type="mealTag(row.mealType)">{{ mealText(row.mealType) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="金额(元)" width="100">
          <template #default="{ row }">{{ row.amount ?? '—' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next"
          :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
          :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
      </div>
    </el-card>

    <!-- 录入/编辑弹窗 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑用餐记录' : '录用餐记录'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="老人" required>
          <el-select v-model="form.elderId" filterable placeholder="选择老人" style="width:100%">
            <el-option v-for="e in elders" :key="e.id" :label="e.name" :value="e.id!" />
          </el-select>
        </el-form-item>
        <el-form-item label="用餐日期" required>
          <el-date-picker v-model="form.mealDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="餐次" required>
          <el-select v-model="form.mealType" style="width:100%">
            <el-option label="早餐" value="breakfast" />
            <el-option label="午餐" value="lunch" />
            <el-option label="晚餐" value="dinner" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额(元)"><el-input-number v-model="form.amount" :min="0" :precision="2" :step="1" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" placeholder="选填" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量导入弹窗 -->
    <el-dialog v-model="importVisible" title="批量导入用餐记录" width="480px">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom:14px"
        title="请先下载模板，按表头填写：老人姓名 / 用餐日期 / 餐次(早餐/午餐/晚餐) / 金额 / 备注。未知老人行将跳过。" />
      <el-upload :auto-upload="false" :limit="1" accept=".xlsx" :on-change="onFileChange" drag>
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将 xlsx 文件拖到此处，或<em>点击选择</em></div>
      </el-upload>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" :disabled="!importFile" @click="onImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { listElders } from '@/api/elder'
import { listMeals, createMeal, updateMeal, deleteMeal, type MealRecord } from '@/api/elder'
import { downloadExcel, } from '@/api/download'
import axios from 'axios'
import type { Elder } from '@/api/elder'

const rows = ref<MealRecord[]>([])
const elders = ref<Elder[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const importing = ref(false)
const query = reactive({ page: 1, size: 20, elderId: '' as any })
const dateRange = ref<string[]>([])
const formVisible = ref(false)
const importVisible = ref(false)
const importFile = ref<File | null>(null)
const form = reactive<MealRecord>({ elderId: 0, mealDate: '', mealType: 'lunch', amount: 0, remark: '' })

function mealText(m: string) { return ({ breakfast: '早餐', lunch: '午餐', dinner: '晚餐' } as Record<string, string>)[m] || m }
function mealTag(m: string) { return ({ breakfast: 'info', lunch: 'success', dinner: 'warning' } as Record<string, any>)[m] || 'info' }

async function load() {
  loading.value = true
  try {
    const params: Record<string, any> = { page: query.page, size: query.size }
    if (query.elderId) params.elderId = query.elderId
    if (dateRange.value?.length === 2) { params.from = dateRange.value[0]; params.to = dateRange.value[1] }
    const res = await listMeals(params)
    rows.value = res.list
    total.value = res.total
  } finally { loading.value = false }
}
function reset() { query.page = 1; query.elderId = ''; dateRange.value = []; load() }
function openAdd() {
  Object.assign(form, { id: undefined, elderId: elders.value[0]?.id || 0, mealDate: new Date().toISOString().slice(0, 10), mealType: 'lunch', amount: 0, remark: '' })
  formVisible.value = true
}
function openEdit(row: MealRecord) { Object.assign(form, row); formVisible.value = true }
async function onSave() {
  if (!form.elderId) { ElMessage.warning('请选择老人'); return }
  saving.value = true
  try {
    if (form.id) await updateMeal(form.id, form)
    else await createMeal(form)
    ElMessage.success('已保存'); formVisible.value = false; load()
  } finally { saving.value = false }
}
async function onDelete(row: MealRecord) {
  await ElMessageBox.confirm('确定删除这条用餐记录吗？', '提示', { type: 'warning' })
  await deleteMeal(row.id!); ElMessage.success('已删除'); load()
}
function onExport() {
  const params: Record<string, any> = {}
  if (query.elderId) params.elderId = query.elderId
  if (dateRange.value?.length === 2) { params.from = dateRange.value[0]; params.to = dateRange.value[1] }
  downloadExcel('/meal/export', params)
}
async function downloadTemplate() {
  const token = localStorage.getItem('accessToken')
  const res = await axios.get('/api/meal/template', { responseType: 'blob', headers: token ? { Authorization: `Bearer ${token}` } : {} })
  const url = URL.createObjectURL(new Blob([res.data]))
  const a = document.createElement('a'); a.href = url; a.download = '用餐记录导入模板.xlsx'; a.click()
  URL.revokeObjectURL(url)
}
function openImport() { importFile.value = null; importVisible.value = true }
function onFileChange(file: any) { importFile.value = file.raw as File }
async function onImport() {
  if (!importFile.value) return
  importing.value = true
  try {
    const fd = new FormData(); fd.append('file', importFile.value)
    const token = localStorage.getItem('accessToken')
    const res = await axios.post('/api/meal/import', fd, {
      headers: { 'Content-Type': 'multipart/form-data', ...(token ? { Authorization: `Bearer ${token}` } : {}) }
    })
    const count = res.data?.data ?? 0
    ElMessage.success(`导入成功 ${count} 条`); importVisible.value = false; load()
  } catch (e: any) { ElMessage.error(e.response?.data?.message || '导入失败') }
  finally { importing.value = false }
}
onMounted(async () => {
  await load()
  const res = await listElders({ page: 1, size: 200 })
  elders.value = res.list
})
</script>

<style scoped>
.filter-bar { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
