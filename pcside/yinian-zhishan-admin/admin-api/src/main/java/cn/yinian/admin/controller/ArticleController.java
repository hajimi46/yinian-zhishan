package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.Article;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.ArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService service;

    @GetMapping
    @RequirePerm("article:list:query")
    public R<PageResult<Article>> page(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String sourceType) {
        return R.ok(service.page(page, size, status, keyword, sourceType));
    }

    @GetMapping("/{id}")
    @RequirePerm("article:list:query")
    public R<Article> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    @RequirePerm("article:edit:create")
    @OpLog(module = "资讯", action = "新增", targetType = "article")
    public R<Long> create(@RequestBody Article a) {
        return R.ok(service.create(a));
    }

    @PutMapping("/{id}")
    @RequirePerm("article:edit:update")
    @OpLog(module = "资讯", action = "编辑", targetType = "article")
    public R<Void> update(@PathVariable Long id, @RequestBody Article a) {
        service.update(id, a);
        return R.ok();
    }

    @PostMapping("/{id}/publish")
    @RequirePerm("article:publish:update")
    @OpLog(module = "资讯", action = "发布", targetType = "article")
    public R<Void> publish(@PathVariable Long id) {
        service.publish(id);
        return R.ok();
    }

    @PostMapping("/{id}/offline")
    @RequirePerm("article:publish:update")
    @OpLog(module = "资讯", action = "下线", targetType = "article")
    public R<Void> offline(@PathVariable Long id) {
        service.offline(id);
        return R.ok();
    }

    @PostMapping("/{id}/top")
    @RequirePerm("article:publish:update")
    @OpLog(module = "资讯", action = "置顶", targetType = "article")
    public R<Void> setTop(@PathVariable Long id, @RequestParam(defaultValue = "0") Integer isTop) {
        service.setTop(id, isTop);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("article:delete:delete")
    @OpLog(module = "资讯", action = "删除", targetType = "article")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    @PostMapping("/{id}/view")
    public R<Void> increaseView(@PathVariable Long id) {
        service.increaseView(id);
        return R.ok();
    }
}
