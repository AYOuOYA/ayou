package com.business.emailbusiness.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("opportunity")
public class Opportunity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @TableField("name")
    private String name;

    @TableField("company")
    private String company;

    @TableField("contact_email")
    private String contactEmail;

    @TableField("amount")
    private BigDecimal amount;

    @TableField("type")
    private String type;

    @TableField("probability")
    private Integer probability;

    @TableField("status")
    private String status;

    @TableField("description")
    private String description;

    /**
     * 起源邮件ID（即导致商机产生的客户第一封来信）
     */
    @TableField("email_id")
    private Long emailId;

    @TableField("user_id")
    private Integer userId;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;

    // --- 状态常量 ---
    public static final String STATUS_DISCOVERY = "DISCOVERY";
    public static final String STATUS_PROPOSAL = "PROPOSAL";
    public static final String STATUS_NEGOTIATION = "NEGOTIATION";
    public static final String STATUS_WON = "WON";
    public static final String STATUS_LOST = "LOST";
}