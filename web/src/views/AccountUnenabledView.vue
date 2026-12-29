<template>
  <div class="account-unenabled-page">
    <div class="account-unenabled-card">
      <div class="account-unenabled-icon">!</div>
      <h1>账号尚未启用</h1>
      <p class="account-unenabled-user">
        <strong>{{ displayName }}</strong>，您的账号当前为「未启用」状态，暂时无法查看系统任何页面。
      </p>
      <p class="account-unenabled-tip">
        请联系管理员在「员工与组织 - 员工列表」中启动账号，并在分配部门和页面权限后再使用。
      </p>
      <div class="account-unenabled-actions">
        <el-button type="primary" :loading="checking" @click="handleRecheck">重新检查状态</el-button>
        <el-button @click="handleLogout">退出登录</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout as logoutApi } from '../api/auth'
import { clearAuth, getStoredUser } from '../utils/auth'
import { syncCurrentUserPermissions } from '../utils/authSync'

const router = useRouter()
const checking = ref(false)
const storedUser = getStoredUser() || {}
const displayName = computed(() => storedUser.staffName || storedUser.loginName || '员工')

// 管理员启动账号后，员工可直接重新检查状态进入系统，无需重新登录。
async function handleRecheck() {
  if (checking.value) return
  checking.value = true
  try {
    const user = await syncCurrentUserPermissions()
    if (user && Number(user.status) !== 0) {
      ElMessage.success('账号已启用')
      await router.replace('/')
      return
    }
    ElMessage.info('账号仍未启用，请联系管理员在员工列表中启动并授权')
  } finally {
    checking.value = false
  }
}

async function handleLogout() {
  try {
    await logoutApi()
  } catch {
    // JWT 无状态，退出接口失败时本地也必须清除登录状态。
  } finally {
    clearAuth()
    await router.replace('/login')
  }
}
</script>

<style scoped>
.account-unenabled-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: linear-gradient(135deg, #eef4fc 0%, #f8fafc 55%, #e8f0fa 100%);
}
.account-unenabled-card {
  width: min(460px, 100%);
  padding: 38px 36px 32px;
  border-radius: 16px;
  border: 1px solid #dfe8f3;
  background: #fff;
  box-shadow: 0 18px 48px rgba(31, 58, 95, .12);
  text-align: center;
}
.account-unenabled-icon {
  width: 58px;
  height: 58px;
  margin: 0 auto 18px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #fff6e6;
  border: 1px solid #f5d399;
  color: #c87a00;
  font-size: 30px;
  font-weight: 700;
}
.account-unenabled-card h1 {
  margin: 0 0 14px;
  color: #1f3a5f;
  font-size: 24px;
}
.account-unenabled-user {
  margin: 0 0 12px;
  color: #40546d;
  font-size: 15px;
  line-height: 1.8;
}
.account-unenabled-tip {
  margin: 0 0 26px;
  color: #8292a6;
  font-size: 13px;
  line-height: 1.8;
}
.account-unenabled-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
}
</style>