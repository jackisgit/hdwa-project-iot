package com.hdwa.iot.websocket.server;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * MyWebSocketHandler WebSocket处理器，处理websocket连接相关
 */
@Component
public class WebSocketHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private static final Logger log = LoggerFactory.getLogger(WebSocketHandler.class);

    private static final AtomicInteger onlineCount = new AtomicInteger(0);

    private static Map getUrlParams(String url) {
        Map<String, String> map = new HashMap<>();
        url = url.replace("?", ";");
        if (!url.contains(";")) {
            return map;
        }
        if (url.split(";", -1).length > 0) {
            String[] arr = url.split(";", -1)[1].split("&");
            for (String s : arr) {
                String key = s.split("=")[0];
                String value = s.split("=")[1];
                map.put(key, value);
            }
            return map;

        } else {
            return map;
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.info("与客户端{}连接发生异常", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("与客户端{}建立连接，当前连接数量{}！", ctx.channel().remoteAddress(), onlineCount.incrementAndGet());
        // 添加到channelGroup通道组
        ChannelHandlerPool.channelGroup.add(ctx.channel());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("与客户端{}断开连接，通道关闭！当前连接数量{}！", ctx.channel().remoteAddress(), onlineCount.decrementAndGet());
        // 添加到channelGroup 通道组
        ChannelHandlerPool.channelGroup.remove(ctx.channel());
    }


    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        // 首次连接是FullHttpRequest，处理参数
        if (null != msg && msg instanceof FullHttpRequest) {
            FullHttpRequest request = (FullHttpRequest) msg;
            String uri = request.uri();

            Map<String, String> paramMap = getUrlParams(uri);
            log.info("接收到的参数是：{}", JSON.toJSONString(paramMap));
            if (paramMap.containsKey("type") && paramMap.containsKey("projectId")) {
                String points = paramMap.get("points");
                JSONArray pointArray = null;
                if (JSONUtil.isJsonArray(points)) {
                    pointArray = JSONArray.parseArray(points);
                }
                String[] splits = paramMap.get("type").split(",");
                CopyOnWriteArraySet<String> typeSet = new CopyOnWriteArraySet<>();
                if (splits.length > 0) {
                    for (int i = 0; i < splits.length; i++) {
                        typeSet.add(splits[i]);
                    }
                }
            }
            // 如果url包含参数，需要处理
            if (uri.contains("?")) {
                String newUri = uri.substring(0, uri.indexOf("?"));
                log.info(newUri);
                request.setUri(newUri);
            }

        } else if (msg instanceof TextWebSocketFrame) {
            // 正常的TEXT消息类型
            TextWebSocketFrame frame = (TextWebSocketFrame) msg;
            String remoteAddress = ctx.channel().remoteAddress().toString();
            log.info("收到客户端{}数据：{}", remoteAddress, frame.text());
            handlerSubMessage(frame.text(), ctx.channel());
        }
        super.channelRead(ctx, msg);
    }

    public static void sendAllMessage(String message){
        //收到信息后，群发给所有channel
        ChannelHandlerPool.channelGroup.writeAndFlush( new TextWebSocketFrame(message));
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, TextWebSocketFrame textWebSocketFrame) throws Exception {

    }

    /**
     * @param message:
     * @param channel:
     * @description: 处理消息订阅
     * @author: LuoGuangyi
     * @createTime: 2021/03/31 20:57
     * @return: void
     * @expression
     */
    private synchronized void handlerSubMessage(String message, Channel channel) {
        try {
            if (JSONUtil.isJsonObj(message)) {
                JSONObject msg = JSONObject.parseObject(message);
                JSONArray type = msg.getJSONArray("type");
                String projectId = msg.getString("projectId");
                if (ObjectUtil.isAllNotEmpty(type, projectId)) {
                    CopyOnWriteArraySet<Object> typeSet = new CopyOnWriteArraySet<>(type);
                }
            } else {
                String[] splits = message.split(";", -1);
                String building = splits[0];
                CopyOnWriteArraySet<String> pointSet = new CopyOnWriteArraySet<>();
                if (splits.length > 1) {
                    int count = Integer.parseInt(splits[1]);
                    for (int i = 0; i < count; ++i) {
                        String point = splits[2 + i * 2] + ";" + splits[2 + i * 2 + 1];
                        pointSet.add(point);
                    }
                }
            }
        } catch (Exception e) {
            log.error("handlerSubMessage", e);
        }
    }


}