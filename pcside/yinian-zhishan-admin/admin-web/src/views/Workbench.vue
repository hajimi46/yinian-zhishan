<template>
  <div class="dashboard">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner">
      <div class="welcome-text">
        <div class="welcome-title">你好，{{ displayName }} 👋</div>
        <div class="welcome-sub">欢迎回来，今天是 {{ todayText }}，一起看看公益平台的最新进展。</div>
      </div>
      <div class="welcome-badge">
        <el-icon :size="18"><Sunny /></el-icon>
        <span>让每一份善意被看见</span>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-grid">
      <div class="stat-card" v-for="s in stats" :key="s.key" @click="s.to && go(s.to)" :class="{ clickable: !!s.to }">
        <div class="stat-icon" :style="{ background: s.bg, color: s.color }">
          <el-icon :size="24"><component :is="s.icon" /></el-icon>
        </div>
        <div class="stat-body">
          <div class="stat-value">{{ s.value }}<span class="stat-unit">{{ s.unit }}</span></div>
          <div class="stat-label">{{ s.label }}</div>
        </div>
        <el-icon v-if="s.to" class="stat-arrow"><ArrowRight /></el-icon>
      </div>
    </div>

    <div class="two-col">
      <!-- 近期活动 -->
      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-header">
            <span><el-icon class="panel-title-icon"><Calendar /></el-icon>近期活动</span>
            <el-button link type="primary" @click="go('/Activity/List')">查看全部 <el-icon><ArrowRight /></el-icon></el-button>
          </div>
        </template>
        <el-table :data="recentActivities" size="small" v-loading="loading" empty-text="暂无活动数据">
          <el-table-column prop="title" label="活动名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="place" label="地点" width="110" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" size="small" effect="light">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="报名" width="100">
            <template #default="{ row }"><span>{{ row.joinedCount ?? 0 }} / {{ row.quota }}</span></template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 星级公益榜 -->
      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-header">
            <span><el-icon class="panel-title-icon"><Trophy /></el-icon>星级公益榜 · 服务时长</span>
            <el-button link type="primary" @click="go('/Commendation')">完整榜单 <el-icon><ArrowRight /></el-icon></el-button>
          </div>
        </template>
        <div class="rank-list" v-loading="loadingRank">
          <div v-for="(item, i) in ranking.slice(0, 6)" :key="item.targetType + item.id" class="rank-row">
            <span class="rank-no" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
            <el-avatar :size="30" class="rank-avatar">{{ item.name.slice(0, 1) }}</el-avatar>
            <div class="rank-info">
              <div class="rank-name">{{ item.name }}</div>
              <div class="rank-meta">{{ item.targetType === 'volunteer' ? '个人志愿者' : '爱心企业' }}</div>
            </div>
            <div class="rank-hours">{{ item.totalHours }}<span>h</span></div>
          </div>
          <el-empty v-if="!ranking.length && !loadingRank" description="暂无上榜数据" :image-size="60" />
        </div>
      </el-card>
    </div>

    <el-row :gutter="14">
      <el-col :xs="24" :lg="16">
        <el-card class="panel" shadow="never">
          <template #header>
            <div class="panel-header"><span><el-icon class="panel-title-icon"><TrendCharts /></el-icon>最近 7 天动态</span></div>
          </template>
          <EChart :option="trendOption" height="240px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card class="panel" shadow="never">
          <template #header>
            <div class="panel-header"><span><el-icon class="panel-title-icon"><Bell /></el-icon>待办事项</span></div>
          </template>
          <div class="todo-list">
            <div class="todo-item" v-for="t in todos" :key="t.label" @click="go(t.to)">
              <div class="todo-dot" :style="{ background: t.color }"></div>
              <span class="todo-label">{{ t.label }}</span>
              <span class="todo-count" :style="{ color: t.color }">{{ t.count }}</span>
              <el-icon class="todo-arrow"><ArrowRight /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <el-card class="panel quick-panel" shadow="never">
      <template #header><span><el-icon class="panel-title-icon"><Grid /></el-icon>快捷入口</span></template>
      <div class="quick-grid">
        <div class="quick-item" v-for="q in quickLinks" :key="q.label" @click="go(q.to)">
          <div class="quick-icon" :style="{ background: q.bg, color: q.color }"><el-icon :size="22"><component :is="q.icon" /></el-icon></div>
          <div class="quick-label">{{ q.label }}</div>
          <div class="quick-desc">{{ q.desc }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { EChartsOption } from 'echarts'
import {
  Sunny, ArrowRight, Calendar, Trophy, Grid, TrendCharts, Bell,
  Document, User, OfficeBuilding, UserFilled, Present
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { listActivities } from '@/api/activity'
import { commendationRanking } from '@/api/user'
import { statWorkbench, type WorkbenchStat } from '@/api/stat'
import EChart from '@/components/EChart.vue'
import type { Activity } from '@/api/activity'

const router = useRouter()
const store = useUserStore()

const displayName = computed(() => store.realName || store.username || '管理员')
const todayText = computed(() => {
  const d = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${week}`
})

function go(path: string) { router.push(path) }

const stats = ref([
  { key: 'pending', label: '今日待审核捐赠', value: '—', unit: '笔', icon: Present, bg: '#FFF0E6', color: '#F26522', to: '/Donation/Audit' },
  { key: 'ongoing', label: '进行中活动', value: '—', unit: '场', icon: Calendar, bg: '#E7F5EC', color: '#18a058', to: '/Activity/List' },
  { key: 'signups', label: '本周活动报名', value: '—', unit: '人', icon: UserFilled, bg: '#E8F0FE', color: '#3b82f6', to: '/Activity/List' },
  { key: 'newUsers', label: '本月新增注册用户', value: '—', unit: '人', icon: User, bg: '#FDF3D8', color: '#d48806', to: '/User/Volunteer' }
])

const recentActivities = ref<Activity[]>([])
const ranking = ref<any[]>([])
const wb = ref<WorkbenchStat | null>(null)
const loading = ref(false)
const loadingRank = ref(false)

const todos = computed(() => [
  { label: '待审核捐赠', count: wb.value?.pendingDonations ?? '—', color: '#F26522', to: '/Donation/Audit' },
  { label: '进行中活动', count: wb.value?.ongoingActivities ?? '—', color: '#18a058', to: '/Activity/List' },
  { label: '报名核销', count: wb.value?.weeklySignups ?? '—', color: '#3b82f6', to: '/Activity/List' }
])

const trendOption = computed<EChartsOption>(() => {
  const rows = wb.value?.last7 || []
  return {
    color: ['#F26522', '#3b82f6'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['Signups', 'Donations'], bottom: 0 },
    grid: { left: 20, right: 20, top: 20, bottom: 40, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: rows.map(r => r.date) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: 'Signups', type: 'line', smooth: true, areaStyle: { opacity: 0.15 }, data: rows.map(r => r.signups) },
      { name: 'Donations', type: 'line', smooth: true, areaStyle: { opacity: 0.15 }, data: rows.map(r => r.donations) }
    ]
  }
})

function statusText(s?: string) {
  const map: Record<string, string> = {
    draft: '草稿', published: '已发布', ongoing: '进行中', finished: '已结束', cancelled: '已取消'
  }
  return map[s || ''] || s || '—'
}
function statusTag(s?: string) {
  const map: Record<string, string> = {
    draft: 'info', published: 'primary', ongoing: 'success', finished: 'info', cancelled: 'danger'
  }
  return (map[s || ''] || 'info') as any
}

async function loadData() {
  loading.value = true
  loadingRank.value = true
  // 各接口独立容错：某个模块无权限不影响整页
  const [wbRes, actRes, rankRes] = await Promise.allSettled([
    statWorkbench(),
    listActivities({ page: 1, pageSize: 6 }),
    commendationRanking({ dimension: 'hours', targetType: 'volunteer' })
  ])
  try {
    if (wbRes.status === 'fulfilled') {
      wb.value = wbRes.value
      stats.value[0].value = String(wb.value.pendingDonations ?? 0)
      stats.value[1].value = String(wb.value.ongoingActivities ?? 0)
      stats.value[2].value = String(wb.value.weeklySignups ?? 0)
      stats.value[3].value = String(wb.value.monthlyNewUsers ?? 0)
    }
    if (actRes.status === 'fulfilled') recentActivities.value = actRes.value.list || []
    if (rankRes.status === 'fulfilled') ranking.value = (rankRes.value as any[]) || []
  } finally {
    loading.value = false
    loadingRank.value = false
  }
}

const quickLinks = [
  { label: '发布活动', desc: '创建新的志愿活动', icon: Document, bg: '#FFF0E6', color: '#F26522', to: '/Activity/Edit' },
  { label: '报名核销', desc: '到场标记与时长补录', icon: UserFilled, bg: '#E7F5EC', color: '#18a058', to: '/Activity/List' },
  { label: '志愿者档案', desc: '查看服务与星级', icon: User, bg: '#E8F0FE', color: '#3b82f6', to: '/User/Volunteer' },
  { label: '表彰公示', desc: '维护公益榜单', icon: Trophy, bg: '#FDF3D8', color: '#d48806', to: '/Commendation' },
  { label: '企业档案', desc: '爱心企业信息', icon: OfficeBuilding, bg: '#F3E8FE', color: '#722ed1', to: '/User/Enterprise' },
  { label: '统计中心', desc: '四维数据分析', icon: TrendCharts, bg: '#ECEFF4', color: '#5c6b7a', to: '/Stat/User' }
]

onMounted(loadData)
</script>

<style scoped>
.dashboard { display: flex; flex-direction: column; gap: 16px; }
.welcome-banner {
  position: relative; border-radius: 14px; padding: 26px 30px;
  background: var(--yn-gradient); color: #fff;
  display: flex; align-items: center; justify-content: space-between; overflow: hidden;
}
.welcome-banner::after {
  content: ''; position: absolute; right: -40px; top: -60px;
  width: 220px; height: 220px; border-radius: 50%; background: rgba(255,255,255,0.12);
}
.welcome-title { font-size: 22px; font-weight: 700; margin-bottom: 8px; }
.welcome-sub { font-size: 13px; opacity: 0.92; }
.welcome-badge {
  position: relative; z-index: 1; display: flex; align-items: center; gap: 6px;
  background: rgba(255,255,255,0.18); padding: 8px 14px; border-radius: 20px; font-size: 13px;
}
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.stat-card {
  position: relative; background: #fff; border-radius: 12px; padding: 20px;
  display: flex; align-items: center; gap: 14px; border: 1px solid #f0f0f0;
}
.stat-card.clickable { cursor: pointer; transition: transform .15s, box-shadow .15s; }
.stat-card.clickable:hover { transform: translateY(-2px); box-shadow: 0 6px 18px rgba(0,0,0,0.06); }
.stat-icon { width: 52px; height: 52px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-value { font-size: 26px; font-weight: 700; line-height: 1.1; color: #303133; }
.stat-unit { font-size: 13px; font-weight: 400; color: #909399; margin-left: 3px; }
.stat-label { font-size: 13px; color: #909399; margin-top: 4px; }
.stat-arrow { position: absolute; right: 14px; top: 14px; color: #c0c4cc; }
.two-col { display: grid; grid-template-columns: 1.3fr 1fr; gap: 14px; }
.panel { border-radius: 12px; }
.panel-header { display: flex; align-items: center; justify-content: space-between; }
.panel-header > span { display: flex; align-items: center; gap: 6px; font-weight: 600; }
.panel-title-icon { color: var(--yn-primary); }
.rank-list { min-height: 280px; }
.rank-row { display: flex; align-items: center; gap: 10px; padding: 8px 4px; border-bottom: 1px solid #f5f5f5; }
.rank-row:last-child { border-bottom: none; }
.rank-no { width: 22px; text-align: center; font-weight: 700; color: #909399; font-size: 14px; }
.rank-1 { color: #f56c1a; } .rank-2 { color: #e6a23c; } .rank-3 { color: #d4a017; }
.rank-avatar { background: var(--yn-gradient); color: #fff; flex-shrink: 0; }
.rank-info { flex: 1; min-width: 0; }
.rank-name { font-size: 13px; font-weight: 600; color: #303133; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rank-meta { font-size: 11px; color: #a0a4ad; }
.rank-hours { font-size: 17px; font-weight: 700; color: var(--yn-primary); }
.rank-hours span { font-size: 11px; font-weight: 400; margin-left: 1px; }
.todo-list { display: flex; flex-direction: column; }
.todo-item { display: flex; align-items: center; gap: 10px; padding: 13px 4px; border-bottom: 1px solid #f5f5f5; cursor: pointer; }
.todo-item:last-child { border-bottom: none; }
.todo-item:hover .todo-label { color: var(--yn-primary); }
.todo-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.todo-label { flex: 1; font-size: 13px; color: #303133; }
.todo-count { font-size: 18px; font-weight: 700; }
.todo-arrow { color: #c0c4cc; font-size: 13px; }
.quick-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; }
.quick-item { text-align: center; padding: 16px 8px; border-radius: 10px; cursor: pointer; transition: background .15s; }
.quick-item:hover { background: #fafafa; }
.quick-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; margin: 0 auto 10px; }
.quick-label { font-size: 13px; font-weight: 600; color: #303133; }
.quick-desc { font-size: 11px; color: #a0a4ad; margin-top: 4px; }
@media (max-width: 1200px) {
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
  .two-col { grid-template-columns: 1fr; }
  .quick-grid { grid-template-columns: repeat(3, 1fr); }
}
</style>
