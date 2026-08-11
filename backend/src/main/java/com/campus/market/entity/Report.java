package com.campus.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * User-submitted moderation report handled by an administrator.
 */
@Data
@TableName("report")
public class Report {
    @TableId
    private Long id;
    private Long reporterId;
    private Long reportedUserId;
    private Long goodsId;
    private String reason;
    private String description;
    private String status;
    private Long handlerId;
    private String handleResult;
    private LocalDateTime handleTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
