<template>
  <div class="login-page">
    <section class="login-brand-panel">
      <div class="login-brand-inner">
        <img :src="logoLight" alt="成泰服饰管理系统" class="login-brand-logo" />
        <div class="login-brand-rule"></div>
        <p class="login-brand-slogan">从接单到收款，<br /><em>一套系统管到底</em></p>
        <p class="login-brand-sub">订单、生产、库存、财务自动衔接，进度和账目随时看得见。</p>
        <p class="login-brand-cap">核心能力</p>
        <ul class="login-feature-list">
          <li class="login-feature"><strong>订单全流程</strong><small>评审、样衣、生产计划、发货、签收一单贯通</small></li>
          <li class="login-feature"><strong>成本自动算</strong><small>用料、工序、人工、毛利自动汇总</small></li>
          <li class="login-feature"><strong>生产实时看</strong><small>实时报工扫码，各工序进度实时更新</small></li>
          <li class="login-feature"><strong>财务对得清</strong><small>采购、库存、应收应付、发票核销联动</small></li>
        </ul>
      </div>
      <p class="login-brand-foot">CHENGTAI APPAREL · SMART MANAGEMENT</p>
    </section>

    <section class="login-form-panel">
      <div class="login-card">
        <div class="login-card-heading">
          <span class="login-eyebrow">欢迎回来</span>
          <h1>登录成泰服饰管理系统</h1>
          <p>用一套系统，管好订单、生产、库存与财务</p>
        </div>

        <el-alert
          v-if="registeredNotice"
          class="login-register-alert"
          type="success"
          show-icon
          :closable="false"
          title="账号注册成功，请联系管理员在人员管理中绑定部门和角色并启用账号"
        />

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="登录账号" prop="loginName">
            <el-input v-model="form.loginName" size="large" clearable autocomplete="username" placeholder="登录名 / 手机号 / 姓名 / 身份证号">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" size="large" show-password autocomplete="current-password" placeholder="请输入登录密码">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <div class="login-options">
            <el-checkbox v-model="remember">记住登录状态</el-checkbox>
            <span>Token 有效期 8 小时</span>
          </div>

          <el-button type="primary" size="large" class="login-submit" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="login-register-row">
          <span>还没有账号？</span>
          <el-button link type="primary" @click="router.push('/register')">注册账号</el-button>
        </div>

        <div class="login-footer">
          <span>成泰服饰管理系统</span>
          <span>数据分级权限保护</span>
        </div>
      </div>
      <p class="login-copyright">© 2026 成泰服饰 · 数字化经营管理平台</p>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import logoLight from '../assets/chengtai-logo-light.png'
import { login } from '../api/auth'
import { saveAuth } from '../utils/auth'
import { loadOptions } from '../utils/options'

const route = useRoute()
const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const remember = ref(true)
const registeredNotice = ref(route.query.registered === '1')
const initialLoginName = typeof route.query.loginName === 'string' ? route.query.loginName : ''
const form = reactive({ loginName: initialLoginName, password: '' })
const rules = {
  loginName: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

// 校验登录表单并调用登录接口，成功后进入系统首页。
async function submit() {
  if (loading.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const response = await login({ loginName: form.loginName.trim(), password: form.password })
    const payload = response.data?.data
    if (!payload?.accessToken) throw new Error(response.data?.message || '登录失败')
    saveAuth(payload, remember.value)
    await loadOptions(true)
    if (Number(payload.user?.status) === 0) {
      ElMessage.warning('登录成功，但账号尚未启用，暂时无法查看任何页面')
      await router.replace('/account-unenabled')
      return
    }
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/'
    await router.replace(redirect)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '登录失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-register-alert { margin-bottom: 16px; }
.login-register-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  margin: 14px 0 4px;
  color: #8a97a8;
  font-size: 12.5px;
}
</style>
