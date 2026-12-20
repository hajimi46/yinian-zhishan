package cn.yinian.admin.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Unified pagination response: {list, total, page, pageSize}. */
@Data
public class PageResult<T> implements Serializable {
    private List<T> list;
    private long total;
    private long page;
    private long pageSize;

    public static <E> PageResult<E> of(IPage<?> p, List<E> list) {
        PageResult<E> r = new PageResult<>();
        r.setList(list);
        r.setTotal(p.getTotal());
        r.setPage(p.getCurrent());
        r.setPageSize(p.getSize());
        return r;
    }

    public static <E, V> PageResult<V> of(IPage<E> p, Function<E, V> converter) {
        PageResult<V> r = new PageResult<>();
        r.setList(p.getRecords().stream().map(converter).collect(Collectors.toList()));
        r.setTotal(p.getTotal());
        r.setPage(p.getCurrent());
        r.setPageSize(p.getSize());
        return r;
    }
}
