<template>
  <div class="login-container">
    <div class="bg-visual">
      <div class="orb orb-1"></div>
      <div class="orb orb-2"></div>
      <div class="orb orb-3"></div>
    </div>

    <div class="login-box">
      <div class="brand-header">
        <div class="logo-animation">
          <svg width="48" height="48" viewBox="0 0 32 32" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M16 3L27.2583 9.5V22.5L16 29L4.74167 22.5V9.5L16 3Z" fill="url(#login_logo_gradient)" />
            <path d="M16 8L22.9282 12V20L16 24L9.0718 20V12L16 8Z" fill="white" fill-opacity="0.3"/>
            <defs>
              <linearGradient id="login_logo_gradient" x1="4.74167" y1="3" x2="28.5" y2="28.5" gradientUnits="userSpaceOnUse">
                <stop stop-color="#3b82f6"/>
                <stop offset="1" stop-color="#8b5cf6"/>
              </linearGradient>
            </defs>
          </svg>
        </div>
        <h1 class="brand-title">Lumina</h1>
        <p class="brand-subtitle">照亮您的业务数据，洞察潜在商机</p>
      </div>

      <div class="login-form">
        <div class="input-group">
          <i class="input-icon">👤</i>
          <input
              v-model="loginForm.username"
              type="text"
              placeholder="请输入用户名"
              @keyup.enter="handleLogin"
          />
        </div>

        <div class="input-group">
          <i class="input-icon">🔒</i>
          <input
              v-model="loginForm.password"
              :type="passwordVisible ? 'text' : 'password'"
              placeholder="请输入密码"
              @keyup.enter="handleLogin"
          />
          <span class="eye-toggle" @click="passwordVisible = !passwordVisible">
            {{ passwordVisible ? '👁️' : '🙈' }}
          </span>
        </div>

        <div class="action-buttons">
          <button class="btn-login" @click="handleLogin">登录系统</button>
          <button class="btn-register" @click="goToRegister">注册账号</button>
        </div>
      </div>

      <div class="login-footer">
        <span>© 2026 Lumina</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';

const router = useRouter();
const { proxy } = getCurrentInstance();

const loginForm = ref({
  username: '',
  password: ''
});

// 控制密码可见性
const passwordVisible = ref(false);

const handleLogin = () => {
  if (!loginForm.value.username || !loginForm.value.password) {
    ElMessage.warning('请输入账号和密码');
    return;
  }

  proxy.$request.post('/user/login', loginForm.value)
      .then(res => {
        const userData = res.data || res;
        localStorage.setItem('user', JSON.stringify(userData));
        ElMessage.success(`欢迎回来，${userData.nickname || userData.username || 'Lumina 用户'}`);
        router.push('/home');
      })
      .catch(err => {
        const errorMsg = err.response?.data?.msg || '用户名或密码错误';
        ElMessage.error(errorMsg);
      });
};

const goToRegister = () => {
  router.push('/register');
};
</script>

<style scoped>
/* --- 布局容器 --- */
.login-container {
  height: 100vh;
  width: 100vw;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #020617; /* 深色底色 */
  overflow: hidden;
  position: relative;
}

/* --- 动态流光背景样式 --- */
.bg-visual {
  position: absolute;
  inset: 0;
  z-index: 1;
}

.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(100px);
  opacity: 0.5;
}

.orb-1 {
  top: -10%;
  left: 10%;
  width: 40vw;
  height: 40vw;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.4) 0%, transparent 70%);
  animation: floatOrb 20s infinite alternate;
}

.orb-2 {
  bottom: -10%;
  right: 10%;
  width: 35vw;
  height: 35vw;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.3) 0%, transparent 70%);
  animation: floatOrb 25s infinite alternate-reverse;
}

.orb-3 {
  top: 30%;
  left: 40%;
  width: 25vw;
  height: 25vw;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.2) 0%, transparent 70%);
}

@keyframes floatOrb {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(50px, 50px) scale(1.1); }
}

/* --- 登录框主体 --- */
.login-box {
  width: 420px;
  padding: 48px;
  background: rgba(255, 255, 255, 0.03);
  backdrop-filter: blur(25px);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 28px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
  z-index: 10;
  text-align: center;
}

.brand-header { margin-bottom: 40px; }

.logo-animation {
  margin-bottom: 16px;
  display: inline-block;
  animation: float 4s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

.brand-title {
  color: #ffffff;
  font-size: 2.2rem;
  font-weight: 800;
  letter-spacing: -1px;
  margin-bottom: 8px;
}

.brand-subtitle {
  color: #94a3b8;
  font-size: 0.875rem;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* --- 输入框样式 --- */
.input-group {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 16px;
  font-style: normal;
  color: #64748b;
}

.eye-toggle {
  position: absolute;
  right: 16px;
  cursor: pointer;
  font-size: 14px;
  opacity: 0.6;
  transition: opacity 0.2s;
  user-select: none;
}

.eye-toggle:hover {
  opacity: 1;
}

.input-group input {
  width: 100%;
  padding: 15px 44px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
  color: white;
  outline: none;
  font-size: 0.95rem;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.input-group input:focus {
  border-color: #3b82f6;
  background: rgba(255, 255, 255, 0.08);
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.15);
}

/* --- 按钮样式 --- */
.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 10px;
}

.btn-login {
  width: 100%; /* 确保等宽 */
  padding: 15px;
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: white;
  border: none;
  border-radius: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-login:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 20px -5px rgba(59, 130, 246, 0.5);
}

.btn-register {
  width: 100%; /* 确保等宽 */
  padding: 14px;
  background: transparent;
  color: #94a3b8;
  border: 1px solid rgba(148, 163, 184, 0.2);
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-register:hover {
  color: white;
  border-color: rgba(255, 255, 255, 0.4);
  background: rgba(255, 255, 255, 0.05);
}

.login-footer {
  margin-top: 40px;
  color: #475569;
  font-size: 0.75rem;
  letter-spacing: 0.5px;
}
</style>