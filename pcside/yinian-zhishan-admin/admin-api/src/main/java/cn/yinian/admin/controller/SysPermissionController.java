package cn.yinian.admin.controller;

import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.SysPermission;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/system/permission")
@RequiredArgsConstructor
public class SysPermissionController {

    private final PermissionService permissionService;

    @GetMapping("/tree")
    @RequirePerm("system:permission:query")
    public R<List<SysPermission>> tree() {
        return R.ok(permissionService.tree());
    }
}
