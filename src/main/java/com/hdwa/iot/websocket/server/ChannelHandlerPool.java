package com.hdwa.iot.websocket.server;

import cn.hutool.core.thread.ExecutorBuilder;
import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * MyChannelHandlerPool 通道组池，管理所有websocket连接
 *
 * @author lgy
 */
@Slf4j
public class ChannelHandlerPool {

    static ChannelGroup channelGroup = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

    public static ExecutorService executor = ExecutorBuilder.create().setCorePoolSize(8).setMaxPoolSize(16)
            .setWorkQueue(new LinkedBlockingQueue<>(10000)).setHandler(new ThreadPoolExecutor.AbortPolicy()).build();
    public static long executor_drop = 0L;

    public ChannelHandlerPool() {
    }

    public static void offer() throws IOException {

    }

    public static ChannelGroup getChannelGroup() {
        return channelGroup;
    }

    private static void writeAndFlush(Channel channel, TextWebSocketFrame textWebSocketFrame) {
        try {
            ChannelHandlerPool.executor.execute(() -> {
                if (channel.isWritable()) {
                    channel.writeAndFlush(textWebSocketFrame);
                }
            });
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            ChannelHandlerPool.executor_drop++;
        }

    }
}