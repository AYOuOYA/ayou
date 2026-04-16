<template>
  <div class="home-container">
    <div class="welcome-section">
      <div class="welcome-text">
        <h1>👋 欢迎回来，{{ userProfile.nickname || userProfile.username || '管理员' }}</h1>
        <p>系统运行正常，快来处理你的邮件吧！
          <el-icon class="refresh-icon" @click="loadAllData" title="刷新数据"><Refresh /></el-icon>
        </p>
      </div>
      <div class="header-actions">
        <div class="system-clock-card">
          <div class="clock-display">
            <div class="time-main">
              <span class="time-num">{{ timeParts.hours }}</span>
              <span class="time-sep">:</span>
              <span class="time-num">{{ timeParts.minutes }}</span>
            </div>
            <span class="time-sec">{{ timeParts.seconds }}</span>
          </div>
          <div class="clock-footer">
            <el-icon class="cal-icon"><Calendar /></el-icon>
            <span class="date-text">{{ currentDate }}</span>
          </div>
        </div>
        <el-divider direction="vertical" style="height: 50px; margin: 0 25px" />
        <el-button @click="openProfileDialog" class="profile-btn">
          <el-icon><User /></el-icon>&nbsp; 个人资料
        </el-button>
      </div>
    </div>

    <el-row :gutter="20" class="stat-row">
      <el-col :span="6" v-for="(item, index) in stats" :key="index">
        <el-card
            shadow="hover"
            class="stat-card clickable-card"
            :style="{ borderLeft: `4px solid ${item.color}` }"
            @click="$router.push(item.path)"
        >
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">{{ item.label }}</div>
              <div class="stat-value">{{ item.value }}</div>
            </div>
            <div class="stat-icon" :style="{ color: item.color }">
              <el-icon :size="32"><component :is="item.icon" /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="24" class="content-row">
      <el-col :lg="16" :md="24">
        <el-card shadow="never" class="chart-card">
          <template #header><div class="card-header"><span>📈 邮件动态趋势 (近7天)</span></div></template>
          <div id="activityChart" style="width: 100%; height: 350px;"></div>
        </el-card>
      </el-col>

      <el-col :lg="8" :md="24">
        <el-card shadow="never" class="tool-card">
          <template #header><div class="card-header"><span>⚡ 业务快捷入口</span></div></template>
          <div class="quick-tools">
            <div class="tool-item" @click="$router.push('/opportunity/list')">
              <el-icon color="#f59e0b"><MagicStick /></el-icon>
              <span>进入商机管理</span>
            </div>
            <div class="tool-item" @click="$router.push('/opportunity/report')">
              <el-icon color="#6366f1"><Histogram /></el-icon>
              <span>查看数据报告</span>
            </div>
            <div class="tool-item" @click="$router.push('/customer/list')">
              <el-icon color="#10b981"><Search /></el-icon>
              <span>查找联系人</span>
            </div>
          </div>

          <el-divider>📝 备忘录</el-divider>
          <div class="memo-section">
            <div class="memo-input">
              <el-input
                  v-model="newMemo"
                  placeholder="输入待办事项，回车添加..."
                  size="small"
                  @keyup.enter="addMemo"
              >
                <template #append>
                  <el-button icon="Plus" @click="addMemo" />
                </template>
              </el-input>
            </div>
            <div class="memo-list">
              <div v-for="(memo, idx) in memoList" :key="idx" class="memo-item">
                <el-checkbox v-model="memo.done">{{ memo.text }}</el-checkbox>
                <el-icon class="delete-memo" @click="removeMemo(idx)"><Close /></el-icon>
              </div>
              <div v-if="memoList.length === 0" class="empty-memo">暂无备忘事项</div>
              <div v-if="hasDoneMemos" class="memo-footer">
                <el-button link type="danger" size="small" @click="clearDoneMemos">清理已完成</el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showProfileDialog" title="编辑个人资料" width="500px" append-to-body>
      <el-form :model="profileForm" label-position="top">
        <el-form-item label="用户昵称">
          <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="电子邮箱">
          <el-input v-model="profileForm.email" disabled />
          <small style="color: #94a3b8">账号邮箱不可修改</small>
        </el-form-item>
        <el-form-item label="所属企业/组织">
          <el-input v-model="profileForm.company" placeholder="请输入企业名称" />
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="profileForm.bio" type="textarea" :rows="3" placeholder="介绍一下你自己..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showProfileDialog = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateProfile" :loading="profileLoading">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, reactive, getCurrentInstance, watch, computed } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import {
  Promotion, Message, Collection, Delete, Refresh, User,
  MagicStick, Histogram, Search, Plus, Close, Calendar
} from '@element-plus/icons-vue'

const { proxy } = getCurrentInstance()
const route = useRoute()
let myChart = null
let timer = null

// --- 时钟核心逻辑优化 ---
const timeParts = reactive({ hours: '00', minutes: '00', seconds: '00' })
const currentDate = ref('')

const updateClock = () => {
  const now = new Date()
  timeParts.hours = String(now.getHours()).padStart(2, '0')
  timeParts.minutes = String(now.getMinutes()).padStart(2, '0')
  timeParts.seconds = String(now.getSeconds()).padStart(2, '0')

  const options = { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }
  currentDate.value = now.toLocaleDateString('zh-CN', options)
}

// --- 个人资料逻辑 ---
const showProfileDialog = ref(false)
const profileLoading = ref(false)
const userProfile = ref({})

const initUserData = () => {
  const storedUser = JSON.parse(localStorage.getItem('user') || '{}')
  userProfile.value = storedUser.data || storedUser
}

const profileForm = reactive({
  id: '', nickname: '', email: '', company: '', bio: ''
})

const openProfileDialog = () => {
  initUserData()
  Object.assign(profileForm, {
    id: userProfile.value.id,
    nickname: userProfile.value.nickname || userProfile.value.username,
    email: userProfile.value.email,
    company: userProfile.value.company || '',
    bio: userProfile.value.bio || ''
  })
  showProfileDialog.value = true
}

const handleUpdateProfile = async () => {
  profileLoading.value = true
  try {
    const res = await proxy.$request.post('/user/updateProfile', profileForm)
    if (res.code === 200) {
      ElMessage.success('资料更新成功')
      const newUser = { ...userProfile.value, ...profileForm }
      localStorage.setItem('user', JSON.stringify(newUser))
      userProfile.value = newUser
      showProfileDialog.value = false
    }
  } catch (err) { ElMessage.error('网络异常') } finally { profileLoading.value = false }
}

// --- 统计看板 ---
const stats = ref([
  { label: '收件箱总数', value: '0', icon: 'Message', color: '#2563eb', dataKey: 'inboxCount', path: '/email/inbox' },
  { label: '今日已发送', value: '0', icon: 'Promotion', color: '#10b981', dataKey: 'todaySent', path: '/email/send' },
  { label: '邮件记录总数', value: '0', icon: 'Collection', color: '#f59e0b', dataKey: 'totalSent', path: '/email/list' },
  { label: '垃圾箱占用', value: '0', icon: 'Delete', color: '#ef4444', dataKey: 'trashCount', path: '/email/trash' }
])

// --- 备忘录逻辑 ---
const newMemo = ref('')
const memoList = ref(JSON.parse(localStorage.getItem('home_memos') || '[]'))
const hasDoneMemos = computed(() => memoList.value.some(m => m.done))

const addMemo = () => {
  if (!newMemo.value.trim()) return
  memoList.value.unshift({ text: newMemo.value, done: false })
  newMemo.value = ''
  saveMemos()
}

const removeMemo = (index) => {
  memoList.value.splice(index, 1)
  saveMemos()
}

const clearDoneMemos = () => {
  memoList.value = memoList.value.filter(m => !m.done)
  saveMemos()
}

const saveMemos = () => {
  localStorage.setItem('home_memos', JSON.stringify(memoList.value))
}

watch(memoList, () => saveMemos(), { deep: true })

// --- 初始化与生命周期 ---
const loadAllData = () => {
  initUserData()
  fetchSummaryData()
  initTrendChart()
}

onMounted(() => {
  loadAllData()
  updateClock()
  timer = setInterval(updateClock, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

watch(() => route.path, (path) => { if (path === '/home') loadAllData() })

const fetchSummaryData = async () => {
  try {
    const res = await proxy.$request.get('/api/stats/summary')
    if (res.code === 200) {
      stats.value.forEach(item => { item.value = res.data[item.dataKey]?.toLocaleString() || '0' })
    }
  } catch (error) { console.error(error) }
}

const initTrendChart = async () => {
  const chartDom = document.getElementById('activityChart')
  if (!chartDom) return
  if (myChart) myChart.dispose()
  myChart = echarts.init(chartDom)
  try {
    const res = await proxy.$request.get('/api/stats/trend')
    if (res.code === 200) {
      myChart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
        xAxis: { type: 'category', boundaryGap: false, data: res.data.labels },
        yAxis: { type: 'value' },
        series: [{
          name: '发送邮件', type: 'line', smooth: true, data: res.data.values,
          itemStyle: { color: '#2563eb' },
          areaStyle: { color: new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'rgba(37,99,235,0.3)'},{offset:1,color:'rgba(37,99,235,0)'}]) }
        }]
      })
    }
  } catch (error) { console.error(error) }
  window.addEventListener('resize', () => myChart && myChart.resize())
}
</script>

<style scoped>
.home-container { padding: 32px 40px; background-color: #f8fafc; min-height: 100vh; }
.welcome-section { display: flex; justify-content: space-between; align-items: center; margin-bottom: 32px; }
.welcome-text h1 { font-size: 28px; color: #1e293b; margin-bottom: 8px; }
.welcome-text p { color: #64748b; font-size: 16px; display: flex; align-items: center; gap: 8px; }
.refresh-icon { cursor: pointer; color: #409eff; }

/* --- 彻底优化：居中对齐的时钟卡片 --- */
.header-actions { display: flex; align-items: center; }

.system-clock-card {
  background: #ffffff;
  border-radius: 20px;
  padding: 15px 30px;
  box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.05), 0 8px 10px -6px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  align-items: center; /* 核心：垂直居中 */
  justify-content: center;
  border: 1px solid #f1f5f9;
  min-width: 220px;
}

.clock-display {
  display: flex;
  align-items: baseline;
  justify-content: center; /* 核心：水平居中 */
  width: 100%;
}

.time-main {
  display: flex;
  align-items: center;
  /* 渐变色文字 */
  background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.time-num {
  font-family: 'JetBrains Mono', 'Segoe UI', sans-serif;
  font-size: 40px;
  font-weight: 800;
  letter-spacing: -1px;
}

.time-sep {
  font-size: 32px;
  font-weight: 700;
  margin: 0 4px;
  padding-bottom: 6px; /* 解决冒号视觉偏下的问题 */
  /* 让冒号也有可见的颜色 */
  color: #6366f1;
  -webkit-text-fill-color: #6366f1;
  animation: blink 1.5s infinite;
}

.time-sec {
  font-family: 'JetBrains Mono', sans-serif;
  font-size: 20px;
  font-weight: 600;
  margin-left: 8px;
  color: #94a3b8;
  opacity: 0.8;
}

.clock-footer {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #64748b;
  font-size: 14px;
}

.cal-icon { color: #6366f1; font-size: 16px; }

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}
/* ------------------------------------- */

.stat-row { margin-bottom: 32px; }
.stat-card { border: none; border-radius: 12px; transition: all 0.3s; border-left: 4px solid #eee; }
.clickable-card { cursor: pointer; }
.clickable-card:hover { transform: translateY(-5px); box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1); }
.stat-content { display: flex; justify-content: space-between; align-items: center; }
.stat-label { color: #64748b; font-size: 14px; margin-bottom: 8px; }
.stat-value { font-size: 24px; font-weight: 800; color: #1e293b; }

.chart-card, .tool-card { border: none; border-radius: 16px; min-height: 500px; }
.card-header { font-weight: 700; color: #1e293b; }

.quick-tools { display: grid; grid-template-columns: 1fr; gap: 12px; }
.tool-item { display: flex; align-items: center; gap: 12px; padding: 14px; background: #f8fafc; border: 1px solid #f1f5f9; border-radius: 12px; cursor: pointer; transition: all 0.2s; font-weight: 600; }
.tool-item:hover { background: #fff; border-color: #409eff; transform: translateX(5px); box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05); }

.memo-section { margin-top: 10px; }
.memo-input { margin-bottom: 15px; }
.memo-list { max-height: 240px; overflow-y: auto; }
.memo-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 4px; border-bottom: 1px solid #f1f5f9; }
.memo-item:last-child { border-bottom: none; }
.delete-memo { cursor: pointer; color: #94a3b8; font-size: 14px; }
.delete-memo:hover { color: #ef4444; }
.empty-memo { text-align: center; color: #94a3b8; font-size: 13px; margin: 30px 0; }
.memo-footer { text-align: right; padding-top: 10px; }

:deep(.el-checkbox__label) { color: #475569; font-size: 14px; }
:deep(.el-checkbox.is-checked .el-checkbox__label) { color: #94a3b8; text-decoration: line-through; }
</style>