<template>
  <div ref="el" class="echart-box" :style="{ height: height }"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'

const props = withDefaults(defineProps<{
  option: EChartsOption
  height?: string
}>(), {
  height: '300px'
})

const el = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null
let ro: ResizeObserver | null = null

function render() {
  if (!el.value) return
  if (!chart) chart = echarts.init(el.value)
  chart.setOption(props.option, true)
}

function resize() {
  chart?.resize()
}

onMounted(async () => {
  await nextTick()
  render()
  ro = new ResizeObserver(resize)
  if (el.value) ro.observe(el.value)
  window.addEventListener('resize', resize)
})

watch(() => props.option, () => {
  nextTick(render)
}, { deep: true })

onBeforeUnmount(() => {
  ro?.disconnect()
  window.removeEventListener('resize', resize)
  chart?.dispose()
  chart = null
})

defineExpose({ resize, chart })
</script>

<style scoped>
.echart-box { width: 100%; }
</style>
