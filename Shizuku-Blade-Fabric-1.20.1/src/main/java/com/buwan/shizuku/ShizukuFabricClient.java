package com.buwan.shizuku;

import com.buwan.shizuku.client.FieldActivateInput;
import com.buwan.shizuku.client.GalaxyFieldRenderer;
import com.buwan.shizuku.client.SynthwaveShaderRenderer;
import com.buwan.shizuku.client.TimeStopRenderer;
import com.buwan.shizuku.client.TimeStopShaderManager;
import com.buwan.shizuku.client.VoidPrisonRenderer;
import com.buwan.shizuku.client.YmsaChargeHandler;
import com.buwan.shizuku.client.YmsaClientReceiver;
import com.buwan.shizuku.client.screen.ShizukuCraftScreen;
import com.buwan.shizuku.compat.ClientTickEvent;
import com.buwan.shizuku.compat.RenderGuiEvent;
import com.buwan.shizuku.compat.RenderLevelStageEvent;
import com.buwan.shizuku.network.GalaxyFieldPacket;
import com.buwan.shizuku.network.TimeStopPacket;
import com.buwan.shizuku.network.TimeStopShaderPacket;
import com.buwan.shizuku.network.VoidPrisonPacket;
import com.buwan.shizuku.network.YmsaForceRemovePacket;
import com.buwan.shizuku.registry.ModMenus;
import com.buwan.shizuku.se.WorldsFavoriteClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Fabric 客户端入口：菜单界面、坐标位移、渲染器事件派发。
 * NeoForge 的 ClientTickEvent / RenderLevelStageEvent / RenderGuiEvent
 * 在这里用 Fabric 的 ClientTickEvents / WorldRenderEvents / HudRenderCallback 派发到 compat 事件。
 */
public class ShizukuFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.SHIZUKU_CRAFT_TABLE.get(), ShizukuCraftScreen::new);
        com.buwan.shizuku.client.tooltip.TooltipEventHandler.registerItemTooltipHint();
        WorldsFavoriteClient.register();
        // 宇宙刀手持模型的星光覆盖层（SlashBlade 的 RenderOverrideEvent）
        com.buwan.shizuku.client.CosmicBladeRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientTickEvent.Post event = new ClientTickEvent.Post();
            GalaxyFieldRenderer.onClientTick(event);
            TimeStopRenderer.getInstance().onClientTick(event);
            VoidPrisonRenderer.getInstance().onClientTick(event);
            YmsaChargeHandler.onClientTick(event);
            FieldActivateInput.tick(client);
        });

        // S2C：抹除广播

        // ---- 3.8.0 审判：键位、输入、视觉、时停屏幕特效、落剑包 ----
        com.buwan.shizuku.client.JudgmentControls.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            com.buwan.shizuku.client.JudgmentControls.tick();
            com.buwan.shizuku.client.JudgmentVisuals.tick();
            com.buwan.shizuku.client.TimeStopScreenEffect.getInstance().tick();
            // 中键幻影剑（库的 MOUSE 键位在 Fabric 下拿不到按下状态）
            com.buwan.shizuku.client.SummonSwordInput.tick();
        });
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var pose = context.matrixStack();
            var camera = context.camera().getPosition();
            if (pose != null) {
                com.buwan.shizuku.client.JudgmentVisuals.renderWorld(pose, camera, context.tickDelta());
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, tickDelta) -> {
            com.buwan.shizuku.client.JudgmentVisuals.shade(graphics, tickDelta);
            com.buwan.shizuku.client.TimeStopScreenEffect.getInstance().renderOverlay(graphics);
        });
        // S2C：服务端配置变更 —— 只更新内存镜像
        ClientPlayNetworking.registerGlobalReceiver(com.buwan.shizuku.network.ConfigValuePacket.ID,
                (client, handler, buf, sender) -> {
                    com.buwan.shizuku.network.ConfigValuePacket msg =
                            com.buwan.shizuku.network.ConfigValuePacket.read(buf);
                    client.execute(() -> {
                        try {
                            com.buwan.shizuku.config.ConfigCatalog.Option option =
                                    com.buwan.shizuku.config.ConfigCatalog.find(msg.key());
                            if (option == null) {
                                return;
                            }
                            Object current = option.current();
                            if (current instanceof Integer) {
                                option.applyRemote(Integer.parseInt(msg.value()));
                            } else if (current instanceof Boolean) {
                                option.applyRemote(Boolean.parseBoolean(msg.value()));
                            }
                        } catch (Exception ignored) {
                        }
                    });
                });

        ClientPlayNetworking.registerGlobalReceiver(com.buwan.shizuku.network.JudgmentImpactPacket.ID,
                (client, handler, buf, sender) -> {
                    var packet = com.buwan.shizuku.network.JudgmentImpactPacket.read(buf);
                    client.execute(() -> com.buwan.shizuku.client.JudgmentVisuals.play(packet));
                });

        ClientPlayNetworking.registerGlobalReceiver(YmsaForceRemovePacket.ID, (client, handler, buf, sender) -> {
            YmsaForceRemovePacket msg = new YmsaForceRemovePacket(buf);
            client.execute(() -> YmsaClientReceiver.handle(msg));
        });

        // S2C：星河领域
        ClientPlayNetworking.registerGlobalReceiver(GalaxyFieldPacket.ID, (client, handler, buf, sender) -> {
            GalaxyFieldPacket msg = new GalaxyFieldPacket(buf);
            client.execute(() -> {
                if (msg.remove()) {
                    GalaxyFieldRenderer.removeZone(msg.playerId());
                } else {
                    GalaxyFieldRenderer.addZone(msg.playerId(), msg.center(), msg.radius(), msg.duration());
                }
            });
        });

        // S2C：时间停止
        ClientPlayNetworking.registerGlobalReceiver(TimeStopPacket.ID, (client, handler, buf, sender) -> {
            TimeStopPacket msg = new TimeStopPacket(buf);
            client.execute(() -> {
                if (msg.remove()) {
                    TimeStopRenderer.removeTimeStopZone(msg.playerId());
                } else {
                    TimeStopRenderer.addTimeStopZone(msg.playerId(), msg.center(), msg.radius(), msg.duration());
                }
            });
        });

        // S2C：虚空囚笼
        ClientPlayNetworking.registerGlobalReceiver(VoidPrisonPacket.ID, (client, handler, buf, sender) -> {
            VoidPrisonPacket msg = new VoidPrisonPacket(buf);
            client.execute(() -> {
                if (msg.remove()) {
                    VoidPrisonRenderer.removePrisonZone(msg.playerId());
                } else {
                    VoidPrisonRenderer.addPrisonZone(msg.playerId(), msg.center(), msg.radius(), msg.duration());
                }
            });
        });

        // S2C：时停着色器
        ClientPlayNetworking.registerGlobalReceiver(TimeStopShaderPacket.ID, (client, handler, buf, sender) -> {
            TimeStopShaderPacket msg = new TimeStopShaderPacket(buf);
            client.execute(() -> TimeStopShaderManager.syncFromServer(msg.activate(), msg.strength()));
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            if (context.matrixStack() == null) {
                return;
            }
            RenderLevelStageEvent event = new RenderLevelStageEvent(
                    context.matrixStack(), context.camera(),
                    RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS);
            GalaxyFieldRenderer.onRenderLevel(event);
            TimeStopRenderer.getInstance().onRenderLevel(event);
            VoidPrisonRenderer.getInstance().onRenderLevel(event);
        });

        // 合成波全屏后处理：对应 NeoForge 的 AFTER_CUTOUT_BLOCKS，Fabric 用 AFTER_ENTITIES 近似
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() == null) {
                return;
            }
            SynthwaveShaderRenderer.onRenderWorld(new RenderLevelStageEvent(
                    context.matrixStack(), context.camera(),
                    RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS, context.projectionMatrix()));
        });

        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) ->
                GalaxyFieldRenderer.onRenderGuiPost(new RenderGuiEvent.Post()));
    }
}
