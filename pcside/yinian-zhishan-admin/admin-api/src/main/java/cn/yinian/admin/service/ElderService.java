package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Elder;
import cn.yinian.admin.mapper.ElderMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ElderService extends ServiceImpl<ElderMapper, Elder> {

    public PageResult<Elder> page(int page, int size, String keyword, String community,
                                  String ageRange, String status) {
        LambdaQueryWrapper<Elder> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Elder::getName, keyword).or().like(Elder::getPhone, keyword));
        }
        if (StringUtils.hasText(community)) q.eq(Elder::getCommunity, community);
        if (StringUtils.hasText(status)) q.eq(Elder::getStatus, status);
        applyAgeFilter(q, ageRange);
        q.isNull(Elder::getDeletedAt).orderByDesc(Elder::getId);
        IPage<Elder> p = baseMapper.selectPage(new Page<>(page, size), q);
        p.getRecords().forEach(this::fillAge);
        return PageResult.of(p, p.getRecords());
    }

    private void applyAgeFilter(LambdaQueryWrapper<Elder> q, String ageRange) {
        if (!StringUtils.hasText(ageRange)) return;
        // 年龄段从 birth_date 计算；用 SQL 的 TIMESTAMPDIFF 兼容 MySQL
        switch (ageRange) {
            case "under60" -> q.apply("TIMESTAMPDIFF(YEAR, birth_date, CURDATE()) < 60");
            case "60_69" -> q.apply("TIMESTAMPDIFF(YEAR, birth_date, CURDATE()) BETWEEN 60 AND 69");
            case "70_79" -> q.apply("TIMESTAMPDIFF(YEAR, birth_date, CURDATE()) BETWEEN 70 AND 79");
            case "over80" -> q.apply("TIMESTAMPDIFF(YEAR, birth_date, CURDATE()) >= 80");
            default -> { }
        }
    }

    /** 导出用：不分页，同筛选条件 */
    public List<Elder> listForExport(String keyword, String community, String ageRange, String status) {
        LambdaQueryWrapper<Elder> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Elder::getName, keyword).or().like(Elder::getPhone, keyword));
        }
        if (StringUtils.hasText(community)) q.eq(Elder::getCommunity, community);
        if (StringUtils.hasText(status)) q.eq(Elder::getStatus, status);
        applyAgeFilter(q, ageRange);
        q.isNull(Elder::getDeletedAt).orderByDesc(Elder::getId);
        List<Elder> list = baseMapper.selectList(q);
        list.forEach(this::fillAge);
        return list;
    }

    private void fillAge(Elder e) {
        if (e.getBirthDate() != null) {
            e.setAge(Period.between(e.getBirthDate(), LocalDate.now()).getYears());
        }
    }

    public Elder detail(Long id) {
        Elder e = baseMapper.selectById(id);
        if (e == null || e.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        fillAge(e);
        return e;
    }

    @Transactional
    public Long create(Elder e) {
        e.setId(null);
        e.setStatus(StringUtils.hasText(e.getStatus()) ? e.getStatus() : "enabled");
        fillAge(e);
        baseMapper.insert(e);
        return e.getId();
    }

    @Transactional
    public void update(Long id, Elder patch) {
        require(id);
        patch.setId(id);
        patch.setCreatedAt(null);
        patch.setDeletedAt(null);
        fillAge(patch);
        baseMapper.updateById(patch);
    }

    @Transactional
    public void setStatus(Long id, String status) {
        require(id);
        Elder u = new Elder();
        u.setId(id);
        u.setStatus(status);
        baseMapper.updateById(u);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        Elder u = new Elder();
        u.setId(id);
        u.setDeletedAt(java.time.LocalDateTime.now());
        baseMapper.updateById(u);
    }

    private Elder require(Long id) {
        Elder e = baseMapper.selectById(id);
        if (e == null || e.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return e;
    }
}
