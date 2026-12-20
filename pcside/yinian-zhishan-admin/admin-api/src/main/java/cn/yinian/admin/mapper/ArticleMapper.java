package cn.yinian.admin.mapper;

import cn.yinian.admin.entity.Article;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
    @Update("UPDATE article SET view_count = view_count + 1 WHERE id = #{id} AND deleted_at IS NULL")
    int increaseView(@Param("id") Long id);
}
