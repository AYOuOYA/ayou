<template>
  <div class="register-container">
    <div class="bg-visual">
      <div class="orb orb-1"></div>
      <div class="orb orb-2"></div>
      <div class="orb orb-3"></div>
    </div>

    <div class="register-box">
      <div class="brand-header">
        <div class="logo-animation">
          <svg width="48" height="48" viewBox="0 0 32 32" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M16 3L27.2583 9.5V22.5L16 29L4.74167 22.5V9.5L16 3Z" fill="url(#reg_grad)" />
            <path d="M16 8L22.9282 12V20L16 24L9.0718 20V12L16 8Z" fill="white" fill-opacity="0.3"/>
            <defs>
              <linearGradient id="reg_grad" x1="4.7" y1="3" x2="28.5" y2="28.5">
                <stop stop-color="#3b82f6"/>
                <stop offset="1" stop-color="#8b5cf6"/>
              </linearGradient>
            </defs>
          </svg>
        </div>
        <h1 class="brand-title">Lumina</h1>
        <p class="brand-subtitle">加入智能商机分析平台</p>
      </div>

      <el-form
          :model="registerForm"
          :rules="registerRules"
          ref="registerFormRef"
          class="register-form"
      >
        <el-form-item prop="username">
          <div class="input-group">
            <i class="input-icon">👤</i>
            <input v-model="registerForm.username" type="text" placeholder="设置用户名" />
          </div>
        </el-form-item>

        <el-form-item prop="password">
          <div class="input-group">
            <i class="input-icon">🔒</i>
            <input
                :type="passwordVisible ? 'text' : 'password'"
                v-model="registerForm.password"
                placeholder="设置登录密码"
            />
            <span class="eye-toggle" @click="passwordVisible = !passwordVisible">
              {{ passwordVisible ? '👁️' : '🙈' }}
            </span>
          </div>
        </el-form-item>

        <el-form-item prop="email">
          <div class="input-group">
            <i class="input-icon">📧</i>
            <input v-model="registerForm.email" type="text" placeholder="绑定业务邮箱 (如QQ邮箱)" />
          </div>
        </el-form-item>

        <el-form-item prop="emailPassword">
          <div class="input-group">
            <i class="input-icon">🔑</i>
            <input
                :type="emailPassVisible ? 'text' : 'password'"
                v-model="registerForm.emailPassword"
                placeholder="邮箱授权码 (SMTP 16位码)"
            />
            <span class="eye-toggle" @click="emailPassVisible = !emailPassVisible">
              {{ emailPassVisible ? '👁️' : '🙈' }}
            </span>
          </div>
          <div class="form-tip">
            * 开启邮箱 SMTP 获取，非邮箱登录密码
          </div>
        </el-form-item>

        <el-form-item prop="nickname">
          <div class="input-group">
            <i class="input-icon">🏷️</i>
            <input v-model="registerForm.nickname" type="text" placeholder="您的真实昵称" />
          </div>
        </el-form-item>

        <div class="action-stack">
          <button class="btn-primary" @click.prevent="handleRegister">完成账户创建</button>
          <button class="btn-secondary" @click.prevent="$router.push('/login')">返回登录</button>
        </div>
      </el-form>

      <div class="register-footer">
        <span>© 2026 Lumina</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
const registerFormRef = ref(null)
const passwordVisible = ref(false)
const emailPassVisible = ref(false) // ⭐ 授权码可见性
const { proxy } = getCurrentInstance()

const registerForm = ref({
  username: '',
  password: '',
  email: '',
  emailPassword: '', // ⭐ 对应后端 User 实体的新字段
  nickname: ''
})

const registerRules = {
  username: [{ required: true, message: '用户名不能为空', trigger: 'blur' }],
  password: [{ required: true, message: '密码不能为空', trigger: 'blur' }],
  email: [
    { required: true, message: '邮箱不能为空', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  emailPassword: [
    { required: true, message: '为了收发邮件，请输入授权码', trigger: 'blur' },
    { min: 6, message: '授权码格式不正确', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '昵称不能为空', trigger: 'blur' }]
}

const handleRegister = () => {
  registerFormRef.value.validate((valid) => {
    if (valid) {
      proxy.$request.post('/user/register', registerForm.value).then(() => {
        ElMessage.success('注册成功，欢迎加入 Lumina')
        router.push('/login')
      }).catch(err => {
        // 这里的报错会显示用户名已存在或邮箱已存在
        ElMessage.error('注册失败：' + (err.response?.data?.msg || '服务器异常'))
      })
    }
  })
}
</script>

<style scoped>
/* --- 布局容器 --- */
.register-container {
  height: 100vh; width: 100vw; display: flex; align-items: center; justify-content: center;
  background: #020617; overflow: hidden; position: relative;
}

/* --- 动态流光背景 --- */
.bg-visual { position: absolute; inset: 0; z-index: 1; }
.orb { position: absolute; border-radius: 50%; filter: blur(100px); opacity: 0.5; }
.orb-1 {
  top: -10%; left: 10%; width: 40vw; height: 40vw;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.4) 0%, transparent 70%);
  animation: floatOrb 20s infinite alternate;
}
.orb-2 {
  bottom: -10%; right: 10%; width: 35vw; height: 35vw;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.3) 0%, transparent 70%);
  animation: floatOrb 25s infinite alternate-reverse;
}
.orb-3 {
  top: 30%; left: 40%; width: 25vw; height: 25vw;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.2) 0%, transparent 70%);
}

@keyframes floatOrb {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(50px, 50px) scale(1.1); }
}

/* --- 注册框设计 --- */
.register-box {
  position: relative; z-index: 10; width: 440px; padding: 30px 40px;
  background: rgba(255, 255, 255, 0.03);
  backdrop-filter: blur(25px);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 28px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
  text-align: center;
}

.brand-header { margin-bottom: 24px; }
.logo-animation { animation: float 4s ease-in-out infinite; display: inline-block; margin-bottom: 12px; }
@keyframes float { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-8px); } }

.brand-title { color: white; font-size: 1.8rem; font-weight: 800; margin-bottom: 4px; }
.brand-subtitle { color: #94a3b8; font-size: 0.85rem; }

/* --- 表单样式调整 --- */
:deep(.el-form-item) { margin-bottom: 18px; }

.input-group { position: relative; display: flex; align-items: center; width: 100%; }
.input-icon { position: absolute; left: 16px; font-style: normal; color: #64748b; font-size: 16px; }
.eye-toggle { position: absolute; right: 16px; cursor: pointer; opacity: 0.6; font-size: 14px; user-select: none; }
.eye-toggle:hover { opacity: 1; }

.input-group input {
  width: 100%; padding: 12px 16px 12px 44px; background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.08); border-radius: 12px;
  color: white; outline: none; transition: 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.input-group input:focus {
  border-color: #3b82f6; background: rgba(255, 255, 255, 0.08);
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.15);
}

.form-tip {
  text-align: left; font-size: 11px; color: #64748b; margin-top: 4px; padding-left: 4px;
}

/* --- 按钮堆叠 --- */
.action-stack { display: flex; flex-direction: column; gap: 12px; margin-top: 10px; }

.btn-primary {
  width: 100%; padding: 14px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  color: white; border: none; border-radius: 12px; font-weight: 600;
  cursor: pointer; transition: 0.3s;
}
.btn-primary:hover { transform: translateY(-2px); box-shadow: 0 10px 20px -5px rgba(59, 130, 246, 0.5); }

.btn-secondary {
  width: 100%; padding: 12px; background: transparent; color: #94a3b8;
  border: 1px solid rgba(148, 163, 184, 0.2); border-radius: 12px;
  cursor: pointer; transition: 0.3s;
}
.btn-secondary:hover { color: white; border-color: rgba(255, 255, 255, 0.4); background: rgba(255, 255, 255, 0.05); }

.register-footer { margin-top: 24px; color: #475569; font-size: 0.7rem; }
</style>