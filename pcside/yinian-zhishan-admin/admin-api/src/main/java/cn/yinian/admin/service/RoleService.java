package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.SysRole;
import cn.yinian.admin.mapper.SysAdminRoleMapper;
import cn.yinian.admin.mapper.SysRoleMapper;
import cn.yinian.admin.mapper.SysRolePermissionMapper;
import cn.yinian.admin.entity.SysRolePermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleService extends ServiceImpl<SysRoleMapper, SysRole> {

    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysAdminRoleMapper adminRoleMapper;

    public PageResult<SysRole> page(int page, int size) {
        IPage<SysRole> p = baseMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SysRole>()
                        .isNull(SysRole::getDeletedAt)
                        .orderByAsc(SysRole::getId));
        p.getRecords().forEach(r -> {
            r.setAccountCount(baseMapper.countAdmins(r.getId()));
            r.setPermissionIds(baseMapper.selectPermissionIds(r.getId()));
        });
        return PageResult.of(p, p.getRecords());
    }

    public List<SysRole> listAll() {
        return baseMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getStatus, "enabled")
                .isNull(SysRole::getDeletedAt));
    }

    @Transactional
    public Long create(SysRole role, List<Long> permissionIds) {
        if (baseMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, role.getCode())
                .isNull(SysRole::getDeletedAt)) != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "角色编码已存在");
        }
        baseMapper.insert(role);
        assignPermissions(role.getId(), permissionIds);
        return role.getId();
    }

    @Transactional
    public void update(SysRole role, List<Long> permissionIds) {
        SysRole exist = baseMapper.selectById(role.getId());
        if (exist == null) throw new BizException(ErrorCode.NOT_FOUND);
        role.setCode(null); // immutable
        baseMapper.updateById(role);
        if (permissionIds != null) assignPermissions(role.getId(), permissionIds);
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = baseMapper.selectById(id);
        if (role != null && List.of("super_admin", "operator", "auditor", "viewer").contains(role.getCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "预置角色不可删除");
        }
        role.setDeletedAt(java.time.LocalDateTime.now());
        baseMapper.updateById(role);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        adminRoleMapper.delete(new LambdaQueryWrapper<cn.yinian.admin.entity.SysAdminRole>()
                .eq(cn.yinian.admin.entity.SysAdminRole::getRoleId, id));
    }

    private void assignPermissions(Long roleId, List<Long> permissionIds) {
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        if (permissionIds == null) return;
        for (Long pid : permissionIds) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(pid);
            rp.setCreatedAt(LocalDateTime.now());
            rolePermissionMapper.insert(rp);
        }
    }
}
