package cl.duoc.backend.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
@Configuration
public class SwaggerAssets implements WebMvcConfigurer {
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry){registry.addResourceHandler("/api/swagger-assets/**").addResourceLocations("classpath:/META-INF/resources/webjars/swagger-ui/5.36.0/");}
}
