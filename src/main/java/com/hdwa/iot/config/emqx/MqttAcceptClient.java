package com.hdwa.iot.config.emqx;

import com.hdwa.iot.config.MqttProperties;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttTopic;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @auther liurs
 * @Description mqtt接收消息客户端
 * @Date 2023-08-29
 */
@Slf4j
@Component
public class MqttAcceptClient {

    public static MqttClient client;
    @Autowired
    private MqttAcceptCallback mqttAcceptCallback;
    @Autowired
    private MqttProperties mqttProperties;

    private static MqttClient getClient() {
        return client;
    }

    private static void setClient(MqttClient client) {
        MqttAcceptClient.client = client;
    }

    /**
     * 客户端连接
     */
    public void connect() {
        MqttClient client;
        try {
            client = new MqttClient(mqttProperties.getHostUrl(), mqttProperties.getClientId(), new MemoryPersistence());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setUserName(mqttProperties.getUsername());
            options.setPassword(mqttProperties.getPassword().toCharArray());
            //options.setConnectionTimeout(mqttProperties.getTimeout());
            options.setKeepAliveInterval(mqttProperties.getKeepAlive());
            options.setAutomaticReconnect(mqttProperties.getReconnect());
            options.setCleanSession(mqttProperties.getCleanSession());
            MqttAcceptClient.setClient(client);
            try {
                // 设置回调
                client.setCallback(mqttAcceptCallback);
                client.connect(options);
            } catch (Exception e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 重新连接
     */
    @Scheduled(cron = "0 0/1 * * * ?")
    public void reconnection() {
        if (!client.isConnected()) {
            log.error("边端--mqtt连接已经断开，请检查连接");
        }
       /* if (client.isConnected()) {
            return;
        }
        try {
            log.warn("==============边端mqtt-连接已经断开，开始重连");
            client.disconnect();
            client.close();
            log.warn("==============边端mqtt-已断开之前连接");
        } catch (Exception e) {
            log.error("边端mqtt-断开连接出现异常", e);
        }
        try {
            log.warn("==============边端mqtt-开始重新连接");
            connect();
            log.warn("==============边端mqtt-重连操作后客户端状态：" + client.isConnected());
        } catch (Exception e) {
            log.error("边端mqtt-重新连接出现异常", e);
        }*/
    }

    /**
     * 订阅某个主题
     *
     * @param topic 主题
     * @param qos   连接方式
     */
    public void subscribe(String topic, int qos) {
        try {
            client.subscribe(topic, qos);
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    /**
     * 取消订阅某个主题
     *
     * @param topic
     */
    public void unsubscribe(String topic) {
        log.info("==============开始取消订阅主题==============" + topic);
        try {
            client.unsubscribe(topic);
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    /**
     * 取消订阅某个主题
     * if (client.isConnected()) {
     * return;
     * }
     *
     * @param topic
     */
    public MqttTopic getTopic(String topic) {
        final val topic1 = client.getTopic(topic);
        return topic1;
    }
}

