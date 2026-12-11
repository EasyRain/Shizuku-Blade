package com.buwan.shizuku.network;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S：客户端配置页请求修改一个服务端配置项（联机服务器上的 OP 用）。
 *
 * <p>客户端拿到的服务端配置只是同步副本，直接 {@code set()} 不会影响服务器，
 * 所以改成发请求：由服务端校验 OP 权限后写入，并把新值广播回所有客户端。</p>
 */
public record ConfigChangeRequestPayload(String key, String value) implements CustomPacketPayload {

    public static final Type<ConfigChangeRequestPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("shizuku", "config_change_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigChangeRequestPayload> STREAM_CODEC =
        CustomPacketPayload.codec(ConfigChangeRequestPayload::write, ConfigChangeRequestPayload::new);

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

    public static void handle(ConfigChangeRequestPayload packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) {
                return;
            }
            Option option = ConfigCatalog.find(packet.key);
            if (option == null) {
                return;
            }
            Object current = option.current();
            if (current instanceof Integer) {
                int value;
                try {
                    value = Integer.parseInt(packet.value);
                } catch (NumberFormatException e) {
                    return;
                }
                if (!option.inRange(value)) {
                    return;
                }
                option.apply(value);
            } else if (current instanceof Boolean) {
                if (!"true".equalsIgnoreCase(packet.value) && !"false".equalsIgnoreCase(packet.value)) {
                    return;
                }
                option.apply(Boolean.parseBoolean(packet.value));
            } else {
                return;
            }
            // 服务端配置的运行时改动不会自动再同步，这里广播给所有客户端
            PacketHandler.sendToAll(new ConfigValuePayload(packet.key, option.read()));
        });
    }
}
