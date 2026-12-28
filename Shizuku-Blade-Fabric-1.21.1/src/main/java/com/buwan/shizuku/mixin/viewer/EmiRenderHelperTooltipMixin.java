package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.ViewerTooltipBridge;
import com.buwan.shizuku.mixin.AbstractContainerScreenAccessor;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.runtime.EmiDrawContext;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EMI 的 tooltip 全部是自绘的（侧边栏经 {@code EmiScreenManager.renderCurrentTooltip}、
 * 合成表页面经 {@code RecipeScreen.render}），但最终都汇聚到这里这个 7 参 {@code drawTooltip}：
 * 5 参 / 6 参 {@code drawTooltip} 和 {@code drawLeftTooltip}（侧边栏在屏幕右半边、rtl=true 时走它）
 * 内部都转调 7 参重载。
 *
 * <p>所以只拦 7 参重载一个入口即可覆盖全部路径：命中两把特殊刀时改为自己的绘制器并取消 EMI 的原绘制，
 * 这样无论 EMI 有几条路径调用它，每个 tooltip 都只会画一份。</p>
 *
 * <p>悬停物品的取法：合成表页面槽位用 {@link SlotWidgetTooltipMixin} 记在
 * {@link ViewerTooltipBridge#pendingStack} 里的（RecipeScreen.render 先 hoveredWidget=null 再 drawTooltip，
 * getHoveredStack() 是空的）；侧边栏/其它用 {@link EmiApi#getHoveredStack}；再不行兜底看容器界面的悬停槽位。</p>
 *
 * <p>目标类是 mod 类（EMI 的 Fabric 版编译在 intermediary 命名空间下），因此 {@code remap = false}
 * 并用 intermediary 描述符定位方法（Screen = class_437、ClientTooltipComponent = class_5684、
 * ClientTooltipPositioner = class_8000）。</p>
 */
@Mixin(targets = "dev.emi.emi.EmiRenderHelper", remap = false)
public abstract class EmiRenderHelperTooltipMixin {

    @Inject(
            method = "drawTooltip(Lnet/minecraft/class_437;Ldev/emi/emi/runtime/EmiDrawContext;Ljava/util/List;IIILnet/minecraft/class_8000;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void shizuku$customTooltip(Screen screen, EmiDrawContext context,
                                              List<ClientTooltipComponent> tooltip, int x, int y, int z,
                                              ClientTooltipPositioner positioner,
                                              CallbackInfo ci) {
        // EMI 在容器界面悬停物品时也会调用 drawTooltip（tooltip 列表为空，本来什么都不画）——
        // 空列表时若还接管，会额外画一份自定义 tooltip，和容器界面自己那份重叠
        if (tooltip == null || tooltip.isEmpty()) {
            return;
        }
        ItemStack stack = null;

        // 合成表页槽位：SlotWidgetTooltipMixin 记下的（drawTooltip 时 RecipeScreen.getHoveredStack() 还是空的）
        if (ViewerTooltipBridge.pendingStack != null) {
            stack = ViewerTooltipBridge.pendingStack;
            ViewerTooltipBridge.pendingStack = null;
        }
        // 侧边栏 / 其它 EMI 悬停（x, y 为鼠标坐标）
        if (stack == null) {
            EmiStackInteraction hovered = EmiApi.getHoveredStack(x, y, true);
            if (hovered != null && !hovered.isEmpty()) {
                for (EmiStack emiStack : hovered.getStack().getEmiStacks()) {
                    ItemStack candidate = emiStack.getItemStack();
                    if (candidate != null && !candidate.isEmpty()) {
                        stack = candidate;
                        break;
                    }
                }
            }
        }
        // 兜底：容器界面上悬停的槽位（Fabric 原版里 getSlotUnderMouse 不可见 / 是 protected，走已有的 accessor）
        if (stack == null && screen instanceof AbstractContainerScreen<?> containerScreen) {
            Slot slot = ((AbstractContainerScreenAccessor) containerScreen).shizuku$getHoveredSlot();
            if (slot != null && slot.hasItem()) {
                stack = slot.getItem();
            }
        }
        if (stack != null && !stack.isEmpty()) {
            GuiGraphics graphics = context.raw();
            if (ViewerTooltipBridge.tryRender(graphics, stack, Minecraft.getInstance().font, x + 12, y - 12)) {
                ci.cancel();
            }
        }
    }
}
