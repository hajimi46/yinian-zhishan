package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.SysAdmin;
import cn.yinian.admin.entity.SysAdminRole;
import cn.yinian.admin.mapper.SysAdminMapper;
import cn.yinian.admin.mapper.SysAdminRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService extends ServiceImpl<SysAdminMapper, SysAdmin> {

    private final SysAdminRoleMapper adminRoleMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    public PageResult<SysAdmin> page(int page, int size, String keyword, String roleId, String status) {
        LambdaQueryWrapper<SysAdmin> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(SysAdmin::getUsername, keyword)
                    .or().like(SysAdmin::getRealName, keyword)
                    .or().like(SysAdmin::getPhone, keyword));
        }
        if (StringUtils.hasText(status)) {
            q.eq(SysAdmin::getStatus, status);
        }
        if (StringUtils.hasText(roleId)) {
            List<Long> adminIds = adminRoleMapper.selectList(
                    new LambdaQueryWrapper<SysAdminRole>().eq(SysAdminRole::getRoleId, Long.valueOf(roleId)))
                    .stream().map(SysAdminRole::getAdminId).collect(Collectors.toList());
            if (adminIds.isEmpty()) {
                return PageResult.of(new Page<>(page, size), List.of());
            }
            q.in(SysAdmin::getId, adminIds);
        }
        q.isNull(SysAdmin::getDeletedAt).orderByDesc(SysAdmin::getId);
        IPage<SysAdmin> p = baseMapper.selectPage(new Page<>(page, size), q);
        p.getRecords().forEach(a -> {
            a.setPasswordHash(null);
            a.setRoleCodes(baseMapper.selectRoleCodes(a.getId()));
        });
        return PageResult.of(p, p.getRecords());
    }

    @Transactional
    public Long create(SysAdmin admin, List<Long> roleIds, String initialPassword) {
        if (baseMapper.selectOne(new LambdaQueryWrapper<SysAdmin>()
                .eq(SysAdmin::getUsername, admin.getUsername())
                .isNull(SysAdmin::getDeletedAt)) != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户名已存在");
        }
        String pwd = StringUtils.hasText(initialPassword) ? initialPassword : "123456";
        admin.setPasswordHash(encoder.encode(pwd));
        admin.setStatus("enabled");
        admin.setLoginFailCount(0);
        baseMapper.insert(admin);
        assignRoles(admin.getId(), roleIds);
        return admin.getId();
    }

    @Transactional
    public void update(SysAdmin admin, List<Long> roleIds) {
        SysAdmin exist = baseMapper.selectById(admin.getId());
        if (exist == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        admin.setUsername(null);   // username immutable
        admin.setPasswordHash(null);
        baseMapper.updateById(admin);
        if (roleIds != null) {
            assignRoles(admin.getId(), roleIds);
        }
    }

    @Transactional
    public String resetPassword(Long id) {
        SysAdmin admin = baseMapper.selectById(id);
        if (admin == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        String newPwd = randomPassword();
        SysAdmin upd = new SysAdmin();
        upd.setId(id);
        upd.setPasswordHash(encoder.encode(newPwd));
        upd.setLoginFailCount(0);
        upd.setLockedUntil(null);
        baseMapper.updateById(upd);
        return newPwd;
    }

    @Transactional
    public void setStatus(Long id, String status) {
        SysAdmin upd = new SysAdmin();
        upd.setId(id);
        upd.setStatus(status);
        baseMapper.updateById(upd);
    }

    @Transactional
    public void delete(Long id) {
        // Manual soft delete: set deleted_at = now()
        SysAdmin upd = new SysAdmin();
        upd.setId(id);
        upd.setDeletedAt(LocalDateTime.now());
        baseMapper.updateById(upd);
        adminRoleMapper.delete(new LambdaQueryWrapper<SysAdminRole>().eq(SysAdminRole::getAdminId, id));
    }

    private void assignRoles(Long adminId, List<Long> roleIds) {
        adminRoleMapper.delete(new LambdaQueryWrapper<SysAdminRole>().eq(SysAdminRole::getAdminId, adminId));
        if (roleIds == null) return;
        for (Long roleId : roleIds) {
            SysAdminRole ar = new SysAdminRole();
            ar.setAdminId(adminId);
            ar.setRoleId(roleId);
            adminRoleMapper.insert(ar);
        }
    }

    private String randomPassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random r = new java.util.Random();
        for (int i = 0; i < 8; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }
}
