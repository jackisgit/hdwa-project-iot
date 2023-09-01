package com.hdwa.iot.config;

import com.hdwa.iot.websocket.server.NettyServer;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * @author szj
 * @createTime 2023/8/31
 * @description 初始化socket服务端
 */

@Component
public class AfterExecuteMethods implements CommandLineRunner {

    @Override
    public void run(String... args) throws Exception {
        new NettyServer(8858, 32768, 65536).start();
    }
}
