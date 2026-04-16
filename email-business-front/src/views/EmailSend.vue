<template>
  <div class="email-send-container">
    <el-row justify="center">
      <el-col :xl="22" :lg="23" :md="24">
        <el-card class="email-main-card" shadow="never">
          <div class="main-header">
            <div class="header-left">
              <div class="title-with-icon">
                <div class="icon-box">
                  <el-icon class="extra-big-icon"><Promotion /></el-icon>
                </div>
                <h2 class="extra-big-title">撰写新邮件</h2>
              </div>
              <div class="header-status">
                <span class="status-dot"></span>
                <span class="status-label">发件账号:</span>
                <span class="current-user">{{ currentUserEmail }}</span>
              </div>
            </div>
            <div class="header-right">
              <el-button @click="resetForm" :icon="RefreshRight" size="large" plain class="reset-btn">重置草稿</el-button>
            </div>
          </div>

          <div class="form-wrapper">
            <el-form
                :model="emailForm"
                :rules="emailRules"
                ref="emailFormRef"
                label-position="top"
                class="modern-form"
            >
              <div class="form-section">
                <el-row :gutter="40">
                  <el-col :sm="12">
                    <el-form-item label="收件人地址" prop="recipient">
                      <el-input v-model="emailForm.recipient" placeholder="receiver@example.com">
                        <template #prefix><el-icon><Message /></el-icon></template>
                      </el-input>
                    </el-form-item>
                  </el-col>
                  <el-col :sm="12">
                    <el-form-item label="邮件主题" prop="subject">
                      <el-input v-model="emailForm.subject" placeholder="填写邮件标题">
                        <template #prefix><el-icon><EditPen /></el-icon></template>
                      </el-input>
                    </el-form-item>
                  </el-col>
                </el-row>
              </div>

              <div class="tool-action-bar">
                <div class="tool-item">
                  <span class="tool-label">正文类型</span>
                  <el-segmented
                      v-model="emailForm.contentType"
                      :options="['TEXT', 'HTML']"
                      class="custom-segmented"
                  />
                </div>
                <div class="tool-v-divider"></div>
                <div class="tool-item flex-grow">
                  <span class="tool-label">附件管理</span>
                  <el-upload
                      v-model:file-list="fileList"
                      action="#"
                      multiple
                      :auto-upload="false"
                      class="aligned-upload"
                  >
                    <el-button class="attachment-btn" :icon="Link">添加附件</el-button>
                    <template #tip>
                      <span class="upload-hint">支持多选，最大 10MB</span>
                    </template>
                  </el-upload>
                </div>
              </div>

              <el-form-item prop="content" class="editor-item">
                <el-input
                    v-model="emailForm.content"
                    type="textarea"
                    placeholder="请在此输入邮件详细内容..."
                    resize="none"
                    class="main-editor-scrollable"
                ></el-input>
              </el-form-item>

              <div class="form-footer">
                <el-button size="large" link @click="$router.push('/email/list')" :icon="Memo">
                  查看发送历史
                </el-button>
                <div class="footer-right">
                  <el-button
                      type="primary"
                      size="large"
                      @click="handleSend"
                      class="send-btn-large"
                      :loading="sending"
                  >
                    立即投递邮件
                    <el-icon class="el-icon--right"><Promotion /></el-icon>
                  </el-button>
                </div>
              </div>
            </el-form>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Message, EditPen, Promotion, RefreshRight, Memo, Link } from '@element-plus/icons-vue'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()
const emailFormRef = ref(null)
const fileList = ref([])
const sending = ref(false)

const currentUserEmail = ref('2750168922@qq.com')

const emailForm = ref({
  recipient: '',
  subject: '',
  content: '',
  contentType: 'TEXT',
  bizName: '',
  opportunityId: null
})

const emailRules = {
  recipient: [{ required: true, message: '请输入收件人地址', trigger: 'blur' }],
  subject: [{ required: true, message: '请输入邮件主题', trigger: 'blur' }],
  content: [{ required: true, message: '邮件内容不能为空', trigger: 'blur' }]
}

const cleanLegacyTag = (text) => {
  if (!text) return '';
  const legacyRegex = /[\r\n]*[-]*\s*\(关联商机:[\s\S]*?#oppId:.*?\)/g;
  return text.replace(legacyRegex, '').trim();
}

onMounted(() => {
  // ⭐ 修正1：根据你说的 URL 参数名是 opportunityId 进行匹配
  if (route.query.opportunityId) {
    emailForm.value.opportunityId = route.query.opportunityId;
    console.log("检测到商机ID:", emailForm.value.opportunityId);
  }

  if (route.query.to) emailForm.value.recipient = route.query.to;
  if (route.query.bizName) {
    emailForm.value.bizName = route.query.bizName;
    if (!route.query.subject) {
      emailForm.value.subject = `关于【${route.query.bizName}】的跟进邮件`;
    }
  }
  if (route.query.subject) emailForm.value.subject = route.query.subject;
  if (route.query.body) {
    let body = route.query.body;
    if (body.includes('<div')) emailForm.value.contentType = 'HTML';
    emailForm.value.content = cleanLegacyTag(body);
  }
})

const handleSend = () => {
  emailFormRef.value.validate(async (valid) => {
    if (!valid) return;
    sending.value = true;

    const formData = new FormData();
    formData.append('to', emailForm.value.recipient);
    formData.append('subject', emailForm.value.subject);
    formData.append('content', emailForm.value.content);
    formData.append('contentType', emailForm.value.contentType);

    // ⭐ 修正2：确保双重检查，防止 ID 丢失
    const finalId = emailForm.value.opportunityId || route.query.opportunityId;
    if (finalId) {
      formData.append('opportunityId', finalId);
    }

    if (fileList.value.length > 0) {
      fileList.value.forEach(file => { if (file.raw) formData.append('files', file.raw); });
    }

    try {
      const res = await proxy.$request.post('/api/email/send', formData);
      if (res.code === 200 || res.code === '200') {
        ElMessage.success('邮件投递成功！');

        // ⭐ 修正3：解决跳转空白页问题 —— 移除 router.push，改为留在原地并重置正文
        // 这样用户可以继续留在写信页面，且不会因为路由跳转导致状态丢失
        emailForm.value.content = ''; // 清空正文
        fileList.value = []; // 清空附件

      } else {
        ElMessage.error(res.msg || '发送失败');
      }
    } catch (err) {
      console.error("发送异常:", err);
      ElMessage.error('服务异常，请检查网络或登录状态');
    } finally {
      sending.value = false;
    }
  })
}

const resetForm = () => {
  if (emailFormRef.value) {
    emailFormRef.value.resetFields();
    fileList.value = [];
    if (route.query.bizName) {
      emailForm.value.subject = `关于【${route.query.bizName}】的跟进邮件`;
    }
  }
}
</script>

<style scoped>
/* 样式部分保持不变 */
.email-send-container { padding: 40px 0; background-color: #f8fafc; min-height: 100vh; }
.email-main-card { border: 1px solid #e2e8f0; border-radius: 16px; background: #ffffff; }
.title-with-icon { display: flex; align-items: center; gap: 20px; }
.icon-box { background: rgba(37, 99, 235, 0.1); padding: 12px; border-radius: 12px; display: flex; align-items: center; justify-content: center; }
.extra-big-icon { font-size: 42px; color: #2563eb; }
.extra-big-title { font-size: 36px; font-weight: 900; color: #1e293b; margin: 0; letter-spacing: -1.5px; }
.main-header { padding: 50px 60px; display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #f1f5f9; }
.header-status { display: flex; align-items: center; margin-top: 15px; font-size: 15px; }
.status-dot { width: 10px; height: 10px; background: #10b981; border-radius: 50%; margin-right: 10px; }
.status-label { color: #64748b; margin-right: 8px; }
.current-user { font-weight: 600; color: #334155; background: #f1f5f9; padding: 5px 14px; border-radius: 6px; }
.form-wrapper { padding: 40px 60px; }
.tool-action-bar { display: flex; align-items: center; background-color: #f9fafb; padding: 18px 30px; border-radius: 10px; margin-bottom: 35px; gap: 40px; border: 1px solid #f1f5f9; }
.tool-item { display: flex; align-items: center; gap: 15px; }
.flex-grow { flex: 1; }
.tool-label { font-size: 14px; font-weight: 800; color: #475569; white-space: nowrap; }
.tool-v-divider { width: 1px; height: 30px; background: #e2e8f0; }
.attachment-btn { height: 44px; border-color: #d1d5db; color: #374151; font-weight: 700; }
.upload-hint { font-size: 13px; color: #94a3b8; margin-left: 15px; }
:deep(.el-form-item__label) { font-weight: 800; color: #334155; padding-bottom: 12px !important; font-size: 15px; }
:deep(.el-input__wrapper) { padding: 12px 18px; box-shadow: none !important; border: 1px solid #e2e8f0; border-radius: 8px; }
.main-editor-scrollable :deep(.el-textarea__inner) { height: 550px !important; padding: 30px; font-size: 17px; line-height: 1.8; border: 1px solid #e2e8f0; border-radius: 8px; overflow-y: auto; background-color: #fff; transition: all 0.3s ease; }
.main-editor-scrollable :deep(.el-textarea__inner:focus) { border-color: #2563eb; box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1); }
.form-footer { margin-top: 40px; padding-top: 35px; border-top: 1px solid #f1f5f9; display: flex; justify-content: space-between; align-items: center; }
.send-btn-large { padding: 0 70px; height: 64px; font-size: 18px; font-weight: 800; background: #2563eb; border-radius: 10px; box-shadow: 0 10px 20px rgba(37, 99, 235, 0.15); }
.reset-btn { font-weight: 600; }
:deep(.el-upload-list) { border: none !important; margin: 0 !important; }
</style>