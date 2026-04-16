<template>
  <div class="email-list-container">
    <div class="page-header-wrapper">
      <div class="header-left">
        <el-icon class="header-icon"><FolderOpened /></el-icon>
        <div class="title-group">
          <h2 class="header-title">邮件发送记录</h2>
          <span class="header-subtitle">查看通过本系统发送的所有邮件记录</span>
        </div>
      </div>
      <el-button :icon="Refresh" @click="initData" plain>重置页面</el-button>
    </div>

    <el-card class="filter-card" shadow="never">
      <el-form :model="searchForm" inline @submit.prevent="handleSearch" class="search-form">
        <el-form-item label="查询维度">
          <el-select v-model="searchForm.type" style="width: 120px">
            <el-option label="发件人" value="sender" />
            <el-option label="收件人" value="recipient" />
          </el-select>
        </el-form-item>
        <el-form-item label="邮箱地址">
          <el-input
              v-model="searchForm.value"
              placeholder="请输入关键词..."
              clearable
              style="width: 320px"
              @keyup.enter="handleSearch"
          >
            <template #prefix><el-icon><Message /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">立即查询</el-button>
        </el-form-item>
      </el-form>
      <div class="search-tip">
        <el-icon style="vertical-align: middle; margin-right: 4px;"><InfoFilled /></el-icon>
        注：此处执行的是永久删除，删除后无法找回。
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <el-table
          v-loading="loading"
          :data="emailList"
          stripe
          style="width: 100%"
          :header-cell-style="{ background: '#f8fafc', color: '#475569', fontWeight: '600' }"
      >
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="sender" label="发件人" min-width="180" show-overflow-tooltip />
        <el-table-column prop="recipient" label="收件人" min-width="180" show-overflow-tooltip />
        <el-table-column prop="subject" label="主题" min-width="220" show-overflow-tooltip />
        <el-table-column label="发送时间" width="180">
          <template #default="{ row }">
            <span class="time-text">{{ formatTime(row.sendTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" effect="light">
              {{ row.status === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewDetail(row)">详情</el-button>
            <el-popconfirm
                title="确定要永久删除此发送记录吗？"
                confirm-button-text="确定"
                cancel-button-text="取消"
                confirm-button-type="danger"
                @confirm="handleRealDelete(row.id)"
            >
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
            v-model:current-page="pageConf.pageNum"
            v-model:page-size="pageConf.pageSize"
            :total="pageConf.total"
            layout="total, prev, pager, next"
            @current-change="handleSearch"
        />
      </div>

      <template #empty>
        <el-empty description="未查询到相关记录" :image-size="100" />
      </template>
    </el-card>

    <el-dialog v-model="detailVisible" title="邮件详情" width="50%">
      <div v-if="currentRecord" class="email-detail-content">
        <p><strong>主题：</strong> {{ currentRecord.subject }}</p>
        <p><strong>收件人：</strong> {{ currentRecord.recipient }}</p>
        <p><strong>内容：</strong></p>
        <div class="content-box" v-html="currentRecord.content"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Search, Message, Refresh, InfoFilled,
  FolderOpened // 修改点：引入对应的图标
} from '@element-plus/icons-vue'

const { proxy } = getCurrentInstance()

const searchForm = reactive({
  type: 'sender',
  value: ''
})

const pageConf = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const emailList = ref([])
const loading = ref(false)
const currentRecord = ref(null)
const detailVisible = ref(false)

const formatTime = (time) => time ? new Date(time).toLocaleString() : '-'

const handleSearch = async () => {
  loading.value = true
  try {
    const res = await proxy.$request.get('/api/email/list', {
      params: {
        pageNum: pageConf.pageNum,
        pageSize: pageConf.pageSize,
        keyword: searchForm.value,
        type: searchForm.type
      }
    })
    if (res.code === 200 || res.code === '200') {
      emailList.value = res.data.records
      pageConf.total = res.data.total
    } else {
      ElMessage.error(res.msg || '数据加载失败')
    }
  } catch (error) {
    console.error('Search error:', error)
    ElMessage.error('无法连接到服务器')
  } finally {
    loading.value = false
  }
}

const handleRealDelete = async (id) => {
  try {
    const res = await proxy.$request.delete(`/api/email/real/${id}`)
    if (res.code === 200 || res.code === '200') {
      ElMessage.success('记录已永久删除')
      handleSearch()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (error) {
    ElMessage.error('系统异常')
  }
}

const initData = () => {
  const userEmail = localStorage.getItem('userEmail')
  searchForm.value = userEmail || ''
  handleSearch()
}

const viewDetail = (row) => {
  currentRecord.value = row
  detailVisible.value = true
}

onMounted(initData)
</script>

<style scoped>
.email-list-container {
  padding: 24px 32px;
  background-color: #f8fafc;
  min-height: calc(100vh - 40px);
}

.page-header-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 18px 24px;
  border-radius: 12px;
  box-shadow: 0 1px 3px 0 rgba(0, 0, 0, 0.05);
  margin-bottom: 24px;
}

/* 修改点：Header 布局控制 */
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 修改点：图标样式 */
.header-icon {
  font-size: 26px;
  color: #303133;
}

.title-group {
  display: flex;
  flex-direction: column;
}

/* 修改点：标题大小放大 */
.header-title {
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
  margin: 0;
  line-height: 1.2;
}

.header-subtitle { color: #64748b; font-size: 14px; margin-top: 4px; }

.filter-card { border-radius: 12px; border: none; margin-bottom: 24px; }
.search-tip { margin-top: 12px; font-size: 13px; color: #94a3b8; padding: 8px 12px; background-color: #fcfcfc; border-radius: 6px; border-left: 4px solid #fecaca; }

.table-card { border-radius: 12px; border: none; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1); }
.pagination-wrapper { margin-top: 24px; display: flex; justify-content: flex-end; }
.time-text { color: #475569; }

/* 详情框样式 */
.content-box {
  margin-top: 10px;
  padding: 15px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 4px;
  min-height: 100px;
  white-space: pre-wrap;
}

:deep(.el-table__row) { height: 54px; }
</style>