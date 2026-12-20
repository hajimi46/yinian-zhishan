package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("activity_signup")
public class ActivitySignup {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private String userType;
    private Long volunteerId;
    private Long enterpriseId;
    private String name;
    private String phone;
    private String status;
    private LocalDateTime signupAt;
    private String arriveStatus;
    private LocalDateTime arrivedAt;
    private Integer serviceMinutes;
    private String serviceRemark;
    private Long verifiedBy;
    private LocalDateTime verifiedAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
