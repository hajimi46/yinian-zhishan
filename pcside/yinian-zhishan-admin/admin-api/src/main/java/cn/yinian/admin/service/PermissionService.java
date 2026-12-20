package cn.yinian.admin.service;

import cn.yinian.admin.entity.SysPermission;
import cn.yinian.admin.mapper.SysPermissionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionService extends ServiceImpl<SysPermissionMapper, SysPermission> {

    /** Returns the full permission tree (menus + buttons), sorted. */
    public List<SysPermission> tree() {
        List<SysPermission> all = baseMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .eq(SysPermission::getStatus, "enabled")
                        .isNull(SysPermission::getDeletedAt)
                        .orderByAsc(SysPermission::getSort));
        return buildTree(all, 0L);
    }

    private List<SysPermission> buildTree(List<SysPermission> all, Long parentId) {
        return all.stream()
                .filter(p -> Objects.equals(p.getParentId(), parentId))
                .sorted(Comparator.comparing(SysPermission::getSort,
                        Comparator.nullsLast(Integer::compareTo)))
                .peek(p -> p.setChildren(buildTree(all, p.getId())))
                .collect(Collectors.toList());
    }
}
