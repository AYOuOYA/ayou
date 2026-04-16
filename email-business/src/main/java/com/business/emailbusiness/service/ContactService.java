package com.business.emailbusiness.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.business.emailbusiness.entity.Contact;
import java.util.List;
import java.util.Map;

public interface ContactService extends IService<Contact> {

    /**
     * 获取联系人列表（带多用户隔离）
     */
    List<Contact> getContactList(String keyword, Boolean starred, Long userId);

    /**
     * ⭐ 新增：获取与该联系人的邮件往来历史
     * @param contactEmail 联系人的邮箱
     * @param currentUserEmail 当前登录用户的邮箱
     */
    List<Map<String, Object>> getContactHistory(String contactEmail, String currentUserEmail);
}