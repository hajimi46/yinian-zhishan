<template>
  <div class="stat-page">
    <div class="page-head">
      <div>
        <h2>用餐老人统计</h2>
        <p>助老用餐对象规模、用餐频次与年龄结构分析</p>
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
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span>老人数量变化趋势</span></template>
          <EChart :option="trendOption" height="300px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span>用餐频次分布（按人）</span></template>
          <EChart :option="mealFreqOption" height="300px" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card" style="margin-top: 14px;">
      <template #header><span>年龄分布</span></template>
      <EChart :option="ageOption" height="300px" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { Dish, CircleCheck, CircleClose, TrendCharts } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { statElder, type Period, type StatResult } from '@/api/stat'

const COLORS = ['#F26522', '#3b82f6', '#18a058', '#d48806', '#722ed1']
const period = ref<Period>('month')
const data = ref<StatResult | null>(null)

const cards = computed(() => {
  const c = data.value?.cards || {}
  return [
    { key: 'total', label: '用餐老人总数', value: c.total ?? '—', unit: '人', icon: Dish, bg: '#FFF0E6', color: '#F26522' },
    { key: 'active', label: '在用', value: c.active ?? '—', unit: '人', icon: CircleCheck, bg: '#E7F5EC', color: '#18a058' },
    { key: 'inactive', label: '停用', value: c.inactive ?? '—', unit: '人', icon: CircleClose, bg: '#ECEFF4', color: '#909399' },
    { key: 'thisMonth', label: '本月新增', value: c.thisMonth ?? '—', unit: '人', icon: TrendCharts, bg: '#FDF3D8', color: '#d48806' }
  ]
})

const trendOption = computed<EChartsOption>(() => {
  const raw = data.value?.trend
  const rows = Array.isArray(raw) ? raw : (raw as any)?.rows || []
  return {
    color: COLORS,
    tooltip: { trigger: 'axis' },
    legend: { data: ['New Elders', 'Cumulative'], bottom: 0 },
    grid: { left: 20, right: 20, top: 30, bottom: 46, containLabel: true },
    xAxis: { type: 'category', name: 'Period', data: rows.map((r: any) => r.label) },
    yAxis: { type: 'value', name: 'Elders' },
    series: [
      { name: 'New Elders', type: 'line', smooth: true, data: rows.map((r: any) => r.added ?? 0), itemStyle: { color: '#F26522' } },
      { name: 'Cumulative', type: 'line', smooth: true, data: rows.map((r: any) => r.cumulative ?? 0), lineStyle: { width: 3 } }
    ]
  }
})

const mealFreqOption = computed<EChartsOption>(() => {
  const items = data.value?.mealFreq || []
  return {
    color: COLORS,
    tooltip: { trigger: 'axis' },
    grid: { left: 20, right: 20, top: 30, bottom: 30, containLabel: true },
    xAxis: { type: 'category', name: 'Times', data: items.map(i => i.name) },
    yAxis: { type: 'value', name: 'Elders' },
    series: [{
      name: 'Elders', type: 'bar', barMaxWidth: 46,
      itemStyle: { borderRadius: [5, 5, 0, 0] },
      data: items.map(i => i.value)
    }]
  }
})

const ageOption = computed<EChartsOption>(() => {
  const items = data.value?.ageDist || []
  return {
    color: COLORS,
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      name: 'Age', type: 'pie', radius: ['40%', '68%'], center: ['50%', '46%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, formatter: '{d}%' },
      data: items.map(i => ({ name: i.name, value: i.value }))
    }]
  }
})

async function load() {
  data.value = await statElder(period.value)
}

onMounted(load)
</script>

<style scoped>
@import '@/styles/stat.css';
</style>
