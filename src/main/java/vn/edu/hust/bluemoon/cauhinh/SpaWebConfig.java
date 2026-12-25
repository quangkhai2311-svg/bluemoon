package vn.edu.hust.bluemoon.cauhinh;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Phục vụ giao diện React SPA khi đóng gói bản standalone ({@code -Pstandalone} chép {@code frontend/dist} vào {@code static/}).
 * Khi chạy sau Nginx (không có {@code static/index.html}), mọi đường dẫn không tồn tại vẫn trả 404 như cũ.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        if (resourcePath.equals("api") || resourcePath.startsWith("api/")
                                || resourcePath.equals("actuator") || resourcePath.startsWith("actuator/")
                                || resourcePath.startsWith("error")
                                || resourcePath.contains(".")) {
                            return null;
                        }
                        Resource index = new ClassPathResource("static/index.html");
                        return index.exists() && index.isReadable() ? index : null;
                    }
                });
    }
}
