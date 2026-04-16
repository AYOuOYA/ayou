package com.business.emailbusiness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.mapper.EmailRecordMapper;
import com.business.emailbusiness.service.EmailRecordService;
import com.business.emailbusiness.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.mail.internet.MimeMessage;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class EmailRecordServiceImpl extends ServiceImpl<EmailRecordMapper, EmailRecord> implements EmailRecordService {

    @Autowired
    private UserService userService;

    /**
     * ⭐ 新增：统一的邮箱清洗工具方法
     * 处理格式如： "王也 <18238262057@163.com>" -> "18238262057@163.com"
     */
    private String extractCleanEmail(String rawEmail) {
        if (!StringUtils.hasText(rawEmail)) return "";
        String trimmed = rawEmail.trim();
        // 使用正则提取尖括号内的内容
        Pattern pattern = Pattern.compile("<([^>]+)>");
        Matcher matcher = pattern.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return trimmed;
    }

    @Override
    public boolean sendEmailWithAttachments(EmailRecord record, MultipartFile[] files, User currentUser) {
        return performSend(record, files, currentUser);
    }

    @Async
    @Override
    public void sendBatchEmail(List<String> recipients, String subject, String content, MultipartFile[] files, User currentUser) {
        for (String email : recipients) {
            try {
                EmailRecord record = new EmailRecord();
                // 批量发送时也进行清洗
                record.setRecipient(extractCleanEmail(email));
                record.setSubject(subject);
                record.setContent(content);
                record.setContentType("HTML");
                performSend(record, files, currentUser);
                Thread.sleep(1000);
            } catch (Exception e) {
                log.error("批量发送失败: {}", email);
            }
        }
    }

    private boolean performSend(EmailRecord record, MultipartFile[] files, User currentUser) {
        // --- 核心修复：进入发送逻辑前先清洗收件人 ---
        String cleanRecipient = extractCleanEmail(record.getRecipient());
        record.setRecipient(cleanRecipient);

        String authCode = currentUser.getEmailPassword();
        if (!StringUtils.hasText(authCode)) {
            User dbUser = userService.getById(currentUser.getId());
            authCode = dbUser != null ? dbUser.getEmailPassword() : null;
        }

        if (!StringUtils.hasText(authCode)) {
            record.setStatus("FAIL");
            record.setErrorMsg("未配置授权码");
            this.save(record);
            return false;
        }

        record.setSendTime(new Date());
        record.setDeletedStatus(0);
        record.setSender(currentUser.getEmail());

        try {
            JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
            mailSender.setHost("smtp.qq.com");
            mailSender.setPort(465);
            mailSender.setUsername(currentUser.getEmail());
            mailSender.setPassword(authCode);
            mailSender.setDefaultEncoding("UTF-8");

            Properties props = mailSender.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.socketFactory.port", "465"); // 显式指定端口防止某些环境切换失败

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(currentUser.getEmail());
            // 这里使用的是已经清洗过的 cleanRecipient
            helper.setTo(record.getRecipient());
            helper.setSubject(record.getSubject());

            // 发送纯净正文
            helper.setText(record.getContent(), "HTML".equalsIgnoreCase(record.getContentType()));

            if (files != null) {
                for (MultipartFile file : files) {
                    if (file != null && !file.isEmpty()) {
                        helper.addAttachment(file.getOriginalFilename(), file);
                    }
                }
            }

            mailSender.send(message);

            if (message.getMessageID() != null) {
                record.setMessageId(message.getMessageID().replace("<", "").replace(">", ""));
            }

            record.setStatus("SUCCESS");
            return this.saveOrUpdate(record); // 使用 saveOrUpdate 防止重复 ID 冲突

        } catch (Exception e) {
            log.error("发送失败: ", e);
            record.setStatus("FAIL");
            record.setErrorMsg(e.getMessage());
            this.save(record);
            return false;
        }
    }

    @Override
    public boolean moveToTrash(Long id, String senderEmail) {
        return this.lambdaUpdate().set(EmailRecord::getDeletedStatus, 1).eq(EmailRecord::getId, id).eq(EmailRecord::getSender, senderEmail).update();
    }

    @Override
    public boolean restoreFromTrash(Long id) {
        return this.lambdaUpdate().set(EmailRecord::getDeletedStatus, 0).eq(EmailRecord::getId, id).update();
    }

    @Override
    public boolean deletePermanently(Long id, String senderEmail) {
        return this.remove(new LambdaQueryWrapper<EmailRecord>().eq(EmailRecord::getId, id).eq(EmailRecord::getSender, senderEmail));
    }

    @Override
    public Page<EmailRecord> findPage(int pageNum, int pageSize, String keyword, String type, String senderEmail) {
        Page<EmailRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<EmailRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EmailRecord::getSender, senderEmail).eq(EmailRecord::getDeletedStatus, 0);
        if (StringUtils.hasText(keyword)) {
            if ("recipient".equals(type)) wrapper.like(EmailRecord::getRecipient, keyword);
            else wrapper.like(EmailRecord::getSubject, keyword);
        }
        wrapper.orderByDesc(EmailRecord::getSendTime);
        return this.page(page, wrapper);
    }

    @Override
    public List<EmailRecord> getBySender(String sender) {
        return this.lambdaQuery().eq(EmailRecord::getSender, sender).eq(EmailRecord::getDeletedStatus, 0).orderByDesc(EmailRecord::getSendTime).list();
    }
}