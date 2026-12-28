package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.ShizukuTooltipRenderer;
import com.buwan.shizuku.client.tooltip.TooltipEventHandler;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * REI（26.1）里也显示两把特殊刀的自定义 tooltip —— 配方页面和侧边栏都一样。
 *
 * <p>REI 的 tooltip 是自绘的（{@code ScreenOverlayImpl.renderTooltip} → renderTooltipInner），
 * 不走原版的延迟 tooltip（{@code GuiGraphicsExtractor.extractDeferredElements}），所以 26.1.2 端
 * {@code DeferredTooltipMixin} 那条路不会触发。这里在 REI 的入口拦下来，命中自定义 tooltip 的刀就
 * 交给 {@link TooltipEventHandler#tryRender} / {@link ShizukuTooltipRenderer#renderYmbladeTooltip}
 * 绘制并取消 REI 的原版绘制。</p>
 *
 * <p>26.1 起 REI 的渲染上下文换成了自己的 {@code compat.GuiGraphics}（继承 {@code GuiGraphicsExtractor}），
 * 描述符里直接用 REI 的类名；本端是官方映射命名空间，所以 {@code remap = false} 字面描述符即可。</p>
 */
@Mixin(targets = "me.shedaniel.rei.impl.client.gui.ScreenOverlayImpl", remap = false)
public abstract class ReiTooltipMixin {

    @Inject(
            method = "renderTooltip(Lme/shedaniel/rei/api/client/gui/compat/GuiGraphics;Lme/shedaniel/rei/api/client/gui/widgets/Tooltip;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void shizuku$customTooltip(GuiGraphics graphics, Tooltip tooltip, CallbackInfo ci) {
        EntryStack<?> contextStack = tooltip.getContextStack();
        if (contextStack == null) {
            return;
        }
        if (!(contextStack.getValue() instanceof ItemStack stack) || stack.isEmpty()) {
            return;
        }
        var font = Minecraft.getInstance().font;
        int x = tooltip.getX();
        int y = tooltip.getY();
        if (TooltipEventHandler.tryRender(graphics, stack, font, x, y)
                || ShizukuTooltipRenderer.renderYmbladeTooltip(graphics, stack, font, x, y)) {
            ci.cancel();
        }
    }
}
