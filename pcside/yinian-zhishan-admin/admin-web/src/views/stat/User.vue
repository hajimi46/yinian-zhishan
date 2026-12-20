<template>
  <div class="stat-page">
    <div class="page-head">
      <div>
        <h2>注册用户统计</h2>
        <p>平台注册用户规模与增长趋势（数据由用户明细实时汇总）</p>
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
          <template #header>
            <div class="chart-head">
              <span>用户增长趋势</span>
              <el-radio-group v-model="chartType" size="small">
                <el-radio-button value="line">折线</el-radio-button>
                <el-radio-button value="bar">柱状</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <EChart :option="trendOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="chart-card">
          <template #header><span>用户构成占比</span></template>
          <EChart :option="pieOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { User, UserFilled, OfficeBuilding, TrendCharts } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { statUser, type Period, type StatResult } from '@/api/stat'

const COLORS = ['#F26522', '#3b82f6', '#18a058', '#d48806', '#722ed1']
const period = ref<Period>('month')
const chartType = ref<'line' | 'bar'>('line')
const data = ref<StatResult | null>(null)

const cards = computed(() => {
  const c = data.value?.cards || {}
  return [
    { key: 'total', label: '累计注册用户', value: c.total ?? '—', unit: '人', icon: User, bg: '#FFF0E6', color: '#F26522' },
    { key: 'volunteers', label: '个人志愿者', value: c.volunteers ?? '—', unit: '人', icon: UserFilled, bg: '#E7F5EC', color: '#18a058' },
    { key: 'enterprises', label: '爱心企业', value: c.enterprises ?? '—', unit: '家', icon: OfficeBuilding, bg: '#E8F0FE', color: '#3b82f6' },
    { key: 'thisMonth', label: '本月新增', value: c.thisMonth ?? '—', unit: '人', icon: TrendCharts, bg: '#FDF3D8', color: '#d48806' }
  ]
})

const trendOption = computed<EChartsOption>(() => {
  const raw = data.value?.trend
  const rows = Array.isArray(raw) ? raw : (raw as any)?.rows || []
  const labels = rows.map((r: any) => r.label)
  const type = chartType.value
  return {
    color: COLORS,
    tooltip: { trigger: 'axis' },
    legend: { data: ['New Users', 'Cumulative'], bottom: 0 },
    grid: { left: 20, right: 20, top: 30, bottom: 46, containLabel: true },
    xAxis: { type: 'category', name: 'Period', data: labels, boundaryGap: type === 'bar' },
    yAxis: { type: 'value', name: 'Users' },
    series: [
      {
        name: 'New Users', type, data: rows.map((r: any) => r.added ?? 0),
        smooth: true, itemStyle: { borderRadius: type === 'bar' ? [4, 4, 0, 0] : 0 }, barMaxWidth: 26
      },
      {
        name: 'Cumulative', type, data: rows.map((r: any) => r.cumulative ?? 0),
        smooth: true, lineStyle: type === 'line' ? { width: 3 } : undefined, barMaxWidth: 26
      }
    ]
  }
})

const pieOption = computed<EChartsOption>(() => {
  const items = data.value?.composition || []
  return {
    color: COLORS,
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      name: 'Users', type: 'pie', radius: ['42%', '68%'], center: ['50%', '45%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, formatter: '{d}%' },
      data: items.map(i => ({ name: i.name, value: i.value }))
    }]
  }
})

async function load() {
  data.value = await statUser(period.value)
}

onMounted(load)
</script>

<style scoped>
@import '@/styles/stat.css';
</style>
