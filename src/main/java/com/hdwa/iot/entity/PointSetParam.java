package com.hdwa.iot.entity;

import lombok.Data;
import lombok.ToString;

@Data
@ToString
public class PointSetParam {
    private Boolean virtual = false;
    private String building;
    private String operation;
    private String meter;
    private Integer funcid;
    private Double data;
    private String receivetime;
    private String status;
    private String endtime;
}
