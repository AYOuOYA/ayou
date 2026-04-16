<template>
  <div class="opp-container">
    <div class="page-header">
      <div class="header-left">
        <h2>🔍 商机情报看板</h2>
        <p>基于 AI 扫描，当前有 <b>{{ highPriorityCount }}</b> 个高价值线索，涉及预计金额 <b>￥{{ totalPendingAmount }}w</b></p>
      </div>
      <div class="header-right">
        <el-button @click="openArchiveDialog" icon="FolderOpened" plain>商机记录</el-button>
        <el-button-group style="margin-left: 12px">
          <el-button :type="viewMode === 'kanban' ? 'primary' : ''" @click="viewMode = 'kanban'">
            <el-icon><Menu /></el-icon>&nbsp;看板模式
          </el-button>
          <el-button :type="viewMode === 'table' ? 'primary' : ''" @click="viewMode = 'table'">
            <el-icon><List /></el-icon>&nbsp;列表模式
          </el-button>
        </el-button-group>
        <el-button type="success" @click="openDialog()" class="add-btn" style="margin-left: 12px">
          <el-icon><Plus /></el-icon>&nbsp;录入商机
        </el-button>
      </div>
    </div>

    <el-row :gutter="20" class="stat-row">
      <el-col :span="8" v-for="stat in statsData" :key="stat.label">
        <div class="fancy-stat-card">
          <div class="stat-icon-wrapper" :style="{ backgroundColor: stat.color, boxShadow: `0 8px 16px -4px ${stat.color}` }">
            <el-icon><component :is="stat.icon" /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ stat.value }}<span v-if="stat.unit" class="stat-unit">{{ stat.unit }}</span></div>
            <div class="stat-label">{{ stat.label }}</div>
          </div>
          <div class="stat-deco" :style="{ backgroundColor: stat.color }"></div>
        </div>
      </el-col>
    </el-row>

    <el-card shadow="never" class="search-card">
      <div class="search-bar-content">
        <el-input
            v-model="searchQuery.name"
            placeholder="搜索进行中的商机、企业..."
            clearable
            style="width: 400px"
            @input="debounceFetch"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button @click="fetchData" :icon="Refresh" style="margin-left: 10px">同步刷新</el-button>
      </div>
    </el-card>

    <div v-if="viewMode === 'kanban'" class="kanban-wrapper" v-loading="loading">
      <div v-for="col in kanbanColumns" :key="col.status" class="kanban-column">
        <div class="column-header">
          <div class="header-title-group">
            <span class="column-title">{{ col.label }}</span>
            <span class="column-amount">￥{{ col.totalAmount }}w</span>
          </div>
          <el-tag size="small" round effect="dark" :type="col.tagType">{{ col.data.length }}</el-tag>
        </div>

        <div class="column-body">
          <el-empty v-if="col.data.length === 0" :image-size="40" description="暂无商机" />
          <el-card
              v-for="item in col.data"
              :key="item.id"
              class="opp-card"
              shadow="hover"
              :style="{ borderLeft: `5px solid ${getPriorityColor(item.probability)}` }"
          >
            <div class="card-title-row">
              <span class="card-name" @click="openDialog(item)">{{ item.name }}</span>
              <el-dropdown trigger="click" @command="(cmd) => handleMove(item, cmd)" class="card-more-action">
                <el-icon class="more-icon"><MoreFilled /></el-icon>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-for="(v, k) in ongoingStatusMap" :key="k" :command="k" :disabled="item.status === k">
                      推进至：{{ v.label }}
                    </el-dropdown-item>
                    <el-dropdown-item divided command="WON" style="color: #67c23a">标记赢单 (归档)</el-dropdown-item>
                    <el-dropdown-item command="LOST" style="color: #f56c6c">标记流失 (归档)</el-dropdown-item>
                    <el-dropdown-item divided command="delete" style="color: #f56c6c">删除商机</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
            <div class="card-company"><el-icon><OfficeBuilding /></el-icon> {{ item.company || '未知企业' }}</div>
            <div class="card-meta">
              <el-tag size="small" effect="plain" type="info">￥{{ item.amount || 0 }}w</el-tag>
              <el-tag v-if="item.type" size="small" effect="plain" style="margin-left: 8px">{{ item.type }}</el-tag>
            </div>
            <div class="card-footer">
              <div class="probability-box">
                <span class="prob-label">赢单率 {{ item.probability }}%</span>
                <el-progress :percentage="item.probability || 0" :color="getPriorityColor(item.probability)" :stroke-width="4" :show-text="false" />
              </div>
              <el-button circle size="small" type="primary" @click="handleFollowUp(item)">
                <el-icon><Promotion /></el-icon>
              </el-button>
            </div>
          </el-card>
        </div>
      </div>
    </div>

    <el-card v-else shadow="never" class="table-card">
      <el-table :data="activeOpportunities" v-loading="loading" border stripe>
        <el-table-column label="商机名称" min-width="180">
          <template #default="{row}">
            <b style="color: #1e293b" class="clickable-name" @click="openDialog(row)">{{ row.name }}</b>
            <div style="font-size: 12px; color: #94a3b8">{{ row.company }}</div>
          </template>
        </el-table-column>
        <el-table-column label="预计金额" width="120" align="right">
          <template #default="{row}">
            <span style="font-weight: bold; color: #6366f1">￥{{ row.amount || 0 }}w</span>
          </template>
        </el-table-column>
        <el-table-column label="商机类型" width="130">
          <template #default="{row}"><el-tag size="small" effect="plain">{{ row.type || '未分类' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="当前状态" width="120" align="center">
          <template #default="{row}">
            <el-tag :type="statusMap[row.status]?.tag || 'info'">{{ statusMap[row.status]?.label || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" align="center">
          <template #default="{row}">
            <el-button link type="primary" @click="openDialog(row)">详情</el-button>
            <el-button link type="success" @click="handleMove(row, 'WON')">赢单</el-button>
            <el-button link type="danger" @click="handleMove(row, 'LOST')">流失</el-button>
            <el-button link type="danger" @click="confirmDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="archiveDialogVisible" title="📜 商机归档中心" width="1000px" destroy-on-close>
      <div style="margin-bottom: 20px;">
        <el-input v-model="archiveSearchText" placeholder="在成交或流失记录中搜索..." style="width: 350px;" clearable>
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
      <el-tabs v-model="activeArchiveTab" type="border-card">
        <el-tab-pane name="WON">
          <template #label>
            <span class="tab-label-flex">
              <el-icon color="#67c23a"><CircleCheck /></el-icon>
              成交记录 <el-badge :value="filteredWonOpps.length" :type="filteredWonOpps.length > 0 ? 'success' : 'info'" style="margin-left: 5px"/>
            </span>
          </template>
          <el-table :data="filteredWonOpps" border stripe height="400">
            <el-table-column property="name" label="商机名称" min-width="150">
              <template #default="{row}">
                <span class="clickable-name" @click="openDialog(row)">{{ row.name }}</span>
              </template>
            </el-table-column>
            <el-table-column property="company" label="企业客户" min-width="120" />
            <el-table-column label="成交金额" width="120">
              <template #default="{row}">￥{{ row.amount }}w</template>
            </el-table-column>
            <el-table-column label="操作" width="220" align="center">
              <template #default="{row}">
                <el-button type="primary" size="small" link @click="openDialog(row)">查看详情</el-button>
                <el-button type="warning" size="small" link @click="reopenOpportunity(row)">恢复跟进</el-button>
                <el-button type="danger" size="small" link @click="confirmDelete(row)">彻底删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane name="LOST">
          <template #label>
            <span class="tab-label-flex">
              <el-icon color="#f56c6c"><CircleClose /></el-icon>
              流失记录 <el-badge :value="filteredLostOpps.length" :type="filteredLostOpps.length > 0 ? 'danger' : 'info'" style="margin-left: 5px"/>
            </span>
          </template>
          <el-table :data="filteredLostOpps" border stripe height="400">
            <el-table-column property="name" label="商机名称" min-width="150">
              <template #default="{row}">
                <span class="clickable-name" @click="openDialog(row)">{{ row.name }}</span>
              </template>
            </el-table-column>
            <el-table-column property="company" label="企业客户" min-width="120" />
            <el-table-column label="状态" width="100" align="center">
              <template #default>
                <el-tag type="danger" size="small">已流失</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="220" align="center">
              <template #default="{row}">
                <el-button type="primary" size="small" link @click="openDialog(row)">查看详情</el-button>
                <el-button type="warning" size="small" link @click="reopenOpportunity(row)">恢复跟进</el-button>
                <el-button type="danger" size="small" link @click="confirmDelete(row)">彻底删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <el-dialog v-model="dialogVisible" :title="form.id ? '📋 商机档案' : '✨ 录入商机'" width="750px" destroy-on-close>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="基本信息" name="info">
          <el-form :model="form" label-position="top" ref="formRef" :rules="rules" style="margin-top: 15px">
            <el-row :gutter="20">
              <el-col :span="16">
                <el-form-item label="商机名称" prop="name">
                  <el-input v-model="form.name" placeholder="请输入商机简要名称" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="商机类型">
                  <el-select v-model="form.type" placeholder="请选择或输入" filterable allow-create default-first-option style="width: 100%">
                    <el-option v-for="item in dynamicCategories" :key="item" :label="item" :value="item" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="企业客户" prop="company"><el-input v-model="form.company" /></el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="预估金额 (万元)" prop="amount">
                  <el-input-number v-model="form.amount" :precision="2" :step="1" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="联系邮箱"><el-input v-model="form.contactEmail" placeholder="example@company.com" /></el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="当前阶段">
                  <el-select v-model="form.status" style="width: 100%">
                    <el-option v-for="(v, k) in statusMap" :key="k" :label="v.label" :value="k" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item :label="'预期赢单率 (' + form.probability + '%)'"><el-slider v-model="form.probability" :step="5" /></el-form-item>
            <el-form-item label="备注说明"><el-input v-model="form.description" type="textarea" rows="3" /></el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane name="track">
          <template #label><el-icon><Timer /></el-icon>&nbsp;跟进历程</template>
          <div class="track-timeline" v-loading="trackLoading">
            <el-empty v-if="historyEmails.length === 0" description="暂无该商机的邮件往来记录" />
            <el-timeline v-else style="margin-top: 20px">
              <el-timeline-item
                  v-for="(mail, i) in historyEmails"
                  :key="i"
                  :type="isCustomerMail(mail) ? 'warning' : 'primary'"
                  :timestamp="formatDate(mail.sendTime)"
              >
                <el-card shadow="hover" class="history-mail-card clickable-mail" @click="showMailDetail(mail)">
                  <div class="mail-header">
                    <el-tag size="small" :type="isCustomerMail(mail) ? 'warning' : 'success'">
                      {{ isCustomerMail(mail) ? '客户来信' : '我方跟进' }}
                    </el-tag>
                    <span class="mail-subject">{{ mail.subject }}</span>
                    <el-icon class="view-detail-icon"><View /></el-icon>
                  </div>
                  <div class="mail-body text-ellipsis" v-html="mail.content"></div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">保存更改</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="mailDetailVisible" title="✉️ 邮件全文详情" direction="rtl" size="50%" destroy-on-close>
      <div v-if="selectedMail" class="mail-detail-container">
        <div class="detail-header">
          <h3>{{ selectedMail.subject }}</h3>
          <div class="detail-meta">
            <p>
              <b>发件人：</b>
              <span class="name-label">{{ selectedMail.type === 'SENT' ? '我方' : (selectedMail.contactName || '客户') }}</span>
              <span class="email-address">&lt;{{ selectedMail.sender }}&gt;</span>
            </p>
            <p>
              <b>收件人：</b>
              <span class="name-label">{{ selectedMail.type === 'RECEIVED' ? '我方' : (selectedMail.contactName || '客户') }}</span>
              <span class="email-address">&lt;{{ selectedMail.recipient }}&gt;</span>
            </p>
            <p><b>时间：</b>{{ formatDate(selectedMail.sendTime) }}</p>
          </div>
        </div>
        <el-divider />
        <div class="detail-content" v-html="selectedMail.content"></div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, getCurrentInstance, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Plus, Refresh, Search, Menu, List, OfficeBuilding, MoreFilled,
  Promotion, Timer, FolderOpened, CircleCheck, CircleClose, Money,
  View, Star, Cpu
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const { proxy } = getCurrentInstance()
const router = useRouter()

// ===== 常量与映射 =====
const statusMap = {
  DISCOVERY: { label: '初步接触', tag: 'info' },
  PROPOSAL: { label: '方案报价', tag: 'warning' },
  NEGOTIATION: { label: '商务谈判', tag: 'primary' },
  WON: { label: '赢单成交', tag: 'success' },
  LOST: { label: '已流失', tag: 'danger' }
}

const ongoingStatusMap = {
  DISCOVERY: statusMap.DISCOVERY,
  PROPOSAL: statusMap.PROPOSAL,
  NEGOTIATION: statusMap.NEGOTIATION
}

const initForm = {
  id: null, name: '', company: '', contactEmail: '',
  status: 'DISCOVERY', probability: 20, description: '', amount: 0, type: ''
}

const rules = {
  name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  company: [{ required: true, message: '企业不能为空', trigger: 'blur' }],
  amount: [{ required: true, message: '金额不能为空', trigger: 'blur' }]
}

// ===== 响应式数据 =====
const viewMode = ref('kanban')
const tableData = ref([])
const dynamicCategories = ref([])
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const archiveDialogVisible = ref(false)
const activeArchiveTab = ref('WON')
const archiveSearchText = ref('')
const searchQuery = reactive({ name: '' })
const formRef = ref(null)
const activeTab = ref('info')
const form = ref({ ...initForm })

const trackLoading = ref(false)
const historyEmails = ref([])
const mailDetailVisible = ref(false)
const selectedMail = ref(null)
let timer = null

// ===== 逻辑方法 =====

const fetchData = async () => {
  loading.value = true
  try {
    const res = await proxy.$request.get('/api/opportunity/list', { params: searchQuery })
    tableData.value = res.data || []
  } catch (e) {
    ElMessage.error('获取数据失败')
  } finally {
    loading.value = false
  }
}

const fetchCategories = async () => {
  try {
    const res = await proxy.$request.get('/api/opportunity/categories')
    if (res.code === 200 && res.data) { dynamicCategories.value = res.data }
  } catch (e) { console.error('获取分类失败', e) }
}

const confirmDelete = (row) => {
  ElMessageBox.confirm(
      `确定要彻底删除商机 "${row.name}" 吗？`,
      '安全警告',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning', confirmButtonClass: 'el-button--danger' }
  ).then(async () => {
    try {
      const res = await proxy.$request.delete(`/api/opportunity/${row.id}`)
      if (res.code === 200) {
        ElMessage.success('商机记录已彻底删除')
        fetchData()
      }
    } catch (e) { ElMessage.error('删除失败') }
  }).catch(() => {})
}

const handleMove = async (item, newStatus) => {
  if (newStatus === 'delete') { confirmDelete(item); return; }
  await proxy.$request.post(`/api/opportunity/transition?id=${item.id}&status=${newStatus}`)
  ElMessage.success('状态已更新')
  fetchData()
}

const cleanEmailFormat = (rawEmail) => {
  if (!rawEmail) return '';
  const match = rawEmail.match(/<([^>]+)>/);
  return match ? match[1].trim() : rawEmail.trim();
}

const isCustomerMail = (mail) => mail && mail.type === 'RECEIVED';

/**
 * ⭐ 重构核心：基于物理 ID 查询历程
 */
const fetchEmailHistory = async (email, bizName, oppId) => {
  if (!email) {
    historyEmails.value = [];
    return;
  }
  trackLoading.value = true;
  try {
    const cleanEmail = cleanEmailFormat(email).toLowerCase();

    // ⭐ 发送请求时带上 oppId，实现物理隔离
    const res = await proxy.$request.get(`/api/email/history`, {
      params: {
        email: cleanEmail,
        bizName: bizName ? bizName.trim() : '',
        oppId: oppId // 传入 ID
      }
    });

    if (res.code === 200) {
      // 现在的后端已经根据 ID 过滤干净了，前端直接赋值即可
      historyEmails.value = res.data || [];
    }
  } catch (e) {
    console.error('获取邮件历程失败', e);
  } finally {
    trackLoading.value = false;
  }
};

// 打开商机详情弹窗
const openDialog = (row = null) => {
  activeTab.value = 'info'
  if (row) {
    const processedEmail = cleanEmailFormat(row.contactEmail);
    form.value = { ...row, contactEmail: processedEmail }
    // ⭐ 打开时传入 oppId
    fetchEmailHistory(processedEmail, row.name, row.id)
  } else {
    form.value = { ...initForm }
    historyEmails.value = []
  }
  fetchCategories()
  dialogVisible.value = true
}

const openArchiveDialog = () => { archiveSearchText.value = ''; archiveDialogVisible.value = true }

const submitForm = async () => {
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        const isNew = !form.value.id;
        const api = isNew ? '/api/opportunity/add' : '/api/opportunity/update'
        const cleanEmail = cleanEmailFormat(form.value.contactEmail);
        form.value.contactEmail = cleanEmail;

        const res = await proxy.$request.post(api, form.value)
        if (res.code === 200) {
          ElMessage.success(isNew ? '商机录入成功' : '更新成功')
          dialogVisible.value = false
          fetchData()
        }
      } catch (e) {
        ElMessage.error('操作失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

const reopenOpportunity = async (row) => {
  await proxy.$request.post(`/api/opportunity/transition?id=${row.id}&status=NEGOTIATION`)
  ElMessage.success('已恢复至跟进列表')
  fetchData()
}

/**
 * ⭐ 修改跳转逻辑：传递 opportunityId 到发送页
 */
const handleFollowUp = (row) => {
  const cleanTarget = cleanEmailFormat(row.contactEmail);
  router.push({
    path: '/email/send',
    query: {
      to: cleanTarget,
      bizName: row.name,
      opportunityId: row.id, // 关键：传 ID
      subject: `[跟进] 关于 ${row.name} 的相关事项`
    }
  })
}

const showMailDetail = (mail) => { selectedMail.value = mail; mailDetailVisible.value = true }
const formatDate = (dateStr) => dateStr ? new Date(dateStr).toLocaleString() : '-'
const getPriorityColor = (val = 0) => val >= 80 ? '#10b981' : val >= 50 ? '#3b82f6' : val >= 30 ? '#f59e0b' : '#94a3b8'
const debounceFetch = () => { if (timer) clearTimeout(timer); timer = setTimeout(() => fetchData(), 500) }

// ===== 计算属性 =====
const activeOpportunities = computed(() => tableData.value.filter(i => i.status !== 'WON' && i.status !== 'LOST'))

const filterBySearch = (list) => {
  return list.filter(i =>
      i.name.toLowerCase().includes(archiveSearchText.value.toLowerCase()) ||
      i.company.toLowerCase().includes(archiveSearchText.value.toLowerCase())
  )
}
const filteredWonOpps = computed(() => filterBySearch(tableData.value.filter(i => i.status === 'WON')))
const filteredLostOpps = computed(() => filterBySearch(tableData.value.filter(i => i.status === 'LOST')))

const highPriorityCount = computed(() => activeOpportunities.value.filter(i => (i.probability || 0) >= 80).length)
const totalPendingAmount = computed(() => activeOpportunities.value.reduce((sum, item) => sum + (item.amount || 0), 0).toFixed(1))

const kanbanColumns = computed(() => {
  const statuses = [
    { key: 'DISCOVERY', label: '初步接触', tagType: 'info' },
    { key: 'PROPOSAL', label: '方案报价', tagType: 'warning' },
    { key: 'NEGOTIATION', label: '商务谈判', tagType: '' }
  ]
  return statuses.map(s => {
    const data = activeOpportunities.value.filter(i => i.status === s.key)
    return { ...s, data, totalAmount: data.reduce((sum, item) => sum + (item.amount || 0), 0).toFixed(1) }
  })
})

const statsData = computed(() => [
  { label: '预计总产值', value: totalPendingAmount.value, unit: 'w', icon: 'Money', color: '#6366f1' },
  { label: '高胜率商机', value: highPriorityCount.value, unit: '个', icon: 'Star', color: '#f59e0b' },
  { label: '活跃线索', value: activeOpportunities.value.length, unit: '条', icon: 'Cpu', color: '#3b82f6' }
])

onMounted(() => { fetchData(); fetchCategories() })

watch(activeTab, (newTab) => {
  if (newTab === 'track' && form.value.contactEmail) {
    // ⭐ 切换页签时也要传 ID
    fetchEmailHistory(form.value.contactEmail, form.value.name, form.value.id)
  }
})
</script>

<style scoped>
/* 样式部分保持不变 */
.opp-container { padding: 25px; background: #f4f7fa; min-height: 100vh; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 25px; }
.header-left h2 { font-size: 24px; color: #1e293b; margin: 0; font-weight: 800; }
.header-left p { color: #64748b; margin-top: 8px; font-size: 14px; }

.fancy-stat-card { position: relative; background: #fff; padding: 20px; border-radius: 16px; display: flex; align-items: center; gap: 20px; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05); transition: all 0.3s ease; border: 1px solid rgba(226, 232, 240, 0.8); }
.fancy-stat-card:hover { transform: translateY(-5px); }
.stat-icon-wrapper { width: 56px; height: 56px; display: flex; align-items: center; justify-content: center; border-radius: 14px; font-size: 26px; color: #fff; z-index: 2; }
.stat-value { font-size: 28px; font-weight: 800; color: #1e293b; line-height: 1.2;}
.stat-unit { font-size: 14px; color: #94a3b8; margin-left: 4px; font-weight: 400; }
.stat-label { font-size: 13px; color: #64748b; }
.stat-deco { position: absolute; right: -20px; top: -20px; width: 100px; height: 100px; opacity: 0.05; border-radius: 50%; z-index: 1; }

.search-card { margin-bottom: 20px; border-radius: 12px; border: none; }
.kanban-wrapper { display: flex; gap: 20px; overflow-x: auto; padding-bottom: 20px; }
.kanban-column { flex: 1; min-width: 320px; background: #edf2f7; border-radius: 16px; padding: 16px; display: flex; flex-direction: column; gap: 10px; }
.column-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.column-title { font-weight: 800; color: #4a5568; font-size: 16px; }
.column-amount { font-size: 12px; color: #94a3b8; margin-left: 8px; font-weight: normal; }

.opp-card { border: none; border-radius: 12px; position: relative; margin-bottom: 15px; }
.card-title-row { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 10px; }
.card-name { flex: 1; font-weight: 700; color: #2d3748; font-size: 16px; cursor: pointer; line-height: 1.4; }
.card-name:hover { color: #3b82f6; }
.more-icon { color: #94a3b8; cursor: pointer; padding: 6px; border-radius: 6px; font-size: 22px; transition: 0.2s;}

.card-company { font-size: 13px; color: #718096; margin-bottom: 10px; display: flex; align-items: center; gap: 6px; }
.card-meta { margin-bottom: 12px; }
.card-footer { display: flex; justify-content: space-between; align-items: flex-end; padding-top: 10px; border-top: 1px solid #f1f5f9; }
.probability-box { flex: 1; margin-right: 15px; }
.prob-label { font-size: 11px; color: #a0aec0; margin-bottom: 6px; display: block; }

.track-timeline { max-height: 450px; overflow-y: auto; padding: 10px; }
.history-mail-card { border: 1px solid #e2e8f0; border-radius: 10px; margin-bottom: 5px; transition: all 0.2s; }
.clickable-mail { cursor: pointer; }
.clickable-mail:hover { border-color: #3b82f6; box-shadow: 0 4px 12px rgba(59, 130, 246, 0.1); }
.mail-header { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; position: relative; }
.view-detail-icon { position: absolute; right: 0; color: #94a3b8; opacity: 0; transition: 0.3s; }
.clickable-mail:hover .view-detail-icon { opacity: 1; color: #3b82f6; }

.mail-subject { font-weight: 600; font-size: 14px; color: #1e293b; max-width: 80%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mail-body { font-size: 13px; color: #4a5568; background: #f9fafb; padding: 12px; border-radius: 6px; max-height: 60px; overflow: hidden; }
.text-ellipsis { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.mail-detail-container { padding: 0 20px; }
.detail-header h3 { font-size: 20px; color: #1e293b; margin-bottom: 15px; }
.detail-meta p { font-size: 14px; color: #64748b; margin-bottom: 8px; }
.detail-content { font-size: 15px; line-height: 1.8; color: #334155; white-space: pre-line; padding: 10px 0; }

.tab-label-flex { display: flex; align-items: center; gap: 4px; font-weight: 600; }
.clickable-name:hover { color: #3b82f6; text-decoration: underline; cursor: pointer; }
</style>