package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.Activity;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.ActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService service;

    @GetMapping
    @RequirePerm("activity:list:query")
    public R<PageResult<Activity>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime to) {
        return R.ok(service.page(page, size, status, keyword, from, to));
    }

    @GetMapping("/{id}")
    @RequirePerm("activity:list:query")
    public R<Activity> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    @RequirePerm("activity:edit:create")
    @OpLog(module = "活动管理", action = "新建活动", targetType = "activity")
    public R<Long> create(@RequestBody Activity a) {
        return R.ok(service.create(a));
    }

    @PutMapping("/{id}")
    @RequirePerm("activity:edit:update")
    @OpLog(module = "活动管理", action = "编辑活动", targetType = "activity")
    public R<Void> update(@PathVariable Long id, @RequestBody Activity a) {
        service.update(id, a);
        return R.ok();
    }

    @PostMapping("/{id}/publish")
    @RequirePerm("activity:publish:update")
    @OpLog(module = "活动管理", action = "发布活动", targetType = "activity")
    public R<Void> publish(@PathVariable Long id) {
        service.publish(id);
        return R.ok();
    }

    @PostMapping("/{id}/offline")
    @RequirePerm("activity:publish:update")
    @OpLog(module = "活动管理", action = "下线活动", targetType = "activity")
    public R<Void> offline(@PathVariable Long id) {
        service.offline(id);
        return R.ok();
    }

    @PostMapping("/{id}/cancel")
    @RequirePerm("activity:cancel:update")
    @OpLog(module = "活动管理", action = "取消活动", targetType = "activity")
    public R<Void> cancel(@PathVariable Long id, @RequestBody Map<String, String> body) {
        service.cancel(id, body.get("reason"));
        return R.ok();
    }

    @PostMapping("/{id}/finish")
    @RequirePerm("activity:publish:update")
    @OpLog(module = "活动管理", action = "结束活动", targetType = "activity")
    public R<Void> finish(@PathVariable Long id) {
        service.finish(id);
        return R.ok();
    }

    @PostMapping("/{id}/copy")
    @RequirePerm("activity:edit:create")
    @OpLog(module = "活动管理", action = "复制活动", targetType = "activity")
    public R<Long> copy(@PathVariable Long id) {
        return R.ok(service.copy(id));
    }

    @DeleteMapping("/{id}")
    @RequirePerm("activity:delete:delete")
    @OpLog(module = "活动管理", action = "删除活动", targetType = "activity")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    /** Manually trigger time-based status transitions (also scheduled internally). */
    @PostMapping("/auto-transition")
    @RequirePerm("activity:publish:update")
    public R<Integer> autoTransition() {
        return R.ok(service.autoTransition());
    }
}
