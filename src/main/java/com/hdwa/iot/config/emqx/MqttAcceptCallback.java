package com.hdwa.iot.config.emqx;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.MqttProperties;
import com.hdwa.iot.service.ICovertAndSendService;
import com.hdwa.iot.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;


/**
 * @auther liurs
 * @Description mqtt接收回调类
 * @Date 2023-08-29
 */
@Slf4j
@Component
public class MqttAcceptCallback implements MqttCallbackExtended {


    private static final String PREFIX_ACK_KEY = "ACK";

    @Autowired
    @Lazy
    MqttAcceptClient mqttAcceptClient;

    @Autowired
    @Qualifier("MqttTaskExecutor")
    ThreadPoolTaskExecutor taskExecutor;

    @Autowired
    ICovertAndSendService iCovertAndSendService;
    @Autowired
    RedisUtil redisUtil;
    @Autowired
    private MqttProperties mqttProperties;
    @Value("${executor.isPoint}")
    private Boolean isPoint;

    /**
     * 客户端断开后触发
     *
     * @param throwable
     */
    @Override
    public void connectionLost(Throwable throwable) {

    }

    /**
     * 定时任务 当前线程池的基本信息
     */
    @Scheduled(initialDelay = 10000, fixedRate = 1000)
    public void pointThreadInfo() {
        if (isPoint) {
            String stringBuffer = "activeThreads: " + taskExecutor.getActiveCount() + "---" +
                    "queueSize: " + taskExecutor.getThreadPoolExecutor().getQueue().size() + "---" +
                    "completedTasks: " + taskExecutor.getThreadPoolExecutor().getCompletedTaskCount();
            log.info("threadInfo：" + stringBuffer);
        }
    }

    /**
     * 客户端收到消息触发
     *
     * @param topic       主题
     * @param mqttMessage 消息
     */
    @Override
    public void messageArrived(String topic, MqttMessage mqttMessage) {
        String stringMessage = new String(mqttMessage.getPayload(), StandardCharsets.UTF_8);
        log.debug("topic【{}】,mgs【{}】 ", topic, stringMessage);
        taskExecutor.execute(() -> {
            try {
                if (StrUtil.isNotBlank(topic)) {
                    String[] split = topic.split("/");
                    String topicName = split[2];
                    if ("report".equals(topicName)) {
                        String cloudTopic = topic.replace("project", "cloud");
                        JSONObject jsonMessage = JSON.parseObject(stringMessage);
                        String packetType = jsonMessage.getString("packet_type");
                        if ("report".equals(packetType)) {
                            //往云端、sdk、边端报警推送数据
                            iCovertAndSendService.covertAndSendMsgToMqttAndSocket(cloudTopic, jsonMessage);
                        }
                    }
                    if ("setup".equals(topicName)) {
                        JSONObject jsonMessage = JSON.parseObject(stringMessage);
                        String packetType = jsonMessage.getString("packet_type");
                        if ("pointsetack".equals(packetType)) {
                            JSONArray content = jsonMessage.getJSONArray("content");
                            if (CollectionUtil.isNotEmpty(content)) {
                                JSONObject jsonObject = content.getJSONObject(0);
                                String redisKey = String.join("-", PREFIX_ACK_KEY, jsonObject.getString("meter"), jsonObject.getString("funcid"), jsonObject.getString("value"));
                                redisUtil.set(redisKey, jsonObject, 12L);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.error("接收mqtt消息处理异常[" + topic + "]--" + mqttMessage, e);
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
            log.info("向主题：" + topic + "发送消息成功！");
        }
        try {
            MqttMessage message = token.getMessage();
            byte[] payload = message.getPayload();
            String s = new String(payload, StandardCharsets.UTF_8);
            log.info("消息的内容是：" + s);
        } catch (MqttException e) {
            e.printStackTrace();
        } catch (Exception e) {
            log.error("发布消息出现异常", e);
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
        log.info("连接emq服务器成功,开始订阅主题");
        val defaultTopic = mqttProperties.getDefaultTopic();
        if (StrUtil.isNotBlank(defaultTopic)) {
            val split = defaultTopic.split(",");
            for (String topic : split) {
                mqttAcceptClient.subscribe(topic, 1);
            }
            for (String topic : split) {
                val topic1 = mqttAcceptClient.getTopic(topic);
                log.info("【{}】成功订阅", topic1.getName());
            }
        }
    }

}

