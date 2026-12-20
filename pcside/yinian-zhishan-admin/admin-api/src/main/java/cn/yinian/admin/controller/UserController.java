package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.dto.EnterpriseVO;
import cn.yinian.admin.dto.VolunteerVO;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @GetMapping("/volunteer")
    @RequirePerm("user:volunteer:query")
    public R<PageResult<VolunteerVO>> volunteers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return R.ok(service.volunteerPage(page, size, keyword, status));
    }

    @GetMapping("/enterprise")
    @RequirePerm("user:enterprise:query")
    public R<PageResult<EnterpriseVO>> enterprises(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return R.ok(service.enterprisePage(page, size, keyword, status));
    }

    /** 启用/停用志愿者档案。 */
    @PostMapping("/volunteer/{id}/status")
    @RequirePerm("user:volunteer:update")
    @OpLog(module = "用户档案", action = "志愿者启停用", targetType = "volunteer")
    public R<Void> setVolunteerStatus(@PathVariable Long id, @RequestParam String status) {
        service.setStatus("volunteer", id, status);
        return R.ok();
    }

    /** 启用/停用企业档案。 */
    @PostMapping("/enterprise/{id}/status")
    @RequirePerm("user:enterprise:update")
    @OpLog(module = "用户档案", action = "企业启停用", targetType = "enterprise")
    public R<Void> setEnterpriseStatus(@PathVariable Long id, @RequestParam String status) {
        service.setStatus("enterprise", id, status);
        return R.ok();
    }
}
