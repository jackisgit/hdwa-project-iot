package com.hdwa.iot.config.cloudemqx;

import com.hdwa.iot.config.CloudHuaweiMqttProperties;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 华为云云端mqtt发送客户端
 */
@Slf4j
@Component
@Qualifier("cloudHuaweiMqttSendClient")
public class CloudHuaweiMqttSendClient {

    public static MqttClient client;
    @Autowired
    private CloudHuaweiMqttProperties cloudHuaweiMqttProperties;

    /**
     * 关闭连接
     *
     * @param mqttClient
     */
    public static void disconnect(MqttClient mqttClient) {
        try {
            if (mqttClient != null) {
                mqttClient.disconnect();
            }
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    /**
     * 释放资源
     *
     * @param mqttClient
     */
    public static void close(MqttClient mqttClient) {
        try {
            if (mqttClient != null) {
                mqttClient.close();
            }
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    public MqttClient getClient() {
        return client;
    }

    public void connect() {
//        MqttClient client = null;
        try {
            client = new MqttClient(cloudHuaweiMqttProperties.getHostUrl(), cloudHuaweiMqttProperties.getClientId(), new MemoryPersistence());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setUserName(cloudHuaweiMqttProperties.getUsername());
            options.setPassword(cloudHuaweiMqttProperties.getPassword().toCharArray());
            //options.setConnectionTimeout(huaweiCloudMqttProperties.getTimeout());
            options.setKeepAliveInterval(cloudHuaweiMqttProperties.getKeepAlive());
            options.setCleanSession(cloudHuaweiMqttProperties.getCleanSession());
            options.setAutomaticReconnect(cloudHuaweiMqttProperties.getReconnect());
            options.setMaxInflight(1048576);
            client.connect(options);
        } catch (Exception e) {
            log.error("酒仙桥云端mqtt-连接出现异常", e);
        }
    }

    /**
     * 重新连接
     */
    @Scheduled(cron = "0 0/1 * * * ?")
    public void reconnection() {
        if (!client.isConnected()) {
            log.error("酒仙桥云端--mqtt连接已经断开，请检查连接");
        }
       /* if (client.isConnected()) {
            return;
        }
        try {
            log.warn("==============云端mqtt-连接已经断开，开始重连");
            client.disconnect();
            client.close();
            log.warn("==============云端mqtt-已断开之前连接");
        } catch (Exception e) {
            log.error("云端mqtt-断开连接出现异常", e);
        }
        try {
            log.warn("==============云端mqtt-开始重新连接");
            connect();
            log.warn("==============云端mqtt-重连操作后客户端状态：" + client.isConnected());
        } catch (Exception e) {
            log.error("云端mqtt-重新连接出现异常", e);
        }*/
    }

    /**
     * 发布消息
     * 主题格式： 前缀/编码/packet_type
     *
     * @param retained    是否保留
     * @param topic       主题
     * @param pushMessage 消息体
     */
    public void publish(boolean retained, String topic, String pushMessage) {
        if (client.isConnected()) {
            MqttMessage message = new MqttMessage();
            message.setQos(cloudHuaweiMqttProperties.getQos());
            message.setRetained(retained);
            message.setPayload(pushMessage.getBytes());
            try {
                client.publish(topic, message);
            } catch (Exception e) {
                log.error("酒仙桥云端mqtt发送消息出现异常：{}", e.getMessage());
            }
        }
    }

    /**
     * 发布消息
     * 主题格式： 前缀/编码/packet_type
     *
     * @param topic       主题
     * @param pushMessage 消息体
     */
    public void publish(String topic, String pushMessage) {
        this.publish(true, topic, pushMessage);
    }
}
