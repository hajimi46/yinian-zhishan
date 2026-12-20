<template>
  <el-container class="layout">
    <!-- 左侧菜单 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside">
      <div class="logo" @click="router.push('/Workbench')">
        <div class="logo-mark">善</div>
        <span v-show="!isCollapse" class="logo-text">一念之善</span>
      </div>
      <el-scrollbar>
        <el-menu
          :default-active="route.path"
          :collapse="isCollapse"
          :collapse-transition="false"
          background-color="#1f2430"
          text-color="#c9ced8"
          active-text-color="#FF8A3D"
          unique-opened
          router
        >
          <template v-for="m in store.menus" :key="m.id">
            <SideMenuItem :node="m" />
          </template>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container class="main-container">
      <!-- 顶部栏 -->
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Expand v-if="isCollapse" />
            <Fold v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title || '工作台' }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown @command="onUserCommand">
            <span class="user-dropdown">
              <el-avatar :size="32" class="avatar">{{ (store.realName || store.username || '管').slice(0, 1) }}</el-avatar>
              <span class="user-name">{{ store.realName || store.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>个人信息
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { ref, h, defineComponent } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox, ElMessage, ElIcon, ElMenuItem, ElSubMenu } from 'element-plus'
import * as ElIcons from '@element-plus/icons-vue'
import { Expand, Fold, ArrowDown, User, SwitchButton } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import type { MenuNode } from '@/api/types'

const router = useRouter()
const route = useRoute()
const store = useUserStore()
const isCollapse = ref(false)

/** 后端 icon 名 → Element Plus 图标组件（必须用 ElIcon 包裹，否则 SVG 尺寸失控） */
function resolveIcon(name: string | null) {
  const comp = name ? (ElIcons as Record<string, any>)[name] : null
  return h(ElIcon, { class: 'menu-icon' }, () => h(comp || ElIcons.Document))
}

/** 递归菜单项组件：使用真正的 Element Plus 组件对象，不能用字符串标签 */
const SideMenuItem = defineComponent({
  name: 'SideMenuItem',
  props: { node: { type: Object as () => MenuNode, required: true } },
  setup(props) {
    const node = props.node
    const hasChildren = node.children && node.children.length > 0
    if (hasChildren) {
      return () => h(
        ElSubMenu,
        { index: node.path || String(node.id) },
        {
          title: () => [resolveIcon(node.icon), h('span', node.name)],
          default: () => node.children.map((c) => h(SideMenuItem, { node: c, key: c.id }))
        }
      )
    }
    return () => h(
      ElMenuItem,
      { index: node.path || String(node.id) },
      { default: () => [resolveIcon(node.icon), h('span', node.name)] }
    )
  }
})

async function onUserCommand(cmd: string) {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    await store.logout()
    ElMessage.success('已退出登录')
    router.replace('/Login')
  } else if (cmd === 'profile') {
    ElMessage.info('个人信息功能即将开放')
  }
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside {
  background: #1f2430;
  transition: width 0.2s;
  overflow: hidden;
}
.logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255,255,255,0.06);
}
.logo-mark {
  width: 32px; height: 32px; flex: 0 0 32px;
  border-radius: 8px;
  background: var(--yn-gradient);
  color: #fff;
  font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.logo-text { color: #fff; font-size: 17px; font-weight: 600; white-space: nowrap; letter-spacing: 1px; }
.aside :deep(.el-menu) { border-right: none; }
.aside :deep(.el-menu .el-icon) { margin-right: 8px; }
/* 图标尺寸固定，避免 SVG 撑满侧栏变成巨型轮廓 */
.aside :deep(.el-menu .menu-icon) {
  width: 18px;
  height: 18px;
  font-size: 18px;
  flex-shrink: 0;
  vertical-align: middle;
}
.aside :deep(.el-menu .menu-icon svg) { width: 100%; height: 100%; display: block; }
/* 菜单文字保证亮色，深色背景可读 */
.aside :deep(.el-menu-item),
.aside :deep(.el-sub-menu__title) { color: #c9ced8 !important; }
.aside :deep(.el-menu-item.is-active) { color: #FF8A3D !important; }
.aside :deep(.el-menu-item span),
.aside :deep(.el-sub-menu__title span) { color: inherit; }

.main-container { background: var(--yn-bg); }
.header {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}
.header-left { display: flex; align-items: center; gap: 16px; }
.collapse-btn { font-size: 20px; cursor: pointer; color: #606266; }
.user-dropdown { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.avatar { background: var(--yn-gradient); }
.user-name { color: #303133; font-size: 14px; }

.content { padding: 16px 20px; overflow-y: auto; }
</style>
