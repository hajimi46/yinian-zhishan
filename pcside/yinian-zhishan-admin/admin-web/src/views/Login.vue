<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <div class="brand-logo">善</div>
        <h1 class="brand-title">一念之善</h1>
        <p class="brand-sub">公益助老平台 · 后台管理系统</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" class="login-form" @keyup.enter="onSubmit">
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入账号"
            size="large"
            :prefix-icon="User"
            autocomplete="username"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            size="large"
            :prefix-icon="Lock"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>

        <el-alert
          v-if="lockMessage"
          :title="lockMessage"
          type="warning"
          show-icon
          :closable="false"
          class="lock-alert"
        />

        <el-button
          type="primary"
          size="large"
          class="submit-btn"
          :loading="loading"
          @click="onSubmit"
        >
          登 录
        </el-button>
      </el-form>

      <div class="login-hint">默认账号：admin / 123456</div>
      <!-- 提示文字仅为演示账号，勿用于生产环境 -->
    </div>

    <div class="version">v{{ version }}</div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const lockMessage = ref('')
const version = import.meta.env.VITE_APP_VERSION || '1.0.0'

const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  lockMessage.value = ''
  try {
    await store.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    // 动态路由由全局守卫在首次导航时统一注册
    const redirect = (route.query.redirect as string) || '/Workbench'
    router.replace(redirect)
  } catch (e: any) {
    const msg = e?.response?.data?.message || e?.message || '登录失败'
    // 后端在业务错误里通过 Axios 拦截器抛出 Error，message 即提示
    if (/锁定|次数|分钟/.test(msg)) {
      lockMessage.value = msg
    }
    // 具体错误提示已由 Axios 拦截器统一弹出，这里不重复
  } finally {
    loading.value = false
  }
}
</script>

<script lang="ts">
export default { name: 'Login' }
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  background:
    radial-gradient(circle at 15% 20%, rgba(255, 180, 120, 0.55), transparent 45%),
    radial-gradient(circle at 85% 80%, rgba(242, 101, 34, 0.35), transparent 45%),
    linear-gradient(135deg, #FFB37A 0%, #FF8A3D 45%, #F26522 100%);
}

.login-card {
  width: 400px;
  background: #fff;
  border-radius: 16px;
  padding: 44px 40px 36px;
  box-shadow: 0 20px 60px rgba(180, 80, 20, 0.25);
}

.brand { text-align: center; margin-bottom: 32px; }
.brand-logo {
  width: 64px; height: 64px;
  margin: 0 auto 14px;
  border-radius: 18px;
  background: var(--yn-gradient);
  color: #fff;
  font-size: 34px;
  font-weight: 700;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8px 20px rgba(242, 101, 34, 0.35);
}
.brand-title { margin: 0; font-size: 24px; color: #303133; font-weight: 700; letter-spacing: 2px; }
.brand-sub { margin: 8px 0 0; font-size: 13px; color: #909399; }

.login-form :deep(.el-input__wrapper) { padding: 4px 12px; }
.lock-alert { margin-bottom: 16px; }

.submit-btn {
  width: 100%;
  margin-top: 8px;
  height: 44px;
  font-size: 16px;
  letter-spacing: 4px;
  background: var(--yn-gradient);
  border: none;
}
.submit-btn:hover { opacity: 0.92; }

.login-hint { text-align: center; margin-top: 20px; font-size: 12px; color: #C0C4CC; }
.version { position: absolute; right: 20px; bottom: 16px; color: rgba(255,255,255,0.8); font-size: 12px; }
</style>
