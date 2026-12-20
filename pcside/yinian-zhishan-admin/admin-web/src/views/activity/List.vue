<template>
  <div class="page">
    <el-card shadow="never">
      <!-- 筛选区 -->
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="标题/地点关键字" clearable style="width:220px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="活动状态" clearable style="width:140px">
          <el-option label="草稿" value="draft" />
          <el-option label="已发布" value="published" />
          <el-option label="进行中" value="ongoing" />
          <el-option label="已结束" value="finished" />
          <el-option label="已取消" value="cancelled" />
        </el-select>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD HH:mm:ss"
          start-placeholder="开始日期" end-placeholder="结束日期" style="width:260px" />
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button v-perm="'activity:edit:create'" type="success" @click="goEdit()">新建活动</el-button>
        </div>
      </div>

      <!-- 表格 -->
      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column prop="title" label="活动标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="封面" width="70">
          <template #default="{ row }">
            <el-image v-if="row.cover" :src="row.cover" style="width:44px;height:44px" fit="cover" />
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="活动时间" width="170">
          <template #default="{ row }">{{ fmtShort(row.startAt) }}</template>
        </el-table-column>
        <el-table-column prop="place" label="地点" min-width="130" show-overflow-tooltip />
        <el-table-column label="报名倒计时" width="150">
          <template #default="{ row }">
            <span v-if="row.status === 'cancelled' || row.status === 'finished'" class="text-muted">—</span>
            <span v-else-if="countdown(row.deadline)" class="text-danger">{{ countdown(row.deadline) }}</span>
            <span v-else class="text-muted">已截止</span>
          </template>
        </el-table-column>
        <el-table-column label="报名/名额" width="110">
          <template #default="{ row }">
            <span :class="row.joinedCount >= row.quota ? 'text-danger' : ''">{{ row.joinedCount }}/{{ row.quota }}</span>
            <span v-if="row.waitlistCount" class="text-warn"> (候补{{ row.waitlistCount }})</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goEdit(row.id)">编辑</el-button>
            <el-button v-perm="'activity:signup:query'" link type="primary" @click="goSignups(row.id)">报名名单</el-button>
            <el-button v-if="row.status === 'draft'" v-perm="'activity:publish:update'" link type="success" @click="onPublish(row)">发布</el-button>
            <el-button v-if="row.status === 'published'" v-perm="'activity:publish:update'" link type="warning" @click="onOffline(row)">下线</el-button>
            <el-button v-if="row.status === 'ongoing'" v-perm="'activity:publish:update'" link type="warning" @click="onFinish(row)">结束</el-button>
            <el-button v-perm="'activity:edit:create'" link type="info" @click="onCopy(row)">复制</el-button>
            <el-button v-if="row.status !== 'cancelled' && row.status !== 'finished'" v-perm="'activity:cancel:update'" link type="danger" @click="onCancel(row)">取消</el-button>
            <el-button v-perm="'activity:delete:delete'" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next, jumper"
          :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
          :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listActivities, publishActivity, offlineActivity, cancelActivity, finishActivity,
  copyActivity, deleteActivity, type Activity
} from '@/api/activity'

const router = useRouter()
const loading = ref(false)
const rows = ref<Activity[]>([])
const total = ref(0)
const dateRange = ref<string[]>([])
const query = reactive({ page: 1, size: 20, keyword: '', status: '' })

function fmtShort(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }

function statusText(s?: string): string {
  return ({ draft: '草稿', published: '已发布', ongoing: '进行中', finished: '已结束', cancelled: '已取消' } as Record<string, string>)[s || ''] || '—'
}
function statusTag(s?: string): string {
  return ({ draft: 'info', published: 'success', ongoing: 'primary', finished: 'warning', cancelled: 'danger' } as Record<string, string>)[s || ''] || 'info'
}

/** Remaining time until registration deadline. */
function countdown(deadline?: string): string {
  if (!deadline) return ''
  const diff = new Date(deadline.replace(' ', 'T')).getTime() - Date.now()
  if (diff <= 0) return ''
  const d = Math.floor(diff / 86400000)
  const h = Math.floor((diff % 86400000) / 3600000)
  return d > 0 ? `剩余${d}天${h}小时` : `剩余${h}小时`
}

async function load() {
  loading.value = true
  try {
    const params: Record<string, any> = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status) params.status = query.status
    if (dateRange.value?.length === 2) {
      params.from = dateRange.value[0]
      params.to = dateRange.value[1]
    }
    const res = await listActivities(params)
    rows.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function reset() {
  query.keyword = ''
  query.status = ''
  dateRange.value = []
  query.page = 1
  load()
}

function goEdit(id?: number) { router.push(id ? `/Activity/Edit/${id}` : '/Activity/Edit') }
function goSignups(id: number) { router.push(`/Activity/Signups/${id}`) }

async function onPublish(row: Activity) {
  await ElMessageBox.confirm(`确定发布活动「${row.title}」吗？`, '提示', { type: 'warning' })
  await publishActivity(row.id!)
  ElMessage.success('已发布')
  load()
}
async function onOffline(row: Activity) {
  await ElMessageBox.confirm(`确定下线活动「${row.title}」吗？`, '提示', { type: 'warning' })
  await offlineActivity(row.id!)
  ElMessage.success('已下线')
  load()
}
async function onFinish(row: Activity) {
  await ElMessageBox.confirm(`确定结束活动「${row.title}」吗？`, '提示', { type: 'warning' })
  await finishActivity(row.id!)
  ElMessage.success('已结束')
  load()
}
async function onCopy(row: Activity) {
  await copyActivity(row.id!)
  ElMessage.success('已复制为新草稿')
  load()
}
async function onCancel(row: Activity) {
  const { value } = await ElMessageBox.prompt('请输入取消原因', '取消活动', {
    inputPlaceholder: '如：天气原因',
    inputValidator: (v) => (v && v.trim() ? true : '请填写取消原因')
  })
  await cancelActivity(row.id!, value)
  ElMessage.success('已取消，报名记录保留并标记')
  load()
}
async function onDelete(row: Activity) {
  await ElMessageBox.confirm(`确定删除活动「${row.title}」吗？删除后不可恢复。`, '危险操作', { type: 'error' })
  await deleteActivity(row.id!)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.page { padding: 0; }
.filter-bar { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.text-danger { color: #d03050; }
.text-warn { color: #e6a23c; }
.text-muted { color: #c0c4cc; }
</style>
