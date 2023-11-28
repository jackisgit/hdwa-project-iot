package com.hdwa.iot.config;

import com.hdwa.iot.websocket.server.NettyServer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * @author szj
 * @createTime 2023/8/31
 * @description 初始化socket服务端
 */

@Component
public class AfterExecuteMethods implements CommandLineRunner {

    @Value("${websocket.port}")
    private int websocketPort;
    @Value("${DEFAULT_LOW_WATER_MARK:32768}")
    private int defaultLowWaterMark;
    @Value("${DEFAULT_HIGH_WATER_MARK:65536}")
    private int defaultHighWaterMark;

    @Override
    public void run(String... args) throws Exception {
        new NettyServer(websocketPort, defaultLowWaterMark, defaultHighWaterMark).start();
    }
}
