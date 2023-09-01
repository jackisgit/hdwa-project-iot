package com.hdwa.iot.service;

import com.hdwa.iot.entity.PointSetBatchParam;
import com.hdwa.iot.entity.PointSetParam;

public interface IPointReceiveService {

    PointSetBatchParam syncPointreadsetBatch(PointSetBatchParam pointSetBatchParam) throws InterruptedException;

    PointSetParam syncPointreadset(PointSetParam pointSetParam) throws InterruptedException;

    PointSetBatchParam pointreadsetBatch(PointSetBatchParam pointSetBatchParam);
}
