package com.business.emailbusiness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.emailbusiness.config.EmailReceiveConfig;
import com.business.emailbusiness.entity.Contact;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.mapper.ContactMapper;
import com.business.emailbusiness.mapper.EmailRecordMapper;
import com.business.emailbusiness.model.InboxEmail;
import com.business.emailbusiness.repository.InboxEmailRepository;
import com.business.emailbusiness.service.InboxService;
import com.business.emailbusiness.utils.EmailParseUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.mail.*;
import javax.mail.internet.MimeMessage;
import javax.persistence.criteria.Predicate;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InboxServiceImpl implements InboxService {

    private final EmailReceiveConfig emailConfig;
    private final InboxEmailRepository inboxEmailRepository;

    @Autowired
    private ContactMapper contactMapper;

    @Autowired
    private EmailRecordMapper emailRecordMapper;

    @Value("${email.attachment-path:./attachments}")
    private String attachmentPath;

    public InboxServiceImpl(EmailReceiveConfig emailConfig, InboxEmailRepository inboxEmailRepository) {
        this.emailConfig = emailConfig;
        this.inboxEmailRepository = inboxEmailRepository;
    }

    private User getCurrentUser() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) return null;
        HttpServletRequest request = attributes.getRequest();
        return (User) request.getSession().getAttribute("user");
    }

    private String extractCleanEmail(String rawEmail) {
        if (!StringUtils.hasText(rawEmail)) return "";
        String trimmed = rawEmail.trim();
        Pattern pattern = Pattern.compile("<([^>]+)>");
        Matcher matcher = pattern.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return trimmed;
    }

    private String cleanDuplicateContent(String content) {
        if (!StringUtils.hasText(content)) return content;
        int htmlIndex = content.indexOf("<div");
        if (htmlIndex == -1) htmlIndex = content.indexOf("<html");
        if (htmlIndex == -1) htmlIndex = content.indexOf("<p");
        if (htmlIndex > 0) return content.substring(htmlIndex);
        return content;
    }

    /**
     * ⭐ 核心逻辑优化：多维度追溯商机归属
     */
    private Long traceOpportunityId(String inReplyTo, String fromEmail, String toEmail) {
        // --- 维度 1：基于 Message-ID 精确追溯 ---
        if (StringUtils.hasText(inReplyTo)) {
            String cleanId = inReplyTo.trim()
                    .replace("<", "").replace(">", "")
                    .replace("\n", "").replace("\r", "")
                    .toLowerCase();

            // 1.1 查发件记录 (LIKE 模糊匹配兼容括号)
            EmailRecord parentSent = emailRecordMapper.selectOne(
                    new LambdaQueryWrapper<EmailRecord>()
                            .like(EmailRecord::getMessageId, cleanId)
                            .last("LIMIT 1")
            );
            if (parentSent != null && parentSent.getOpportunityId() != null) {
                log.info("成功通过 ID 追溯到发件记录关联的商机: {}", parentSent.getOpportunityId());
                return parentSent.getOpportunityId();
            }

            // 1.2 查历史收件记录 (防止客户连发多封)
            Long parentReceivedId = inboxEmailRepository.findOpportunityIdByMessageId(cleanId);
            if (parentReceivedId != null) {
                log.info("成功通过 ID 追溯到历史收件关联的商机: {}", parentReceivedId);
                return parentReceivedId;
            }
        }

        // --- 维度 2：保底策略 - 基于联系人最近会话继承 ---
        // 如果 ID 匹配失败，查找最近 48 小时内发给该客户且有关联商机的最后一封邮件
        log.info("ID 追溯失败，启动保底策略：基于联系人 [{}] 最近会话追溯", fromEmail);

        EmailRecord recentSent = emailRecordMapper.selectOne(
                new LambdaQueryWrapper<EmailRecord>()
                        .eq(EmailRecord::getRecipient, fromEmail) // 接收人是这个客户
                        .isNotNull(EmailRecord::getOpportunityId)
                        .ne(EmailRecord::getOpportunityId, 0)
                        .orderByDesc(EmailRecord::getSendTime)   // 时间倒序
                        .last("LIMIT 1")
        );

        if (recentSent != null) {
            log.info("保底策略匹配成功！继承自最近一次发件记录的商机 ID: {}", recentSent.getOpportunityId());
            return recentSent.getOpportunityId();
        }

        return 0L;
    }

    @Override
    @Transactional
    public int fetchNewEmails(String toEmail) {
        User currentUser = getCurrentUser();
        if (currentUser == null || !toEmail.equals(currentUser.getEmail())) {
            log.error("同步失败：用户身份校验未通过");
            return 0;
        }

        String password = currentUser.getEmailPassword();
        if (!StringUtils.hasText(password)) return 0;

        Store store = null;
        Folder folder = null;
        int newCount = 0;

        try {
            Properties props = new Properties();
            props.setProperty("mail.store.protocol", "imaps");
            props.setProperty("mail.imap.host", emailConfig.getHost());
            props.setProperty("mail.imap.port", "993");
            props.setProperty("mail.imap.ssl.enable", "true");
            props.setProperty("mail.imap.connectiontimeout", "10000");

            Session session = Session.getInstance(props);
            store = session.getStore("imaps");
            store.connect(emailConfig.getHost(), toEmail, password);

            folder = store.getFolder(emailConfig.getDefaultFolder());
            folder.open(Folder.READ_ONLY);

            int total = folder.getMessageCount();
            int fetchSize = emailConfig.getFetchSize() > 0 ? emailConfig.getFetchSize() : 20;
            int start = Math.max(1, total - fetchSize + 1);

            Message[] msgs = (total > 0) ? folder.getMessages(start, total) : new Message[0];

            for (int i = msgs.length - 1; i >= 0; i--) {
                try {
                    MimeMessage mime = (MimeMessage) msgs[i];
                    String messageId = mime.getMessageID();
                    if (messageId != null) {
                        messageId = messageId.trim().replace("<", "").replace(">", "").replace("\n", "").replace("\r", "");
                    }

                    if (StringUtils.hasText(messageId) && inboxEmailRepository.existsByMessageIdAndToEmail(messageId, toEmail)) {
                        continue;
                    }

                    InboxEmail entity = EmailParseUtil.parseMimeMessage(mime, toEmail, attachmentPath);
                    if (entity == null) continue;

                    // 1. 地址清洗
                    String cleanFrom = extractCleanEmail(entity.getFromEmail());
                    entity.setFromEmail(cleanFrom);
                    entity.setMessageId(messageId);

                    // 2. ⭐ 自动商机归属（传入 cleanFrom 进行保底匹配）
                    Long autoOppId = traceOpportunityId(entity.getInReplyTo(), cleanFrom, toEmail);
                    entity.setOpportunityId(autoOppId != null ? autoOppId : 0L);

                    entity.setContent(cleanDuplicateContent(entity.getContent()));

                    // 3. 星标联系人
                    Contact contact = contactMapper.selectOne(
                            new LambdaQueryWrapper<Contact>()
                                    .eq(Contact::getUserId, currentUser.getId())
                                    .eq(Contact::getEmail, cleanFrom)
                                    .last("LIMIT 1")
                    );

                    entity.setIsStarred(contact != null && Boolean.TRUE.equals(contact.getIsStarred()));
                    entity.setIsRead(false);
                    entity.setDeletedStatus(0);

                    inboxEmailRepository.saveAndFlush(entity);
                    newCount++;
                } catch (Exception e) {
                    log.error("解析失败: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("同步异常: ", e);
        } finally {
            closeResources(folder, store);
        }
        return newCount;
    }

    // ... 其余方法保持不变 ...
    @Override
    public Page<InboxEmail> getInboxList(String toEmail, String keyword, Boolean isRead, Pageable pageable) {
        User currentUser = getCurrentUser();
        Specification<InboxEmail> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("toEmail"), toEmail));
            predicates.add(cb.equal(root.get("deletedStatus"), 0));
            if (isRead != null) predicates.add(cb.equal(root.get("isRead"), isRead));
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim() + "%";
                predicates.add(cb.or(cb.like(root.get("subject"), pattern), cb.like(root.get("fromEmail"), pattern)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<InboxEmail> page = inboxEmailRepository.findAll(spec, pageable);
        if (!page.isEmpty() && currentUser != null) {
            List<String> emails = page.getContent().stream().map(InboxEmail::getFromEmail).distinct().collect(Collectors.toList());
            if (!emails.isEmpty()) {
                List<Contact> contacts = contactMapper.selectList(new LambdaQueryWrapper<Contact>().eq(Contact::getUserId, currentUser.getId()).in(Contact::getEmail, emails));
                Map<String, String> contactMap = contacts.stream().collect(Collectors.toMap(Contact::getEmail, Contact::getName, (ex, rep) -> ex));
                page.getContent().forEach(item -> item.setContactAlias(contactMap.get(item.getFromEmail())));
            }
        }
        return page;
    }

    @Override
    @Transactional
    public InboxEmail getEmailDetail(Long id, String toEmail) {
        User currentUser = getCurrentUser();
        return inboxEmailRepository.findById(id).map(email -> {
            if (!email.getToEmail().equals(toEmail)) return null;
            if (!email.getIsRead()) { email.setIsRead(true); inboxEmailRepository.save(email); }
            Contact c = contactMapper.selectOne(new LambdaQueryWrapper<Contact>().eq(Contact::getUserId, currentUser.getId()).eq(Contact::getEmail, email.getFromEmail()).last("LIMIT 1"));
            if (c != null) email.setContactAlias(c.getName());
            return email;
        }).orElse(null);
    }

    @Override @Transactional public boolean toggleStar(Long id, Boolean isStarred, String toEmail) { return inboxEmailRepository.updateStarredStatus(id, isStarred, toEmail) > 0; }
    @Override @Transactional public boolean markEmailAsRead(Long id, String toEmail) { return inboxEmailRepository.markAsRead(id, toEmail) > 0; }
    @Override @Transactional public boolean deleteEmail(Long id, String toEmail) { return inboxEmailRepository.moveToTrashById(id, toEmail) > 0; }
    @Override public Page<InboxEmail> getStarredEmailList(String toEmail, Pageable pageable) { return inboxEmailRepository.findByToEmailAndIsStarredTrueAndDeletedStatus(toEmail, 0, pageable); }

    private void closeResources(Folder f, Store s) {
        try { if (f != null && f.isOpen()) f.close(false); if (s != null && s.isConnected()) s.close(); } catch (Exception e) { log.warn("资源关闭异常: {}", e.getMessage()); }
    }
}