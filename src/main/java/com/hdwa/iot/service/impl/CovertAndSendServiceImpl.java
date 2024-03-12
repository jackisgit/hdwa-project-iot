package com.hdwa.iot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.cloudemqx.CloudMqttSendClient;
import com.hdwa.iot.service.ICovertAndSendService;
import com.hdwa.iot.utils.MqttUtil;
import lombok.val;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * @author szj
 * @createTime 2023/8/29
 * @description 消息转换及发送
 */
@Service
public class CovertAndSendServiceImpl implements ICovertAndSendService {

    private static final Logger logger = LoggerFactory.getLogger(CovertAndSendServiceImpl.class);

    @Autowired
    CloudMqttSendClient cloudMqttSendClient;

    @Override
    public void covertAndSendMsgToMqttAndSocket(String topic, JSONObject jsonObject) {
        try {
            String projectIdNoP = System.getProperty("projectIdNoPj");
            String clientId = String.format("iot-project-%s-client-0", projectIdNoP);
            //重新放入mqtt_client_id
            jsonObject.put("mqtt_client_id", clientId);
            //推送给mqtt的数据不需要处理 直接推送
            cloudMqttSendClient.publish(topic, jsonObject.toString());
            //通过socket推送的数据需要处理一下
            if (ObjectUtil.isNotEmpty(jsonObject)) {
                val content = jsonObject.getJSONArray("content");
                if (CollectionUtil.isNotEmpty(content)) {
                    for (int i = 0; i < content.size(); i++) {
                        JSONObject contentItem = content.getJSONObject(i);
                        val meter = contentItem.getString("meter");
                        val funcId = contentItem.getInteger("funcid");
                        val time = contentItem.getString("time");
                        val value = contentItem.getString("value");
                        String sendString = StrUtil.format("{};{};{};{}", time, meter, funcId, StringUtils.defaultString(value));
                        JSONObject msg = new JSONObject();
                        msg.put("type", "iot");
                        msg.put("data", sendString);
                        MqttUtil.sendAllMessage(msg.toJSONString());
                    }
                }
                if (jsonObject.toString().contains("Eq4401830001b3e8d64bccb444c581c4cb23c140996f")) {
                    logger.warn(jsonObject.toString());
                }
            }
        } catch (Exception e) {
            logger.error("发送采集数据异常:", e);
        }
    }
}
