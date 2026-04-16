<template>
  <div class="email-list-container">
    <div class="page-header-wrapper">
      <div class="header-left">
        <el-icon class="header-icon"><Delete /></el-icon>
        <div class="title-group">
          <h2 class="header-title">垃圾箱</h2>
          <span class="header-subtitle">管理已删除的邮件，您可以选择还原或永久清除</span>
        </div>
      </div>
      <el-button :icon="Refresh" @click="getTrashList">刷新列表</el-button>
    </div>

    <el-card class="table-card" shadow="never">
      <el-table
          v-loading="loading"
          :data="trashList"
          stripe
          border
          style="width: 100%"
          :header-cell-style="{ background: '#f8fafc', color: '#475569', fontWeight: '600' }"
      >
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="sender" label="发件人" min-width="180" show-overflow-tooltip />
        <el-table-column prop="recipient" label="收件人" min-width="180" show-overflow-tooltip />
        <el-table-column prop="subject" label="主题" min-width="220" show-overflow-tooltip />
        <el-table-column label="删除时间" width="180">
          <template #default="{ row }">
            <span class="time-text">{{ formatTime(row.sendTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewDetail(row)">详情</el-button>

            <el-button link type="success" @click="handleRestore(row.id)">还原</el-button>

            <el-popconfirm
                title="确定要永久删除此邮件吗？此操作不可恢复！"
                confirm-button-text="确定"
                cancel-button-text="取消"
                confirm-button-type="danger"
                @confirm="handleRealDelete(row.id)"
            >
              <template #reference>
                <el-button link type="danger">彻底删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
            v-model:current-page="pageConf.pageNum"
            v-model:page-size="pageConf.pageSize"
            :total="pageConf.total"
            layout="total, prev, pager, next"
            @current-change="getTrashList"
        />
      </div>

      <template #empty>
        <el-empty description="垃圾箱空空如也" />
      </template>
    </el-card>

    <el-drawer title="邮件详情" v-model="drawerVisible" size="550px" destroy-on-close>
      <div class="detail-wrapper" v-if="currentRecord">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="发件人">{{ currentRecord.sender }}</el-descriptions-item>
          <el-descriptions-item label="收件人">{{ currentRecord.recipient }}</el-descriptions-item>
          <el-descriptions-item label="主题">{{ currentRecord.subject }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ formatTime(currentRecord.sendTime) }}</el-descriptions-item>
        </el-descriptions>
        <div class="content-box">
          <p class="content-title">内容预览：</p>
          <div class="html-content" v-html="currentRecord.content || '无内容'"></div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Refresh,
  Delete // 修改点：引入 Delete 图标
} from '@element-plus/icons-vue'

const { proxy } = getCurrentInstance()

const trashList = ref([])
const loading = ref(false)
const drawerVisible = ref(false)
const currentRecord = ref(null)

const pageConf = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const formatTime = (time) => time ? new Date(time).toLocaleString() : '-'

const getTrashList = async () => {
  loading.value = true
  try {
    const res = await proxy.$request.get('/api/email/trash/list', {
      params: {
        pageNum: pageConf.pageNum,
        pageSize: pageConf.pageSize
      }
    })
    if (res.code == 200 || res.code == '200') {
      trashList.value = res.data.records || []
      pageConf.total = res.data.total || 0
    }
  } catch (error) {
    console.error('获取垃圾箱列表失败:', error)
    ElMessage.error('无法获取垃圾箱数据')
  } finally {
    loading.value = false
  }
}

const handleRestore = async (id) => {
  try {
    const res = await proxy.$request.put(`/api/email/restore/${id}`)
    if (res.code == 200 || res.code == '200') {
      ElMessage.success(res.msg || '邮件已成功还原到原文件夹')
      getTrashList()
    } else {
      ElMessage.error(res.msg || '还原失败')
    }
  } catch (error) {
    console.error('还原请求异常:', error)
    ElMessage.error('通讯失败')
  }
}

const handleRealDelete = async (id) => {
  try {
    const res = await proxy.$request.delete(`/api/email/real/${id}`)
    if (res.code == 200 || res.code == '200') {
      ElMessage.success('邮件已永久删除')
      getTrashList()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (error) {
    console.error('删除请求异常:', error)
  }
}

const viewDetail = async (row) => {
  try {
    const res = await proxy.$request.get(`/api/email/${row.id}`)
    if (res.code == 200 || res.code == '200') {
      currentRecord.value = res.data
      drawerVisible.value = true
    } else {
      ElMessage.error(res.msg || '获取详情失败')
    }
  } catch (e) {
    console.error('详情请求异常:', e)
  }
}

onMounted(getTrashList)
</script>

<style scoped>
.email-list-container { padding: 24px; background-color: #f8fafc; min-height: calc(100vh - 40px); }

/* 修改点：Header 整体样式优化 */
.page-header-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  background: #fff;
  padding: 18px 24px;
  border-radius: 12px;
  box-shadow: 0 1px 3px 0 rgba(0, 0, 0, 0.05);
}

/* 修改点：左侧容器布局 */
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

/* 修改点：主标题放大 */
.header-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #1e293b;
  line-height: 1.2;
}

.header-subtitle { color: #64748b; font-size: 14px; margin-top: 4px; }

.table-card { border-radius: 12px; border: none; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1); }
.pagination-container { margin-top: 24px; display: flex; justify-content: flex-end; }
.content-box { margin-top: 20px; padding: 15px; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 4px; }
.content-title { font-weight: bold; color: #475569; margin-bottom: 10px; }
.html-content { line-height: 1.6; color: #334155; word-break: break-all; min-height: 200px; }
.html-content :deep(img) { max-width: 100%; height: auto; }
</style>