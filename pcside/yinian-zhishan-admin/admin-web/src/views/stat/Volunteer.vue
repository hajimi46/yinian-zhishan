<template>
  <div class="stat-page">
    <div class="page-head">
      <div>
        <h2>志愿者统计</h2>
        <p>志愿者参与情况、服务频次分布与参与次数排行</p>
      </div>
    </div>

    <div class="card-grid">
      <div class="stat-card" v-for="c in cards" :key="c.key">
        <div class="stat-icon" :style="{ background: c.bg, color: c.color }">
          <el-icon :size="24"><component :is="c.icon" /></el-icon>
        </div>
        <div>
          <div class="stat-value">{{ c.value }}<span>{{ c.unit }}</span></div>
          <div class="stat-label">{{ c.label }}</div>
        </div>
      </div>
    </div>

    <el-row :gutter="14">
      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="chart-card">
          <template #header><span>参与活动频次分布</span></template>
          <EChart :option="freqOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="chart-card">
          <template #header><span>参与次数 Top 10（服务时长）</span></template>
          <EChart :option="topOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="rank-card">
      <template #header>
        <div class="rank-head"><span>参加次数排名 Top 20</span></div>
      </template>
      <el-table :data="ranking" size="small" stripe v-loading="loading" empty-text="暂无数据">
        <el-table-column label="排名" width="70" align="center">
          <template #default="{ $index }">
            <span class="rank-no" :class="{ top1: $index === 0, top2: $index === 1, top3: $index === 2 }">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" min-width="120" show-overflow-tooltip />
        <el-table-column prop="phoneMasked" label="手机号" min-width="140" />
        <el-table-column prop="times" label="参与次数" width="110" align="center" />
        <el-table-column label="累计服务时长" width="140" align="center">
          <template #default="{ row }">{{ row.totalHours }} h</template>
        </el-table-column>
        <el-table-column label="时长星级" width="120" align="center">
          <template #default="{ row }"><span class="star-cell">{{ stars(row.starHours) }}</span></template>
        </el-table-column>
        <el-table-column label="捐赠次数星级" width="130" align="center">
          <template #default="{ row }"><span class="star-cell">{{ stars(row.starTimes) }}</span></template>
        </el-table-column>
        <el-table-column label="捐赠金额星级" width="130" align="center">
          <template #default="{ row }"><span class="star-cell">{{ stars(row.starAmount) }}</span></template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { UserFilled, User, DataLine, Star } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { statVolunteer, type StatResult, type RankRow } from '@/api/stat'

const COLORS = ['#F26522', '#3b82f6', '#18a058', '#d48806', '#722ed1']
const data = ref<StatResult | null>(null)
const loading = ref(false)

const cards = computed(() => {
  const c = data.value?.cards || {}
  return [
    { key: 'total', label: '注册志愿者总数', value: c.total ?? '—', unit: '人', icon: UserFilled, bg: '#FFF0E6', color: '#F26522' },
    { key: 'participated', label: '参与过活动人数', value: c.participated ?? '—', unit: '人', icon: User, bg: '#E7F5EC', color: '#18a058' },
    { key: 'rate', label: '活动参与率', value: c.rate ?? '—', unit: '%', icon: DataLine, bg: '#E8F0FE', color: '#3b82f6' },
    { key: 'star', label: '星级体系', value: 5, unit: '级', icon: Star, bg: '#FDF3D8', color: '#d48806' }
  ]
})

const ranking = computed<RankRow[]>(() => data.value?.ranking || [])

const freqOption = computed<EChartsOption>(() => {
  const items = data.value?.freq || []
  return {
    color: COLORS,
    tooltip: { trigger: 'axis' },
    grid: { left: 20, right: 20, top: 30, bottom: 30, containLabel: true },
    xAxis: { type: 'category', name: 'Times', data: items.map(i => i.name) },
    yAxis: { type: 'value', name: 'Volunteers' },
    series: [{
      name: 'Volunteers', type: 'bar', barMaxWidth: 44,
      itemStyle: { borderRadius: [5, 5, 0, 0], color: '#F26522' },
      data: items.map(i => i.value)
    }]
  }
})

const topOption = computed<EChartsOption>(() => {
  const rows = ranking.value.slice(0, 10).slice().reverse()
  return {
    color: COLORS,
    tooltip: { trigger: 'axis' },
    grid: { left: 20, right: 30, top: 20, bottom: 30, containLabel: true },
    xAxis: { type: 'value', name: 'Hours' },
    yAxis: { type: 'category', data: rows.map(r => r.name) },
    series: [{
      name: 'Service Hours', type: 'bar', barMaxWidth: 20,
      itemStyle: { borderRadius: [0, 5, 5, 0], color: '#F26522' },
      label: { show: true, position: 'right', formatter: '{c}h' },
      data: rows.map(r => r.totalHours)
    }]
  }
})

function stars(n: any) {
  const v = Number(n) || 0
  return v > 0 ? '★'.repeat(v) + '☆'.repeat(5 - v) : '—'
}

async function load() {
  loading.value = true
  try {
    data.value = await statVolunteer()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
@import '@/styles/stat.css';
</style>
