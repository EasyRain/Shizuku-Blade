package com.buwan.shizuku.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C2S：客户端配置页请求修改一个服务端配置项（1.21.1 Fabric payload 版）。
 *
 * <p>服务端在 {@link PacketHandler} 的接收器里校验 OP（权限等级 ≥ 2）后写入并广播新值。</p>
 */
public record ConfigChangeRequestPayload(String key, String value) implements CustomPacketPayload {

    public static final Type<ConfigChangeRequestPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("shizuku", "config_change_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigChangeRequestPayload> STREAM_CODEC =
        StreamCodec.ofMember(ConfigChangeRequestPayload::write, ConfigChangeRequestPayload::new);

    private ConfigChangeRequestPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readUtf());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(key);
        buf.writeUtf(value);
    }

    @Override
    public Type<ConfigChangeRequestPayload> type() {
        return TYPE;
    }
}
