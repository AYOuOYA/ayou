package com.business.emailbusiness.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * 跨域与静态资源映射配置 - 优化加固版
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${email.attachment-path:./attachments}")
    private String attachmentPath;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 针对所有路径应用跨域策略
        registry.addMapping("/**")
                // 允许所有来源模式。配合 allowCredentials(true) 时，必须使用 allowedOriginPatterns
                .allowedOriginPatterns("*")
                // 确保涵盖了我们商机管理用到的所有 HTTP 方法
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                // 允许所有请求头，防止自定义 Header 导致 OPTIONS 预检失败
                .allowedHeaders("*")
                // 允许发送 Cookie 等凭证信息
                .allowCredentials(true)
                // 预检请求有效期设为 1 小时，减少 OPTIONS 请求频次，提升商机看板操作流畅度
                .maxAge(3600);
    }

    /**
     * 静态资源映射逻辑
     * 将 URL 中的 /attachments/** 映射到磁盘物理路径
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        File file = new File(attachmentPath);
        if (!file.exists()) {
            file.mkdirs(); // 自动创建附件目录，防止启动时报错
        }

        String absolutePath = file.getAbsolutePath();

        // 核心修复：处理 Windows 和 Linux 的文件协议前缀差异
        // Windows 下路径通常以 C:\ 开头，需要 file:///
        String prefix = "file:";
        if (!absolutePath.startsWith("/")) {
            prefix = "file:///";
        }

        // 规范化路径结尾，防止资源找不到
        String pathPattern = prefix + absolutePath.replace("\\", "/") + "/";

        registry.addResourceHandler("/attachments/**")
                .addResourceLocations(pathPattern)
                .setCachePeriod(3600); // 增加缓存配置，优化附件加载速度
    }
}