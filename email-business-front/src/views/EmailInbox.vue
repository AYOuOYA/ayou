<template>
  <div class="inbox-container">
    <div class="inbox-header">
      <div class="header-left">
        <el-button
            v-if="isStarredMode"
            icon="ArrowLeft"
            circle
            size="small"
            @click="toggleStarredMode"
            style="margin-right: 12px"
        />
        <el-icon class="header-icon"><Postcard /></el-icon>
        <h2 class="inbox-title">{{ isStarredMode ? '星标邮件' : '收件箱' }}</h2>

        <el-tag :type="isStarredMode ? 'warning' : 'info'" effect="plain" round class="total-tag">
          {{ isStarredMode ? '已收藏' : '共' }} {{ total }} 封邮件
        </el-tag>
      </div>
      <div class="inbox-actions">
        <el-input
            v-model="searchKeyword"
            placeholder="搜索主题、发件人或备注..."
            clearable
            style="width: 260px; margin-right: 10px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>

        <el-button
            type="primary"
            icon="Refresh"
            :loading="loading"
            @click="fetchNewEmails"
        >
          同步新邮件
        </el-button>

        <el-select
            v-model="filterStatus"
            placeholder="邮件筛选"
            clearable
            style="width: 130px; margin-left: 10px"
            @change="handleFilterChange"
        >
          <el-option label="全部邮件" value="all" />
          <el-option label="未读邮件" :value="false" />
          <el-option label="已读邮件" :value="true" />
          <el-option label="星标邮件" value="starred" />
        </el-select>
      </div>
    </div>

    <el-table
        v-loading="loading"
        :data="emailList"
        border
        stripe
        highlight-current-row
        style="width: 100%; margin-top: 20px"
        :row-class-name="tableRowClassName"
        @row-click="viewEmailDetail"
    >
      <el-table-column label="" width="50" align="center">
        <template #default="scope">
          <el-icon
              class="star-icon"
              :class="{ 'is-starred': scope.row.isStarred }"
              @click.stop="handleToggleStar(scope.row)"
          >
            <StarFilled v-if="scope.row.isStarred" />
            <Star v-else />
          </el-icon>
        </template>
      </el-table-column>

      <el-table-column label="发件人" width="220" show-overflow-tooltip>
        <template #default="scope">
          <div class="sender-cell">
            <template v-if="scope.row.contactAlias">
              <el-tooltip :content="'联系人: ' + scope.row.contactAlias" placement="top">
                <el-icon color="#409EFF" style="margin-right: 4px"><UserFilled /></el-icon>
              </el-tooltip>
              <span class="contact-name">{{ scope.row.contactAlias }}</span>
            </template>
            <span v-else class="decoded-name">{{ scope.row.fromEmail || '未知发件人' }}</span>
          </div>
        </template>
      </el-table-column>

      <el-table-column prop="fromName" label="发件邮箱" width="200" />

      <el-table-column prop="subject" label="邮件主题" min-width="250">
        <template #default="scope">
          <div class="subject-cell">
            <span :class="{ 'unread-text': !scope.row.isRead }">{{ scope.row.subject }}</span>
            <el-icon v-if="scope.row.hasAttachments" class="attachment-icon" title="包含附件"><Paperclip /></el-icon>
          </div>
        </template>
      </el-table-column>

      <el-table-column
          prop="sendTime"
          label="发送时间"
          width="170"
          :formatter="formatTime"
      />

      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.isRead ? 'info' : 'primary'" effect="light">
            {{ scope.row.isRead ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="220" align="center" fixed="right">
        <template #default="scope">
          <el-button
              type="warning"
              link
              icon="MagicStick"
              :loading="scope.row.aiLoading"
              @click.stop="handleAIExtract(scope.row)"
          >
            AI转商机
          </el-button>
          <el-button
              type="primary"
              link
              icon="View"
              @click.stop="viewEmailDetail(scope.row)"
          >
            详情
          </el-button>
          <el-button
              type="danger"
              link
              icon="Delete"
              @click.stop="deleteEmail(scope.row.id)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrapper">
      <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
      />
    </div>

    <el-dialog v-model="detailDialogVisible" width="70%" destroy-on-close>
      <template #header>
        <div class="detail-header">
          <span>邮件详情</span>
          <el-icon
              class="star-icon detail-star"
              :class="{ 'is-starred': currentEmail?.isStarred }"
              @click="handleToggleStar(currentEmail)"
          >
            <StarFilled v-if="currentEmail?.isStarred" />
            <Star v-else />
          </el-icon>
        </div>
      </template>

      <div v-if="currentEmail">
        <el-descriptions :column="2" border class="detail-table">
          <el-descriptions-item label="发件人">
            <div class="detail-sender">
              <span v-if="currentEmail.contactAlias" class="contact-name">
                {{ currentEmail.contactAlias }}
              </span>
              <span v-else class="decoded-name">{{ currentEmail.fromEmail }}</span>
              <el-tag size="small" type="info" class="email-tag">
                {{ currentEmail.fromName }}
              </el-tag>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="发送时间">
            <span class="time-text">{{ formatTime(null, null, currentEmail.sendTime) }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="邮件主题" :span="2">
            <strong>{{ currentEmail.subject }}</strong>
          </el-descriptions-item>

          <el-descriptions-item label="正文" :span="2">
            <div class="email-content-display">
              <div class="current-reply-content" v-html="processedContent.current"></div>

              <div v-if="processedContent.history" class="history-quote-container">
                <div class="history-toggle-bar" @click="showHistory = !showHistory">
                  <el-icon><MoreFilled /></el-icon>
                  <span>{{ showHistory ? '隐藏历史引用' : '查看历史回复内容...' }}</span>
                  <el-icon :class="{'icon-rotate': showHistory}"><ArrowDown /></el-icon>
                </div>
                <el-collapse-transition>
                  <div v-show="showHistory" class="history-quote-body" v-html="processedContent.history"></div>
                </el-collapse-transition>
              </div>
            </div>
          </el-descriptions-item>

          <el-descriptions-item v-if="currentEmail.hasAttachments" label="附件" :span="2">
            <div class="attachment-container">
              <div v-for="(path, index) in getAttachmentList(currentEmail.attachments)" :key="index" class="attachment-box">
                <template v-if="isImage(path)">
                  <el-image
                      :src="getAttachmentUrl(path)"
                      :preview-src-list="[getAttachmentUrl(path)]"
                      fit="cover"
                      class="attachment-preview"
                      preview-teleported
                  />
                </template>
                <div v-else class="file-icon-box">
                  <el-icon :size="24"><Document /></el-icon>
                  <span class="file-name" :title="getFileName(path)">{{ getFileName(path) }}</span>
                </div>
                <el-button link type="primary" size="small" @click="downloadAttachment(path)">下载</el-button>
              </div>
            </div>
          </el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button
            type="warning"
            icon="MagicStick"
            :loading="currentEmail?.aiLoading"
            @click="handleAIExtract(currentEmail)"
        >
          AI 提取商机
        </el-button>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  MagicStick, View, Delete, Refresh, Search, ArrowLeft, MoreFilled,
  Paperclip, Document, UserFilled, Star, StarFilled, ArrowDown,
  Postcard // 修改点：引入 Postcard 图标
} from '@element-plus/icons-vue'

const { proxy } = getCurrentInstance()
const router = useRouter()

const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('all')
const searchKeyword = ref('')
const emailList = ref([])
const detailDialogVisible = ref(false)
const currentEmail = ref(null)
const isStarredMode = ref(false)
const showHistory = ref(false)

const processedContent = computed(() => {
  if (!currentEmail.value || !currentEmail.value.content) return { current: '', history: '' }

  const content = currentEmail.value.content
  const patterns = [
    /-+&nbsp;原始邮件&nbsp;-+/i,
    /-{3,}\s*(原始邮件|Original Message)\s*-{3,}/i,
    /On\s.*\swrote:/i,
    /From:.*&lt;.*@.*&gt;/i,
    /&lt;.*@.*&gt;\s+wrote:/i
  ]

  let splitIndex = -1
  for (const pattern of patterns) {
    const match = content.match(pattern)
    if (match) {
      splitIndex = match.index
      break
    }
  }

  if (splitIndex !== -1) {
    let currentPart = content.substring(0, splitIndex)
    currentPart = currentPart.replace(/(<br\s*\/?>|&nbsp;|\s)+$/gi, '').trim()
    return {
      current: currentPart,
      history: content.substring(splitIndex)
    }
  }
  return { current: content, history: '' }
})

const formatTime = (row, column, cellValue) => {
  const time = cellValue || row?.sendTime
  if (!time) return '-'
  const date = new Date(time)
  return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

const tableRowClassName = ({ row }) => {
  return row.isRead ? 'read-row' : 'unread-row'
}

const getEmailList = async () => {
  loading.value = true
  try {
    const userMail = localStorage.getItem('userEmail') || '2750168922@qq.com'
    const url = (filterStatus.value === 'starred' || isStarredMode.value)
        ? '/api/inbox/starred'
        : '/api/inbox/list'

    const params = {
      toEmail: userMail,
      page: pageNum.value - 1,
      size: pageSize.value,
      keyword: searchKeyword.value.trim()
    }

    if (filterStatus.value !== 'all' && filterStatus.value !== 'starred') {
      params.isRead = filterStatus.value
    }

    const res = await proxy.$request.get(url, { params })
    if (res.code === 200) {
      emailList.value = (res.data.content || []).map(item => ({...item, aiLoading: false}))
      total.value = res.data.totalElements || 0
    }
  } catch (error) {
    console.error('List Load Error:', error)
    ElMessage.error('加载列表失败')
  } finally {
    loading.value = false
  }
}

const toggleStarredMode = () => {
  isStarredMode.value = !isStarredMode.value
  filterStatus.value = isStarredMode.value ? 'starred' : 'all'
  pageNum.value = 1
  getEmailList()
}

const handleFilterChange = (val) => {
  isStarredMode.value = (val === 'starred')
  pageNum.value = 1
  getEmailList()
}

const handleToggleStar = async (row) => {
  if (!row) return
  const newStatus = !row.isStarred
  try {
    const userMail = localStorage.getItem('userEmail') || '2750168922@qq.com'
    const res = await proxy.$request.post(`/api/inbox/star/${row.id}`, null, {
      params: { toEmail: userMail, isStarred: newStatus }
    })
    if (res.code === 200) {
      row.isStarred = newStatus
      ElMessage.success(newStatus ? '已标记星标' : '已取消星标')
      if (filterStatus.value === 'starred') getEmailList()
    }
  } catch (error) {
    console.error('Star toggle failed:', error)
    ElMessage.error('操作失败')
  }
}

const handleSearch = () => { pageNum.value = 1; getEmailList() }

const getAttachmentList = (pathStr) => {
  if (!pathStr) return []
  return pathStr.split(',').filter(p => p.trim() !== '')
}

const isImage = (path) => /\.(jpg|jpeg|png|gif|webp)$/i.test(path)

const getFileName = (path) => {
  if (!path) return '未知文件'
  const fullFileName = path.split('/').pop()
  const index = fullFileName.indexOf('_')
  return index !== -1 ? fullFileName.substring(index + 1) : fullFileName
}

const getAttachmentUrl = (path) => {
  if (!path) return ''
  const baseApi = import.meta.env.VITE_APP_BASE_API || 'http://localhost:8080/api'
  const serverUrl = baseApi.endsWith('/api') ? baseApi.slice(0, -4) : baseApi
  return `${serverUrl}/attachments/${path}`
}

const downloadAttachment = (path) => {
  const url = getAttachmentUrl(path)
  const link = document.createElement('a')
  link.href = url
  link.download = getFileName(path)
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

const handleAIExtract = async (row) => {
  if (!row || !row.id) return
  row.aiLoading = true
  try {
    const res = await proxy.$request.get('/api/opportunity/extract-from-email', {
      params: { emailId: row.id }
    })
    if (res.code === 200) {
      ElMessage.success('AI 分析成功！')
      router.push({
        path: '/opportunity/list',
        query: { draft: JSON.stringify(res.data) }
      })
    } else {
      ElMessage.error(res.msg || 'AI 识别失败')
    }
  } catch (error) {
    console.error('AI Error:', error)
    ElMessage.error('AI 服务暂时不可用')
  } finally {
    row.aiLoading = false
  }
}

const fetchNewEmails = async () => {
  loading.value = true
  try {
    const userMail = localStorage.getItem('userEmail') || '2750168922@qq.com'
    const res = await proxy.$request.post('/api/inbox/fetch', null, {
      params: { toEmail: userMail },
      timeout: 60000
    })
    ElMessage.success(`同步完成，新增 ${res.data || 0} 封邮件`)
    pageNum.value = 1
    getEmailList()
  } catch (error) {
    console.error('Fetch Error:', error)
    ElMessage.error('同步失败')
  } finally {
    loading.value = false
  }
}

const viewEmailDetail = async (row) => {
  currentEmail.value = row
  showHistory.value = false
  detailDialogVisible.value = true
  if (!row.isRead) {
    try {
      await proxy.$request.post(`/api/inbox/read/${row.id}`, null, {
        params: { toEmail: row.toEmail }
      })
      row.isRead = true
    } catch (e) {
      console.warn('Read status update failed', e)
    }
  }
}

const deleteEmail = async (id) => {
  try {
    await ElMessageBox.confirm('确定要移入垃圾箱吗？', '操作提示', { type: 'warning' })
    const userMail = localStorage.getItem('userEmail') || '2750168922@qq.com'
    await proxy.$request.delete(`/api/inbox/delete/${id}`, { params: { toEmail: userMail } })
    ElMessage.success('已删除')
    getEmailList()
  } catch (err) {
    if (err !== 'cancel') {
      console.log('Delete operation cancelled or failed')
    }
  }
}

const handleSizeChange = (val) => { pageSize.value = val; getEmailList() }
const handleCurrentChange = (val) => { pageNum.value = val; getEmailList() }

onMounted(getEmailList)
</script>

<style scoped>
.inbox-container { padding: 24px; background-color: #fff; border-radius: 8px; min-height: calc(100vh - 40px); }
.inbox-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header-left { display: flex; align-items: center; gap: 8px; } /* 修改：调整间距 */

/* 修改点：主标题图标样式 */
.header-icon {
  font-size: 26px; /* 侧边栏图标的大小比例 */
  color: #303133;
  margin-right: 4px;
}

/* 修改点：增大标题大小 */
.inbox-title {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.total-tag { margin-left: 8px; }

.star-icon { font-size: 18px; cursor: pointer; color: #dcdfe6; transition: all 0.3s; }
.star-icon:hover { transform: scale(1.2); color: #f7ba2a; }
.star-icon.is-starred { color: #f7ba2a; }
.detail-header { display: flex; align-items: center; gap: 10px; }
.detail-star { font-size: 20px; }

.sender-cell { display: flex; align-items: center; gap: 4px; }
.contact-name { color: #409EFF; font-weight: bold; }
.decoded-name { color: #606266; }

.unread-text { font-weight: bold; color: #2563eb; }
.subject-cell { display: flex; align-items: center; gap: 8px; }
.attachment-icon { color: #94a3b8; font-size: 16px; }

/* 重点优化：详情表格布局 */
.detail-table {
  table-layout: fixed !important;
  width: 100% !important;
}

:deep(.el-descriptions__cell) {
  word-break: break-all !important; /* 强制单词换行 */
  word-wrap: break-word !important;
}

.detail-sender {
  display: flex;
  align-items: center;
  flex-wrap: wrap; /* 允许发件人信息换行 */
  gap: 8px;
}

.time-text {
  word-break: break-all;
  line-height: 1.4;
}

.email-tag { margin-left: 4px; }

.attachment-container { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 8px; }
.attachment-box { width: 120px; text-align: center; border: 1px solid #f1f5f9; padding: 8px; border-radius: 6px; background: #f8fafc; transition: all 0.3s; }
.attachment-box:hover { border-color: #3b82f6; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }
.attachment-preview { width: 100px; height: 80px; border-radius: 4px; display: block; margin: 0 auto 8px; border: 1px solid #e2e8f0; }
.file-icon-box { height: 80px; display: flex; flex-direction: column; justify-content: center; align-items: center; color: #64748b; }
.file-name { font-size: 12px; margin-top: 6px; width: 100px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #475569; }

.pagination-wrapper { margin-top: 25px; display: flex; justify-content: flex-end; }

.email-content-display {
  background-color: #ffffff;
  padding: 20px;
  border-radius: 4px;
  line-height: 1.7 !important;
  color: #1e293b;
  min-height: 350px;
  border: 1px solid #e2e8f0;
  white-space: pre-wrap !important;
  word-wrap: break-word !important;
  word-break: break-all !important;
  overflow-x: hidden;
}

.email-content-display :deep(*) {
  max-width: 100% !important;
  white-space: pre-wrap !important;
  word-break: break-all !important;
}

.current-reply-content {
  margin-bottom: 0;
  padding-bottom: 5px;
}

.history-quote-container {
  margin-top: 10px;
  border-top: 1px dashed #d1d5db;
}
.history-toggle-bar {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: #f3f4f6;
  border-radius: 20px;
  color: #6b7280;
  font-size: 12px;
  cursor: pointer;
  margin-top: 10px;
  border: 1px solid #e5e7eb;
}
.history-toggle-bar:hover { background: #e5e7eb; color: #2563eb; }
.history-quote-body {
  margin-top: 10px;
  padding: 15px;
  background: #f9fafb !important;
  border-radius: 6px;
  border-left: 4px solid #cbd5e1;
  font-size: 13px;
  color: #4b5563;
}
.icon-rotate { transform: rotate(180deg); transition: transform 0.3s; }

:deep(blockquote) {
  margin: 10px 0;
  padding-left: 15px;
  border-left: 4px solid #e2e8f0;
  color: #64748b;
}

:deep(.unread-row) { background-color: #f0f7ff !important; }
:deep(.el-table__row) { cursor: pointer; }
</style>