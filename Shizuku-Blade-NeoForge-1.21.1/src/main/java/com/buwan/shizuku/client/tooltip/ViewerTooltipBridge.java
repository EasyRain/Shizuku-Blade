package com.buwan.shizuku.client.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * REI / EMI 这类「自绘 tooltip」的配方查看器与 Shizuku 自定义 tooltip 之间的桥。
 *
 * <p>EMI 合成表页面：{@code RecipeScreen.render} 里先把 hoveredWidget 置空、再遍历 widget 调 getTooltip、
 * 紧接着调 drawTooltip，最后才把 hoveredWidget 赋回 —— 所以 drawTooltip 执行时
 * {@code RecipeScreen.getHoveredStack()} 还是空的。由 {@code SlotWidgetTooltipMixin} 在 getTooltip 时
 * 把槽位物品记在 {@link #pendingStack} 里，drawTooltip 的 mixin 再取用。</p>
 */
public final class ViewerTooltipBridge {
    /** 合成表页面当前悬停槽位的物品；非 null 表示本帧由 SlotWidget.getTooltip 记录过。 */
    public static ItemStack pendingStack;

    private ViewerTooltipBridge() {}

    /**
     * 命中 Shizuku 的自定义 tooltip 就自行绘制并返回 true：
     * {@link TooltipEventHandler#tryRender}（ICustomTooltip 物品、星河刀）或
     * {@link ShizukuTooltipRenderer#renderYmbladeTooltip}（无铭「有名」刀）。
     */
    public static boolean tryRender(GuiGraphics graphics, ItemStack stack, Font font, int x, int y) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return TooltipEventHandler.tryRender(graphics, stack, font, x, y)
                || ShizukuTooltipRenderer.renderYmbladeTooltip(graphics, stack, font, x, y);
    }
}
