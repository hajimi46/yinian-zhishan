<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="姓名/手机号" clearable style="width:200px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:120px">
          <el-option label="启用" value="enabled" />
          <el-option label="停用" value="disabled" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column label="头像" width="60">
          <template #default="{ row }">
            <el-avatar v-if="row.avatar" :size="36" :src="row.avatar" />
            <el-avatar v-else :size="36" class="avatar-fallback">{{ row.name?.slice(0,1) }}</el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column prop="age" label="年龄" width="70" />
        <el-table-column prop="identity" label="身份" width="110" show-overflow-tooltip />
        <el-table-column prop="company" label="所在公司" width="140" show-overflow-tooltip />
        <el-table-column label="手机号" width="130">
          <template #default="{ row }">{{ maskPhone(row.phone) }}</template>
        </el-table-column>
        <el-table-column label="累计指标" min-width="200">
          <template #default="{ row }">
            <div class="metrics">
              <span>{{ row.totalHours }}h</span> · <span>{{ row.donationTimes }}次</span> · <span>¥{{ row.donationAmount }}</span>
            </div>
            <div class="stars-row"><StarCells :hours="row.starHours" :times="row.starTimes" :amount="row.starAmount" /></div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 'enabled' ? 'success' : 'info'" size="small">{{ row.status === 'enabled' ? '启用' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ fmt(row.registeredAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'user:volunteer:update'" link :type="row.status === 'enabled' ? 'danger' : 'success'"
              @click="onToggle(row)">{{ row.status === 'enabled' ? '停用' : '启用' }}</el-button>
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
import { listVolunteers, setVolunteerStatus, type VolunteerVO } from '@/api/user'
import StarCells from '@/components/StarCells.vue'

const loading = ref(false)
const rows = ref<VolunteerVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '', status: '' })

function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }
function maskPhone(p?: string) { return p && p.length >= 7 ? p.slice(0, 3) + '****' + p.slice(-4) : p || '—' }

async function load() {
  loading.value = true
  try {
    const params: Record<string, any> = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status) params.status = query.status
    const res = await listVolunteers(params)
    rows.value = res.list
    total.value = res.total
  } finally { loading.value = false }
}
function reset() { query.keyword = ''; query.status = ''; query.page = 1; load() }

async function onToggle(row: VolunteerVO) {
  const next = row.status === 'enabled' ? 'disabled' : 'enabled'
  const tip = next === 'disabled'
    ? `确定停用「${row.name}」吗？停用后将不能报名，也不计入活跃统计。`
    : `确定启用「${row.name}」吗？`
  await ElMessageBox.confirm(tip, '提示', { type: next === 'disabled' ? 'warning' : 'info' })
  await setVolunteerStatus(row.id, next)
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
.avatar-fallback { background: var(--yn-gradient); }
</style>
