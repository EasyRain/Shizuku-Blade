package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.ViewerTooltipBridge;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 记下 RecipeScreen 当前悬停槽位的 ItemStack，供 drawTooltip 的 mixin 用（见 ViewerTooltipBridge）。 */
@Mixin(targets = "dev.emi.emi.api.widget.SlotWidget", remap = false)
public abstract class SlotWidgetTooltipMixin {
    @Inject(
            method = "getTooltip(II)Ljava/util/List;",
            at = @At("HEAD"),
            remap = false
    )
    private void shizuku$recordStack(int mouseX, int mouseY, CallbackInfoReturnable<List<ClientTooltipComponent>> cir) {
        ViewerTooltipBridge.pendingStack = null;
        EmiIngredient stack = ((SlotWidget) (Object) this).getStack();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        for (EmiStack emiStack : stack.getEmiStacks()) {
            ItemStack itemStack = emiStack.getItemStack();
            if (itemStack != null && !itemStack.isEmpty()) {
                ViewerTooltipBridge.pendingStack = itemStack;
                return;
            }
        }
    }
}
