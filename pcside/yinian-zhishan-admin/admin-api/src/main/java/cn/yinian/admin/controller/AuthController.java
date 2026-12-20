package cn.yinian.admin.controller;

import cn.yinian.admin.common.R;
import cn.yinian.admin.dto.LoginRequest;
import cn.yinian.admin.dto.LoginResponse;
import cn.yinian.admin.security.JwtUtil;
import cn.yinian.admin.security.SkipAuth;
import cn.yinian.admin.security.UserContext;
import cn.yinian.admin.service.AuthService;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    @Value("${app.version}")
    private String version;

    @SkipAuth
    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return R.ok(authService.login(req.getUsername(), req.getPassword()));
    }

    @SkipAuth
    @GetMapping("/version")
    public R<Map<String, String>> version() {
        Map<String, String> m = new HashMap<>();
        m.put("version", version);
        return R.ok(m);
    }

    @GetMapping("/me")
    public R<Map<String, Object>> me(@RequestHeader("Authorization") String header) {
        Claims claims = jwtUtil.parse(header.substring(7));
        Map<String, Object> m = new HashMap<>();
        m.put("userId", jwtUtil.getAdminId(claims));
        m.put("username", jwtUtil.getUsername(claims));
        var user = UserContext.get();
        if (user != null) {
            m.put("realName", user.getRealName());
            m.put("permissions", user.getPermissions());
            m.put("superAdmin", user.isSuperAdmin());
        }
        return R.ok(m);
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        // JWT is stateless; client discards the token. Server-side blacklist can be added later.
        return R.ok();
    }

    @SkipAuth
    @PostMapping("/refresh")
    public R<Map<String, String>> refresh(@RequestBody Map<String, String> body) {
        String token = body.get("refreshToken");
        if (token == null) {
            return R.fail(1001, "refreshToken 不能为空");
        }
        Claims claims = jwtUtil.parse(token);
        if (!"refresh".equals(claims.get("type"))) {
            return R.fail(1001, "无效的 refreshToken");
        }
        Long uid = jwtUtil.getAdminId(claims);
        String username = jwtUtil.getUsername(claims);
        Map<String, String> m = new HashMap<>();
        m.put("accessToken", jwtUtil.issueAccess(uid, username));
        return R.ok(m);
    }
}
