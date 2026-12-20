package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.dto.LoginResponse;
import cn.yinian.admin.entity.SysAdmin;
import cn.yinian.admin.entity.SysPermission;
import cn.yinian.admin.mapper.SysAdminMapper;
import cn.yinian.admin.mapper.SysPermissionMapper;
import cn.yinian.admin.security.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysAdminMapper adminMapper;
    private final SysPermissionMapper permissionMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    @Value("${app.security.max-login-fail:5}")
    private int maxFail;
    @Value("${app.security.lock-minutes:15}")
    private int lockMinutes;

    @Transactional
    public LoginResponse login(String username, String password) {
        SysAdmin admin = adminMapper.selectOne(
                new LambdaQueryWrapper<SysAdmin>()
                        .eq(SysAdmin::getUsername, username)
                        .isNull(SysAdmin::getDeletedAt));
        if (admin == null) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if ("disabled".equals(admin.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        // Lock check
        if (admin.getLockedUntil() != null && admin.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BizException(ErrorCode.ACCOUNT_LOCKED,
                    "账号已锁定,请于 " + admin.getLockedUntil() + " 后重试");
        }

        if (!passwordEncoder.matches(password, admin.getPasswordHash())) {
            int fails = (admin.getLoginFailCount() == null ? 0 : admin.getLoginFailCount()) + 1;
            SysAdmin upd = new SysAdmin();
            upd.setId(admin.getId());
            upd.setLoginFailCount(fails);
            if (fails >= maxFail) {
                upd.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));
                upd.setLoginFailCount(0);
                adminMapper.updateById(upd);
                throw new BizException(ErrorCode.ACCOUNT_LOCKED,
                        "密码错误次数过多,账号锁定 " + lockMinutes + " 分钟");
            }
            adminMapper.updateById(upd);
            throw new BizException(ErrorCode.LOGIN_FAILED, "用户名或密码错误,剩余 " + (maxFail - fails) + " 次机会");
        }

        // Success: reset fail counters + last login
        SysAdmin upd = new SysAdmin();
        upd.setId(admin.getId());
        upd.setLoginFailCount(0);
        upd.setLockedUntil(null);
        upd.setLastLoginAt(LocalDateTime.now());
        adminMapper.updateById(upd);

        List<String> roleCodes = adminMapper.selectRoleCodes(admin.getId());
        Set<String> permCodes = new HashSet<>(adminMapper.selectPermissionCodes(admin.getId()));
        boolean superAdmin = roleCodes.contains("super_admin");
        if (superAdmin) {
            // super admin implicitly owns all permissions
            permCodes = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                            .isNull(SysPermission::getDeletedAt))
                    .stream().map(SysPermission::getCode).collect(Collectors.toSet());
        }

        List<SysPermission> all = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .eq(SysPermission::getStatus, "enabled")
                        .isNull(SysPermission::getDeletedAt)
                        .orderByAsc(SysPermission::getSort));
        List<LoginResponse.MenuNode> menus = buildMenuTree(all, 0L, permCodes);

        String access = jwtUtil.issueAccess(admin.getId(), admin.getUsername());
        String refresh = jwtUtil.issueRefresh(admin.getId(), admin.getUsername());
        return new LoginResponse(access, refresh, admin.getId(), admin.getUsername(),
                admin.getRealName(), menus, permCodes, superAdmin);
    }

    private List<LoginResponse.MenuNode> buildMenuTree(List<SysPermission> all, Long parentId,
                                                       Set<String> permCodes) {
        return all.stream()
                .filter(p -> Objects.equals(p.getParentId(), parentId))
                .filter(p -> "menu".equals(p.getType()))
                // 只保留用户有权限的菜单：自身有权限，或其后代（含 button 权限）有权限
                .filter(p -> hasPermissionInSubtree(all, p.getId(), permCodes))
                .sorted(Comparator.comparing(SysPermission::getSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .map(p -> new LoginResponse.MenuNode(p.getId(), p.getName(), p.getCode(),
                        p.getPath(), p.getIcon(), p.getType(), p.getSort(),
                        buildMenuTree(all, p.getId(), permCodes)))
                .collect(Collectors.toList());
    }

    /** 节点自身或其任意后代是否拥有权限（超管 permCodes 为全量，天然全部通过） */
    private boolean hasPermissionInSubtree(List<SysPermission> all, Long nodeId, Set<String> permCodes) {
        SysPermission self = all.stream()
                .filter(p -> Objects.equals(p.getId(), nodeId))
                .findFirst().orElse(null);
        if (self != null && permCodes.contains(self.getCode())) {
            return true;
        }
        return all.stream()
                .filter(p -> Objects.equals(p.getParentId(), nodeId))
                .anyMatch(child -> hasPermissionInSubtree(all, child.getId(), permCodes));
    }
}
