package com.business.emailbusiness.controller;

import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.entity.Contact;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.service.ContactService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    @Autowired
    private ContactService contactService;

    @GetMapping("/list")
    public Result<List<Contact>> list(@RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Boolean starred,
                                      HttpServletRequest request) {
        User user = (User) request.getSession().getAttribute("user");
        if (user == null) return Result.fail("未登录");

        List<Contact> list = contactService.getContactList(keyword, starred, user.getId());
        return Result.success(list);
    }

    /**
     * ⭐ 新增：获取往来历史接口
     */
    @GetMapping("/history")
    public Result<List<Map<String, Object>>> history(@RequestParam String contactEmail, HttpServletRequest request) {
        User user = (User) request.getSession().getAttribute("user");
        if (user == null) return Result.fail("未登录");

        return Result.success(contactService.getContactHistory(contactEmail, user.getEmail()));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Contact contact, HttpServletRequest request) {
        User user = (User) request.getSession().getAttribute("user");
        if (user == null) return Result.fail("未登录");

        contact.setUserId(user.getId()); // 🔒 绑定当前用户
        if (!StringUtils.hasText(contact.getEmail()) || !StringUtils.hasText(contact.getName())) {
            return Result.paramError("必填项不能为空");
        }
        return contactService.save(contact) ? Result.success() : Result.fail("保存失败");
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody Contact contact) {
        // 更新时 MyBatis Plus 会根据 ID 更新 tags 等所有非空字段
        return contactService.updateById(contact) ? Result.success() : Result.fail("资料更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        return contactService.removeById(id) ? Result.success() : Result.fail("移除失败");
    }
}