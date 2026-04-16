package com.business.emailbusiness.config;

import javax.mail.Session;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Properties;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "spring.mail.receive")
public class EmailReceiveConfig {
    private String protocol = "imaps";
    private String host = "imap.qq.com";
    private int port = 993;
    private String username;
    private String password;
    private boolean ssl = true;
    private String defaultFolder = "INBOX";
    private int fetchSize = 50;

    @Bean
    public Session mailReceiveSession() {
        Properties props = new Properties();

        // 1. 强制使用 imaps 协议
        props.setProperty("mail.store.protocol", "imaps");

        // 2. 显式设置所有 imaps 属性，避免动态拼接出错
        props.setProperty("mail.imaps.host", host);
        props.setProperty("mail.imaps.port", String.valueOf(port));
        props.setProperty("mail.imaps.auth", "true");

        // 3. 极速连接优化：解决“Network Error”和“Timeout”
        if (ssl) {
            props.setProperty("mail.imaps.ssl.enable", "true");
            // 解决 JDK 1.8 证书信任问题，防止握手卡住
            props.setProperty("mail.imaps.ssl.trust", "*");
            props.setProperty("mail.imaps.ssl.protocols", "TLSv1.2");
            props.setProperty("mail.imaps.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.setProperty("mail.imaps.socketFactory.fallback", "false");
            props.setProperty("mail.imaps.socketFactory.port", String.valueOf(port));
        }

        // 4. 关键：将后端超时时间缩短，必须小于前端的 5000ms
        // 这样后端如果连不上会立即报错给前端，而不是让前端等死
        props.setProperty("mail.imaps.connectiontimeout", "4000"); // 4秒连接超时
        props.setProperty("mail.imaps.timeout", "4000");           // 4秒响应超时
        props.setProperty("mail.imaps.writetimeout", "4000");

        // 开启调试日志，如果还报错，请看 IntelliJ 控制台的详细输出
        props.setProperty("mail.debug", "true");

        log.info("【配置加载】准备连接 IMAP 服务器: {}:{}，用户: {}", host, port, username);

        return Session.getInstance(props);
    }
}