package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("donation")
public class Donation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String donorType;
    private String donorName;
    private String donorPhone;
    private Long enterpriseId;
    private Long volunteerId;
    private Long activityId;
    private String itemName;
    private Integer itemQty;
    private BigDecimal amount;
    private String images;
    private LocalDateTime occurredAt;
    private String source;
    private String auditStatus;
    private Long auditBy;
    private LocalDateTime auditAt;
    private String auditRemark;
    private String payChannel;
    private String payTradeNo;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
