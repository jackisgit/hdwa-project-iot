package com.hdwa.iot.config.emqx;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.MqttProperties;
import com.hdwa.iot.service.ICovertAndSendService;
import com.hdwa.iot.utils.MqttUtil;
import com.hdwa.iot.utils.RedisUtil;
import lombok.val;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;


/**
 * @auther liurs
 * @Description mqtt接收回调类
 * @Date 2023-08-29
 */
@Component
public class MqttAcceptCallback implements MqttCallbackExtended {

    private static final Logger logger = LoggerFactory.getLogger(MqttAcceptCallback.class);

    private static final String PRERFIX_ACK_KEY = "ACK";

    @Autowired
    @Lazy
    MqttAcceptClient mqttAcceptClient;

    @Autowired
    @Qualifier("MqttTaskExecutor")
    ThreadPoolTaskExecutor taskExecutor;

    @Autowired
    ICovertAndSendService iCovertAndSendService;

    @Autowired
    private MqttProperties mqttProperties;

    @Autowired
    RedisUtil redisUtil;

    /**
     * 客户端断开后触发
     *
     * @param throwable
     */
    @Override
    public void connectionLost(Throwable throwable) {

    }

    /**
     * 客户端收到消息触发
     *
     * @param topic       主题
     * @param mqttMessage 消息
     */
    @Override
    public void messageArrived(String topic, MqttMessage mqttMessage) throws Exception {
        logger.info("开始接收消息------------");
        taskExecutor.execute(() -> {
            try {
//                String message = new String(mqttMessage.getPayload(), "gb2312");
                String stringMessage = new String(mqttMessage.getPayload(), StandardCharsets.UTF_8);
                logger.info("消息topic为【{}】,接收控制消息内容为【{}】 ", topic, stringMessage);
                if (StrUtil.isNotBlank(topic)) {
                    final val split = topic.split("/");
                    String topicName = split[2];
                    if ("report".equals(topicName)) {
                        String cloudTopic = topic.replace("project", "cloud");
                        JSONObject jsonMessage = JSON.parseObject(stringMessage);
                        String packetType = jsonMessage.getString("packet_type");
                        if ("report".equals(packetType)) {
                            //往云端、sdk、边端报警推送数据
                            iCovertAndSendService.covertAndSendMsgToMqttAndSocket(cloudTopic, jsonMessage);
                        }
                        if ("pointsetack".equals(packetType)) {
                            final val content = jsonMessage.getJSONArray("content");
                            if (CollectionUtil.isNotEmpty(content)) {
                                JSONObject jsonObject = content.getJSONObject(0);
                                String redisKey = String.join("-", PRERFIX_ACK_KEY, jsonObject.getString("meter"), jsonObject.getString("funcid"), jsonObject.getString("value"));
                                redisUtil.set(redisKey, jsonObject, 12L);
                            }
                        }
                    }
                    if ("setdown".equals(topicName)) {
                        MqttUtil.publish("project/4503050040/report","{\n" +
                                "  \"content\" : [ {\n" +
                                "    \"endtime\" : \"20230830095000\",\n" +
                                "    \"funcid\" : 8001,\n" +
                                "    \"meter\" : \"Eq450305004095cbc447ce3349d9bd7e8775027554f0\",\n" +
                                "    \"result\" : \"success\",\n" +
                                "    \"time\" : \"20230830095000\",\n" +
                                "    \"value\" : \"1.0\"\n" +
                                "  } ],\n" +
                                "  \"packet_type\" : \"pointsetack\",\n" +
                                "  \"sequence_no\" : \"8513\"\n" +
                                "}");
                    }
                    //todo setup的后续处理逻辑
                    if ("setup".equals(topicName)) {

                    }
                }
            } catch (Exception e) {
                logger.error("接收消息处理异常：", e);
            }
        });
    }

    /**
     * 发布消息成功
     *
     * @param token token
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        String[] topics = token.getTopics();
        for (String topic : topics) {
            logger.info("向主题：" + topic + "发送消息成功！");
        }
        try {
            MqttMessage message = token.getMessage();
            byte[] payload = message.getPayload();
            String s = new String(payload, "UTF-8");
            logger.info("消息的内容是：" + s);
        } catch (MqttException e) {
            e.printStackTrace();
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
    }

    /**
     * 连接emq服务器后触发
     *
     * @param b
     * @param s
     */
    @Override
    public void connectComplete(boolean b, String s) {
        logger.info("连接emq服务器成功,开始订阅主题");
        final val defaultTopic = mqttProperties.getDefaultTopic();
        if (StrUtil.isNotBlank(defaultTopic)) {
            final val split = defaultTopic.split(",");
            for (String topic : split) {
                mqttAcceptClient.subscribe(topic, 1);
            }
            for (String topic : split) {
                final val topic1 = mqttAcceptClient.getTopic(topic);
                logger.info("【{}】成功订阅", topic1.getName());
            }
        }
    }

}

