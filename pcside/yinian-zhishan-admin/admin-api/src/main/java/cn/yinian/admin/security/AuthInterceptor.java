package cn.yinian.admin.security;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.SysAdmin;
import cn.yinian.admin.mapper.SysAdminMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Authenticates JWT on every protected request and enforces @RequirePerm. */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysAdminMapper adminMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        // Skip endpoints annotated with @SkipAuth
        if (hm.hasMethodAnnotation(SkipAuth.class) || hm.getBeanType().isAnnotationPresent(SkipAuth.class)) {
            return true;
        }

        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        String token = header.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.parse(token);
        } catch (JwtException e) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        // 严格隔离：拒绝小程序 token（type=mp），仅接受管理端 access token
        if (jwtUtil.isMp(claims) || !"access".equals(claims.get("type"))) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        Long adminId = jwtUtil.getAdminId(claims);
        SysAdmin admin = adminMapper.selectOne(
                new LambdaQueryWrapper<SysAdmin>()
                        .eq(SysAdmin::getId, adminId)
                        .isNull(SysAdmin::getDeletedAt)
                        .select(SysAdmin::getId, SysAdmin::getUsername, SysAdmin::getRealName,
                                SysAdmin::getStatus, SysAdmin::getDeletedAt));
        if (admin == null || "disabled".equals(admin.getStatus())) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }

        Set<String> perms = new HashSet<>(adminMapper.selectPermissionCodes(adminId));
        List<String> roles = adminMapper.selectRoleCodes(adminId);
        boolean superAdmin = roles.contains("super_admin");
        LoginUser user = new LoginUser(admin.getId(), admin.getUsername(), admin.getRealName(),
                perms, new HashSet<>(), superAdmin);
        UserContext.set(user);

        // Permission check
        RequirePerm rp = hm.getMethodAnnotation(RequirePerm.class);
        if (rp != null && !superAdmin && !perms.contains(rp.value())) {
            UserContext.clear();
            writeError(res, ErrorCode.FORBIDDEN);
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeError(HttpServletResponse res, ErrorCode ec) throws Exception {
        res.setStatus(200);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(objectMapper.writeValueAsString(R.fail(ec)));
    }
}
