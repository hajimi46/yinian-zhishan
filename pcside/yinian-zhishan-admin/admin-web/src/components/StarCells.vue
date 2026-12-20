<template>
  <span class="stars" :title="`时长${hours}星 / 次数${times}星 / 金额${amount}星`">
    <el-tooltip content="服务时长星级" placement="top">
      <span class="star-group">时 <b>{{ hours }}</b><i class="glyph">★</i></span>
    </el-tooltip>
    <el-tooltip content="捐赠次数星级" placement="top">
      <span class="star-group">捐 <b>{{ times }}</b><i class="glyph">🌹</i></span>
    </el-tooltip>
    <el-tooltip content="捐赠金额星级" placement="top">
      <span class="star-group">额 <b>{{ amount }}</b><i class="glyph">♛</i></span>
    </el-tooltip>
  </span>
</template>

<script setup lang="ts">
defineProps<{ hours: number; times: number; amount: number }>()
</script>

<style scoped>
.stars { display: inline-flex; gap: 8px; white-space: nowrap; }
.star-group { color: #606266; font-size: 12px; }
.star-group b { color: #F26522; font-size: 13px; }
.glyph { color: #f7a11a; font-style: normal; }
</style>
