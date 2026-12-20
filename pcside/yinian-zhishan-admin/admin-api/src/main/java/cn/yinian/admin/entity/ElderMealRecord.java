package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("elder_meal_record")
public class ElderMealRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long elderId;
    private LocalDate mealDate;
    private String mealType;
    private BigDecimal amount;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
    /** 关联展示字段，不落库 */
    @TableField(exist = false)
    private String elderName;
}
