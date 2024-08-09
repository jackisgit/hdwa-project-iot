package com.hdwa.iot.config.cloudemqx;

import com.hdwa.iot.config.CloudMqttProperties;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @auther liurs
 * @Description mqtt发送消息客户端
 * @Date 2023-08-29
 */
@Component
@Primary
public class CloudMqttSendClient {

    private static final Logger logger = LoggerFactory.getLogger(CloudMqttSendClient.class);
    public static MqttClient client;
    @Autowired
    private CloudMqttProperties cloudMqttProperties;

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
            client = new MqttClient(cloudMqttProperties.getHostUrl(), cloudMqttProperties.getClientId(), new MemoryPersistence());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setUserName(cloudMqttProperties.getUsername());
            options.setPassword(cloudMqttProperties.getPassword().toCharArray());
            options.setConnectionTimeout(cloudMqttProperties.getTimeout());
            options.setKeepAliveInterval(cloudMqttProperties.getKeepAlive());
            options.setCleanSession(cloudMqttProperties.getCleanSession());
            options.setAutomaticReconnect(cloudMqttProperties.getReconnect());
            options.setMaxInflight(1048576);
            client.connect(options);
        } catch (Exception e) {
            logger.error("云端mqtt-连接出现异常", e);
        }
    }

    /**
     * 重新连接
     */
    @Scheduled(cron = "10 0/1 * * * ?")
    public void reconnection() {
        if (client.isConnected()) {
            return;
        }
        try {
            logger.warn("==============云端mqtt-连接已经断开，开始重连");
            client.disconnect();
            client.close();
            logger.warn("==============云端mqtt-已断开之前连接");
        } catch (Exception e) {
            logger.error("云端mqtt-断开连接出现异常", e);
        }
        try {
            logger.warn("==============云端mqtt-开始重新连接");
            connect();
            logger.warn("==============云端mqtt-重连操作后客户端状态：" + client.isConnected());
        } catch (Exception e) {
            logger.error("云端mqtt-重新连接出现异常", e);
        }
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
        MqttMessage message = new MqttMessage();
        message.setQos(cloudMqttProperties.getQos());
        message.setRetained(retained);
        message.setPayload(pushMessage.getBytes());
        try {
            client.publish(topic, message);
        } catch (Exception e) {
            logger.error("发送消息出现异常", e);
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
