package com.buwan.shizuku.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** S2C：服务端配置被改了，把新值推给客户端（客户端只更新内存镜像，不写文件）。 */
public record ConfigValuePacket(String key, String value) implements ShizukuPacket {

    public static final ResourceLocation ID = new ResourceLocation("shizuku", "config_value");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(key);
        buf.writeUtf(value);
    }

    public static ConfigValuePacket read(FriendlyByteBuf buf) {
        return new ConfigValuePacket(buf.readUtf(), buf.readUtf());
    }
}
