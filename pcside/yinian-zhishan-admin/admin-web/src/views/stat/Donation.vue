<template>
  <div class="stat-page">
    <div class="page-head">
      <div>
        <h2>捐赠统计</h2>
        <p>捐赠规模、金额趋势与捐赠人排行（仅统计审核通过的捐赠）</p>
      </div>
      <el-radio-group v-model="period" size="default" @change="load">
        <el-radio-button value="day">按日</el-radio-button>
        <el-radio-button value="month">按月</el-radio-button>
        <el-radio-button value="year">按年</el-radio-button>
      </el-radio-group>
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
      <el-col :xs="24" :lg="16">
        <el-card shadow="never" class="chart-card">
          <template #header><span>捐赠趋势（金额 / 次数）</span></template>
          <EChart :option="trendOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="chart-card">
          <template #header><span>捐赠频次分布（按人）</span></template>
          <EChart :option="freqOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="rank-card">
      <template #header>
        <div class="rank-head">
          <span>捐赠人排行 Top 20</span>
          <el-radio-group v-model="rankTab" size="small">
            <el-radio-button value="amount">按捐赠金额</el-radio-button>
            <el-radio-button value="count">按捐赠次数</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <el-table :data="rankRows" size="small" stripe v-loading="loading" empty-text="暂无数据">
        <el-table-column label="排名" width="70" align="center">
          <template #default="{ $index }">
            <span class="rank-no" :class="{ top1: $index === 0, top2: $index === 1, top3: $index === 2 }">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名 / 企业名" min-width="180" show-overflow-tooltip />
        <el-table-column label="类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 'enterprise' ? 'warning' : 'success'" effect="light">
              {{ row.type === 'enterprise' ? '企业' : row.type === 'public' ? '社会人士' : '个人' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="times" label="捐赠次数" width="110" align="center" />
        <el-table-column label="捐赠金额" width="130" align="center">
          <template #default="{ row }">¥{{ row.amount }}</template>
        </el-table-column>
        <el-table-column label="次数星级" width="120" align="center">
          <template #default="{ row }"><span class="star-cell">{{ stars(row.starTimes) }}</span></template>
        </el-table-column>
        <el-table-column label="金额星级" width="120" align="center">
          <template #default="{ row }"><span class="star-cell">{{ stars(row.starAmount) }}</span></template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { Present, Money, Tickets, TrendCharts } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { statDonation, type Period, type StatResult, type RankRow } from '@/api/stat'

const COLORS = ['#F26522', '#3b82f6', '#18a058', '#d48806', '#722ed1']
const period = ref<Period>('month')
const rankTab = ref<'amount' | 'count'>('amount')
const data = ref<StatResult | null>(null)
const loading = ref(false)

const cards = computed(() => {
  const c = data.value?.cards || {}
  return [
    { key: 'donors', label: '捐赠人总数', value: c.donors ?? '—', unit: '人', icon: Present, bg: '#FFF0E6', color: '#F26522' },
    { key: 'totalAmount', label: '捐赠总金额', value: c.totalAmount ?? '—', unit: '元', icon: Money, bg: '#E7F5EC', color: '#18a058' },
    { key: 'totalCount', label: '捐赠总次数', value: c.totalCount ?? '—', unit: '次', icon: Tickets, bg: '#E8F0FE', color: '#3b82f6' },
    { key: 'thisMonth', label: '本月新增', value: c.thisMonth ?? '—', unit: '次', icon: TrendCharts, bg: '#FDF3D8', color: '#d48806' }
  ]
})

const trendRows = computed(() => {
  const t = data.value?.trend as any
  return Array.isArray(t) ? t : (t?.rows || [])
})

const trendOption = computed<EChartsOption>(() => ({
  color: COLORS,
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { data: ['Amount', 'Count'], bottom: 0 },
  grid: { left: 20, right: 50, top: 30, bottom: 46, containLabel: true },
  xAxis: { type: 'category', name: 'Period', data: trendRows.value.map((r: any) => r.label) },
  yAxis: [
    { type: 'value', name: 'Amount (CNY)' },
    { type: 'value', name: 'Count' }
  ],
  series: [
    { name: 'Amount', type: 'bar', barMaxWidth: 28, itemStyle: { borderRadius: [4, 4, 0, 0], color: '#F26522' }, data: trendRows.value.map((r: any) => r.amount ?? 0) },
    { name: 'Count', type: 'line', yAxisIndex: 1, smooth: true, lineStyle: { width: 3 }, data: trendRows.value.map((r: any) => r.count ?? 0) }
  ]
}))

const freqOption = computed<EChartsOption>(() => {
  const items = data.value?.freq || []
  return {
    color: COLORS,
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      name: 'Frequency', type: 'pie', radius: ['42%', '68%'], center: ['50%', '45%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, formatter: '{d}%' },
      data: items.map(i => ({ name: i.name, value: i.value }))
    }]
  }
})

const rankRows = computed<RankRow[]>(() =>
  rankTab.value === 'amount' ? (data.value?.rankByAmount || []) : (data.value?.rankByCount || []))

function stars(n: any) {
  const v = Number(n) || 0
  return v > 0 ? '★'.repeat(v) + '☆'.repeat(5 - v) : '—'
}

async function load() {
  loading.value = true
  try {
    data.value = await statDonation(period.value)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
@import '@/styles/stat.css';
</style>
