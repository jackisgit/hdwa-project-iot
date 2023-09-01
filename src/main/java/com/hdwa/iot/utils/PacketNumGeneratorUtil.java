package com.hdwa.iot.utils;

import java.util.Random;

public class PacketNumGeneratorUtil {
    private static final PacketNumGeneratorUtil INSTANCE = new PacketNumGeneratorUtil();
    int num = 1;

    private PacketNumGeneratorUtil() {
        Random rand = new Random();
        num = 1 + rand.nextInt(100);
    }

    public synchronized static PacketNumGeneratorUtil Instance() {
        return INSTANCE;
    }

    public synchronized int Generate() {
        num++;
        if (num >= 2147483647) {
            num = 1;
        }
        return num;
    }
}
