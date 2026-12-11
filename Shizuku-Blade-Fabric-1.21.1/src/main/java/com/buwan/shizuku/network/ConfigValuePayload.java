package com.buwan.shizuku.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** S2C：服务端配置被改了，把新值推给客户端（客户端只更新内存镜像，不写文件）。 */
public record ConfigValuePayload(String key, String value) implements CustomPacketPayload {

    public static final Type<ConfigValuePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("shizuku", "config_value"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigValuePayload> STREAM_CODEC =
        StreamCodec.ofMember(ConfigValuePayload::write, ConfigValuePayload::new);

    private ConfigValuePayload(RegistryFriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readUtf());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(key);
        buf.writeUtf(value);
    }

    @Override
    public Type<ConfigValuePayload> type() {
        return TYPE;
    }
}
