package com.hdwa.iot.config;//package com.wd.iot.config;

import com.hdwa.iot.config.cloudemqx.CloudMqttAcceptClient;
import com.hdwa.iot.config.cloudemqx.CloudMqttSendClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @auther liurs
 * @Description mqtt配置类
 * @Date 2023-08-29
 */
@Configuration
public class CloudMqttConfig {

    private static final Logger logger = LoggerFactory.getLogger(CloudMqttConfig.class);

    @Autowired
    private CloudMqttAcceptClient cloudMqttAcceptClient;

    @Autowired
    private CloudMqttSendClient cloudMqttSendClient;

    /**
     * 订阅mqtt
     *
     * @return
     */
    @Bean
    public CloudMqttSendClient getCloudMqttSendClient(){
        cloudMqttSendClient.connect();
        return cloudMqttSendClient;
    }

    @Bean
    public CloudMqttAcceptClient getCloudMqttAcceptClient(){
        cloudMqttSendClient.connect();
        return cloudMqttAcceptClient;
    }

}