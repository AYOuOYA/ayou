package com.business.emailbusiness.service;

import com.business.emailbusiness.model.InboxEmail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 收件箱服务接口 - 增强搜索索引、附件支持及星标功能版
 * 已集成：自动内容去重解析逻辑（防止纯文本与HTML叠加）
 */
public interface InboxService {

    /**
     * 同步/拉取新邮件
     * 连接 IMAP 服务器并保存数据库中不存在的新邮件
     * 核心改进：内部解析器已优化，自动识别并过滤重复的 PlainText/HTML 混合体
     *
     * @param toEmail 目标收件邮箱账号
     * @return 本次同步新增的邮件数量
     */
    int fetchNewEmails(String toEmail);

    /**
     * 获取收件箱列表（支持全文索引关键词搜索）
     * @param toEmail  目标收件邮箱账号
     * @param keyword  搜索关键词：匹配邮件主题或发件人地址
     * @param isRead   状态筛选：true-已读，false-未读
     * @param pageable 分页与排序对象
     * @return 分页后的邮件记录
     */
    Page<InboxEmail> getInboxList(String toEmail, String keyword, Boolean isRead, Pageable pageable);

    /**
     * 获取单封邮件详情
     * 包含自动标记已读逻辑
     * @param id      邮件主键 ID
     * @param toEmail 邮箱账号
     * @return 邮件实体
     */
    InboxEmail getEmailDetail(Long id, String toEmail);

    /**
     * 手动将邮件标记为已读状态
     */
    boolean markEmailAsRead(Long id, String toEmail);

    /**
     * 删除邮件（逻辑删除）
     */
    boolean deleteEmail(Long id, String toEmail);

    /**
     * 切换邮件星标状态
     */
    boolean toggleStar(Long id, Boolean isStarred, String toEmail);

    /**
     * 获取星标邮件列表
     */
    Page<InboxEmail> getStarredEmailList(String toEmail, Pageable pageable);
}