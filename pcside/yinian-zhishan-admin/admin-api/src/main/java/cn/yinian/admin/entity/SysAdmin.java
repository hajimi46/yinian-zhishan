package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_admin")
public class SysAdmin {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String passwordHash;
    private String status;
    private LocalDateTime lastLoginAt;
    private Integer loginFailCount;
    private LocalDateTime lockedUntil;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private java.util.List<String> roleCodes;
    @TableField(exist = false)
    private java.util.List<Long> roleIds;
}
