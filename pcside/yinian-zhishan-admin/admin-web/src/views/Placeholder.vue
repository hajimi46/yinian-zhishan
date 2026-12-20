<template>
  <div class="placeholder">
    <el-card class="ph-card" shadow="never">
      <div class="ph-inner">
        <div class="ph-icon">
          <el-icon :size="52"><Monitor /></el-icon>
        </div>
        <h2>{{ title }}</h2>
        <p>该模块正在建设中，将在后续阶段开放。</p>
        <el-tag type="info" size="small" effect="plain">当前阶段：阶段 1 · 骨架与鉴权</el-tag>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Monitor } from '@element-plus/icons-vue'

const route = useRoute()
const title = computed(() => (route.meta.title as string) || '模块')
</script>

<style scoped>
.placeholder { min-height: 60vh; }
.ph-card { min-height: 60vh; display: flex; align-items: center; justify-content: center; }
.ph-inner { text-align: center; color: #909399; padding: 40px; }
.ph-icon {
  width: 100px; height: 100px; margin: 0 auto 20px;
  border-radius: 50%;
  background: linear-gradient(135deg, #FFE6D5, #FFD0AE);
  color: var(--yn-primary);
  display: flex; align-items: center; justify-content: center;
}
.ph-inner h2 { margin: 0 0 10px; color: #303133; font-size: 20px; }
.ph-inner p { margin: 0 0 18px; font-size: 14px; }
</style>
