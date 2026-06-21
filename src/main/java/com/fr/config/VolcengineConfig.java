package com.fr.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 火山引擎 API 配置类
 * 读取 application.yml 中 volcengine.api 开头的配置项
 */
@Component
@ConfigurationProperties(prefix = "volcengine.api")
public class VolcengineConfig {

    /** API 密钥 */
    private String key;

    /** API 请求地址 */
    private String url;

    /** 模型名称或推理接入点 ID */
    private String model;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }
}