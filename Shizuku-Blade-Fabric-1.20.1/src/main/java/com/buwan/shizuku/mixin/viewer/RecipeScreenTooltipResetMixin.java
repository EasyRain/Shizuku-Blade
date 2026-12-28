package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.ViewerTooltipBridge;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 每帧开始时清掉上一帧记下的槽位栈，避免悬停其它控件时误用。 */
@Mixin(targets = "dev.emi.emi.screen.RecipeScreen", remap = false)
public abstract class RecipeScreenTooltipResetMixin {
    @Inject(
            method = "method_25394(Lnet/minecraft/class_332;IIF)V",
            at = @At("HEAD"),
            remap = false
    )
    private void shizuku$clearPending(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ViewerTooltipBridge.pendingStack = null;
    }
}
