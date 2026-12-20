package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Data
@TableName("activity")
public class Activity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String cover;
    private String gallery;
    private String content;
    private String meaning;
    private String place;
    private String address;
    private BigDecimal lat;
    private BigDecimal lng;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime deadline;
    private Integer quota;
    private String status;
    private Integer isRecommend;
    private Integer sort;
    private String cancelReason;
    private Long createdBy;
    private LocalDateTime publishedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private Integer joinedCount;
    @TableField(exist = false)
    private Integer waitlistCount;
}
