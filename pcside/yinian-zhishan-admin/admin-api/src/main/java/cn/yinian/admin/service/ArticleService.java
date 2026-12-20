package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Article;
import cn.yinian.admin.mapper.ArticleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleService extends ServiceImpl<ArticleMapper, Article> {

    private LambdaQueryWrapper<Article> buildQuery(String status, String keyword, String sourceType) {
        LambdaQueryWrapper<Article> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) q.eq(Article::getStatus, status);
        if (StringUtils.hasText(sourceType)) q.eq(Article::getSourceType, sourceType);
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Article::getTitle, keyword).or().like(Article::getAuthor, keyword));
        }
        q.isNull(Article::getDeletedAt)
                .orderByDesc(Article::getIsTop).orderByDesc(Article::getPublishAt).orderByDesc(Article::getId);
        return q;
    }

    public PageResult<Article> page(int page, int size, String status, String keyword, String sourceType) {
        IPage<Article> p = baseMapper.selectPage(new Page<>(page, size), buildQuery(status, keyword, sourceType));
        return PageResult.of(p, p.getRecords());
    }

    public List<Article> listForExport(String status, String keyword, String sourceType) {
        return baseMapper.selectList(buildQuery(status, keyword, sourceType));
    }

    public Article detail(Long id) {
        Article a = baseMapper.selectById(id);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return a;
    }

    @Transactional
    public Long create(Article a) {
        validate(a);
        a.setId(null);
        a.setStatus("draft");
        a.setViewCount(0);
        a.setIsTop(a.getIsTop() == null ? 0 : a.getIsTop());
        a.setPublishAt(null);
        baseMapper.insert(a);
        return a.getId();
    }

    @Transactional
    public void update(Long id, Article patch) {
        Article exist = require(id);
        validate(patch);
        patch.setId(id);
        patch.setStatus(null);
        patch.setViewCount(null);
        patch.setPublishAt(null);
        patch.setCreatedAt(null);
        patch.setDeletedAt(null);
        baseMapper.updateById(patch);
    }

    @Transactional
    public void publish(Long id) {
        Article a = require(id);
        if ("published".equals(a.getStatus())) return;
        Article u = new Article();
        u.setId(id);
        u.setStatus("published");
        u.setPublishAt(LocalDateTime.now());
        baseMapper.updateById(u);
    }

    @Transactional
    public void offline(Long id) {
        Article u = new Article();
        u.setId(id);
        u.setStatus("offline");
        baseMapper.updateById(u);
    }

    @Transactional
    public void setTop(Long id, Integer isTop) {
        Article u = new Article();
        u.setId(id);
        u.setIsTop(isTop == null ? 0 : isTop);
        baseMapper.updateById(u);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        Article u = new Article();
        u.setId(id);
        u.setDeletedAt(LocalDateTime.now());
        baseMapper.updateById(u);
    }

    @Transactional
    public void increaseView(Long id) {
        baseMapper.increaseView(id);
    }

    private void validate(Article a) {
        if (!StringUtils.hasText(a.getTitle())) throw new BizException(ErrorCode.BAD_REQUEST, "标题不能为空");
        String type = StringUtils.hasText(a.getSourceType()) ? a.getSourceType() : "original";
        if (!List.of("original", "wechat_mp").contains(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "来源类型须为原创或公众号转载");
        }
        if ("wechat_mp".equals(type)) {
            if (!StringUtils.hasText(a.getMpUrl())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "公众号转载必须填写文章链接");
            }
            try {
                URL url = new URL(a.getMpUrl());
                if (!"http".equalsIgnoreCase(url.getProtocol()) && !"https".equalsIgnoreCase(url.getProtocol())) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "文章链接须为 http/https URL");
                }
            } catch (BizException e) {
                throw e;
            } catch (Exception e) {
                throw new BizException(ErrorCode.BAD_REQUEST, "文章链接格式不正确");
            }
        }
    }

    private Article require(Long id) {
        Article a = baseMapper.selectById(id);
        if (a == null || a.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return a;
    }
}
