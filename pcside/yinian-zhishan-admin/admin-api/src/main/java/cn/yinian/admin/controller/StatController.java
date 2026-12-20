package cn.yinian.admin.controller;

import cn.yinian.admin.common.R;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.StatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 统计分析接口：所有指标由明细表实时聚合得出。 */
@RestController
@RequestMapping("/stat")
@RequiredArgsConstructor
public class StatController {

    private final StatService service;

    /** 注册用户统计：period = day / month / year */
    @GetMapping("/user")
    @RequirePerm("stat:user:query")
    public R<Map<String, Object>> user(@RequestParam(required = false, defaultValue = "month") String period) {
        return R.ok(service.user(period));
    }

    /** 用餐老人统计 */
    @GetMapping("/elder")
    @RequirePerm("stat:elder:query")
    public R<Map<String, Object>> elder(@RequestParam(required = false, defaultValue = "month") String period) {
        return R.ok(service.elder(period));
    }

    /** 志愿者统计 */
    @GetMapping("/volunteer")
    @RequirePerm("stat:volunteer:query")
    public R<Map<String, Object>> volunteer() {
        return R.ok(service.volunteer());
    }

    /** 捐赠统计 */
    @GetMapping("/donation")
    @RequirePerm("stat:donation:query")
    public R<Map<String, Object>> donation(@RequestParam(required = false, defaultValue = "month") String period) {
        return R.ok(service.donation(period));
    }

    /** 工作台统计卡片 + 近 7 天趋势 */
    @GetMapping("/workbench")
    @RequirePerm("workbench:view:query")
    public R<Map<String, Object>> workbench() {
        return R.ok(service.workbench());
    }
}
