package com.hdwa.iot.entity;

import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class PointSetBatchParam {
    private String building;
    private PointSetParam[] points;
    private String receivetime;
    private String status;


}
