package cn.yinian.admin.aspect;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.entity.SysOperationLog;
import cn.yinian.admin.mapper.SysOperationLogMapper;
import cn.yinian.admin.security.LoginUser;
import cn.yinian.admin.security.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/** Writes an operation log for each @OpLog endpoint invocation. */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OpLogAspect {

    private final SysOperationLogMapper logMapper;

    @Around("@annotation(opLog)")
    public Object around(ProceedingJoinPoint pjp, OpLog opLog) throws Throwable {
        Object result = null;
        Throwable error = null;
        try {
            result = pjp.proceed();
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            try {
                write(opLog, pjp, error == null);
            } catch (Exception e) {
                log.warn("Failed to write operation log", e);
            }
        }
        return result;
    }

    private void write(OpLog opLog, ProceedingJoinPoint pjp, boolean success) {
        SysOperationLog entity = new SysOperationLog();
        LoginUser user = UserContext.get();
        if (user != null) {
            entity.setAdminId(user.getId());
        }
        entity.setModule(opLog.module());
        entity.setAction(opLog.action() + (success ? "" : "(failed)"));
        entity.setTargetType(opLog.targetType());
        Object[] args = pjp.getArgs();
        if (args != null && args.length > 0 && args[0] != null) {
            String s = String.valueOf(args[0]);
            entity.setAfterJson(s.length() > 500 ? s.substring(0, 500) : s);
        }
        HttpServletRequest req = currentRequest();
        if (req != null) {
            entity.setIp(req.getRemoteAddr());
            String ua = req.getHeader("User-Agent");
            entity.setUa(ua != null && ua.length() > 500 ? ua.substring(0, 500) : ua);
        }
        entity.setCreatedAt(LocalDateTime.now());
        logMapper.insert(entity);
    }

    private HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }
}
