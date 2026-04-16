package com.business.emailbusiness.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.entity.User;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface EmailRecordService extends IService<EmailRecord> {

    /**
     * 发送单条邮件
     * 注意：emailRecord 对象中现在应包含 opportunityId 字段以实现物理关联
     */
    boolean sendEmailWithAttachments(EmailRecord emailRecord, MultipartFile[] files, User currentUser);

    /**
     * 批量发送邮件
     */
    void sendBatchEmail(List<String> recipients, String subject, String content, MultipartFile[] files, User currentUser);

    boolean moveToTrash(Long id, String senderEmail);
    boolean restoreFromTrash(Long id);
    boolean deletePermanently(Long id, String senderEmail);
    Page<EmailRecord> findPage(int pageNum, int pageSize, String keyword, String type, String senderEmail);
    List<EmailRecord> getBySender(String sender);
}