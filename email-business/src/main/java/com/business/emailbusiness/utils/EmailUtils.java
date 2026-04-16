package com.business.emailbusiness.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeUtility;
import java.io.File;
import java.io.UnsupportedEncodingException;

/**
 * 邮件发送工具类 - 修正编码异常版
 */
@Slf4j
@Component
public class EmailUtils {

    private final JavaMailSender javaMailSender;

    public EmailUtils(JavaMailSender javaMailSender) {
        this.javaMailSender = javaMailSender;
    }

    public void sendTextEmail(String from, String to, String subject, String content) throws MessagingException {
        sendEmail(from, to, subject, content, false, null);
    }

    public void sendHtmlEmail(String from, String to, String subject, String content) throws MessagingException {
        sendEmail(from, to, subject, content, true, null);
    }

    public void sendEmailWithAttachment(String from, String to, String subject, String content, String attachmentPaths) throws MessagingException {
        sendEmail(from, to, subject, content, true, attachmentPaths);
    }

    private void sendEmail(String from, String to, String subject, String content, boolean isHtml, String attachmentPaths) throws MessagingException {
        log.info("正在发送邮件: To={}, Subject={}", to, subject);

        MimeMessage message = javaMailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(from);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(content, isHtml);

        if (StringUtils.hasText(attachmentPaths)) {
            String[] paths = attachmentPaths.split(",");
            for (String path : paths) {
                File file = new File(path.trim());
                if (file.exists()) {
                    try {
                        // 修复：处理附件名编码异常
                        String encodedName = MimeUtility.encodeWord(file.getName());
                        helper.addAttachment(encodedName, new FileSystemResource(file));
                    } catch (UnsupportedEncodingException e) {
                        log.error("附件名编码失败: {}", file.getName());
                        helper.addAttachment(file.getName(), new FileSystemResource(file));
                    }
                }
            }
        }

        javaMailSender.send(message);
        log.info("邮件发送成功");
    }
}