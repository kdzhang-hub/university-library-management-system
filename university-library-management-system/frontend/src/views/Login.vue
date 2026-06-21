<template>
  <div class="login-page">
    <!-- 装饰性浮动圆 -->
    <div class="bg-shapes">
      <div class="shape shape-1" />
      <div class="shape shape-2" />
      <div class="shape shape-3" />
      <div class="shape shape-4" />
    </div>

    <div class="login-panel">
      <!-- LOGO -->
      <div class="login-logo">
        <div class="logo-icon">
          <el-icon :size="36"><Reading /></el-icon>
        </div>
      </div>

      <!-- ========== 登录模式 ========== -->
      <div v-if="mode === 'login'" key="login" class="form-block">
        <div class="login-title">
          <h1>高校图书借阅管理系统</h1>
          <p>欢迎回来，请登录您的账户</p>
        </div>
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model="loginForm.username" size="large" placeholder="请输入用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-form-item label="验证码" prop="captchaCode">
            <div class="captcha-row">
              <el-input v-model="loginForm.captchaCode" size="large" placeholder="请输入验证码" />
              <img
                class="captcha-img"
                :src="captchaImage"
                alt="验证码"
                title="点击刷新验证码"
                @click="refreshCaptcha"
              />
            </div>
          </el-form-item>
          <el-button type="primary" size="large" class="login-button" :loading="loading" @click="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form>
        <div class="switch-row">
          还没有账号？<el-button link type="primary" @click="switchToRegister">立即注册</el-button>
        </div>
      </div>

      <!-- ========== 注册模式 ========== -->
      <div v-else key="register" class="form-block">
        <div class="login-title">
          <h1>读者注册</h1>
          <p>注册后默认获得读者借阅权限</p>
        </div>
        <el-form ref="regFormRef" :model="regForm" :rules="regRules" label-position="top">
          <el-row :gutter="14">
            <el-col :span="12">
              <el-form-item label="用户名" prop="username">
                <el-input v-model="regForm.username" placeholder="至少3位" :prefix-icon="User" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="regForm.password"
                  type="password"
                  show-password
                  placeholder="至少6位"
                  :prefix-icon="Lock"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="14">
            <el-col :span="12">
              <el-form-item label="姓名" prop="readerName">
                <el-input v-model="regForm.readerName" placeholder="真实姓名" :prefix-icon="EditPen" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="性别" prop="gender">
                <el-select v-model="regForm.gender" style="width: 100%" placeholder="请选择">
                  <el-option label="男" value="男" /><el-option label="女" value="女" /><el-option
                    label="其他"
                    value="其他"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="单位 / 院系" prop="department">
            <el-input v-model="regForm.department" placeholder="如：计算机学院" :prefix-icon="School" />
          </el-form-item>
          <el-row :gutter="14">
            <el-col :span="12">
              <el-form-item label="电话号码" prop="phone">
                <el-input v-model="regForm.phone" maxlength="11" placeholder="选填，11位数字" :prefix-icon="Phone" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="身份证号" prop="idCardNo">
                <el-input
                  v-model="regForm.idCardNo"
                  maxlength="18"
                  placeholder="18位身份证号"
                  :prefix-icon="Postcard"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="验证码" prop="captchaCode">
            <div class="captcha-row">
              <el-input v-model="regForm.captchaCode" size="large" placeholder="请输入验证码" />
              <img
                class="captcha-img"
                :src="captchaImage"
                alt="验证码"
                title="点击刷新验证码"
                @click="refreshCaptcha"
              />
            </div>
          </el-form-item>
          <el-button
            type="success"
            size="large"
            class="login-button reg-button"
            :loading="regLoading"
            @click="handleRegister"
          >
            {{ regLoading ? '注册中...' : '注 册' }}
          </el-button>
        </el-form>
        <div class="switch-row">
          已有账号？<el-button link type="primary" @click="switchToLogin">返回登录</el-button>
        </div>
      </div>
    </div>

    <!-- 底部信息 -->
    <div class="login-footer">
      <span>高校图书借阅管理系统 v1.0</span>
      <span class="dot">·</span>
      <span>基于 Spring Boot + Vue 3</span>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, EditPen, School, Phone, Postcard, Reading } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import request from '@/api/request'
import { STRONG_PASSWORD_PATTERN } from '@/utils/password'

const router = useRouter()
const userStore = useUserStore()

const mode = ref('login')
const loginFormRef = ref()
const regFormRef = ref()
const loading = ref(false)
const regLoading = ref(false)
const captchaImage = ref('')
const captchaKey = ref('')

const loginForm = reactive({ username: '', password: '', captchaCode: '' })
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

const regForm = reactive({
  username: '',
  password: '',
  readerName: '',
  gender: '男',
  department: '',
  phone: '',
  idCardNo: '',
  captchaCode: ''
})
const phonePattern = /^\d{11}$/
const idCardPattern = /^[1-9]\d{5}(19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/
function validateOptionalPhone(_rule, value, callback) {
  const phone = (value || '').trim()
  if (!phone || phonePattern.test(phone)) {
    callback()
    return
  }
  callback(new Error('电话号码必须是11位数字'))
}
const regRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 60, message: '用户名长度 3-60', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 12, max: 64, message: '密码长度 12-64', trigger: 'blur' },
    {
      pattern: STRONG_PASSWORD_PATTERN,
      message: '需包含大小写字母、数字和特殊字符',
      trigger: 'blur'
    }
  ],
  readerName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  department: [{ required: true, message: '请输入单位', trigger: 'blur' }],
  phone: [{ validator: validateOptionalPhone, trigger: 'blur' }],
  idCardNo: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: idCardPattern, message: '身份证号必须是18位有效身份证号', trigger: 'blur' }
  ],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

function switchToRegister() {
  mode.value = 'register'
  refreshCaptcha()
}

function switchToLogin() {
  mode.value = 'login'
  refreshCaptcha()
}

async function refreshCaptcha() {
  try {
    await request({ url: '/api/auth/csrf', method: 'get', silentAuth: true })
    const data = await request({ url: '/api/auth/captcha', method: 'get' })
    captchaKey.value = data.key
    captchaImage.value = data.image
    loginForm.captchaCode = ''
  } catch {
    ElMessage.error('获取验证码失败')
  }
}

async function handleLogin() {
  await loginFormRef.value.validate()
  loading.value = true
  try {
    await userStore.login({
      username: loginForm.username,
      password: loginForm.password,
      captchaKey: captchaKey.value,
      captchaCode: loginForm.captchaCode
    })
    if (userStore.mustChangePassword) {
      ElMessage.warning('首次登录请先修改临时密码')
      router.replace('/profile?forcePasswordChange=1')
    } else {
      ElMessage.success('登录成功')
      router.replace('/dashboard')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '登录失败，请重试')
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  regForm.phone = (regForm.phone || '').trim()
  regForm.idCardNo = (regForm.idCardNo || '').trim()
  await regFormRef.value.validate()
  regLoading.value = true
  try {
    await request({ url: '/api/auth/register', method: 'post', data: { ...regForm, captchaKey: captchaKey.value } })
    ElMessage.success('注册成功！请返回登录')
    mode.value = 'login'
    refreshCaptcha()
    Object.assign(regForm, {
      username: '',
      password: '',
      readerName: '',
      gender: '男',
      department: '',
      phone: '',
      idCardNo: '',
      captchaCode: ''
    })
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '注册失败')
  } finally {
    regLoading.value = false
  }
}

refreshCaptcha()
</script>

<style scoped>
/* ===== 页面背景 ===== */
.login-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    linear-gradient(135deg, rgba(15, 23, 42, 0.88) 0%, rgba(30, 58, 95, 0.78) 50%, rgba(37, 99, 235, 0.68) 100%),
    radial-gradient(ellipse at 20% 80%, rgba(124, 58, 237, 0.2) 0%, transparent 55%),
    radial-gradient(ellipse at 80% 20%, rgba(59, 130, 246, 0.25) 0%, transparent 55%),
    radial-gradient(ellipse at 50% 50%, rgba(16, 185, 129, 0.1) 0%, transparent 70%);
  position: relative;
  overflow: hidden;
}

/* ===== 浮动装饰圆 ===== */
.bg-shapes {
  position: absolute;
  inset: 0;
  pointer-events: none;
}
.shape {
  position: absolute;
  border-radius: 50%;
  opacity: 0.06;
  animation: float 20s infinite ease-in-out;
}
.shape-1 {
  width: 400px;
  height: 400px;
  background: #3b82f6;
  top: -10%;
  left: -5%;
  animation-delay: 0s;
}
.shape-2 {
  width: 300px;
  height: 300px;
  background: #8b5cf6;
  bottom: -8%;
  right: -5%;
  animation-delay: -7s;
}
.shape-3 {
  width: 200px;
  height: 200px;
  background: #10b981;
  top: 40%;
  right: 15%;
  animation-delay: -14s;
}
.shape-4 {
  width: 250px;
  height: 250px;
  background: #f59e0b;
  bottom: 20%;
  left: 10%;
  animation-delay: -3s;
}

@keyframes float {
  0%,
  100% {
    transform: translate(0, 0) scale(1);
  }
  25% {
    transform: translate(30px, -20px) scale(1.05);
  }
  50% {
    transform: translate(-20px, 10px) scale(0.95);
  }
  75% {
    transform: translate(15px, 25px) scale(1.02);
  }
}

/* ===== 登录面板 ===== */
.login-panel {
  position: relative;
  z-index: 1;
  width: min(440px, 100%);
  padding: 32px 36px 28px;
  background: rgba(255, 255, 255, 0.97);
  border: 1px solid rgba(255, 255, 255, 0.55);
  border-radius: 20px;
  box-shadow:
    0 32px 80px rgba(15, 23, 42, 0.4),
    0 0 120px rgba(59, 130, 246, 0.06),
    inset 0 1px 0 rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(12px);
}

/* ===== LOGO ===== */
.login-logo {
  text-align: center;
  margin-bottom: 8px;
}
.logo-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 68px;
  height: 68px;
  border-radius: 18px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #fff;
  box-shadow: 0 8px 24px rgba(37, 99, 235, 0.3);
}

/* ===== 标题 ===== */
.login-title {
  text-align: center;
}
.login-title h1 {
  margin: 14px 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: -0.3px;
}
.login-title p {
  margin: 0 0 24px;
  color: #64748b;
  font-size: 14px;
}

/* ===== 验证码 ===== */
.captcha-row {
  display: grid;
  grid-template-columns: 1fr 135px;
  gap: 10px;
  width: 100%;
}
.captcha-img {
  height: 44px;
  border: 1px solid #d1d5db;
  border-radius: 10px;
  cursor: pointer;
  object-fit: contain;
  transition: all 0.2s;
}
.captcha-img:hover {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

/* ===== 按钮 ===== */
.login-button {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  letter-spacing: 2px;
}
.reg-button {
  --el-button-bg-color: #10b981;
  --el-button-border-color: #10b981;
  --el-button-hover-bg-color: #059669;
  --el-button-hover-border-color: #059669;
}

/* ===== 切换链接 ===== */
.switch-row {
  margin-top: 20px;
  text-align: center;
  color: #64748b;
  font-size: 14px;
}

/* ===== 页脚 ===== */
.login-footer {
  position: relative;
  z-index: 1;
  margin-top: 28px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 13px;
  text-align: center;
  letter-spacing: 0.3px;
}
.login-footer .dot {
  margin: 0 8px;
  opacity: 0.4;
}

/* ===== 过渡动画 ===== */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.25s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(24px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(-24px);
}
</style>
