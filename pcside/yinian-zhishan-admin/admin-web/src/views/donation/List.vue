<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="捐赠人/手机号" clearable style="width:180px" @keyup.enter="load" />
        <el-select v-model="query.auditStatus" placeholder="审核状态" clearable style="width:130px">
          <el-option label="待审核" value="pending" />
          <el-option label="已通过" value="approved" />
          <el-option label="已驳回" value="rejected" />
        </el-select>
        <el-select v-model="query.donorType" placeholder="捐赠人类型" clearable style="width:130px">
          <el-option label="个人" value="personal" />
          <el-option label="企业" value="enterprise" />
          <el-option label="社会人士" value="public" />
        </el-select>
        <el-input v-model="query.itemKeyword" placeholder="物品关键字" clearable style="width:130px" />
        <el-select v-model="query.amountRange" placeholder="金额区间" clearable style="width:130px">
          <el-option label="100元以下" value="0-100" />
          <el-option label="100-1000元" value="100-1000" />
          <el-option label="1000元以上" value="1000-" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button @click="onExport">导出</el-button>
          <el-button v-perm="'donation:edit:create'" type="success" @click="goEdit()">代录捐赠</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="donorName" label="捐赠人" width="120" />
        <el-table-column prop="donorPhone" label="手机号" width="120">
          <template #default="{ row }">{{ row.donorPhone ? row.donorPhone.slice(0,3) + '****' + row.donorPhone.slice(-4) : '—' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="90">
          <template #default="{ row }">{{ donorTypeText(row.donorType) }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="捐赠物品" min-width="130" show-overflow-tooltip />
        <el-table-column label="金额(元)" width="100">
          <template #default="{ row }"><span class="amount">¥{{ row.amount }}</span></template>
        </el-table-column>
        <el-table-column label="发生时间" width="150">
          <template #default="{ row }">{{ fmt(row.occurredAt) }}</template>
        </el-table-column>
        <el-table-column label="来源" width="90">
          <template #default="{ row }">{{ row.source === 'admin' ? '后台代录' : '小程序提交' }}</template>
        </el-table-column>
        <el-table-column label="审核状态" width="100">
          <template #default="{ row }"><el-tag :type="auditTag(row.auditStatus)" size="small">{{ auditText(row.auditStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">明细</el-button>
            <template v-if="row.auditStatus === 'pending'">
              <el-button v-perm="'donation:audit:approve'" link type="success" @click="onAudit(row, 'approve')">通过</el-button>
              <el-button v-perm="'donation:audit:reject'" link type="warning" @click="onAudit(row, 'reject')">驳回</el-button>
            </template>
            <el-button v-if="row.auditStatus === 'approved'" v-perm="'donation:audit:approve'" link type="info" @click="onRevoke(row)">撤销</el-button>
            <el-button v-if="row.auditStatus === 'pending'" v-perm="'donation:edit:update'" link type="primary" @click="goEdit(row.id)">编辑</el-button>
            <el-button v-perm="'donation:edit:update'" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next"
          :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
          :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
      </div>
    </el-card>

    <!-- 明细抽屉 -->
    <el-drawer v-model="detailVisible" title="捐赠明细" size="460px">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="编号">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="捐赠人">{{ detail.donorName }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.donorPhone }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ donorTypeText(detail.donorType) }}</el-descriptions-item>
          <el-descriptions-item label="捐赠物品">{{ detail.itemName }} × {{ detail.itemQty ?? 1 }}</el-descriptions-item>
          <el-descriptions-item label="金额">¥{{ detail.amount }}</el-descriptions-item>
          <el-descriptions-item label="发生时间">{{ fmt(detail.occurredAt) }}</el-descriptions-item>
          <el-descriptions-item label="来源">{{ detail.source === 'admin' ? '后台代录' : '小程序提交' }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">{{ auditText(detail.auditStatus) }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.auditRemark" label="审核备注">{{ detail.auditRemark }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ detail.remark || '—' }}</el-descriptions-item>
        </el-descriptions>
        <div class="img-section" v-if="detailImages.length">
          <div class="img-title">物品图片（点击放大）</div>
          <div class="img-list">
            <el-image v-for="(u, i) in detailImages" :key="i" :src="u" :preview-src-list="detailImages"
              fit="cover" style="width:90px;height:90px;border-radius:6px" />
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDonations, auditDonation, revokeDonation, deleteDonation, getDonation, type Donation } from '@/api/content'
import { downloadExcel } from '@/api/download'

const router = useRouter()
const route = useRoute()
const rows = ref<Donation[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 20, keyword: '', auditStatus: '', donorType: '', itemKeyword: '', amountRange: '' })
const detailVisible = ref(false)
const detail = ref<Donation | null>(null)
const detailImages = computed(() => {
  if (!detail.value?.images) return []
  try { const a = JSON.parse(detail.value.images); return Array.isArray(a) ? a : [] } catch { return [] }
})

function donorTypeText(t?: string) { return ({ personal: '个人', volunteer: '个人', enterprise: '企业', public: '社会人士' } as Record<string,string>)[t || ''] || t || '—' }
function auditText(s?: string) { return ({ pending: '待审核', approved: '已通过', rejected: '已驳回' } as Record<string,string>)[s || ''] || s || '—' }
function auditTag(s?: string) { return ({ pending: 'warning', approved: 'success', rejected: 'danger' } as Record<string,any>)[s || ''] || 'info' }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }

async function load() {
  loading.value = true
  try {
    const params: Record<string, any> = { ...query }
    delete params.amountRange
    if (query.amountRange) {
      const [min, max] = query.amountRange.split('-')
      if (min) params.minAmount = min
      if (max) params.maxAmount = max
    }
    const res = await listDonations(params)
    rows.value = res.list
    total.value = res.total
  } finally { loading.value = false }
}
function reset() {
  Object.assign(query, { page: 1, keyword: '', auditStatus: '', donorType: '', itemKeyword: '', amountRange: '' }); load()
}
function onExport() {
  const params: Record<string, any> = { keyword: query.keyword, auditStatus: query.auditStatus, donorType: query.donorType, itemKeyword: query.itemKeyword }
  if (query.amountRange) { const [min, max] = query.amountRange.split('-'); if (min) params.minAmount = min; if (max) params.maxAmount = max }
  downloadExcel('/donation/export', params)
}
function goEdit(id?: number) { router.push('/Donation/Edit' + (id ? '/' + id : '')) }
async function onAudit(row: Donation, action: string) {
  let reason = ''
  if (action === 'reject') {
    try { const r = await ElMessageBox.prompt('请输入驳回理由', '驳回捐赠', { inputPattern: /\S+/, inputErrorMessage: '理由不能为空' }); reason = r.value }
    catch { return }
  }
  await auditDonation(row.id!, action, reason)
  ElMessage.success(action === 'approve' ? '已通过' : '已驳回'); load()
}
async function onRevoke(row: Donation) {
  await ElMessageBox.confirm('确定将这条已通过捐赠撤销为待审核吗？', '提示', { type: 'warning' })
  await revokeDonation(row.id!); ElMessage.success('已撤销'); load()
}
async function onDelete(row: Donation) {
  await ElMessageBox.confirm('确定删除这条捐赠记录吗？', '提示', { type: 'warning' })
  await deleteDonation(row.id!); ElMessage.success('已删除'); load()
}
async function openDetail(row: Donation) { detail.value = await getDonation(row.id!); detailVisible.value = true }
// 「捐赠列表」与「捐赠审核」复用本组件，切换路由时 onMounted 不会重跑，
// 必须监听 path 变化并重置筛选后重新加载。
watch(() => route.path, (path) => {
  Object.assign(query, { page: 1, keyword: '', auditStatus: '', donorType: '', itemKeyword: '', amountRange: '' })
  if (path.endsWith('/Audit')) query.auditStatus = 'pending'
  if (route.query.auditStatus) query.auditStatus = String(route.query.auditStatus)
  load()
}, { immediate: true })
</script>

<style scoped>
.filter-bar { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.amount { color: #F26522; font-weight: 600; }
.img-section { margin-top: 20px; }
.img-title { font-size: 13px; color: #606266; margin-bottom: 10px; }
.img-list { display: flex; gap: 10px; flex-wrap: wrap; }
</style>
