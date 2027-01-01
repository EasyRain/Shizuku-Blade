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
            // ---- 3.8.0 审判：键位 / 幻影斩输入 / 视觉 / 时停屏幕特效 ----
            com.buwan.shizuku.client.JudgmentControls.tick();
            com.buwan.shizuku.client.JudgmentVisuals.tick();
            com.buwan.shizuku.client.TimeStopScreenEffect.getInstance().tick();
            // SA 时间轴（客户端侧只管动画/粒子，与服务端各一份互不影响）
            com.buwan.shizuku.sa.SaTimeline.tickClient(client);
            // 中键幻影剑（库的键位采样在 Fabric 下拿不到鼠标中键）
            com.buwan.shizuku.client.SummonSwordInput.tick();
        });

        // 审判：键位注册（默认 V / Shift+V 等，可在原版控制里改）
        com.buwan.shizuku.client.JudgmentControls.register();

        // S2C：审判持刀姿势起始时刻（库 2.0.5 会重写 lastActionTime，姿势计时改由本包驱动）
        ClientPlayNetworking.registerGlobalReceiver(
                com.buwan.shizuku.network.JudgmentPosePacket.TYPE,
                (payload, context) -> context.client().execute(payload::handleClient));

        // S2C：审判落剑（位置/朝向已由服务端锁定）
        ClientPlayNetworking.registerGlobalReceiver(
                com.buwan.shizuku.network.JudgmentImpactPacket.TYPE,
                (payload, context) -> context.client().execute(payload::handleClient));

        // S2C：抹除广播
        // S2C：服务端配置变更 —— 只更新内存镜像，不写文件
        ClientPlayNetworking.registerGlobalReceiver(com.buwan.shizuku.network.ConfigValuePayload.TYPE,
                (payload, context) -> context.client().execute(() -> {
                    try {
                        com.buwan.shizuku.config.ConfigCatalog.Option option =
                                com.buwan.shizuku.config.ConfigCatalog.find(payload.key());
                        if (option == null) {
                            return;
                        }
                        Object current = option.current();
                        if (current instanceof Integer) {
                            option.applyRemote(Integer.parseInt(payload.value()));
                        } else if (current instanceof Boolean) {
                            option.applyRemote(Boolean.parseBoolean(payload.value()));
                        }
                    } catch (Exception ignored) {
                        // 配置还没同步下来 / 类型不匹配时忽略
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(YmsaForceRemovePacket.TYPE, (payload, context) ->
                context.client().execute(() -> YmsaClientReceiver.handle(payload)));

        // S2C：星河领域
        ClientPlayNetworking.registerGlobalReceiver(GalaxyFieldPacket.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.remove()) {
                        GalaxyFieldRenderer.removeZone(payload.playerId());
                    } else {
                        GalaxyFieldRenderer.addZone(payload.playerId(), payload.center(),
                                payload.radius(), payload.duration());
                    }
                }));

        // S2C：时间停止
        ClientPlayNetworking.registerGlobalReceiver(TimeStopPacket.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.remove()) {
                        TimeStopRenderer.removeTimeStopZone(payload.playerId());
                    } else {
                        TimeStopRenderer.addTimeStopZone(payload.playerId(), payload.center(),
                                payload.radius(), payload.duration());
                    }
                }));

        // S2C：虚空囚笼
        ClientPlayNetworking.registerGlobalReceiver(VoidPrisonPacket.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.remove()) {
                        VoidPrisonRenderer.removePrisonZone(payload.playerId());
                    } else {
                        VoidPrisonRenderer.addPrisonZone(payload.playerId(), payload.center(),
                                payload.radius(), payload.duration());
                    }
                }));

        // S2C：时停着色器
        ClientPlayNetworking.registerGlobalReceiver(TimeStopShaderPacket.TYPE, (payload, context) ->
                context.client().execute(() ->
                        TimeStopShaderManager.syncFromServer(payload.activate(), payload.strength())));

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

        // 审判领域球（星球级）与斩痕：AFTER_ENTITIES 阶段画世界空间几何
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() == null) {
                return;
            }
            com.buwan.shizuku.client.JudgmentVisuals.renderWorld(
                    context.matrixStack(), context.camera().getPosition(), context.tickCounter().getGameTimeDeltaPartialTick(false));
        });

        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> {
            GalaxyFieldRenderer.onRenderGuiPost(new RenderGuiEvent.Post());
            // 审判：屏幕暗化 + 斩痕叠层；时停：去饱和 + 暗角
            com.buwan.shizuku.client.JudgmentVisuals.shade(
                    guiGraphics, tickCounter.getGameTimeDeltaPartialTick(false));
            com.buwan.shizuku.client.TimeStopScreenEffect.getInstance().renderOverlay(guiGraphics);
        });
    }
}
