package com.business.emailbusiness.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.entity.Contact;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.model.InboxEmail;
import com.business.emailbusiness.service.EmailRecordService;
import com.business.emailbusiness.repository.InboxEmailRepository;
import com.business.emailbusiness.service.ContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@RestController
@RequestMapping("/api/email")
public class EmailController {

    @Resource
    private EmailRecordService emailRecordService;

    @Resource
    private InboxEmailRepository inboxEmailRepository;

    @Resource
    private ContactService contactService;

    @GetMapping("/history")
    public Result<List<Map<String, Object>>> getHistoryByEmail(
            @RequestParam String email,
            @RequestParam(required = false) String bizName,
            @RequestParam(required = false) Long oppId,
            HttpServletRequest request) {

        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");

        // 无论前端传什么，先洗成纯邮箱
        String cleanEmail = extractCleanEmail(email);
        if (!StringUtils.hasText(cleanEmail)) return Result.success(new ArrayList<>());

        List<Map<String, Object>> history = fetchCombinedHistoryByOpportunity(currentUser.getEmail(), cleanEmail, bizName, oppId);
        return Result.success(history);
    }

    @PostMapping("/send")
    public Result<EmailRecord> sendEmail(
            @RequestParam("to") String to,
            @RequestParam("subject") String subject,
            @RequestParam("content") String content,
            @RequestParam(value = "opportunityId", required = false) Long opportunityId,
            @RequestParam(value = "contentType", defaultValue = "TEXT") String contentType,
            @RequestParam(value = "files", required = false) MultipartFile[] files,
            HttpServletRequest request) {

        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");

        String cleanTo = extractCleanEmail(to);
        EmailRecord emailRecord = new EmailRecord();
        emailRecord.setRecipient(cleanTo);
        emailRecord.setSubject(subject);
        emailRecord.setContent(content);
        emailRecord.setContentType(contentType);
        emailRecord.setSender(currentUser.getEmail());
        emailRecord.setOpportunityId(opportunityId);
        emailRecord.setDeletedStatus(0);

        boolean success = emailRecordService.sendEmailWithAttachments(emailRecord, files, currentUser);
        return success ? Result.success("发送成功", emailRecord) : Result.fail("发送失败");
    }

    private List<Map<String, Object>> fetchCombinedHistoryByOpportunity(String myEmail, String contactEmail, String keyword, Long oppId) {
        List<Map<String, Object>> list = new ArrayList<>();

        // 1. 获取联系人信息 (用清洗后的 contactEmail 去查)
        String realContactName = "客户";
        Boolean isStarred = false;
        try {
            Contact contact = contactService.getOne(new LambdaQueryWrapper<Contact>()
                    .eq(Contact::getEmail, contactEmail)
                    .last("LIMIT 1"));
            if (contact != null) {
                realContactName = contact.getName();
                isStarred = contact.getIsStarred() != null && contact.getIsStarred();
            }
        } catch (Exception e) {
            log.warn("联系人检索异常: {}", e.getMessage());
        }

        // 2. 获取发送记录
        LambdaQueryWrapper<EmailRecord> sentWrapper = new LambdaQueryWrapper<EmailRecord>()
                .eq(EmailRecord::getSender, myEmail)
                .eq(EmailRecord::getRecipient, contactEmail)
                .eq(EmailRecord::getDeletedStatus, 0);
        if (oppId != null) sentWrapper.eq(EmailRecord::getOpportunityId, oppId);

        final String fName = realContactName;
        final Boolean fStar = isStarred;
        emailRecordService.list(sentWrapper).forEach(record ->
                list.add(buildHistoryMap(record.getId(), record.getSubject(), record.getContent(),
                        record.getSendTime(), record.getSender(), record.getRecipient(), fName, fStar, "SENT"))
        );

        // 3. 获取接收记录 (重点：这里的 findRelatedEmails 内部也需要支持模糊匹配脏数据，或者我们在此处再次过滤)
        List<InboxEmail> received = inboxEmailRepository.findRelatedEmails(contactEmail, myEmail, keyword, oppId);
        received.forEach(inbox ->
                list.add(buildHistoryMap(inbox.getId(), inbox.getSubject(), inbox.getContent(),
                        inbox.getSendTime(), inbox.getFromEmail(), inbox.getToEmail(), fName, fStar, "RECEIVED"))
        );

        list.sort((a, b) -> ((Date) b.get("sendTime")).compareTo((Date) a.get("sendTime")));
        return list;
    }

    /**
     * ⭐ 核心修复点：在此处强制清洗字段用于前端显示
     */
    private Map<String, Object> buildHistoryMap(Long id, String subject, String content, Date time,
                                                String from, String to, String name, Boolean isStarred, String type) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("subject", subject);
        map.put("content", content);
        map.put("sendTime", time);

        // 处理发件人显示：如果是 "王也 <182...>"，前端只显示 "王也"
        String cleanFrom = extractCleanEmail(from);
        String displayName = from;
        if (from.contains("<")) {
            displayName = from.substring(0, from.indexOf("<")).replace("\"", "").trim();
            if (!StringUtils.hasText(displayName)) displayName = cleanFrom;
        }

        map.put("sender", displayName);      // 前端显示的名字
        map.put("cleanSender", cleanFrom);    // 纯邮箱地址（用于匹配头像等）
        map.put("recipient", extractCleanEmail(to));
        map.put("contactName", name);
        map.put("isStarred", isStarred);
        map.put("type", type);
        return map;
    }

    private String extractCleanEmail(String rawEmail) {
        if (!StringUtils.hasText(rawEmail)) return "";
        String trimmed = rawEmail.trim();
        Pattern pattern = Pattern.compile("<([^>]+)>");
        Matcher matcher = pattern.matcher(trimmed);
        if (matcher.find()) return matcher.group(1).trim();
        return trimmed;
    }

    // ================= 以下接口保持完整 =================

    @GetMapping("/list")
    public Result<Page<EmailRecord>> getList(@RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String type,
                                             HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");
        return Result.success(emailRecordService.findPage(pageNum, pageSize, keyword, type, currentUser.getEmail()));
    }

    @GetMapping("/trash/list")
    public Result<Map<String, Object>> getTrashList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");
        String userEmail = currentUser.getEmail();
        List<EmailRecord> recordTrash = emailRecordService.list(new LambdaQueryWrapper<EmailRecord>()
                .eq(EmailRecord::getDeletedStatus, 1)
                .and(w -> w.eq(EmailRecord::getSender, userEmail).or().eq(EmailRecord::getRecipient, userEmail)));
        List<InboxEmail> inboxTrash = inboxEmailRepository.findByToEmailAndDeletedStatus(userEmail, 1);
        List<Map<String, Object>> combined = new ArrayList<>();
        recordTrash.forEach(r -> combined.add(buildTrashMap(r.getId(), r.getSender(), r.getRecipient(), r.getSubject(), r.getSendTime(), "SENT")));
        inboxTrash.forEach(i -> combined.add(buildTrashMap(i.getId(), i.getFromEmail(), i.getToEmail(), i.getSubject(), i.getSendTime(), "RECEIVED")));
        combined.sort((a, b) -> ((Date) b.get("sendTime")).compareTo((Date) a.get("sendTime")));
        int total = combined.size();
        int from = (pageNum - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        List<Map<String, Object>> paged = (from < total) ? combined.subList(from, to) : new ArrayList<>();
        Map<String, Object> res = new HashMap<>();
        res.put("records", paged);
        res.put("total", total);
        return Result.success(res);
    }

    private Map<String, Object> buildTrashMap(Long id, String from, String to, String sub, Date time, String type) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("sender", from);
        m.put("recipient", to);
        m.put("subject", sub);
        m.put("sendTime", time);
        m.put("sourceType", type);
        return m;
    }

    @PutMapping("/trash/{id}")
    public Result<String> moveToTrash(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");
        int res1 = inboxEmailRepository.moveToTrashById(id, currentUser.getEmail());
        boolean res2 = emailRecordService.update().set("deleted_status", 1).eq("id", id).eq("sender", currentUser.getEmail()).update();
        return (res1 > 0 || res2) ? Result.success("已移入垃圾箱") : Result.fail("操作失败");
    }

    @PutMapping("/restore/{id}")
    public Result<String> restoreEmail(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");
        int res1 = inboxEmailRepository.restoreFromTrash(id, currentUser.getEmail());
        boolean res2 = emailRecordService.update().set("deleted_status", 0).eq("id", id).eq("sender", currentUser.getEmail()).update();
        return (res1 > 0 || res2) ? Result.success("邮件已还原") : Result.fail("还原失败");
    }

    @DeleteMapping("/real/{id}")
    public Result<String> deletePermanently(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");
        inboxEmailRepository.deleteByIdAndToEmail(id, currentUser.getEmail());
        emailRecordService.deletePermanently(id, currentUser.getEmail());
        return Result.success("邮件已永久删除");
    }

    @GetMapping("/{id}")
    public Result<Object> getById(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");
        EmailRecord record = emailRecordService.getById(id);
        if (record != null && record.getSender().equals(currentUser.getEmail())) return Result.success(record);
        return inboxEmailRepository.findById(id).map(email -> {
            if (!email.getToEmail().equals(currentUser.getEmail())) return Result.fail("无权查看");
            return Result.success((Object)email);
        }).orElse(Result.fail("记录不存在"));
    }
}