package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Data
@TableName("volunteer")
public class Volunteer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String openid;
    private String avatar;
    private String name;
    private String gender;
    private LocalDate birthDate;
    private Integer age;
    private String identity;
    private String jobType;
    private String company;
    private String phone;
    private String status;
    private LocalDateTime registeredAt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
