package com.qingka.minimal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebCfg implements WebMvcConfigurer {
    private final AuthGate authInterceptor;

    public WebCfg(AuthGate authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                  "/api/auth/login",
                  "/api/auth/login/**",
                  "/api/auth/refresh",
                  "/api/auth/register",
                  "/api/auth/register/send-code",
                  "/api/auth/register/**",
                  "/api/auth/forget-password",
                  "/api/auth/forget-password/**",
                  "/api/public/brand",
                  "/api/health",
                  "/api/grzx/zxcz/notify_url.php",
                  "/api/grzx/zxcz/return_url.php",
                  "/api/zxcz/public/**",
                  "/api/install/**"
                );
    }
}

