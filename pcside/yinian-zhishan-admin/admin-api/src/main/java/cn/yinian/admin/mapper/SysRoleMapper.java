package cn.yinian.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.yinian.admin.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
    @Select("SELECT COUNT(*) FROM sys_admin_role ar JOIN sys_admin a ON a.id=ar.admin_id " +
            "WHERE ar.role_id=#{roleId} AND a.deleted_at IS NULL")
    Long countAdmins(Long roleId);

    @Select("SELECT permission_id FROM sys_role_permission WHERE role_id=#{roleId}")
    List<Long> selectPermissionIds(Long roleId);
}
