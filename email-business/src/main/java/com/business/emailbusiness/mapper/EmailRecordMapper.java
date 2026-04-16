package com.business.emailbusiness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.emailbusiness.entity.EmailRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 邮件记录 Mapper（审计与历史记录）
 */
@Mapper
public interface EmailRecordMapper extends BaseMapper<EmailRecord> {

    /**
     * 根据收件人查询邮件记录（支持最新排序）
     */
    @Select("SELECT * FROM email_record WHERE recipient = #{recipient} ORDER BY send_time DESC")
    List<EmailRecord> selectByRecipient(String recipient);

    /**
     * 根据发件人查询邮件记录（支持最新排序）
     */
    @Select("SELECT * FROM email_record WHERE sender = #{sender} ORDER BY send_time DESC")
    List<EmailRecord> selectBySender(String sender);
}