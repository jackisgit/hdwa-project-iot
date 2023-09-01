package com.hdwa.iot.service;

import com.alibaba.fastjson.JSONObject;

public interface ICovertAndSendService {

    /**
     * 往云端、sdk、边端报警推送数据
     * @param jsonObject
     */
    void covertAndSendMsgToMqttAndSocket(String topic, JSONObject jsonObject);

}
