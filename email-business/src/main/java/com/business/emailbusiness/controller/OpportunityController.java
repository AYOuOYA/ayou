package com.business.emailbusiness.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.entity.Opportunity;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.service.OpportunityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/opportunity")
public class OpportunityController {

    @Autowired
    private OpportunityService opportunityService;

    @GetMapping("/categories")
    public Result<List<String>> getCategories(HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");

        QueryWrapper<Opportunity> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT type")
                .eq("user_id", currentUser.getId())
                .isNotNull("type")
                .ne("type", "")
                .eq("is_deleted", 0);

        List<Object> types = opportunityService.listObjs(wrapper);
        List<String> categoryList = types.stream()
                .filter(obj -> obj != null)
                .map(Object::toString)
                .collect(Collectors.toList());

        if (categoryList.isEmpty()) {
            categoryList.add("软件服务");
            categoryList.add("硬件集采");
            categoryList.add("技术咨询");
            categoryList.add("其他");
        }

        return Result.success(categoryList);
    }

    /**
     * ⭐ 重点修复：AI 提取并建立关联
     */
    @GetMapping("/extract-from-email")
    public Result<Opportunity> extractFromEmail(@RequestParam long emailId, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");

        // 1. 调用 AI 解析
        Opportunity draft = opportunityService.extractAndPrepare(emailId);

        if (draft != null) {
            // 2. 修复点：显式设置 emailId，确保跟进历程有数据源
            draft.setEmailId(emailId);

            // 3. 修复点：解决报错图中 Long/Integer 类型匹配问题
            // 使用 currentUser.getId().intValue() 适配实体类的 Integer 字段
            draft.setUserId(currentUser.getId().intValue());

            // 4. 执行保存
            boolean saved = opportunityService.save(draft);

            if (saved) {
                return Result.success("商机已自动入库并关联邮件", draft);
            } else {
                return Result.fail("商机解析成功但保存失败");
            }
        }
        return Result.fail("AI 解析失败");
    }

    @GetMapping("/kanban")
    public Result<Map<String, List<Opportunity>>> getKanban(@RequestParam(required = false) String name) {
        return Result.success(opportunityService.getKanbanData(name));
    }

    @GetMapping("/list")
    public Result<List<Opportunity>> list(@RequestParam(required = false) String name,
                                          @RequestParam(required = false) String status,
                                          HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");

        LambdaQueryWrapper<Opportunity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Opportunity::getUserId, currentUser.getId());

        if (StringUtils.hasText(name)) {
            wrapper.and(w -> w.like(Opportunity::getName, name)
                    .or().like(Opportunity::getCompany, name));
        }

        if (StringUtils.hasText(status)) {
            wrapper.eq(Opportunity::getStatus, status);
        }

        wrapper.orderByDesc(Opportunity::getUpdateTime);
        return Result.success(opportunityService.list(wrapper));
    }

    @PostMapping("/transition")
    public Result<Void> transition(@RequestParam Integer id, @RequestParam String status) {
        return opportunityService.transitionStatus(id, status) ? Result.success() : Result.fail("流转失败");
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Opportunity opportunity, HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");

        // 统一使用 intValue 修复报错
        opportunity.setUserId(currentUser.getId().intValue());

        if (!StringUtils.hasText(opportunity.getStatus())) {
            opportunity.setStatus(Opportunity.STATUS_DISCOVERY);
        }
        if (opportunity.getAmount() == null) {
            opportunity.setAmount(BigDecimal.ZERO);
        }
        if (!StringUtils.hasText(opportunity.getType())) {
            opportunity.setType("其他");
        }

        return opportunityService.save(opportunity) ? Result.success() : Result.fail("保存失败");
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody Opportunity opportunity) {
        return opportunityService.updateById(opportunity) ? Result.success() : Result.fail("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        return opportunityService.removeById(id) ? Result.success() : Result.fail("删除失败");
    }
}