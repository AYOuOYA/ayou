<template>
  <div class="contact-container">
    <div class="page-header">
      <div class="header-left">
        <h2>👥 联系人管理</h2>
        <p>快速管理客户档案，支持勾选后批量群发邮件</p>
      </div>
      <div class="header-right">
        <el-button type="primary" @click="openDialog()" class="add-btn">
          <el-icon><Plus /></el-icon>&nbsp;新增联系人
        </el-button>
      </div>
    </div>

    <transition name="el-zoom-in-top">
      <div v-if="selectedRows.length > 0" class="batch-toolbar">
        <el-alert type="info" :closable="false" show-icon>
          <template #title>
            <div class="batch-toolbar-content">
              <span>当前已选中 <b>{{ selectedRows.length }}</b> 位联系人</span>
              <el-button type="primary" size="small" @click="openBatchEmailDialog" class="batch-send-btn">
                <el-icon><Promotion /></el-icon>&nbsp;立即开始群发
              </el-button>
            </div>
          </template>
        </el-alert>
      </div>
    </transition>

    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="searchQuery" @submit.prevent>
        <el-form-item>
          <el-input
              v-model="searchQuery.keyword"
              placeholder="搜索姓名、公司、标签..."
              clearable
              prefix-icon="Search"
              style="width: 280px"
              @keyup.enter="fetchData"
              @clear="fetchData"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchData">搜索</el-button>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="isStarredOnly" @change="fetchData">仅查看星标用户</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button @click="fetchData" :icon="Refresh">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table
          :data="tableData"
          v-loading="loading"
          style="width: 100%"
          border stripe
          @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />

        <el-table-column label="星标" width="70" align="center">
          <template #default="{row}">
            <el-icon
                class="star-icon"
                :class="{ 'is-active': row.isStarred }"
                @click.stop="toggleStar(row)"
            >
              <StarFilled v-if="row.isStarred" />
              <Star v-else />
            </el-icon>
          </template>
        </el-table-column>

        <el-table-column label="联系人姓名" min-width="180">
          <template #default="{row}">
            <div class="name-cell" @click="showHistory(row)">
              <div class="user-name-wrapper">
                <span class="user-name">{{ row.name }}</span>
                <el-tag v-if="row.title" size="small" type="info" class="title-tag">{{ row.title }}</el-tag>
              </div>
              <div class="tags-wrapper" v-if="row.tags">
                <el-tag
                    v-for="tag in (row.tags ? row.tags.split(',') : [])"
                    :key="tag"
                    size="small"
                    :type="getTagType(tag)"
                    effect="light"
                    class="business-tag"
                >
                  {{ tag }}
                </el-tag>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="公司名称" min-width="150" prop="company" show-overflow-tooltip />

        <el-table-column label="电子邮箱" min-width="200">
          <template #default="{row}">
            <div class="quick-email" @click="handleQuickEmail(row)">
              <el-icon><Message /></el-icon>
              <span>{{ row.email }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="备注信息" min-width="180">
          <template #default="{row}">
            <div class="remark-text">{{ row.remark || '-' }}</div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{row}">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="batchVisible" title="批量群发邮件" width="650px" destroy-on-close>
      <div class="batch-recipients-box">
        <div class="recipients-header">发送对象 ({{ selectedRows.length }})：</div>
        <div class="recipients-tags">
          <el-tag
              v-for="row in selectedRows"
              :key="row.id"
              closable
              @close="removeSelection(row)"
              class="recipient-tag"
              type="info"
          >
            {{ row.name }} &lt;{{ row.email }}&gt;
          </el-tag>
        </div>
      </div>

      <el-form :model="batchForm" label-position="top" class="batch-form">
        <el-form-item label="邮件主题" required>
          <el-input v-model="batchForm.subject" placeholder="请输入群发邮件的主题" />
        </el-form-item>
        <el-form-item label="正文内容" required>
          <template #label>
            <div class="label-with-tip">
              <span>正文内容</span>
              <span class="tip-text">系统将自动在后台逐一发送，每封间隔约 1-2 秒</span>
            </div>
          </template>
          <el-input
              v-model="batchForm.content"
              type="textarea"
              :rows="8"
              placeholder="在此输入群发正文，支持文本及HTML内容..."
          />
        </el-form-item>

        <el-form-item label="邮件附件 (可选)">
          <el-upload
              action="#"
              multiple
              :auto-upload="false"
              :file-list="fileList"
              :on-change="handleFileChange"
              :on-remove="handleFileRemove"
          >
            <el-button type="info" plain size="small">
              <el-icon><Upload /></el-icon>&nbsp;选择文件
            </el-button>
            <template #tip>
              <div class="el-upload__tip">选中的附件将发送给所有勾选的联系人</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="sending" @click="submitBatchEmail">
          <el-icon v-if="!sending"><Promotion /></el-icon>&nbsp;确认提交群发任务
        </el-button>
      </template>
    </el-dialog>

    <el-drawer
        v-model="drawerVisible"
        :title="`往来历史 - ${currentContact?.name}`"
        size="450px"
        direction="rtl"
    >
      <div v-loading="historyLoading" class="history-content">
        <el-empty v-if="!historyData.length" description="暂无邮件往来记录" />
        <el-timeline v-else>
          <el-timeline-item
              v-for="(item, index) in historyData"
              :key="index"
              :timestamp="formatDate(item.time)"
              :type="item.type === 'SENT' ? 'primary' : 'success'"
              :hollow="true"
          >
            <div class="history-card">
              <div class="history-header">
                <el-tag size="small" :type="item.type === 'SENT' ? 'info' : 'success'">
                  {{ item.type === 'SENT' ? '我已发送' : '对方来信' }}
                </el-tag>
                <span class="history-subject">{{ item.subject }}</span>
              </div>
              <p class="history-snippet">{{ item.content }}</p>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-drawer>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑联系人' : '新增联系人'" width="520px">
      <el-form :model="form" label-position="top" ref="formRef" :rules="rules">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职位" prop="title">
              <el-input v-model="form.title" placeholder="如：采购经理" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="公司" prop="company">
          <el-input v-model="form.company" placeholder="输入公司名称" />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="example@mail.com" />
        </el-form-item>

        <el-form-item label="商机标签 (多个请用逗号分隔)">
          <el-input v-model="form.tags" placeholder="如：核心客户, 潜在商机, 已成交" />
        </el-form-item>

        <el-form-item>
          <el-checkbox v-model="form.isStarred">标记为星标用户</el-checkbox>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" rows="2" placeholder="填写其他关键信息..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确认保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Search, Refresh, Star, StarFilled, Message, Promotion, Upload } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const { proxy } = getCurrentInstance()
const router = useRouter()

// 列表数据与多选
const tableData = ref([])
const loading = ref(false)
const selectedRows = ref([])
const submitting = ref(false)
const dialogVisible = ref(false)
const isStarredOnly = ref(false)
const searchQuery = reactive({ keyword: '' })
const formRef = ref(null)

// 群发相关状态
const batchVisible = ref(false)
const sending = ref(false)
const fileList = ref([]) // ⭐ 附件列表
const batchForm = reactive({ subject: '', content: '' })

// 详情与历史记录
const drawerVisible = ref(false)
const historyLoading = ref(false)
const historyData = ref([])
const currentContact = ref(null)

const initForm = { id: null, name: '', title: '', company: '', email: '', tags: '', isStarred: false, remark: '' }
const form = ref({ ...initForm })

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [{ required: true, type: 'email', message: '请输入正确格式', trigger: 'blur' }]
}

// 多选监听
const handleSelectionChange = (val) => {
  selectedRows.value = val
}

// 附件管理逻辑
const handleFileChange = (file, files) => {
  fileList.value = files
}
const handleFileRemove = (file, files) => {
  fileList.value = files
}

// 批量发信弹窗打开
const openBatchEmailDialog = () => {
  batchForm.subject = ''
  batchForm.content = ''
  fileList.value = [] // 打开时重置文件列表
  batchVisible.value = true
}

// 移除某个选中的联系人
const removeSelection = (row) => {
  selectedRows.value = selectedRows.value.filter(item => item.id !== row.id)
  if (selectedRows.value.length === 0) batchVisible.value = false
}

// ⭐ 提交带附件的群发请求
const submitBatchEmail = async () => {
  if (!batchForm.subject || !batchForm.content) {
    return ElMessage.warning('请填写完整的主题和正文内容')
  }

  sending.value = true

  // 使用 FormData 封装
  const formData = new FormData()
  selectedRows.value.forEach(item => {
    formData.append('recipients', item.email)
  })
  formData.append('subject', batchForm.subject)
  formData.append('content', batchForm.content)

  // 添加文件
  fileList.value.forEach(file => {
    formData.append('files', file.raw)
  })

  try {
    // ⭐ 发送请求，注意 headers
    const res = await proxy.$request.post('/email/sendBatch', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.code === 200) {
      ElMessage.success('批量发送任务已提交，包含附件处理中...')
      batchVisible.value = false
      selectedRows.value = []
      fileList.value = []
    }
  } catch (e) {
    ElMessage.error('群发任务提交失败')
  } finally {
    sending.value = false
  }
}

// 获取列表
const fetchData = async () => {
  loading.value = true
  try {
    const params = {
      keyword: searchQuery.keyword?.trim(),
      starred: isStarredOnly.value
    }
    const res = await proxy.$request.get('/api/contact/list', { params })
    if (res.code === 200) tableData.value = res.data || []
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 查看历史
const showHistory = async (row) => {
  currentContact.value = row
  drawerVisible.value = true
  historyLoading.value = true
  try {
    const res = await proxy.$request.get('/api/contact/history', {
      params: { contactEmail: row.email }
    })
    if (res.code === 200) historyData.value = res.data || []
  } catch (e) {
    ElMessage.error('无法获取历史记录')
  } finally {
    historyLoading.value = false
  }
}

const getTagType = (tag) => {
  if (tag.includes('重要') || tag.includes('核心')) return 'danger'
  if (tag.includes('已成交') || tag.includes('合作')) return 'success'
  if (tag.includes('潜在') || tag.includes('跟进')) return 'warning'
  return 'primary'
}

const toggleStar = async (row) => {
  row.isStarred = !row.isStarred
  await proxy.$request.post('/api/contact/update', row)
}

const handleQuickEmail = (row) => {
  router.push({ path: '/email/send', query: { to: row.email } })
}

const openDialog = (row = null) => {
  form.value = row ? { ...row } : { ...initForm }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        const api = form.value.id ? '/api/contact/update' : '/api/contact/add'
        const res = await proxy.$request.post(api, form.value)
        if (res.code === 200) {
          ElMessage.success('保存成功')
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

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定删除联系人 ${row.name} 吗？`, '警告').then(async () => {
    const res = await proxy.$request.delete(`/api/contact/${row.id}`)
    if (res.code === 200) { fetchData(); ElMessage.success('已删除'); }
  })
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString()
}

onMounted(() => fetchData())
</script>

<style scoped>
.contact-container { padding: 30px; background: #f8fafc; min-height: 100vh; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.header-left h2 { font-size: 24px; color: #0f172a; margin: 0; font-weight: 800; }
.header-left p { color: #64748b; margin: 5px 0 0 0; }

.batch-toolbar { margin-bottom: 20px; }
.batch-toolbar-content { display: flex; align-items: center; gap: 15px; }
.batch-send-btn { border-radius: 6px; font-weight: bold; padding: 0 15px; }

.search-card { margin-bottom: 20px; border-radius: 12px; border: 1px solid #e2e8f0; }
.table-card { border-radius: 12px; border: 1px solid #e2e8f0; }

.batch-recipients-box { background: #f1f5f9; padding: 12px; border-radius: 8px; margin-bottom: 20px; border: 1px dashed #cbd5e1; }
.recipients-header { font-size: 13px; color: #475569; margin-bottom: 10px; font-weight: bold; }
.recipients-tags { max-height: 120px; overflow-y: auto; display: flex; flex-wrap: wrap; gap: 6px; }
.recipient-tag { border-radius: 4px; }
.label-with-tip { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.tip-text { font-size: 12px; color: #94a3b8; font-weight: normal; }

.name-cell { cursor: pointer; padding: 4px 0; }
.user-name-wrapper { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.user-name { font-weight: bold; color: #1e293b; font-size: 15px; }
.user-name:hover { color: #3b82f6; text-decoration: underline; }
.tags-wrapper { display: flex; flex-wrap: wrap; gap: 4px; }
.business-tag { font-size: 10px; border-radius: 4px; }

.star-icon { font-size: 18px; cursor: pointer; color: #cbd5e1; }
.star-icon.is-active { color: #f59e0b; }

.quick-email { display: flex; align-items: center; gap: 6px; color: #3b82f6; cursor: pointer; font-size: 14px; }
.remark-text { color: #64748b; font-size: 13px; max-width: 200px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.history-content { padding: 10px; }
.history-card { background: #f8fafc; padding: 12px; border-radius: 8px; border-left: 4px solid #3b82f6; margin-top: 5px; }
.history-header { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.history-subject { font-weight: bold; font-size: 14px; color: #334155; }
.history-snippet { font-size: 12px; color: #64748b; margin: 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.add-btn { height: 40px; border-radius: 8px; font-weight: bold; }
</style>