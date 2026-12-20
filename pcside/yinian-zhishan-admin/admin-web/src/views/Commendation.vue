<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>表彰公示管理</span>
          <el-alert type="info" :closable="false" show-icon
            title="星级由服务时长/捐赠次数/捐赠金额明细自动计算，管理员只能置顶或隐藏，不能篡改星级。" style="max-width:560px" />
        </div>
      </template>

      <div class="filter-bar">
        <el-radio-group v-model="subject" @change="load">
          <el-radio-button value="volunteer">个人志愿者</el-radio-button>
          <el-radio-button value="enterprise">爱心企业</el-radio-button>
        </el-radio-group>
        <el-select v-model="metric" style="width:150px" @change="load">
          <el-option label="服务时长榜" value="hours" />
          <el-option label="捐赠次数榜" value="times" />
          <el-option label="捐赠金额榜" value="amount" />
        </el-select>
        <el-switch v-model="onlyPublic" active-text="仅首页公示" @change="load" />
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column label="排名" width="70">
          <template #default="{ $index }">
            <span :class="rankClass($index)">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="160">
          <template #default="{ row }">
            <div class="name-cell">
              <el-avatar v-if="row.avatar" :size="32" :src="row.avatar" />
              <el-avatar v-else :size="32" class="avatar-fallback">{{ row.name?.slice(0,1) }}</el-avatar>
              <span>{{ row.name }}</span>
              <el-tag v-if="row.topped" type="danger" size="small" effect="dark">置顶</el-tag>
              <el-tag v-if="row.hidden" type="info" size="small">隐藏</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="三维度星级" min-width="200">
          <template #default="{ row }"><StarCells :hours="row.starHours" :times="row.starTimes" :amount="row.starAmount" /></template>
        </el-table-column>
        <el-table-column label="服务时长" width="110">
          <template #default="{ row }">{{ row.totalHours }}h</template>
        </el-table-column>
        <el-table-column label="捐赠次数" width="100">
          <template #default="{ row }">{{ row.donationTimes }}次</template>
        </el-table-column>
        <el-table-column label="捐赠金额" width="120">
          <template #default="{ row }">¥{{ row.donationAmount }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'commendation:flag:update'" link :type="row.topped ? 'warning' : 'primary'" @click="toggleFlag(row, 'top')">
              {{ row.topped ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button v-perm="'commendation:flag:update'" link :type="row.hidden ? 'success' : 'info'" @click="toggleFlag(row, 'hidden')">
              {{ row.hidden ? '取消隐藏' : '隐藏' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="empty-tip" v-if="!rows.length && !loading">暂无上榜数据（未获得任何星级的对象不参与公示）</div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { commendationRanking, setCommendationFlag, removeCommendationFlag, type CommendationItem } from '@/api/user'
import StarCells from '@/components/StarCells.vue'

const loading = ref(false)
const rows = ref<CommendationItem[]>([])
const subject = ref('volunteer')
const metric = ref('hours')
const onlyPublic = ref(false)

function rankClass(i: number) {
  return i === 0 ? 'rank-1' : i === 1 ? 'rank-2' : i === 2 ? 'rank-3' : ''
}

async function load() {
  loading.value = true
  try {
    rows.value = await commendationRanking({
      subject: subject.value,
      metric: metric.value,
      onlyPublic: onlyPublic.value
    })
  } finally { loading.value = false }
}

async function toggleFlag(row: CommendationItem, flag: string) {
  const isOn = flag === 'top' ? row.topped : row.hidden
  const label = flag === 'top' ? '置顶' : '隐藏'
  if (isOn) {
    await ElMessageBox.confirm(`确定取消「${row.name}」的${label}吗？`, '提示', { type: 'warning' })
    await removeCommendationFlag({ targetType: row.targetType, targetId: row.id, flag })
  } else {
    await ElMessageBox.confirm(`确定${label}「${row.name}」吗？`, '提示', { type: 'warning' })
    await setCommendationFlag({ targetType: row.targetType, targetId: row.id, flag })
  }
  ElMessage.success('操作成功')
  load()
}

onMounted(load)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; gap: 16px; }
.filter-bar { display: flex; gap: 16px; align-items: center; margin-bottom: 16px; }
.name-cell { display: flex; align-items: center; gap: 8px; }
.avatar-fallback { background: var(--yn-gradient); }
.rank-1 { color: #f7a11a; font-weight: 700; font-size: 16px; }
.rank-2 { color: #909399; font-weight: 700; font-size: 15px; }
.rank-3 { color: #cd7f32; font-weight: 700; }
.empty-tip { text-align: center; padding: 40px; color: #909399; }
</style>
