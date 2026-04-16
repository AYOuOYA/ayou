package com.business.emailbusiness.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.entity.EmailRecord;
import com.business.emailbusiness.entity.Opportunity;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.service.EmailRecordService;
import com.business.emailbusiness.service.OpportunityService;
import com.business.emailbusiness.repository.InboxEmailRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stats")
public class StatisticsController {

    @Autowired
    private EmailRecordService emailRecordService;

    @Autowired
    private OpportunityService opportunityService;

    @Autowired
    private InboxEmailRepository inboxEmailRepository;

    /**
     * 获取商机大屏/报告页面的核心数据
     */
    @GetMapping("/report")
    public Result<Map<String, Object>> getReportData(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletRequest request) {

        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");

        Map<String, Object> report = new HashMap<>();

        QueryWrapper<Opportunity> queryWrapper = new QueryWrapper<Opportunity>()
                .eq("user_id", currentUser.getId());

        if (StringUtils.hasText(startDate) && StringUtils.hasText(endDate)) {
            queryWrapper.between("create_time", startDate + " 00:00:00", endDate + " 23:59:59");
        }

        List<Opportunity> allOpps = opportunityService.list(queryWrapper);

        // KPI 统计
        BigDecimal totalAmount = allOpps.stream()
                .filter(o -> !Opportunity.STATUS_WON.equals(o.getStatus()) && !Opportunity.STATUS_LOST.equals(o.getStatus()))
                .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long activeCount = allOpps.stream()
                .filter(o -> !Opportunity.STATUS_WON.equals(o.getStatus()) && !Opportunity.STATUS_LOST.equals(o.getStatus()))
                .count();

        long highPriority = allOpps.stream()
                .filter(o -> !Opportunity.STATUS_WON.equals(o.getStatus()) && !Opportunity.STATUS_LOST.equals(o.getStatus()))
                .filter(o -> o.getProbability() != null && o.getProbability() >= 80)
                .count();

        long customerCount = allOpps.stream()
                .map(Opportunity::getCompany)
                .filter(StringUtils::hasText)
                .distinct()
                .count();

        Map<String, Object> kpis = new HashMap<>();
        kpis.put("totalAmount", totalAmount);
        kpis.put("totalAmountTrend", 12.5);
        kpis.put("activeCount", activeCount);
        kpis.put("activeCountTrend", 8.2);
        kpis.put("highPriority", highPriority);
        kpis.put("highPriorityTrend", 5.1);
        kpis.put("customerCount", customerCount);
        kpis.put("customerCountTrend", 2.4);
        report.put("kpis", kpis);

        // 漏斗图数据
        List<Map<String, Object>> funnel = new ArrayList<>();
        String[] stages = {Opportunity.STATUS_DISCOVERY, Opportunity.STATUS_PROPOSAL, Opportunity.STATUS_NEGOTIATION, Opportunity.STATUS_WON};
        String[] stageLabels = {"初步接触", "方案报价", "商务谈判", "赢单成交"};

        for (int i = 0; i < stages.length; i++) {
            final String currentStage = stages[i];
            long count = allOpps.stream().filter(o -> currentStage.equals(o.getStatus())).count();
            Map<String, Object> item = new HashMap<>();
            item.put("label", stageLabels[i]);
            item.put("value", count);
            funnel.add(item);
        }
        report.put("funnel", funnel);

        // 结案对比
        Map<String, Object> outcomeStats = new HashMap<>();
        long wonCount = allOpps.stream().filter(o -> Opportunity.STATUS_WON.equals(o.getStatus())).count();
        BigDecimal wonValue = allOpps.stream()
                .filter(o -> Opportunity.STATUS_WON.equals(o.getStatus()))
                .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long lostCount = allOpps.stream().filter(o -> Opportunity.STATUS_LOST.equals(o.getStatus())).count();
        BigDecimal lostValue = allOpps.stream()
                .filter(o -> Opportunity.STATUS_LOST.equals(o.getStatus()))
                .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        outcomeStats.put("wonCount", wonCount);
        outcomeStats.put("wonValue", wonValue);
        outcomeStats.put("lostCount", lostCount);
        outcomeStats.put("lostValue", lostValue);
        report.put("outcomeStats", outcomeStats);

        // 类型分布
        Map<String, Long> typeGroups = allOpps.stream()
                .filter(o -> StringUtils.hasText(o.getType()))
                .collect(Collectors.groupingBy(Opportunity::getType, Collectors.counting()));

        List<Map<String, Object>> categoryDist = new ArrayList<>();
        typeGroups.forEach((name, count) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", name);
            item.put("value", count);
            categoryDist.add(item);
        });
        report.put("categoryDist", categoryDist);

        // TOP 5 客户
        List<Map<String, Object>> topCustomers = allOpps.stream()
                .filter(o -> StringUtils.hasText(o.getCompany()))
                .collect(Collectors.groupingBy(Opportunity::getCompany))
                .entrySet().stream()
                .map(entry -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", entry.getKey());
                    map.put("count", (long) entry.getValue().size());
                    BigDecimal val = entry.getValue().stream()
                            .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    map.put("value", val);
                    return map;
                })
                .sorted((a, b) -> ((BigDecimal) b.get("value")).compareTo((BigDecimal) a.get("value")))
                .limit(5)
                .collect(Collectors.toList());

        report.put("topCustomers", topCustomers);

        return Result.success(report);
    }

    /**
     * 首页概览统计
     */
    @GetMapping("/summary")
    public Result<Map<String, Object>> getSummary(HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");
        String userEmail = currentUser.getEmail();

        Map<String, Object> res = new HashMap<>();

        // 调用 Repository 中的统计方法
        long inboxCount = inboxEmailRepository.countByToEmailAndDeletedStatus(userEmail, 0);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);

        long todaySent = emailRecordService.count(new QueryWrapper<EmailRecord>()
                .eq("sender", userEmail)
                .ge("send_time", cal.getTime())
                .eq("deleted_status", 0));

        long inboxTrash = inboxEmailRepository.countByToEmailAndDeletedStatus(userEmail, 1);
        long recordTrash = emailRecordService.count(new QueryWrapper<EmailRecord>()
                .eq("deleted_status", 1)
                .and(w -> w.eq("sender", userEmail).or().eq("recipient", userEmail)));

        res.put("inboxCount", inboxCount);
        res.put("todaySent", todaySent);
        res.put("trashCount", inboxTrash + recordTrash);
        res.put("totalSent", emailRecordService.count(new QueryWrapper<EmailRecord>().eq("sender", userEmail).eq("deleted_status", 0)));

        return Result.success(res);
    }

    /**
     * 获取最近7天邮件动态趋势
     */
    @GetMapping("/trend")
    public Result<Map<String, Object>> getTrend(HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.fail("未登录");
        String email = currentUser.getEmail();

        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd");

        for (int i = 6; i >= 0; i--) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DATE, -i);
            labels.add(sdf.format(cal.getTime()));

            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0);
            Date start = cal.getTime();

            Calendar calEnd = (Calendar) cal.clone();
            calEnd.set(Calendar.HOUR_OF_DAY, 23); calEnd.set(Calendar.MINUTE, 59); calEnd.set(Calendar.SECOND, 59);
            Date end = calEnd.getTime();

            values.add(emailRecordService.count(new QueryWrapper<EmailRecord>()
                    .eq("sender", email)
                    .between("send_time", start, end)
                    .eq("deleted_status", 0)));
        }

        Map<String, Object> res = new HashMap<>();
        res.put("labels", labels);
        res.put("values", values);
        return Result.success(res);
    }
}