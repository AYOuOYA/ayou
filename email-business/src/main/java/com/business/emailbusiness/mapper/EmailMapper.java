package com.business.emailbusiness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.emailbusiness.entity.Email;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

/**
 * 邮件表 Mapper 接口
 */
@Mapper
public interface EmailMapper extends BaseMapper<Email> {

    /**
     * 高级功能扩展：根据商机等级查询邮件
     * 用于前端仪表盘统计
     */
    @Select("SELECT * FROM email WHERE business_level = #{level} ORDER BY create_time DESC")
    List<Email> selectByBusinessLevel(Integer level);
}