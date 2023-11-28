package com.hdwa.iot.controller;

import com.hdwa.iot.entity.PointSetBatchParam;
import com.hdwa.iot.entity.PointSetParam;
import com.hdwa.iot.service.IPointReceiveService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author szj
 * @createTime 2023/8/30
 * @description 指令接收控制器
 */
@RestController
public class PointReceiveController {

    private static final Logger logger = LoggerFactory.getLogger(PointReceiveController.class);

    @Autowired
    IPointReceiveService pointReceiveService;

    /**
     * 手动控制(批量提交)
     * @param pointSetBatchParam
     * @return
     */
    @PostMapping("/sync_pointsetbatch_post")
    public PointSetBatchParam sync_pointsetbatch_post(@RequestBody PointSetBatchParam pointSetBatchParam) {
        try {
            return pointReceiveService.syncPointreadsetBatch(pointSetBatchParam);
        } catch (Exception e) {
            pointSetBatchParam.setStatus("finish:error");
            logger.error("手动控制(批量提交)转发指令异常：", e);
        }
        return pointSetBatchParam;
    }

    /**
     * 手动控制
     * @param pointSetParam
     * @return
     */
    @PostMapping(path = "/sync_pointset_post")
    public PointSetParam sync_pointset_post(@RequestBody PointSetParam pointSetParam) {
        try {
            return pointReceiveService.syncPointreadset(pointSetParam);
        } catch (Exception e) {
            pointSetParam.setStatus("finish:error");
            logger.error("手动控制转发指令异常：", e);
        }
        return pointSetParam;
    }

    /**
     * 自动控制
     * @param pointSetBatchParam
     * @return
     */
    @PostMapping(path = "/pointsetbatch_post")
    public PointSetBatchParam pointsetbatch_post(@RequestBody PointSetBatchParam pointSetBatchParam) {
        try {
            PointSetBatchParam DataRepositoryItem = pointReceiveService.pointreadsetBatch(pointSetBatchParam);
            return DataRepositoryItem;
        } catch (Exception e) {
            pointSetBatchParam.setStatus("finish:error");
            logger.error("自动控制转发指令异常：", e);
        }
        return pointSetBatchParam;
    }
}
