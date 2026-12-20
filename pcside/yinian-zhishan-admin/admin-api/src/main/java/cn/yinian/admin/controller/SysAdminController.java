package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.SysAdmin;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/admin")
@RequiredArgsConstructor
public class SysAdminController {

    private final AdminService adminService;

    @GetMapping
    @RequirePerm("system:admin:query")
    public R<PageResult<SysAdmin>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String roleId,
            @RequestParam(required = false) String status) {
        return R.ok(adminService.page(page, size, keyword, roleId, status));
    }

    @PostMapping
    @RequirePerm("system:admin:update")
    @OpLog(module = "账号管理", action = "新增账号", targetType = "sys_admin")
    public R<Long> create(@RequestBody Map<String, Object> body) {
        SysAdmin admin = new SysAdmin();
        admin.setUsername((String) body.get("username"));
        admin.setRealName((String) body.get("realName"));
        admin.setPhone((String) body.get("phone"));
        admin.setRemark((String) body.get("remark"));
        String pwd = (String) body.get("initialPassword");
        @SuppressWarnings("unchecked")
        List<Long> roleIds = body.get("roleIds") == null ? List.of()
                : ((List<Number>) body.get("roleIds")).stream().map(Number::longValue).toList();
        return R.ok(adminService.create(admin, roleIds, pwd));
    }

    @PutMapping("/{id}")
    @RequirePerm("system:admin:update")
    @OpLog(module = "账号管理", action = "编辑账号", targetType = "sys_admin")
    public R<Void> update(@PathVariable Long id, @RequestBody SysAdmin admin) {
        admin.setId(id);
        adminService.update(admin, admin.getRoleIds());
        return R.ok();
    }

    @PostMapping("/{id}/reset-password")
    @RequirePerm("system:admin:update")
    @OpLog(module = "账号管理", action = "重置密码", targetType = "sys_admin")
    public R<String> resetPassword(@PathVariable Long id) {
        return R.ok(adminService.resetPassword(id));
    }

    @PostMapping("/{id}/status")
    @RequirePerm("system:admin:update")
    @OpLog(module = "账号管理", action = "启禁用账号", targetType = "sys_admin")
    public R<Void> setStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.setStatus(id, body.get("status"));
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("system:admin:update")
    @OpLog(module = "账号管理", action = "删除账号", targetType = "sys_admin")
    public R<Void> delete(@PathVariable Long id) {
        adminService.delete(id);
        return R.ok();
    }
}
