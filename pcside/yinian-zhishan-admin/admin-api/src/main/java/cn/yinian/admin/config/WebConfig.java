package cn.yinian.admin.config;

import cn.yinian.admin.security.AuthInterceptor;
import cn.yinian.admin.security.MpAuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;
    private final MpAuthInterceptor mpAuthInterceptor;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 小程序接口走独立鉴权（openid/JWT），与管理端 admin 体系完全隔离
        registry.addInterceptor(mpAuthInterceptor)
                .addPathPatterns("/mp/**");
        // 管理端：排除小程序路径，避免两套鉴权互相干扰
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/error", "/uploads/**", "/mp/**");
    }

    /** 暴露上传的图片：/api/uploads/** -> uploads 目录。图片为公开资源，不拦截。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
