package cn.yinian.admin.controller;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.R;
import cn.yinian.admin.security.MpSkipAuth;
import cn.yinian.admin.service.MpService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 小程序端接口：/api/mp/**，与管理端 admin 体系鉴权隔离。 */
@RestController
@RequestMapping("/mp")
@RequiredArgsConstructor
public class MpController {

    private final MpService service;

    private static final Set<String> ALLOWED_CT = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp", "application/octet-stream");
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    /** 小程序图片上传（头像/捐赠凭证），走 mp 鉴权，无需后台权限。 */
    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BizException(ErrorCode.BAD_REQUEST, "请选择图片");
        String ct = file.getContentType();
        if (ct == null || !ALLOWED_CT.contains(ct)) throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 JPG/PNG/GIF/WEBP 图片");
        if (file.getSize() > MAX_BYTES) throw new BizException(ErrorCode.BAD_REQUEST, "图片不能超过 10MB");

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BizException(ErrorCode.INTERNAL, "图片读取失败");
        }
        // Detect real image type from magic bytes (never trust declared content type / extension alone).
        String magicExt = detectImageExt(bytes);
        if (magicExt == null) throw new BizException(ErrorCode.BAD_REQUEST, "文件内容不是有效图片");

        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String declaredExt = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
        // For octet-stream rely purely on magic bytes; for known types ensure declared ext is an image ext.
        if ("application/octet-stream".equals(ct)) {
            // magic bytes already validated; use detected extension
        } else if (!ALLOWED_EXT.contains(declaredExt)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 JPG/PNG/GIF/WEBP 图片");
        }
        String ext = "." + magicExt;

        String sub = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String filename = "mp_" + UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            // Resolve upload root to an absolute path once, independent of runtime cwd.
            Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path dir = root.resolve(sub).normalize();
            Files.createDirectories(dir);
            Files.copy(new java.io.ByteArrayInputStream(bytes), dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("url", "/api/uploads/" + sub + "/" + filename);
            r.put("filename", filename);
            return R.ok(r);
        } catch (IOException e) {
            throw new BizException(ErrorCode.INTERNAL, "图片保存失败");
        }
    }

    /** Return canonical lowercase extension from image magic bytes, or null if not a supported image. */
    private static String detectImageExt(byte[] b) {
        if (b == null || b.length < 12) return null;
        // JPEG: FF D8 FF
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) return "png";
        // GIF: GIF87a / GIF89a
        if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[5] == '9')) return "gif";
        // WEBP: RIFF....WEBP
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
        return null;
    }

    // ---------- 认证 ----------
    /** 查询手机号是否已注册（登录页前置校验）。 */
    @MpSkipAuth
    @GetMapping("/check-phone")
    public R<Map<String, Object>> checkPhone(@RequestParam("phone") String phone) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("registered", service.isPhoneRegistered(phone));
        return R.ok(r);
    }

    @MpSkipAuth
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(service.login(str(body.get("code")), str(body.get("phone")), str(body.get("name")),
                str(body.get("gender")), str(body.get("company"))));
    }

    @MpSkipAuth
    @PostMapping("/register/personal")
    public R<Map<String, Object>> registerPersonal(@RequestBody Map<String, Object> body) {
        return R.ok(service.registerPersonal(str(body.get("phone")), str(body.get("name")),
                str(body.get("gender")), str(body.get("birth")), str(body.get("identity")),
                str(body.get("jobType")), str(body.get("avatar"))));
    }

    @MpSkipAuth
    @PostMapping("/register/enterprise")
    public R<Map<String, Object>> registerEnterprise(@RequestBody Map<String, Object> body) {
        return R.ok(service.registerEnterprise(str(body.get("name")), str(body.get("companyType")),
                str(body.get("contact")), str(body.get("phone")), str(body.get("logo"))));
    }

    // ---------- 我的 ----------
    /** 轻量登录态探测：只经过拦截器校验账号状态，不查业务数据，供小程序 onShow / 轮询调用。 */
    @GetMapping("/ping")
    public R<Map<String, Object>> ping() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("status", "enabled");
        return R.ok(r);
    }

    @GetMapping("/profile")
    public R<Map<String, Object>> profile() { return R.ok(service.profile()); }

    @PostMapping("/profile")
    public R<Map<String, Object>> updateProfile(@RequestBody Map<String, Object> body) {
        return R.ok(service.updateProfile(body));
    }

    @GetMapping("/hours")
    public R<Map<String, Object>> hours() { return R.ok(service.hours()); }

    @GetMapping("/certificates")
    public R<List<Map<String, Object>>> certificates() { return R.ok(service.certificates()); }

    @GetMapping("/love")
    public R<List<Map<String, Object>>> love() { return R.ok(service.love()); }

    @PostMapping("/love")
    public R<Map<String, Object>> submitLove(@RequestBody Map<String, Object> body) {
        return R.ok(service.submitLove(str(body.get("place")), str(body.get("item")),
                str(body.get("amount")), str(body.get("image")), str(body.get("activityTime"))));
    }

    // ---------- 活动 ----------
    @GetMapping("/activities")
    public R<List<Map<String, Object>>> activities() { return R.ok(service.activities()); }

    @GetMapping("/activities/{id}")
    public R<Map<String, Object>> activity(@PathVariable Long id) { return R.ok(service.activity(id)); }

    @PostMapping("/activities/{id}/join")
    public R<Map<String, Object>> join(@PathVariable Long id) { return R.ok(service.join(id)); }

    @PostMapping("/activities/{id}/cancel")
    public R<Map<String, Object>> cancel(@PathVariable Long id) { return R.ok(service.cancel(id)); }

    @PostMapping("/activities/{id}/signin")
    public R<Map<String, Object>> signin(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        body = body == null ? new LinkedHashMap<>() : body;
        return R.ok(service.signin(id, dbl(body.get("lat")), dbl(body.get("lng"))));
    }

    // ---------- 首页 / 榜单 ----------
    @GetMapping("/home")
    public R<Map<String, Object>> home() { return R.ok(service.home()); }

    @GetMapping("/commendations")
    public R<Map<String, Object>> commendations() { return R.ok(service.commendations()); }

    @GetMapping("/enterprises/{id}")
    public R<Map<String, Object>> enterprise(@PathVariable String id) { return R.ok(service.enterprise(id)); }

    @GetMapping("/places")
    public R<List<String>> places() { return R.ok(service.places()); }

    private static String str(Object o) { return o == null ? null : String.valueOf(o); }

    private static Double dbl(Object o) {
        if (o == null) return null;
        try { return Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return null; }
    }
}
