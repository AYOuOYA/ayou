<template>
  <div class="security-container">
    <el-row :gutter="20">
      <el-col :span="24" style="margin-bottom: 20px;">
        <el-card shadow="never" class="overview-card">
          <div class="user-profile">
            <el-avatar :size="64" src="https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png" />
            <div class="user-info">
              <h2>{{ userInfo.username || '商机挖掘用户' }}</h2>
              <p>账号邮箱：{{ userInfo.email || '未绑定' }}</p>
            </div>
            <div class="security-score">
              <div class="score-label">安全评分：<span :class="scoreClass">{{ securityScore }}分</span></div>
              <el-progress :percentage="securityScore" :status="scoreStatus" :stroke-width="10" style="width: 200px" />
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="24">
        <el-card shadow="never" class="main-content">
          <el-tabs tab-position="left" class="security-tabs">

            <el-tab-pane>
              <template #label>
                <span class="tab-label"><el-icon><Lock /></el-icon> 修改登录密码</span>
              </template>

              <div class="pane-content">
                <div class="header">
                  <h3>修改登录密码</h3>
                  <p>建议定期更换密码以保护您的商机数据安全</p>
                </div>

                <el-row :gutter="40">
                  <el-col :xs="24" :sm="14" :md="14">
                    <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-position="top">
                      <el-form-item label="当前原密码" prop="oldPassword">
                        <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
                      </el-form-item>

                      <el-form-item label="设置新密码" prop="newPassword">
                        <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" @input="checkStrength" />
                        <div class="strength-meter" v-if="pwdForm.newPassword">
                          <div class="meter-bar" :class="strengthLevel"></div>
                          <span class="meter-text">强度：{{ strengthText }}</span>
                        </div>
                      </el-form-item>

                      <el-form-item label="确认新密码" prop="confirmPassword">
                        <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
                      </el-form-item>

                      <el-form-item style="margin-top: 20px;">
                        <el-button type="primary" @click="handleUpdatePassword" :loading="pwdLoading">确认修改并重新登录</el-button>
                        <el-button @click="resetForm">重置</el-button>
                      </el-form-item>
                    </el-form>
                  </el-col>

                  <el-col :xs="24" :sm="10" :md="10">
                    <div class="security-tips-box">
                      <div class="tips-title">
                        <el-icon><InfoFilled /></el-icon> 安全修改建议
                      </div>
                      <div class="tips-item">
                        <strong>定期更换：</strong> 建议每 3-6 个月更换一次密码，降低泄露风险。
                      </div>
                      <div class="tips-item">
                        <strong>组合复杂度：</strong> 长度不少于 8 位，且包含数字、大小写字母。
                      </div>
                      <div class="tips-item">
                        <strong>唯一性：</strong> 避免在多个平台使用同一个密码。
                      </div>
                      <el-divider />
                      <p class="tips-notice">温馨提示：修改成功后将强制退出，请确保您记得新设置的密码。</p>
                    </div>
                  </el-col>
                </el-row>
              </div>
            </el-tab-pane>

            <el-tab-pane>
              <template #label>
                <span class="tab-label"><el-icon><Message /></el-icon> 账号绑定</span>
              </template>
              <div class="pane-content">
                <h3>辅助验证设置</h3>
                <div class="bind-item">
                  <div class="item-info">
                    <div class="label">绑定邮箱</div>
                    <div class="val">{{ userInfo.email || '未绑定' }}</div>
                  </div>
                  <el-button text type="primary" @click="handleUpdateInfo('email')">修改</el-button>
                </div>
                <el-divider />
                <div class="bind-item">
                  <div class="item-info">
                    <div class="label">手机绑定</div>
                    <div class="val">{{ userInfo.phone || '尚未绑定手机号' }}</div>
                  </div>
                  <el-button text type="primary" @click="handleUpdateInfo('phone')">去绑定</el-button>
                </div>
              </div>
            </el-tab-pane>

            <el-tab-pane>
              <template #label>
                <span class="tab-label"><el-icon><List /></el-icon> 登录日志</span>
              </template>
              <div class="pane-content">
                <h3>最近登录活动</h3>
                <el-table :data="loginLogs" style="width: 100%" size="small" v-loading="logLoading">
                  <el-table-column prop="time" label="登录时间" width="180" />
                  <el-table-column prop="ip" label="IP地址" />
                  <el-table-column prop="location" label="地点" />
                  <el-table-column prop="status" label="状态">
                    <template #default="scope">
                      <el-tag size="small" :type="scope.row.status === '成功' ? 'success' : 'danger'">{{ scope.row.status }}</el-tag>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, getCurrentInstance, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Lock, Message, List, InfoFilled } from '@element-plus/icons-vue';

const { proxy } = getCurrentInstance();
const router = useRouter();
const pwdFormRef = ref(null);
const pwdLoading = ref(false);
const logLoading = ref(false);

const userInfo = ref(JSON.parse(localStorage.getItem('user') || '{}'));
const loginLogs = ref([]);

// 初始化日志
onMounted(async () => {
  logLoading.value = true;
  try {
    const res = await proxy.$request.get('/user/loginLogs');
    if (res.code === 200) loginLogs.value = res.data;
  } finally { logLoading.value = false; }
});

// 修改资料通用方法
const handleUpdateInfo = (type) => {
  const label = type === 'email' ? '邮箱' : '手机号';
  ElMessageBox.prompt(`请输入新${label}`, '设置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
  }).then(async ({ value }) => {
    const params = { id: userInfo.value.id };
    params[type] = value;
    const res = await proxy.$request.put('/user/updateInfo', params);
    if (res.code === 200) {
      userInfo.value = res.data;
      localStorage.setItem('user', JSON.stringify(res.data));
      ElMessage.success('更新成功');
    }
  }).catch(() => {});
};

// 密码逻辑
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' });
const strengthLevel = ref('');
const strengthText = ref('弱');

const checkStrength = () => {
  const pwd = pwdForm.newPassword;
  if (!pwd) { strengthLevel.value = ''; strengthText.value = '无'; return; }
  if (pwd.length < 6) { strengthLevel.value = 'low'; strengthText.value = '弱'; }
  else if (pwd.length >= 10 && /[A-Z]/.test(pwd)) { strengthLevel.value = 'high'; strengthText.value = '强'; }
  else { strengthLevel.value = 'mid'; strengthText.value = '中'; }
};

const securityScore = computed(() => {
  let score = 60;
  if (pwdForm.newPassword.length >= 8) score += 10;
  if (userInfo.value.email) score += 15;
  if (userInfo.value.phone) score += 15;
  return Math.min(score, 100);
});

const scoreStatus = computed(() => securityScore.value < 70 ? 'exception' : (securityScore.value < 90 ? 'warning' : 'success'));
const scoreClass = computed(() => securityScore.value < 70 ? 'danger' : (securityScore.value < 90 ? 'warning-text' : 'success-text'));

const validateConfirm = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) callback(new Error('两次输入的密码不一致!'));
  else callback();
};

const pwdRules = {
  oldPassword: [{ required: true, message: '原密码不能为空', trigger: 'blur' }],
  newPassword: [{ required: true, message: '新密码不能为空', trigger: 'blur' }, { min: 6, max: 20, message: '长度在 6 到 20 个字符', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请再次输入', trigger: 'blur' }, { validator: validateConfirm, trigger: 'blur' }]
};

const handleUpdatePassword = () => {
  pwdFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      await ElMessageBox.confirm('修改后需重新登录，确认继续？', '提醒', { type: 'warning' });
      pwdLoading.value = true;
      const res = await proxy.$request.post('/user/updatePassword', {
        userId: userInfo.value.id,
        oldPassword: pwdForm.oldPassword,
        newPassword: pwdForm.newPassword
      });
      if (res.code === 200) {
        localStorage.clear();
        router.push('/login');
        ElMessage.success('修改成功');
      } else {
        ElMessage.error(res.msg);
      }
    } finally { pwdLoading.value = false; }
  });
};

const resetForm = () => { pwdFormRef.value.resetFields(); strengthLevel.value = ''; };
</script>

<style scoped>
.security-container { padding: 25px; background-color: #f8fafc; min-height: calc(100vh - 100px); }
.overview-card { border-radius: 12px; border: none; margin-bottom: 20px; }
.user-profile { display: flex; align-items: center; gap: 20px; }
.user-info h2 { margin: 0 0 5px 0; color: #1e293b; }
.user-info p { margin: 0; color: #64748b; font-size: 14px; }
.security-score { margin-left: auto; text-align: right; }
.score-label { margin-bottom: 8px; font-size: 14px; color: #475569; }

.main-content { border-radius: 12px; border: none; min-height: 550px; }
.tab-label { display: flex; align-items: center; gap: 8px; font-size: 15px; }

.pane-content { padding: 10px 30px; }
.header h3 { margin-top: 0; color: #1e293b; }
.header p { color: #64748b; font-size: 13px; margin-bottom: 30px; }

/* 重点优化：安全建议提示框样式 */
.security-tips-box {
  background: #f0f7ff;
  border-radius: 10px;
  padding: 20px;
  border-left: 4px solid #3b82f6;
  height: fit-content;
}
.tips-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1e40af;
  font-weight: bold;
  margin-bottom: 15px;
}
.tips-item {
  font-size: 13px;
  color: #1e40af;
  line-height: 1.8;
  margin-bottom: 10px;
}
.tips-notice {
  font-size: 12px;
  color: #64748b;
  font-style: italic;
}

.strength-meter { margin-top: 8px; display: flex; align-items: center; gap: 10px; }
.meter-bar { height: 6px; width: 100px; background: #e2e8f0; border-radius: 3px; position: relative; }
.meter-bar::after { content: ''; position: absolute; left: 0; top: 0; height: 100%; border-radius: 3px; transition: all 0.3s; }
.meter-bar.low::after { width: 33%; background: #ef4444; }
.meter-bar.mid::after { width: 66%; background: #f59e0b; }
.meter-bar.high::after { width: 100%; background: #10b981; }
.meter-text { font-size: 12px; color: #64748b; }

.bind-item { display: flex; justify-content: space-between; align-items: center; padding: 15px 0; }
.item-info .label { font-weight: 600; color: #334155; margin-bottom: 4px; }
.item-info .val { font-size: 13px; color: #64748b; }

.danger { color: #ef4444; font-weight: bold; }
.warning-text { color: #f59e0b; font-weight: bold; }
.success-text { color: #10b981; font-weight: bold; }
</style>