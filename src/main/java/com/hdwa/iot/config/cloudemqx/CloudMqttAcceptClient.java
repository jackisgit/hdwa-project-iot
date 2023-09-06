package com.hdwa.iot.config.cloudemqx;

import com.hdwa.iot.config.CloudMqttProperties;
import lombok.val;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttTopic;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @auther liurs
 * @Description mqtt接收消息客户端
 * @Date 2023-08-29
 */
@Component
public class CloudMqttAcceptClient {

    private static final Logger logger = LoggerFactory.getLogger( CloudMqttAcceptClient.class);

    @Autowired
    private CloudMqttAcceptCallback cloudMqttAcceptCallback;

    @Autowired
    private CloudMqttProperties cloudMqttProperties;

    public static MqttClient client;

    private static MqttClient getClient() {
        return client;
    }

    private static void setClient(MqttClient client) {
         CloudMqttAcceptClient.client = client;
    }

    /**
     * 客户端连接
     */
    public void connect() {
        MqttClient client;
        try {
            client = new MqttClient(cloudMqttProperties.getHostUrl(), cloudMqttProperties.getClientId(), new MemoryPersistence());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setUserName(cloudMqttProperties.getUsername());
            options.setPassword(cloudMqttProperties.getPassword().toCharArray());
            options.setConnectionTimeout(cloudMqttProperties.getTimeout());
            options.setKeepAliveInterval(cloudMqttProperties.getKeepAlive());
            options.setAutomaticReconnect(cloudMqttProperties.getReconnect());
            options.setCleanSession(cloudMqttProperties.getCleanSession());
             CloudMqttAcceptClient.setClient(client);
            try {
                // 设置回调
                client.setCallback(cloudMqttAcceptCallback);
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
    public void reconnection() {
        try {
            client.connect();
        } catch (MqttException e) {
            e.printStackTrace();
        }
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
        logger.info("==============开始取消订阅主题==============" + topic);
        try {
            client.unsubscribe(topic);
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    /**
     * 取消订阅某个主题
     *
     * @param topic
     */
    public MqttTopic getTopic(String topic) {
        final val topic1 = client.getTopic(topic);
        return topic1;
    }
}

