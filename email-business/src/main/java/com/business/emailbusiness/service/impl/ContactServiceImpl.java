package com.business.emailbusiness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.emailbusiness.entity.Contact;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.model.InboxEmail;
import com.business.emailbusiness.mapper.ContactMapper;
import com.business.emailbusiness.service.ContactService;
import com.business.emailbusiness.service.EmailRecordService;
import com.business.emailbusiness.repository.InboxEmailRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ContactServiceImpl extends ServiceImpl<ContactMapper, Contact> implements ContactService {

    @Autowired
    private EmailRecordService emailRecordService;

    @Autowired
    private InboxEmailRepository inboxEmailRepository;

    @Override
    public List<Contact> getContactList(String keyword, Boolean starred, Long userId) {
        LambdaQueryWrapper<Contact> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Contact::getUserId, userId);

        if (starred != null && starred) {
            wrapper.eq(Contact::getIsStarred, true);
        }

        if (StringUtils.hasText(keyword)) {
            String searchKey = keyword.trim();
            wrapper.and(w -> w.like(Contact::getName, searchKey)
                    .or().like(Contact::getCompany, searchKey)
                    .or().like(Contact::getEmail, searchKey));
        }

        wrapper.orderByDesc(Contact::getIsStarred).orderByDesc(Contact::getId);
        return this.list(wrapper);
    }

    @Override
    public List<Map<String, Object>> getContactHistory(String contactEmail, String currentUserEmail) {
        List<Map<String, Object>> history = new ArrayList<>();

        // 1. 获取我发给他的邮件
        List<EmailRecord> sentEmails = emailRecordService.lambdaQuery()
                .eq(EmailRecord::getSender, currentUserEmail)
                .eq(EmailRecord::getRecipient, contactEmail)
                .eq(EmailRecord::getDeletedStatus, 0)
                .list();

        for (EmailRecord e : sentEmails) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "SENT");
            item.put("subject", e.getSubject());
            item.put("time", e.getSendTime());
            item.put("content", e.getContent());
            history.add(item);
        }

        // 2. 获取他发给我的邮件
        List<InboxEmail> receivedEmails = inboxEmailRepository.findAll((root, query, cb) ->
                cb.and(
                        cb.equal(root.get("toEmail"), currentUserEmail),
                        cb.equal(root.get("fromEmail"), contactEmail),
                        cb.equal(root.get("deletedStatus"), 0)
                )
        );

        for (InboxEmail e : receivedEmails) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "RECEIVED");
            item.put("subject", e.getSubject());
            item.put("time", e.getSendTime());
            // ⭐ 此时 getSnippet() 已在 InboxEmail 类中定义
            item.put("content", StringUtils.hasText(e.getSnippet()) ? e.getSnippet() : "无内容摘要");
            history.add(item);
        }

        return history.stream()
                .sorted((a, b) -> {
                    if (a.get("time") == null || b.get("time") == null) return 0;
                    return ((Date)b.get("time")).compareTo((Date)a.get("time"));
                })
                .collect(Collectors.toList());
    }
}