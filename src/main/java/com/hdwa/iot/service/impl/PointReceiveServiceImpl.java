package com.hdwa.iot.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.MqttProperties;
import com.hdwa.iot.entity.PointSetBatchParam;
import com.hdwa.iot.entity.PointSetParam;
import com.hdwa.iot.service.IPointReceiveService;
import com.hdwa.iot.thread.SyncPointSetThread;
import com.hdwa.iot.utils.DateUtil;
import com.hdwa.iot.utils.MqttUtil;
import com.hdwa.iot.utils.PacketNumGeneratorUtil;
import com.hdwa.iot.utils.RedisUtil;
import lombok.val;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * @author szj
 * @createTime 2023/8/30
 * @description
 */

@Service
public class PointReceiveServiceImpl implements IPointReceiveService {

    private static final Logger logger = LoggerFactory.getLogger(PointReceiveServiceImpl.class);

    private static final String PRERFIX_ACK_KEY = "ACK";

    @Autowired
    RedisUtil redisUtil;

    @Autowired
    MqttProperties mqttProperties;

    @Override
    public PointSetBatchParam syncPointreadsetBatch(PointSetBatchParam pointSetBatchParam) throws InterruptedException {
        logger.info("收到sdk的控制指令为：{}", pointSetBatchParam.toString());
        if (ObjectUtil.isEmpty(pointSetBatchParam) || ObjectUtil.isEmpty(pointSetBatchParam.getPoints())) {
            return pointSetBatchParam;
        }
        Date now = new Date();
        int count = 0;
        for (PointSetParam pointSetParam : pointSetBatchParam.getPoints()) {
            if (BooleanUtil.isTrue(pointSetParam.getVirtual())) {
                try {
                    redisUtil.set(pointSetParam.getMeter() + "-" + pointSetParam.getFuncid(), String.valueOf(pointSetParam.getData()));
                    pointSetParam.setBuilding(pointSetBatchParam.getBuilding());
                    pointreadset_virtual(pointSetParam, now);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                count++;
            }
        }
        CountDownLatch cdl = new CountDownLatch(count);
        for (PointSetParam pointSetData : pointSetBatchParam.getPoints()) {
            if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
                pointSetData.setBuilding(pointSetBatchParam.getBuilding());
                SyncPointSetThread thread = new SyncPointSetThread(pointSetData, cdl);
                thread.start();
            }
        }
        boolean waitSuccess = cdl.await(10, TimeUnit.SECONDS);
        if (!waitSuccess) {
            pointSetBatchParam.setReceivetime(DateUtil.formatDate(now));
            pointSetBatchParam.setStatus("finish:timeout");
        }
        for (PointSetParam pointSetData : pointSetBatchParam.getPoints()) {
            if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
                String redisKey = String.join("-", PRERFIX_ACK_KEY, pointSetData.getMeter(), pointSetData.getFuncid() + "", pointSetData.getData() + "");
                final val o = redisUtil.get(redisKey);
                if (ObjectUtil.isNotEmpty(o)) {
                    Map<String, Object> jsonObject = (HashMap<String, Object>) o;
                    pointSetData.setEndtime(String.valueOf(jsonObject.get("endtime")));
                    pointSetData.setStatus(String.valueOf(jsonObject.get("result")));
                }
            }
        }
        return pointSetBatchParam;
    }

    @Override
    public PointSetParam syncPointreadset(PointSetParam pointSetData) throws InterruptedException {
        pointSetData.setOperation("pointset");
        CountDownLatch cdl = new CountDownLatch(1);
        if (ObjectUtil.isNotEmpty(pointSetData) && BooleanUtil.isTrue(pointSetData.getVirtual())) {
            try {
                redisUtil.set(pointSetData.getMeter() + "-" + pointSetData.getFuncid(), String.valueOf(pointSetData.getData()));
                pointreadset_virtual(pointSetData, new Date());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
            SyncPointSetThread thread = new SyncPointSetThread(pointSetData, cdl);
            thread.start();
        }
        boolean waitSuccess = cdl.await(1, TimeUnit.SECONDS);
        if (!waitSuccess) {
            pointSetData.setReceivetime(DateUtil.formatNow());
            pointSetData.setStatus("finish:timeout");
        }
        return pointSetData;
    }

    @Override
    public PointSetBatchParam pointreadsetBatch(PointSetBatchParam pointSetBatchParam) {
        logger.info("收到sdk的控制指令为：{}", pointSetBatchParam.toString());
        if (ObjectUtil.isEmpty(pointSetBatchParam) || ObjectUtil.isEmpty(pointSetBatchParam.getPoints())) {
            return pointSetBatchParam;
        }
        for (int i = 0; i < pointSetBatchParam.getPoints().length; i++) {
            pointSetBatchParam.getPoints()[i].setOperation("pointset");
        }

        for (PointSetParam pointSetData : pointSetBatchParam.getPoints()) {
            if (ObjectUtil.isNotEmpty(pointSetData) && BooleanUtil.isTrue(pointSetData.getVirtual())) {
                try {
                    redisUtil.set(pointSetData.getMeter() + "-" + pointSetData.getFuncid(), String.valueOf(pointSetData.getData()));
                    pointSetBatchParam.setBuilding(pointSetBatchParam.getBuilding());
                    pointreadset_virtual(pointSetData, new Date());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
                pointSetData.setBuilding(pointSetBatchParam.getBuilding());
                SyncPointSetThread thread = new SyncPointSetThread(pointSetData);
                thread.start();
            }
        }
        return pointSetBatchParam;
    }

    private void pointreadset_virtual(PointSetParam pointSetData, Date curr_time) {
        pointSetData.setEndtime(DateUtil.formatDateDefault(curr_time));
        pointSetData.setStatus("finish:success");
        String sequence = "" + PacketNumGeneratorUtil.Instance().Generate();
        JSONObject pointset = new JSONObject();
        pointset.put("sequence_no", Long.parseLong(sequence));
        pointset.put("mqtt_client_id", mqttProperties.getClientId());
        pointset.put("packet_type", "reportpointset");
        JSONArray content = new JSONArray();
        JSONObject contentItem = new JSONObject();
        contentItem.put("meter", pointSetData.getMeter());
        contentItem.put("funcid", pointSetData.getFuncid());
        contentItem.put("time", DateUtil.formatNow());
        contentItem.put("value", pointSetData.getData());
        contentItem.put("endtime", curr_time == null ? null : DateUtil.formatDateDefault(curr_time));
        contentItem.put("result", "success");
        content.add(contentItem);
        pointset.put("content", content);
        MqttUtil.publish("cloud/" + mqttProperties.getBuildingId() + "/setup", pointset.toString());
    }
}
