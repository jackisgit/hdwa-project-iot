package com.hdwa.iot.config;//package com.wd.iot.config;

import com.hdwa.iot.config.cloudemqx.CloudHuaweiMqttSendClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @auther liurs
 * @Description mqtt配置类
 * @Date 2023-08-29
 */
@Configuration
public class CloudHuaweiMqttConfig {

    @Autowired
    private CloudHuaweiMqttSendClient cloudHuaweiMqttSendClient;

    /**
     * 订阅mqtt
     *
     * @return
     */
    @Bean
    public CloudHuaweiMqttSendClient getHuaweiCloudMqttSendClient() {
        cloudHuaweiMqttSendClient.connect();
        return cloudHuaweiMqttSendClient;
    }


}