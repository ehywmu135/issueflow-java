package com.att.tdp.issueflow.demo;

import com.att.tdp.issueflow.exception.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Blocks actions that would let one visitor break the public demo for others:
 * changing user accounts and storing files on the server. Active only in the demo profile.
 */
@Configuration
@Profile("demo")
public class DemoGuardConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ReadOnlyInterceptor())
                .addPathPatterns("/users/**", "/tickets/*/attachments/**");
    }

    private static class ReadOnlyInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            if (!"GET".equals(request.getMethod()) && !"HEAD".equals(request.getMethod())) {
                throw new ForbiddenException("Disabled in the public demo");
            }
            return true;
        }
    }
}
