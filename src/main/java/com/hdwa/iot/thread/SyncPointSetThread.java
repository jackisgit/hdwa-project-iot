package com.hdwa.iot.thread;

import cn.hutool.core.util.BooleanUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.hdwa.iot.config.emqx.MqttSendClient;
import com.hdwa.iot.entity.PointSetParam;
import com.hdwa.iot.utils.ApplicationContextUtil;
import com.hdwa.iot.utils.DateUtil;
import com.hdwa.iot.utils.PacketNumGeneratorUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.concurrent.CountDownLatch;

/**
 * @author szj
 * @createTime 2023/8/30
 * @description 推送point_set指令至mqtt线程
 */
public class SyncPointSetThread extends Thread {

    private static final Logger log = LoggerFactory.getLogger(SyncPointSetThread.class);

    private PointSetParam pointSetData;
    private CountDownLatch cdl;

    @Autowired
    private MqttSendClient mqttSendClient = ApplicationContextUtil.getBean(MqttSendClient.class);

    public SyncPointSetThread(PointSetParam pointSetData, CountDownLatch cdl) {
        super();
        this.pointSetData = pointSetData;
        this.cdl = cdl;
    }
    public SyncPointSetThread(PointSetParam pointSetData) {
        super();
        this.pointSetData = pointSetData;
    }

    @Override
    public void run() {
        try {
            //推送point_set指令至mqtt线程
            syncPointSet(pointSetData);
        } catch (Exception e) {
            log.warn("推送point-set指令异常，异常数据为【{}】", pointSetData.toString());
            log.error("推送point-set指令异常：", e);
        } finally {
            if (cdl != null) {
                cdl.countDown();
            }
        }
    }

    private PointSetParam syncPointSet(PointSetParam pointSetData) throws Exception {
        Date curr_time = new Date();
        if (!BooleanUtil.isTrue(pointSetData.getVirtual())) {
            pointreadsetVirtual(pointSetData, curr_time);
            return pointSetData;
        }
        return pointSetData;
    }

    private void pointreadsetVirtual(PointSetParam pointSetData, Date curr_time) {
        String sequence = "" + PacketNumGeneratorUtil.Instance().Generate();
        String data = pointSetData.getData() == null ? "" : String.valueOf(pointSetData.getData());
        pointSetData.setEndtime(DateUtil.formatDate(curr_time));
        pointSetData.setStatus("finish:success");
        try {
            JSONObject pointSet = new JSONObject();
            pointSet.put("sequence_no", Long.parseLong(sequence));
            pointSet.put("packet_type", "pointset");
            JSONArray content = new JSONArray();
            JSONObject contentItem = new JSONObject();
            contentItem.put("meter", pointSetData.getMeter());
            contentItem.put("funcid", pointSetData.getFuncid());
            contentItem.put("time", DateUtil.formatNow());
            contentItem.put("value", data);
            content.add(contentItem);
            pointSet.put("content", content);
            String topicName = "project/" + pointSetData.getBuilding() + "/setdown";
            mqttSendClient.publish(topicName, pointSet.toString());
        } catch (Exception e) {
            log.error("pointreadset_virtual error:", e);
        }
    }
}
