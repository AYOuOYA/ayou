package com.business.emailbusiness.controller;

import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.model.InboxEmail;
import com.business.emailbusiness.service.InboxService;
import com.business.emailbusiness.service.EmailRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@Slf4j
@RestController
@RequestMapping("/api/inbox")
public class InboxController {

    @Resource
    private InboxService inboxService;

    @Resource
    private EmailRecordService emailRecordService;

    /**
     * 同步新邮件
     */
    @PostMapping("/fetch")
    public Result<Integer> fetchNewEmails(@RequestParam String toEmail) {
        if (toEmail == null || toEmail.isEmpty()) {
            return Result.fail("参数错误：toEmail 不能为空");
        }
        try {
            log.info("【接口请求】开始同步邮件: {}", toEmail);
            int newCount = inboxService.fetchNewEmails(toEmail);
            return Result.success("同步完成，新增 " + newCount + " 封邮件", newCount);
        } catch (Exception e) {
            log.error("同步过程中发生异常: ", e);
            return Result.fail("同步异常: " + e.getMessage());
        }
    }

    /**
     * ⭐ 新增：切换邮件星标状态
     */
    @PostMapping("/star/{id}")
    public Result<Boolean> toggleStar(
            @PathVariable Long id,
            @RequestParam Boolean isStarred,
            @RequestParam String toEmail) {
        log.info("【接口请求】切换星标: id={}, starred={}, user={}", id, isStarred, toEmail);
        boolean success = inboxService.toggleStar(id, isStarred, toEmail);
        return success ? Result.success("操作成功", true) : Result.fail("操作失败");
    }

    /**
     * 分页获取收件箱列表
     */
    @GetMapping("/list")
    public Result<Page<InboxEmail>> getInboxList(
            @RequestParam String toEmail,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("【接口请求】获取邮件列表: user={}, keyword={}, page={}", toEmail, keyword, page);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "sendTime"));
        Page<InboxEmail> data = inboxService.getInboxList(toEmail, keyword, isRead, pageable);
        return Result.success(data);
    }

    /**
     * 获取单封邮件详情
     */
    @GetMapping("/detail/{id}")
    public Result<InboxEmail> getEmailDetail(@PathVariable Long id, @RequestParam String toEmail) {
        log.info("【接口请求】查看邮件详情: id={}, user={}", id, toEmail);
        InboxEmail email = inboxService.getEmailDetail(id, toEmail);
        return email != null ? Result.success(email) : Result.fail("邮件不存在");
    }

    /**
     * 标记已读
     */
    @PostMapping("/read/{id}")
    public Result<Boolean> markAsRead(@PathVariable Long id, @RequestParam String toEmail) {
        log.info("【接口请求】标记已读: id={}, user={}", id, toEmail);
        boolean success = inboxService.markEmailAsRead(id, toEmail);
        return success ? Result.success("已标记已读", true) : Result.fail("标记失败");
    }

    /**
     * 删除邮件
     */
    @DeleteMapping("/delete/{id}")
    public Result<Boolean> deleteEmail(
            @PathVariable Long id,
            @RequestParam String toEmail,
            HttpServletRequest request) {

        log.info("【接口请求】删除邮件: id={}, user={}", id, toEmail);

        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null || !toEmail.equals(currentUser.getEmail())) {
            return Result.fail("无权操作：用户信息不匹配");
        }

        boolean inboxSuccess = inboxService.deleteEmail(id, toEmail);
        boolean dbSuccess = emailRecordService.moveToTrash(id, currentUser.getEmail());

        log.info("【同步结果】收件箱清理: {}, 数据库垃圾箱标记: {}", inboxSuccess, dbSuccess);

        return (inboxSuccess || dbSuccess) ? Result.success("已移入垃圾箱", true) : Result.fail("删除失败");
    }

    /**
     * 获取星标邮件列表
     */
    @GetMapping("/starred")
    public Result<Page<InboxEmail>> getStarredEmailList(
            @RequestParam String toEmail,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "sendTime"));
        Page<InboxEmail> data = inboxService.getStarredEmailList(toEmail, pageable);
        return Result.success(data);
    }
}