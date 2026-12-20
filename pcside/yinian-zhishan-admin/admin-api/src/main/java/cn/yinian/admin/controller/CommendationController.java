package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.R;
import cn.yinian.admin.dto.CommendationItem;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.CommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/commendation")
@RequiredArgsConstructor
public class CommendationController {

    private final CommendationService service;

    /** Full ranking or homepage public board. */
    @GetMapping
    @RequirePerm("commendation:view:query")
    public R<List<CommendationItem>> ranking(
            @RequestParam(defaultValue = "volunteer") String subject,
            @RequestParam(required = false) String metric,
            @RequestParam(defaultValue = "false") boolean onlyPublic) {
        return R.ok(service.ranking(subject, metric, onlyPublic));
    }

    @PostMapping("/flag")
    @RequirePerm("commendation:flag:update")
    @OpLog(module = "表彰公示", action = "置顶/隐藏", targetType = "commendation")
    public R<Void> setFlag(@RequestBody Map<String, Object> body) {
        service.setFlag((String) body.get("targetType"),
                ((Number) body.get("targetId")).longValue(),
                (String) body.get("flag"));
        return R.ok();
    }

    @PostMapping("/flag/remove")
    @RequirePerm("commendation:flag:update")
    @OpLog(module = "表彰公示", action = "取消置顶/隐藏", targetType = "commendation")
    public R<Void> removeFlag(@RequestBody Map<String, Object> body) {
        service.removeFlag((String) body.get("targetType"),
                ((Number) body.get("targetId")).longValue(),
                (String) body.get("flag"));
        return R.ok();
    }
}
