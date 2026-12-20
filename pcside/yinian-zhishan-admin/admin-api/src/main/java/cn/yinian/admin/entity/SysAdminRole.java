package cn.yinian.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_admin_role")
public class SysAdminRole {
    @TableId
    private Long id;
    private Long adminId;
    private Long roleId;
    private LocalDateTime createdAt;
}
