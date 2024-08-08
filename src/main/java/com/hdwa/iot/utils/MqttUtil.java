package com.hdwa.iot.utils;

import com.hdwa.iot.config.emqx.MqttSendClient;
import com.hdwa.iot.websocket.server.ChannelHandlerPool;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author szj
 * @createTime 2023/8/30
 * @description mqtt工具类
 */

@Component
public class MqttUtil {

    private static final Logger logger = LoggerFactory.getLogger(MqttUtil.class);

   private static MqttSendClient mqttSendClient;

    @Autowired
    public void set(MqttSendClient mqttSendClient) {
        this.mqttSendClient = mqttSendClient;
    }

    /**
     * 收到信息后，群发给所有channel
     * @param message
     */
    public static void sendAllMessage(String message) {
//        logger.info("推送webSocket消息【{}】", message);
        ChannelHandlerPool.getChannelGroup().writeAndFlush(new TextWebSocketFrame(message));
    }

    public static void publish(String topicName, String message) {
        mqttSendClient.publish(topicName, message);
    }
}
