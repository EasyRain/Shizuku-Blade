package com.buwan.shizuku.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * C2S：客户端配置页请求修改服务端配置项（1.20.1 Fabric 旧通道版）。
 *
 * <p>服务端在 {@link PacketHandler} 里校验 OP 后写入并广播新值。</p>
 */
public record ConfigChangeRequestPacket(String key, String value) implements ShizukuPacket {

    public static final ResourceLocation ID = new ResourceLocation("shizuku", "config_change_request");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(key);
        buf.writeUtf(value);
    }

    public static ConfigChangeRequestPacket read(FriendlyByteBuf buf) {
        return new ConfigChangeRequestPacket(buf.readUtf(), buf.readUtf());
    }
}
