<template>
  <div class="page">
    <!-- 活动选择器：解决从侧边菜单无 id 进入导致 500 的问题 -->
    <el-card shadow="never" style="margin-bottom:16px">
      <div class="activity-picker">
        <span class="picker-label">当前活动：</span>
        <el-select v-model="selectedId" filterable clearable placeholder="请选择要查看报名名单的活动"
          style="width:380px" @change="onActivityChange">
          <el-option v-for="a in activityOptions" :key="a.id" :label="a.title" :value="a.id!" />
        </el-select>
        <span v-if="!activityId" class="picker-hint">↑ 请选择活动，或到「活动列表」点该活动的"报名名单"进入</span>
      </div>
    </el-card>

    <template v-if="activityId">
      <el-card shadow="never" style="margin-bottom:16px">
        <template #header><span>报名概览</span></template>
        <el-row :gutter="16">
          <el-col :span="5"><div class="stat"><div class="stat-label">正式报名</div><div class="stat-value">{{ overview.joined || 0 }}</div></div></el-col>
          <el-col :span="5"><div class="stat"><div class="stat-label">候补人数</div><div class="stat-value warn">{{ overview.waitlist || 0 }}</div></div></el-col>
          <el-col :span="5"><div class="stat"><div class="stat-label">到场人数</div><div class="stat-value">{{ overview.attended || 0 }}</div></div></el-col>
          <el-col :span="5"><div class="stat"><div class="stat-label">按时到场率</div><div class="stat-value">{{ overview.onTimeRate || 0 }}%</div></div></el-col>
          <el-col :span="4"><div class="stat"><div class="stat-label">累计服务时长</div><div class="stat-value">{{ Math.round((overview.totalMinutes || 0) / 60 * 10) / 10 }}h</div></div></el-col>
        </el-row>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>报名名单</span>
            <div>
              <el-button v-perm="'activity:signup:verify'" type="primary" style="margin-right:8px" @click="openCreate">代报名</el-button>
              <el-button @click="router.push('/Activity/List')">返回活动列表</el-button>
            </div>
          </div>
        </template>

        <div class="filter-bar">
          <el-select v-model="query.status" placeholder="报名状态" clearable style="width:130px">
            <el-option label="正式" value="joined" />
            <el-option label="候补" value="waitlist" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
          <el-input v-model="query.keyword" placeholder="姓名/手机号" clearable style="width:180px" @keyup.enter="load" />
          <div class="filter-actions">
            <el-button type="primary" @click="load">查询</el-button>
            <el-button @click="reset">重置</el-button>
          </div>
        </div>

        <el-table :data="rows" v-loading="loading" stripe border style="width:100%" @selection-change="onSelect">
          <el-table-column type="selection" width="46" />
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="name" label="报名人" width="110" />
          <el-table-column prop="phone" label="手机号" width="130">
            <template #default="{ row }">{{ maskPhone(row.phone) }}</template>
          </el-table-column>
          <el-table-column label="类型" width="90">
            <template #default="{ row }">{{ row.userType === 'enterprise' ? '企业' : '个人' }}</template>
          </el-table-column>
          <el-table-column label="报名状态" width="100">
            <template #default="{ row }">
              <el-tag :type="signupTag(row.status)" size="small">{{ signupText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="报名时间" width="160">
            <template #default="{ row }">{{ fmt(row.signupAt) }}</template>
          </el-table-column>
          <el-table-column label="到场标记" width="120">
            <template #default="{ row }">
              <el-select :model-value="row.arriveStatus" size="small" style="width:100px"
                @change="(v: string) => onArrival(row, v)">
                <el-option label="未标记" value="unmarked" />
                <el-option label="按时到达" value="on_time" />
                <el-option label="迟到" value="late" />
                <el-option label="缺席" value="absent" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="服务时长" width="110">
            <template #default="{ row }">
              <el-button link type="primary" @click="openMinutes(row)">{{ row.serviceMinutes || 0 }} 分钟</el-button>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'waitlist'" link type="success" @click="onPromote(row)">转正</el-button>
              <el-button v-if="row.status === 'joined'" link type="danger" @click="onCancel(row)">取消</el-button>
              <el-button link type="danger" @click="onDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="batch-bar" v-if="selected.length">
          已选 {{ selected.length }} 项：
          <el-select v-model="batchArrival" placeholder="批量到场" size="small" style="width:120px">
            <el-option label="按时到达" value="on_time" />
            <el-option label="迟到" value="late" />
            <el-option label="缺席" value="absent" />
          </el-select>
          <el-button size="small" @click="applyBatchArrival">应用</el-button>
          <el-input-number v-model="batchMinutes" :min="0" :max="1440" size="small" controls-position="right" style="width:120px" />
          <el-button size="small" type="primary" @click="applyBatchMinutes">批量补录时长</el-button>
        </div>

        <div class="pager">
          <el-pagination background layout="total, sizes, prev, pager, next"
            :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
            :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
        </div>
      </el-card>
    </template>

    <el-card v-else shadow="never" class="picker-empty">
      <el-empty description="请先选择一个活动，查看其报名名单" :image-size="100" />
    </el-card>

    <!-- 时长补录弹窗 -->
    <el-dialog v-model="minutesVisible" title="补录服务时长" width="420px">
      <div class="dialog-name">{{ current?.name }} · {{ maskPhone(current?.phone) }}</div>
      <el-form label-width="90px">
        <el-form-item label="服务时长">
          <el-input-number v-model="minutesValue" :min="0" :max="1440" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="minutesRemark" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="minutesVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveMinutes">保存（自动重算星级）</el-button>
      </template>
    </el-dialog>

    <!-- 代报名弹窗（只展示启用用户） -->
    <el-dialog v-model="createVisible" title="代报名" width="460px">
      <el-form label-width="90px">
        <el-form-item label="用户类型">
          <el-radio-group v-model="createForm.userType" @change="loadCandidates">
            <el-radio value="volunteer">个人志愿者</el-radio>
            <el-radio value="enterprise">爱心企业</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="报名用户">
          <el-select v-model="createForm.targetId" filterable placeholder="请选择启用用户" style="width:100%" :loading="candidateLoading">
            <el-option v-for="u in candidates" :key="u.id" :label="u.name" :value="u.id" />
          </el-select>
          <div class="form-tip">仅显示启用状态的用户；停用用户无法报名</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">确认报名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listActivities, listSignups, createSignup, signupOverview, markArrival, batchMarkArrival, setServiceMinutes,
  batchSetServiceMinutes, cancelSignup, promoteSignup, deleteSignup, type Signup, type Activity
} from '@/api/activity'
import { listVolunteers, listEnterprises } from '@/api/user'

const router = useRouter()
const route = useRoute()
// 只有合法正整数 id 才视为有效，避免 NaN/0 拼进 URL 触发后端 500
const activityId = computed(() => {
  const v = Number(route.params.id)
  return Number.isFinite(v) && v > 0 ? v : null
})
const selectedId = ref<number | null>(null)
const activityOptions = ref<Activity[]>([])
const loading = ref(false)
const saving = ref(false)
const rows = ref<Signup[]>([])
const total = ref(0)
const overview = ref<Record<string, any>>({})
const selected = ref<Signup[]>([])
const query = reactive({ page: 1, size: 20, status: '', keyword: '' })
const batchArrival = ref('on_time')
const batchMinutes = ref(0)

const minutesVisible = ref(false)
const current = ref<Signup | null>(null)
const minutesValue = ref(0)
const minutesRemark = ref('')

// 代报名
const createVisible = ref(false)
const creating = ref(false)
const candidateLoading = ref(false)
const candidates = ref<{ id: number; name: string }[]>([])
const createForm = reactive({ userType: 'volunteer', targetId: null as number | null })

function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }
function maskPhone(p?: string) { return p && p.length >= 7 ? p.slice(0, 3) + '****' + p.slice(-4) : p || '—' }
function signupText(s: string) { return ({ joined: '正式', waitlist: '候补', cancelled: '已取消' } as Record<string, string>)[s] || s }
function signupTag(s: string) { return ({ joined: 'success', waitlist: 'warning', cancelled: 'info' } as Record<string, string>)[s] || 'info' }

async function loadActivityOptions() {
  try {
    const res = await listActivities({ page: 1, pageSize: 200 })
    activityOptions.value = res.list || []
  } catch { /* 无活动权限时保持空，不影响页面 */ }
}

function onActivityChange(id: number | null) {
  if (!id) return
  router.replace('/Activity/Signups/' + id)
}

watch(activityId, (id) => {
  if (id) {
    selectedId.value = id
    load()
  } else {
    selectedId.value = null
    rows.value = []
    overview.value = {}
    total.value = 0
  }
}, { immediate: true })

async function load() {
  if (!activityId.value) return
  loading.value = true
  try {
    const params: Record<string, any> = { page: query.page, size: query.size, activityId: activityId.value }
    if (query.status) params.status = query.status
    if (query.keyword) params.keyword = query.keyword
    const res = await listSignups(params)
    rows.value = res.list
    total.value = res.total
    overview.value = await signupOverview(activityId.value)
  } finally {
    loading.value = false
  }
}
function reset() { query.status = ''; query.keyword = ''; query.page = 1; load() }
function onSelect(val: Signup[]) { selected.value = val }

async function onArrival(row: Signup, v: string) {
  await markArrival(row.id, v)
  ElMessage.success('已标记')
  load()
}
async function openMinutes(row: Signup) {
  current.value = row
  minutesValue.value = row.serviceMinutes || 0
  minutesRemark.value = row.serviceRemark || ''
  minutesVisible.value = true
}
async function saveMinutes() {
  if (!current.value) return
  saving.value = true
  try {
    await setServiceMinutes(current.value.id, minutesValue.value, minutesRemark.value)
    ElMessage.success('已保存，志愿者总时长与星级已实时重算')
    minutesVisible.value = false
    load()
  } finally { saving.value = false }
}

async function applyBatchArrival() {
  const ids = selected.value.map(s => s.id)
  await batchMarkArrival(ids, batchArrival.value)
  ElMessage.success(`已批量标记 ${ids.length} 项`)
  load()
}
async function applyBatchMinutes() {
  const ids = selected.value.map(s => s.id)
  await batchSetServiceMinutes(ids, batchMinutes.value)
  ElMessage.success(`已为 ${ids.length} 人补录 ${batchMinutes.value} 分钟`)
  load()
}
async function onPromote(row: Signup) {
  await ElMessageBox.confirm(`确定将「${row.name}」由候补转为正式报名吗？`, '提示', { type: 'warning' })
  await promoteSignup(row.id)
  ElMessage.success('已转正')
  load()
}
async function onCancel(row: Signup) {
  await ElMessageBox.confirm(`确定取消「${row.name}」的正式报名吗？系统将自动把最早候补转为正式。`, '提示', { type: 'warning' })
  const promoted = await cancelSignup(row.id)
  ElMessage.success(promoted ? '已取消，候补已自动转正' : '已取消，暂无候补可转正')
  load()
}
async function onDelete(row: Signup) {
  await ElMessageBox.confirm(`确定删除「${row.name}」的报名记录吗？`, '危险操作', { type: 'error' })
  await deleteSignup(row.id)
  ElMessage.success('已删除')
  load()
}

async function loadCandidates() {
  createForm.targetId = null
  candidateLoading.value = true
  try {
    const params = { page: 1, size: 500, status: 'enabled' }
    const res = createForm.userType === 'volunteer'
      ? await listVolunteers(params) : await listEnterprises(params)
    candidates.value = (res.list || []).map((u: any) => ({ id: u.id, name: u.name }))
  } finally { candidateLoading.value = false }
}
function openCreate() {
  if (!activityId.value) { ElMessage.warning('请先选择活动'); return }
  createForm.userType = 'volunteer'
  createForm.targetId = null
  createVisible.value = true
  loadCandidates()
}
async function submitCreate() {
  if (!createForm.targetId) { ElMessage.warning('请选择报名用户'); return }
  creating.value = true
  try {
    const waitlisted = await createSignup({
      activityId: activityId.value!, userType: createForm.userType, targetId: createForm.targetId
    })
    ElMessage.success(waitlisted ? '已加入候补名单' : '报名成功')
    createVisible.value = false
    load()
  } finally { creating.value = false }
}

onMounted(loadActivityOptions)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.activity-picker { display: flex; align-items: center; gap: 12px; }
.picker-label { font-size: 14px; color: #606266; white-space: nowrap; }
.picker-hint { font-size: 12px; color: #e6a23c; }
.picker-empty { min-height: 320px; display: flex; align-items: center; justify-content: center; }
.filter-bar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.batch-bar { margin-top: 12px; padding: 10px; background: #f5f7fa; display: flex; gap: 8px; align-items: center; }
.stat { text-align: center; padding: 8px; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 24px; font-weight: 700; color: #F26522; margin-top: 4px; }
.stat-value.warn { color: #e6a23c; }
.unit { margin-left: 8px; color: #606266; }
.dialog-name { margin-bottom: 16px; color: #606266; }
.form-tip { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
