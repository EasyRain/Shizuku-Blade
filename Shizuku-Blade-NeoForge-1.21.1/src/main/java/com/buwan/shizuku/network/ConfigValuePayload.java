package com.buwan.shizuku.network;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * S2C：服务端配置被改了，把新值推给客户端。
 *
 * <p>运行时改 SERVER 型配置不会自动同步，所以命令 / 配置页改完后由服务端广播；
 * 客户端只更新内存镜像，<b>不写文件</b>。</p>
 */
public record ConfigValuePayload(String key, String value) implements CustomPacketPayload {

    public static final Type<ConfigValuePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("shizuku", "config_value"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigValuePayload> STREAM_CODEC =
        CustomPacketPayload.codec(ConfigValuePayload::write, ConfigValuePayload::new);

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

    public static void handle(ConfigValuePayload packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                return;
            }
            try {
                Option option = ConfigCatalog.find(packet.key);
                if (option == null) {
                    return;
                }
                Object current = option.current();
                if (current instanceof Integer) {
                    option.applyRemote(Integer.parseInt(packet.value));
                } else if (current instanceof Boolean) {
                    option.applyRemote(Boolean.parseBoolean(packet.value));
                }
            } catch (Exception ignored) {
                // 配置还没同步下来 / 类型不匹配时忽略，别让一个包把玩家踢了
            }
        });
    }
}
