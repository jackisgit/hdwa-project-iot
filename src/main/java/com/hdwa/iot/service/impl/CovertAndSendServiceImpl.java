package com.hdwa.iot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.cloudemqx.CloudHuaweiMqttSendClient;
import com.hdwa.iot.config.cloudemqx.CloudMqttSendClient;
import com.hdwa.iot.service.ICovertAndSendService;
import com.hdwa.iot.utils.MqttUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * @author szj
 * @createTime 2023/8/29
 * @description 消息转换及发送
 */
@Slf4j
@Service
public class CovertAndSendServiceImpl implements ICovertAndSendService {


    @Autowired
    CloudMqttSendClient cloudMqttSendClient;

    @Autowired
    CloudHuaweiMqttSendClient cloudHuaweiMqttSendClient;

    String projectIdNoPj = System.getProperty("projectIdNoPj");

    @Override
    public void covertAndSendMsgToMqttAndSocket(String topic, JSONObject jsonObject) {
        //重新放入mqtt_client_id
        jsonObject.put("mqtt_client_id", String.format("iot-project-%s-client-0", projectIdNoPj));
        //推送给云端mqtt的数据
        try {
            cloudMqttSendClient.publish(topic, jsonObject.toString());
        } catch (Exception e) {
            log.error("推送给云端mqtt数据异常:", e);
        }

        try {
            cloudHuaweiMqttSendClient.publish(topic, jsonObject.toString());
        } catch (Exception e) {
            log.error("推送给酒仙桥云端mqtt数据异常:", e);
        }

        //通过socket推送给project-sdk
        try {
            JSONArray content = jsonObject.getJSONArray("content");
            if (CollectionUtil.isNotEmpty(content)) {
                for (int i = 0; i < content.size(); i++) {
                    JSONObject contentItem = content.getJSONObject(i);
                    String meter = contentItem.getString("meter");
                    int funcId = contentItem.getInteger("funcid");
                    String time = contentItem.getString("time");
                    String value = contentItem.getString("value");
                    String sendString = StrUtil.format("{};{};{};{}", time, meter, funcId, StringUtils.defaultString(value));
                    JSONObject msg = new JSONObject();
                    msg.put("type", "iot");
                    msg.put("data", sendString);
                    MqttUtil.sendAllMessage(msg.toJSONString());
                }
            }
        } catch (Exception e) {
            log.error("推送给project-sdk数据异常:", e);
        }
    }
}
