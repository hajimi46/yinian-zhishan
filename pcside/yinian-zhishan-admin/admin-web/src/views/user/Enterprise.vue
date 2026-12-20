<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="企业名/联系人" clearable style="width:200px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:130px">
          <el-option label="待审核" value="pending" />
          <el-option label="已通过" value="enabled" />
          <el-option label="已拒绝" value="rejected" />
          <el-option label="已停用" value="disabled" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column label="Logo" width="60">
          <template #default="{ row }">
            <el-image v-if="row.logo" :src="row.logo" style="width:36px;height:36px" fit="contain" />
            <el-avatar v-else :size="36" class="logo-fallback">{{ row.name?.slice(0,1) }}</el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="企业名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="companyType" label="企业类型" width="120" />
        <el-table-column prop="contactName" label="联系人" width="100" />
        <el-table-column label="联系电话" width="130">
          <template #default="{ row }">{{ maskPhone(row.contactPhone) }}</template>
        </el-table-column>
        <el-table-column label="累计指标" min-width="200">
          <template #default="{ row }">
            <div class="metrics"><span>{{ row.totalHours }}h</span> · <span>{{ row.donationTimes }}次</span> · <span>¥{{ row.donationAmount }}</span></div>
            <div class="stars-row"><StarCells :hours="row.starHours" :times="row.starTimes" :amount="row.starAmount" /></div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ fmt(row.registeredAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <el-button v-perm="'user:enterprise:update'" link type="success" @click="onAudit(row, 'enabled')">通过</el-button>
              <el-button v-perm="'user:enterprise:update'" link type="danger" @click="onAudit(row, 'rejected')">拒绝</el-button>
            </template>
            <el-button v-else v-perm="'user:enterprise:update'" link
              :type="row.status === 'enabled' ? 'danger' : 'success'"
              @click="onToggle(row)">{{ actionText(row.status) }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next"
          :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
          :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listEnterprises, setEnterpriseStatus, type EnterpriseVO } from '@/api/user'
import StarCells from '@/components/StarCells.vue'

const loading = ref(false)
const rows = ref<EnterpriseVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '', status: '' })

function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }
function maskPhone(p?: string) { return p && p.length >= 7 ? p.slice(0, 3) + '****' + p.slice(-4) : p || '—' }

function statusText(s?: string) {
  return ({ pending: '待审核', enabled: '已通过', rejected: '已拒绝', disabled: '已停用' } as Record<string, string>)[s || ''] || s || '—'
}
function statusTagType(s?: string) {
  return ({ pending: 'warning', enabled: 'success', rejected: 'danger', disabled: 'info' } as Record<string, string>)[s || ''] || 'info'
}
function actionText(s?: string) {
  return s === 'enabled' ? '停用' : '启用'
}

async function load() {
  loading.value = true
  try {
    const params: Record<string, any> = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status) params.status = query.status
    const res = await listEnterprises(params)
    rows.value = res.list
    total.value = res.total
  } finally { loading.value = false }
}
function reset() { query.keyword = ''; query.status = ''; query.page = 1; load() }

async function onAudit(row: EnterpriseVO, status: 'enabled' | 'rejected') {
  const pass = status === 'enabled'
  const tip = pass
    ? `通过「${row.name}」的企业入驻申请？通过后将在小程序首页展示。`
    : `拒绝「${row.name}」的企业入驻申请？`
  await ElMessageBox.confirm(tip, '企业入驻审核', { type: pass ? 'info' : 'warning' })
  await setEnterpriseStatus(row.id, status)
  ElMessage.success(pass ? '已通过，企业将在小程序展示' : '已拒绝')
  load()
}

async function onToggle(row: EnterpriseVO) {
  const next = row.status === 'enabled' ? 'disabled' : 'enabled'
  const tip = next === 'disabled'
    ? `确定停用「${row.name}」吗？停用后将不在小程序展示，也不计入活跃统计。`
    : `确定启用「${row.name}」吗？`
  await ElMessageBox.confirm(tip, '提示', { type: next === 'disabled' ? 'warning' : 'info' })
  await setEnterpriseStatus(row.id, next)
  ElMessage.success(next === 'disabled' ? '已停用' : '已启用')
  load()
}
onMounted(load)
</script>

<style scoped>
.filter-bar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.metrics { font-size: 13px; color: #303133; }
.stars-row { margin-top: 2px; }
.logo-fallback { background: var(--yn-gradient); }
</style>
