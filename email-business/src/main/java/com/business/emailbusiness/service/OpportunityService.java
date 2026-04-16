package com.business.emailbusiness.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.business.emailbusiness.entity.Opportunity;
import java.util.List;
import java.util.Map;

/**
 * 商机管理服务接口
 */
public interface OpportunityService extends IService<Opportunity> {

    /**
     * 智能提取并预处理
     * ⭐ 修复点：将 emailId 类型由 Integer 改为 Long，确保与实体类和实现类一致
     */
    Opportunity extractAndPrepare(Long emailId);

    /**
     * 变更商机阶段并自动调整胜率
     */
    boolean transitionStatus(Integer id, String newStatus);

    /**
     * 获取看板统计数据（按状态分组）
     */
    Map<String, List<Opportunity>> getKanbanData(String name);
}