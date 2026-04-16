package com.business.emailbusiness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.emailbusiness.entity.Opportunity;
import com.business.emailbusiness.mapper.OpportunityMapper;
import com.business.emailbusiness.model.InboxEmail;
import com.business.emailbusiness.repository.InboxEmailRepository;
import com.business.emailbusiness.service.OpportunityService;
import com.business.emailbusiness.utils.AIOpportunityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Service
public class OpportunityServiceImpl extends ServiceImpl<OpportunityMapper, Opportunity> implements OpportunityService {

    @Autowired
    private AIOpportunityUtil aiOpportunityUtil;

    @Autowired
    private InboxEmailRepository inboxEmailRepository;

    /**
     * ⭐ 修复类型不兼容点：确保 Integer 转为 Long
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(Opportunity entity) {
        // 1. 保存商机
        boolean success = super.save(entity);

        // 2. 闭环关联逻辑
        if (success && entity.getEmailId() != null) {
            // 重点修复：如果 entity.getId() 是 Integer，将其转为 Long
            Long newOppId = entity.getId() != null ? entity.getId().longValue() : null;
            Long sourceEmailId = entity.getEmailId();

            if (newOppId != null) {
                inboxEmailRepository.findById(sourceEmailId).ifPresent(email -> {
                    email.setOpportunityId(newOppId); // 这里需要 Long
                    inboxEmailRepository.save(email);
                    log.info("【全自动闭环】商机 ID:{} (Long) 已成功回填至邮件 ID:{}", newOppId, sourceEmailId);
                });
            }
        }
        return success;
    }

    @Override
    public Opportunity extractAndPrepare(Long emailId) {
        Optional<InboxEmail> emailOpt = inboxEmailRepository.findById(emailId);
        if (!emailOpt.isPresent()) return null;

        InboxEmail email = emailOpt.get();
        Opportunity opp = aiOpportunityUtil.parseFromEmail(email.getContent());

        if (opp != null) {
            opp.setEmailId(emailId);
            opp.setContactEmail(email.getFromEmail());

            if (opp.getStatus() == null) opp.setStatus(Opportunity.STATUS_DISCOVERY);
            if (opp.getProbability() == null) opp.setProbability(20);
        }
        return opp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean transitionStatus(Integer id, String newStatus) {
        Opportunity opp = this.getById(id);
        if (opp == null) return false;

        opp.setStatus(newStatus);

        switch (newStatus) {
            case Opportunity.STATUS_DISCOVERY: opp.setProbability(20); break;
            case Opportunity.STATUS_PROPOSAL: opp.setProbability(50); break;
            case Opportunity.STATUS_NEGOTIATION: opp.setProbability(80); break;
            case Opportunity.STATUS_WON: opp.setProbability(100); break;
            case Opportunity.STATUS_LOST: opp.setProbability(0); break;
        }

        return this.updateById(opp);
    }

    @Override
    public Map<String, List<Opportunity>> getKanbanData(String name) {
        LambdaQueryWrapper<Opportunity> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(name)) {
            wrapper.and(w -> w.like(Opportunity::getName, name).or().like(Opportunity::getCompany, name));
        }
        wrapper.ne(Opportunity::getStatus, Opportunity.STATUS_LOST);
        wrapper.orderByDesc(Opportunity::getProbability);

        List<Opportunity> all = this.list(wrapper);

        Map<String, List<Opportunity>> kanban = new LinkedHashMap<>();
        kanban.put(Opportunity.STATUS_DISCOVERY, new ArrayList<>());
        kanban.put(Opportunity.STATUS_PROPOSAL, new ArrayList<>());
        kanban.put(Opportunity.STATUS_NEGOTIATION, new ArrayList<>());
        kanban.put(Opportunity.STATUS_WON, new ArrayList<>());

        all.forEach(o -> {
            if (kanban.containsKey(o.getStatus())) {
                kanban.get(o.getStatus()).add(o);
            }
        });

        return kanban;
    }
}