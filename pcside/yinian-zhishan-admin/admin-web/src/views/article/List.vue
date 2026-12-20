<template>
  <div class="page">
    <el-card shadow="never">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="标题/作者" clearable style="width:190px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:120px">
          <el-option label="草稿" value="draft" />
          <el-option label="已发布" value="published" />
          <el-option label="已下线" value="offline" />
        </el-select>
        <el-select v-model="query.sourceType" placeholder="来源类型" clearable style="width:130px">
          <el-option label="原创" value="original" />
          <el-option label="公众号转载" value="wechat_mp" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button v-perm="'article:edit:create'" type="success" @click="goEdit()">新建资讯</el-button>
        </div>
      </div>

      <el-table :data="rows" v-loading="loading" stripe border style="width:100%">
        <el-table-column label="封面" width="70">
          <template #default="{ row }"><el-image v-if="row.cover" :src="row.cover" style="width:44px;height:44px" fit="cover" /><span v-else class="text-muted">—</span></template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="来源" width="110">
          <template #default="{ row }"><el-tag size="small" :type="row.sourceType === 'wechat_mp' ? 'warning' : 'info'">{{ row.sourceType === 'wechat_mp' ? '公众号转载' : '原创' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="articleTag(row.status)" size="small">{{ articleText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="发布时间" width="150">
          <template #default="{ row }">{{ fmt(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column label="浏览量" width="90">
          <template #default="{ row }">{{ row.viewCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'article:edit:update'" link type="primary" @click="goEdit(row.id)">编辑</el-button>
            <el-button v-if="row.status !== 'published'" v-perm="'article:publish:update'" link type="success" @click="onPublish(row)">发布</el-button>
            <el-button v-if="row.status === 'published'" v-perm="'article:publish:update'" link type="warning" @click="onOffline(row)">下线</el-button>
            <el-button v-perm="'article:publish:update'" link :type="row.isTop ? 'warning' : 'info'" @click="onTop(row)">{{ row.isTop ? '取消置顶' : '置顶' }}</el-button>
            <el-button v-perm="'article:delete:delete'" link type="danger" @click="onDelete(row)">删除</el-button>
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listArticles, publishArticle, offlineArticle, setArticleTop, deleteArticle, type Article } from '@/api/content'

const router = useRouter()
const rows = ref<Article[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 20, keyword: '', status: '', sourceType: '' })

function articleText(s: string) { return ({ draft: '草稿', published: '已发布', offline: '已下线' } as Record<string,string>)[s] || s }
function articleTag(s: string) { return ({ draft: 'info', published: 'success', offline: 'warning' } as Record<string,any>)[s] || 'info' }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—' }

async function load() {
  loading.value = true
  try { const res = await listArticles({ ...query }); rows.value = res.list; total.value = res.total }
  finally { loading.value = false }
}
function reset() { Object.assign(query, { page: 1, keyword: '', status: '', sourceType: '' }); load() }
function goEdit(id?: number) { router.push('/Article/Edit' + (id ? '/' + id : '')) }
async function onPublish(row: Article) { await publishArticle(row.id!); ElMessage.success('已发布'); load() }
async function onOffline(row: Article) { await offlineArticle(row.id!); ElMessage.success('已下线'); load() }
async function onTop(row: Article) { await setArticleTop(row.id!, row.isTop ? 0 : 1); ElMessage.success(row.isTop ? '已取消置顶' : '已置顶'); load() }
async function onDelete(row: Article) {
  await ElMessageBox.confirm(`确定删除资讯「${row.title}」吗？`, '提示', { type: 'warning' })
  await deleteArticle(row.id!); ElMessage.success('已删除'); load()
}
onMounted(load)
</script>

<style scoped>
.filter-bar { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 16px; }
.filter-actions { margin-left: auto; display: flex; gap: 8px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
