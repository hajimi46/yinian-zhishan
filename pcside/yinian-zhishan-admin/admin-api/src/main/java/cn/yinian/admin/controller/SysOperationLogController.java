package cn.yinian.admin.controller;

import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.SysOperationLog;
import cn.yinian.admin.mapper.SysOperationLogMapper;
import cn.yinian.admin.security.RequirePerm;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/log")
@RequiredArgsConstructor
public class SysOperationLogController {

    private final SysOperationLogMapper logMapper;

    @GetMapping
    @RequirePerm("system:log:query")
    public R<PageResult<SysOperationLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) Long adminId) {
        LambdaQueryWrapper<SysOperationLog> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(module)) q.like(SysOperationLog::getModule, module);
        if (adminId != null) q.eq(SysOperationLog::getAdminId, adminId);
        q.orderByDesc(SysOperationLog::getId);
        IPage<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size), q);
        return R.ok(PageResult.of(p, p.getRecords()));
    }
}
