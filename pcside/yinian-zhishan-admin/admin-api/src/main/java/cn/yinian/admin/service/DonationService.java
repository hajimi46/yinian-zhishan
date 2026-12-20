package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.common.ErrorCode;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.entity.Donation;
import cn.yinian.admin.mapper.DonationMapper;
import cn.yinian.admin.security.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DonationService extends ServiceImpl<DonationMapper, Donation> {

    /** 审核状态机：pending → approved/rejected；approved → pending（撤销，需 reason） */
    private static final String PENDING = "pending", APPROVED = "approved", REJECTED = "rejected";

    private LambdaQueryWrapper<Donation> buildQuery(String keyword, String donorType, String auditStatus,
                                                     String itemKeyword, LocalDateTime from, LocalDateTime to,
                                                     BigDecimal minAmount, BigDecimal maxAmount) {
        LambdaQueryWrapper<Donation> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Donation::getDonorName, keyword).or().like(Donation::getDonorPhone, keyword));
        }
        if (StringUtils.hasText(donorType)) q.eq(Donation::getDonorType, donorType);
        if (StringUtils.hasText(auditStatus)) q.eq(Donation::getAuditStatus, auditStatus);
        if (StringUtils.hasText(itemKeyword)) q.like(Donation::getItemName, itemKeyword);
        if (from != null) q.ge(Donation::getOccurredAt, from);
        if (to != null) q.le(Donation::getOccurredAt, to);
        if (minAmount != null) q.ge(Donation::getAmount, minAmount);
        if (maxAmount != null) q.le(Donation::getAmount, maxAmount);
        q.isNull(Donation::getDeletedAt).orderByDesc(Donation::getOccurredAt).orderByDesc(Donation::getId);
        return q;
    }

    public PageResult<Donation> page(int page, int size, String keyword, String donorType, String auditStatus,
                                     String itemKeyword, LocalDateTime from, LocalDateTime to,
                                     BigDecimal minAmount, BigDecimal maxAmount) {
        IPage<Donation> p = baseMapper.selectPage(new Page<>(page, size),
                buildQuery(keyword, donorType, auditStatus, itemKeyword, from, to, minAmount, maxAmount));
        return PageResult.of(p, p.getRecords());
    }

    public List<Donation> listForExport(String keyword, String donorType, String auditStatus,
                                        String itemKeyword, LocalDateTime from, LocalDateTime to,
                                        BigDecimal minAmount, BigDecimal maxAmount) {
        return baseMapper.selectList(buildQuery(keyword, donorType, auditStatus, itemKeyword, from, to, minAmount, maxAmount));
    }

    public Donation detail(Long id) {
        Donation d = baseMapper.selectById(id);
        if (d == null || d.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return d;
    }

    @Transactional
    public Long create(Donation d) {
        validate(d);
        d.setId(null);
        d.setAuditStatus(PENDING);
        d.setAuditBy(null);
        d.setAuditAt(null);
        d.setAuditRemark(null);
        d.setSource(StringUtils.hasText(d.getSource()) ? d.getSource() : "admin");
        baseMapper.insert(d);
        return d.getId();
    }

    @Transactional
    public void update(Long id, Donation patch) {
        Donation exist = require(id);
        if (!PENDING.equals(exist.getAuditStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅待审核记录可编辑");
        }
        validate(patch);
        patch.setId(id);
        patch.setAuditStatus(null);
        patch.setAuditBy(null);
        patch.setAuditAt(null);
        patch.setCreatedAt(null);
        patch.setDeletedAt(null);
        baseMapper.updateById(patch);
    }

    /** 审核：approve / reject；reject 必须填理由；从 approved/rejected 可重新审核 */
    @Transactional
    public void audit(Long id, String action, String reason) {
        Donation d = require(id);
        if (!"approve".equals(action) && !"reject".equals(action)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "审核动作须为 approve 或 reject");
        }
        if ("reject".equals(action) && !StringUtils.hasText(reason)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "驳回必须填写理由");
        }
        Donation u = new Donation();
        u.setId(id);
        u.setAuditStatus("approve".equals(action) ? APPROVED : REJECTED);
        u.setAuditBy(currentAdminId());
        u.setAuditAt(LocalDateTime.now());
        u.setAuditRemark(reason);
        baseMapper.updateById(u);
    }

    /** 撤销审核：已通过 → 待审核（需二次确认由前端保证） */
    @Transactional
    public void revoke(Long id) {
        Donation d = require(id);
        if (!APPROVED.equals(d.getAuditStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅已通过记录可撤销");
        }
        Donation u = new Donation();
        u.setId(id);
        u.setAuditStatus(PENDING);
        u.setAuditBy(null);
        u.setAuditAt(null);
        u.setAuditRemark(null);
        baseMapper.updateById(u);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        Donation u = new Donation();
        u.setId(id);
        u.setDeletedAt(LocalDateTime.now());
        baseMapper.updateById(u);
    }

    private void validate(Donation d) {
        if (!List.of("personal", "enterprise", "public").contains(d.getDonorType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "捐赠人类型须为个人/企业/社会人士");
        }
        if (!StringUtils.hasText(d.getDonorName())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "捐赠人姓名不能为空");
        }
        if (d.getAmount() == null || d.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "捐赠金额不能为负");
        }
        if (d.getImages() != null && !d.getImages().isBlank()) {
            // 最多 6 张：JSON 数组粗校验
            int commas = d.getImages().length() - d.getImages().replace(",", "").length();
            if (commas > 5) throw new BizException(ErrorCode.BAD_REQUEST, "物品图片最多 6 张");
        }
    }

    private Donation require(Long id) {
        Donation d = baseMapper.selectById(id);
        if (d == null || d.getDeletedAt() != null) throw new BizException(ErrorCode.NOT_FOUND);
        return d;
    }

    private Long currentAdminId() {
        return UserContext.get() == null ? null : UserContext.get().getId();
    }
}
