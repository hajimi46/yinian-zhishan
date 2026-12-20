<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="姓名/手机号" clearable style="width:190px" @keyup.enter="load" />
        <el-select v-model="query.community" placeholder="所属社区" clearable style="width:150px">
          <el-option v-for="c in communities" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="query.ageRange" placeholder="年龄段" clearable style="width:130px">
          <el-option label="60岁以下" value="under60" />
          <el-option label="60-69岁" value="60_69" />
          <el-option label="70-79岁" value="70_79" />
          <el-option label="80岁以上" value="over80" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable style="width:110px">
          <el-option label="在用" value="enabled" />
          <el-option label="停用" value="discarded" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button v-perm="'elder:list:export'" @click="onExport">导出</el-button>
          <el-button v-perm="'elder:edit:create'" type="success" @click="goEdit()">新增老人</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column label="性别" width="70">
          <template #default="{ row }">{{ row.gender === 'male' ? '男' : row.gender === 'female' ? '女' : '—' }}</template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="70" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="community" label="所属社区" min-width="130" show-overflow-tooltip />
        <el-table-column prop="mealCardNo" label="助餐卡号" width="120" />
        <el-table-column prop="guardianName" label="监护人" width="100" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 'enabled' ? 'success' : 'info'" size="small">{{ row.status === 'enabled' ? '在用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'elder:edit:update'" link type="primary" @click="goEdit(row.id)">编辑</el-button>
            <el-button v-perm="'elder:edit:update'" link :type="row.status === 'enabled' ? 'warning' : 'success'" @click="onToggleStatus(row)">
              {{ row.status === 'enabled' ? '停用' : '启用' }}
            </el-button>
            <el-button v-perm="'elder:edit:update'" link type="danger" @click="onDelete(row)">删除</el-button>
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listElders, deleteElder, setElderStatus, type Elder } from '@/api/elder'
import { downloadExcel } from '@/api/download'

const router = useRouter()
const rows = ref<Elder[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 20, keyword: '', community: '', ageRange: '', status: '' })
const communities = computed(() => Array.from(new Set(rows.value.map(r => r.community).filter(Boolean) as string[])))

async function load() {
  loading.value = true
  try {
    const res = await listElders({ ...query })
    rows.value = res.list
    total.value = res.total
  } finally { loading.value = false }
}
function reset() { Object.assign(query, { page: 1, keyword: '', community: '', ageRange: '', status: '' }); load() }
function goEdit(id?: number) { router.push('/Elder/Edit' + (id ? '/' + id : '')) }
function onExport() {
  downloadExcel('/elder/export', { keyword: query.keyword, community: query.community, ageRange: query.ageRange, status: query.status })
}
async function onToggleStatus(row: Elder) {
  const next = row.status === 'enabled' ? 'discarded' : 'enabled'
  await setElderStatus(row.id!, next)
  ElMessage.success(next === 'enabled' ? '已启用' : '已停用')
  load()
}
async function onDelete(row: Elder) {
  await ElMessageBox.confirm(`确定删除老人「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteElder(row.id!)
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>

<style scoped>
.filter-bar { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
