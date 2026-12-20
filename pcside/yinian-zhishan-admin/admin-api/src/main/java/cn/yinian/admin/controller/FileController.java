package cn.yinian.admin.controller;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.R;
import cn.yinian.admin.security.RequirePerm;
import lombok.extern.slf4j.Slf4j;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 本地图片上传：保存到 uploads/yyyy/MM/ 下，通过 /api/uploads/** 静态映射访问。 */
@Slf4j
@RestController
@RequestMapping("/file")
public class FileController {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/gif", "image/webp");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    /** 上传图片，返回 {url, filename}。 */
    @PostMapping("/upload")
    @RequirePerm("activity:edit:create")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BizException(ErrorCode.BAD_REQUEST, "请选择图片");
        String ct = file.getContentType();
        if (ct == null || !ALLOWED.contains(ct)) throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 JPG/PNG/GIF/WEBP 图片");
        if (file.getSize() > MAX_BYTES) throw new BizException(ErrorCode.BAD_REQUEST, "图片不能超过 5MB");

        String ext = switch (ct) {
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String sub = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            Path dir = Paths.get(uploadDir, sub).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("filename", filename);
            result.put("url", "/api/uploads/" + sub + "/" + filename);
            return R.ok(result);
        } catch (IOException e) {
            log.error("upload image failed", e);
            throw new BizException(ErrorCode.INTERNAL, "图片保存失败");
        }
    }
}
