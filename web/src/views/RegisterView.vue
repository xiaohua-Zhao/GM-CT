<template>
  <div class="login-page register-page">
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
      <div class="login-card register-card">
        <div class="login-card-heading">
          <span class="login-eyebrow">员工注册</span>
          <h1>注册成泰服饰管理系统账号</h1>
          <p>注册后账号为「未启用」状态，需管理员在人员管理中绑定部门和角色后启用</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="姓名" prop="staffName">
            <el-input v-model="form.staffName" size="large" clearable maxlength="50" autocomplete="name" placeholder="请输入真实姓名">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" size="large" clearable maxlength="11" autocomplete="tel" placeholder="请输入11位手机号">
              <template #prefix><el-icon><Iphone /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="身份证号" prop="idCard">
            <el-input
              v-model="form.idCard"
              size="large"
              clearable
              maxlength="18"
              placeholder="请输入15位或18位身份证号"
              @input="value => { form.idCard = String(value || '').toUpperCase() }"
            >
              <template #prefix><el-icon><Postcard /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="登录名" prop="loginName">
            <el-input
              v-model="form.loginName"
              size="large"
              clearable
              maxlength="50"
              autocomplete="username"
              placeholder="默认取姓名拼音，可修改"
              @input="loginNameTouched = true"
              @clear="handleLoginNameClear"
            >
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" size="large" show-password autocomplete="new-password" placeholder="至少8位，必须包含字母和数字">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" size="large" show-password autocomplete="new-password" placeholder="请再次输入登录密码">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-button type="primary" size="large" class="login-submit" :loading="loading" @click="submit">
            注 册
          </el-button>
        </el-form>

        <div class="register-login-row">
          <span>已有账号？</span>
          <el-button link type="primary" @click="router.push('/login')">返回登录</el-button>
        </div>

        <div class="login-footer">
          <span>成泰服饰管理系统</span>
          <span>自助注册 · 管理员审核启用</span>
        </div>
      </div>
      <p class="login-copyright">© 2026 成泰服饰 · 数字化经营管理平台</p>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Iphone, Lock, Postcard, User } from '@element-plus/icons-vue'
import logoLight from '../assets/chengtai-logo-light.png'
import { previewRegisterLoginName, registerAccount } from '../api/auth'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const loginNameTouched = ref(false)
let pinyinTimer = null
let pinyinSeq = 0
const form = reactive({
  staffName: '',
  phone: '',
  idCard: '',
  loginName: '',
  password: '',
  confirmPassword: ''
})

const rules = {
  staffName: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 50, message: '姓名长度需为2-50个字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的11位手机号', trigger: 'blur' }
  ],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    {
      pattern: /^(?:[1-9]\d{5}(?:18|19|20)\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\d|3[01])\d{3}[\dXx]|\d{15})$/,
      message: '身份证号格式不正确，应为15位或18位身份证号',
      trigger: 'blur'
    }
  ],
  loginName: [
    {
      validator: (_rule, value, callback) => {
        if (value && !/^[A-Za-z0-9][A-Za-z0-9_.-]{2,49}$/.test(value)) {
          callback(new Error('登录名需为3-50位字母、数字、下划线、点或短横线，且以字母或数字开头'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value || value.length < 8 || !/[A-Za-z]/.test(value) || !/\d/.test(value)) {
          callback(new Error('密码至少8位，且必须同时包含字母和数字'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入登录密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

// 姓名输入后自动用拼音填充登录名；手工修改登录名后不再覆盖，清空后可恢复自动填充。
watch(() => form.staffName, name => {
  if (loginNameTouched.value) return
  if (pinyinTimer) clearTimeout(pinyinTimer)
  const text = (name || '').trim()
  if (!text) {
    pinyinSeq++
    form.loginName = ''
    return
  }
  pinyinTimer = setTimeout(() => fillLoginNameByPinyin(text), 250)
})

async function fillLoginNameByPinyin(name) {
  const seq = ++pinyinSeq
  try {
    const response = await previewRegisterLoginName(name)
    if (seq !== pinyinSeq || loginNameTouched.value) return
    const pinyin = response.data?.data || ''
    if (pinyin) {
      form.loginName = pinyin
      formRef.value?.clearValidate?.('loginName')
    }
  } catch {
    // 拼音预览失败不阻断手工输入登录名
  }
}

function handleLoginNameClear() {
  loginNameTouched.value = false
  if ((form.staffName || '').trim()) fillLoginNameByPinyin(form.staffName.trim())
}

onBeforeUnmount(() => {
  if (pinyinTimer) clearTimeout(pinyinTimer)
})

// 校验注册表单并提交；成功后回到登录页并带入登录名。
async function submit() {
  if (loading.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const response = await registerAccount({
      staffName: form.staffName.trim(),
      phone: form.phone.trim(),
      idCard: form.idCard.trim().toUpperCase(),
      loginName: form.loginName.trim(),
      password: form.password,
      confirmPassword: form.confirmPassword
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '注册失败')
    ElMessage.success('注册成功，账号待管理员启用')
    await router.replace({
      path: '/login',
      query: { loginName: form.loginName.trim(), registered: '1' }
    })
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '注册失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page.register-page { overflow-y: auto; }
.register-card { width: min(460px, 100%); }
.register-card :deep(.el-form-item) { margin-bottom: 14px; }
.register-card :deep(.login-card-heading) { margin-bottom: 18px; }
.register-login-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  margin: 14px 0 4px;
  color: #8a97a8;
  font-size: 12.5px;
}
</style>