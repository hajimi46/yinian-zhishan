package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.SysRole;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/system/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final RoleService roleService;

    @GetMapping
    @RequirePerm("system:role:query")
    public R<PageResult<SysRole>> list(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return R.ok(roleService.page(page, size));
    }

    @GetMapping("/all")
    @RequirePerm("system:role:query")
    public R<List<SysRole>> all() {
        return R.ok(roleService.listAll());
    }

    @PostMapping
    @RequirePerm("system:role:update")
    @OpLog(module = "角色管理", action = "新增角色", targetType = "sys_role")
    public R<Long> create(@RequestBody SysRole role) {
        return R.ok(roleService.create(role, role.getPermissionIds()));
    }

    @PutMapping("/{id}")
    @RequirePerm("system:role:update")
    @OpLog(module = "角色管理", action = "编辑角色", targetType = "sys_role")
    public R<Void> update(@PathVariable Long id, @RequestBody SysRole role) {
        role.setId(id);
        roleService.update(role, role.getPermissionIds());
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("system:role:update")
    @OpLog(module = "角色管理", action = "删除角色", targetType = "sys_role")
    public R<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }
}
