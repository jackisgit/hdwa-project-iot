package com.hdwa.iot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.thread.ExecutorBuilder;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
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
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;

/**
 * @author szj
 * @createTime 2023/8/30
 * @description
 */

@Service
public class PointReceiveServiceImpl implements IPointReceiveService {

    private static final Logger logger = LoggerFactory.getLogger(PointReceiveServiceImpl.class);

    private static final String PREFIX_ACK_KEY = "ACK";

    @Autowired
    RedisUtil redisUtil;

    @Autowired
    MqttProperties mqttProperties;

    ExecutorService executor = ExecutorBuilder.create()
            .setCorePoolSize(10)
            .setMaxPoolSize(20)
            .setWorkQueue(new LinkedBlockingQueue<>(1000))
            .setHandler(new ThreadPoolExecutor.AbortPolicy())
            .build();

    @Override
    public PointSetBatchParam syncPointreadsetBatch(PointSetBatchParam pointSetBatchParam) throws InterruptedException {
        logger.warn("syncPointreadsetBatch-收到sdk的控制指令：{}", pointSetBatchParam.toString());
        if (ObjectUtil.isEmpty(pointSetBatchParam) || ObjectUtil.isEmpty(pointSetBatchParam.getPoints())) {
            return pointSetBatchParam;
        }
        Date now = new Date();
        int count = 0;
        for (PointSetParam pointSetParam : pointSetBatchParam.getPoints()) {
            if (BooleanUtil.isTrue(pointSetParam.getVirtual())) {
                try {
                    redisUtil.set(pointSetParam.getMeter() + "-" + pointSetParam.getFuncid(), pointSetParam.getData());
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
                executor.submit(thread);
            }
        }
        boolean waitSuccess = cdl.await(10, TimeUnit.SECONDS);
        if (!waitSuccess) {
            pointSetBatchParam.setReceivetime(DateUtil.formatDate(now));
            pointSetBatchParam.setStatus("finish:timeout");
        }
        for (PointSetParam pointSetData : pointSetBatchParam.getPoints()) {
            if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
                String redisKey = String.join("-", PREFIX_ACK_KEY, pointSetData.getMeter(), pointSetData.getFuncid() + "", pointSetData.getData() + "");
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
        logger.warn("syncPointreadset-收到sdk的控制指令：{}", pointSetData);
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
            executor.submit(thread);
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
        logger.warn("pointreadsetBatch-收到sdk的控制指令：{}", pointSetBatchParam.toString());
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
                    pointSetData.setEndtime(DateUtil.formatDateDefault(new Date()));
                    pointSetData.setStatus("finish:faile");
                    e.printStackTrace();
                }
            }
            if (ObjectUtil.isNotEmpty(pointSetData) && !BooleanUtil.isTrue(pointSetData.getVirtual())) {
                pointSetData.setBuilding(pointSetBatchParam.getBuilding());
                SyncPointSetThread thread = new SyncPointSetThread(pointSetData);
                executor.submit(thread);
            }
        }
        return pointSetBatchParam;
    }

    private void pointreadset_virtual(PointSetParam pointSetData, Date curr_time) {
        if (ObjectUtil.isNotEmpty(pointSetData)) {
            pointSetData.setEndtime(DateUtil.formatDateDefault(curr_time));
            pointSetData.setStatus("finish:success");
            String meter = pointSetData.getMeter();
            Integer funcId = pointSetData.getFuncid();
            String time = DateUtil.formatDateDefault(curr_time);
            String value = String.valueOf(pointSetData.getData());
            String sendString = StrUtil.format("{};{};{};{}", time, meter, funcId, StringUtils.defaultString(value));
            JSONObject msg = new JSONObject();
            msg.put("type", "iot");
            msg.put("data", sendString);
            MqttUtil.sendAllMessage(msg.toJSONString());
        }
    }
}
