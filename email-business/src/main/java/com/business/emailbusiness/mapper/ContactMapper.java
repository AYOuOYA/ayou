package com.business.emailbusiness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.emailbusiness.entity.Contact;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ContactMapper extends BaseMapper<Contact> {
}