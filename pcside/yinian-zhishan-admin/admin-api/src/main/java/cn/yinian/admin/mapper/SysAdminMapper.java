package cn.yinian.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.yinian.admin.entity.SysAdmin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysAdminMapper extends BaseMapper<SysAdmin> {
    @Select("SELECT r.code FROM sys_role r JOIN sys_admin_role ar ON ar.role_id=r.id " +
            "WHERE ar.admin_id=#{adminId} AND r.deleted_at IS NULL")
    List<String> selectRoleCodes(Long adminId);

    @Select("SELECT p.code FROM sys_permission p " +
            "JOIN sys_role_permission rp ON rp.permission_id=p.id " +
            "JOIN sys_admin_role ar ON ar.role_id=rp.role_id " +
            "WHERE ar.admin_id=#{adminId} AND p.status='enabled' AND p.deleted_at IS NULL")
    List<String> selectPermissionCodes(Long adminId);
}
