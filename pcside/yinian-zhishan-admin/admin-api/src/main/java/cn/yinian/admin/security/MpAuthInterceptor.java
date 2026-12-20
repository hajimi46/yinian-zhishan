package cn.yinian.admin.security;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.Volunteer;
import cn.yinian.admin.mapper.VolunteerMapper;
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

/** 小程序接口鉴权：仅校验 /mp/** 的 mp 类型 JWT，查 volunteer 状态，写入 MpContext。 */
@Component
@RequiredArgsConstructor
public class MpAuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final VolunteerMapper volunteerMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod hm)) return true;
        if (hm.hasMethodAnnotation(MpSkipAuth.class) || hm.getBeanType().isAnnotationPresent(MpSkipAuth.class)) {
            return true;
        }
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        Claims claims;
        try {
            claims = jwtUtil.parse(header.substring(7));
        } catch (JwtException e) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        if (!jwtUtil.isMp(claims)) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        Long volunteerId = jwtUtil.getAdminId(claims); // uid 字段复用为 volunteerId
        Volunteer v = volunteerMapper.selectOne(new LambdaQueryWrapper<Volunteer>()
                .eq(Volunteer::getId, volunteerId)
                .isNull(Volunteer::getDeletedAt));
        if (v == null) {
            writeError(res, ErrorCode.UNAUTHORIZED);
            return false;
        }
        if ("disabled".equals(v.getStatus())) {
            // 明确返回 1006，小程序端会提示“账号已被停用”并清理登录态
            writeError(res, ErrorCode.ACCOUNT_DISABLED);
            return false;
        }
        if ("pending".equals(v.getStatus())) {
            writeError(res, ErrorCode.ACCOUNT_PENDING);
            return false;
        }
        if ("rejected".equals(v.getStatus())) {
            writeError(res, ErrorCode.ACCOUNT_REJECTED);
            return false;
        }
        MpContext.set(new MpContext.MpUser(v.getId(), v.getOpenid(), v.getName(), v.getPhone()));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        MpContext.clear();
    }

    private void writeError(HttpServletResponse res, ErrorCode ec) throws Exception {
        res.setStatus(200);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(objectMapper.writeValueAsString(R.fail(ec)));
    }
}
