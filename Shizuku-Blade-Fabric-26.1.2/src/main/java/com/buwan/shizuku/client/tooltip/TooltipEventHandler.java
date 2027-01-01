package com.buwan.shizuku.client.tooltip;

import com.buwan.shizuku.util.tooltip.ICustomTooltip;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import mods.flammpfeil.slashblade.capability.slashblade.CapabilitySlashBlade;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;





import java.util.ArrayList;
import java.util.List;


public class TooltipEventHandler {
    
    /** 由 mixin 在 GuiGraphicsExtractor.renderTooltip(Font, ItemStack, int, int) HEAD 调用；返回 true 表示已自行绘制。 */
    /** 该物品是否有自定义 tooltip（不绘制，只判断）。 */
    public static boolean handles(ItemStack stack) {
        return tryRenderProbe(stack);
    }

    private static boolean tryRenderProbe(ItemStack stack) {
        if (stack.isEmpty() || isGalaxyBlade(stack)) {
            return false;
        }
        return stack.getItem() instanceof ICustomTooltip
                || ShizukuTooltipRenderer.isShizukuNamedBlade(stack);
    }

    public static boolean tryRender(GuiGraphicsExtractor graphics, ItemStack stack, Font font, int x, int y) {
        if (stack == null || stack.isEmpty() || isGalaxyBlade(stack)) {
            return false;
        }
        if (stack.getItem() instanceof ICustomTooltip customTooltipItem) {
            renderCustomTooltip(graphics, stack, font, x, y, customTooltipItem.getTooltipType());
            return true;
        }
        return false;
    }

    private static void renderCustomTooltip(GuiGraphicsExtractor graphics, ItemStack stack, Font font, int x, int y,
                                            ICustomTooltip.TooltipType tooltipType) {
        List<Component> textLines = generateTooltipText(stack);
        ShizukuTooltipRenderer.renderCustomTooltip(graphics, textLines, x, y, font, tooltipType);
    }

    /**
     * 星河刀（mosmicblade / Galaxy）：3.9.0 起不再走自定义 tooltip，改用原版 tooltip + 一行提示。
     * 判定与 1.20.1 上游一致：SlashBlade 物品，且 translationKey / 刀名为 mosmicblade。
     */
    static boolean isGalaxyBlade(ItemStack stack) {
        return stack.getItem() instanceof mods.flammpfeil.slashblade.item.ItemSlashBlade
                && "shizuku:mosmicblade".equals(getBladeName(stack));
    }

    /** 在物品 tooltip 第 2 行（名字下面）插入「按 Shift + X 开启星河领域」灰色提示。 */
    private static void appendGalaxyHint(ItemStack stack, List<Component> lines) {
        if (!isGalaxyBlade(stack)) {
            return;
        }
        Component hint = Component.translatable("tooltip.shizuku.galaxy_field.open").withStyle(ChatFormatting.GRAY);
        lines.add(Math.min(1, lines.size()), hint);
    }

    /** 在客户端入口调用一次：把所有 tooltip（含 REI/JEI 走 getTooltipLines 的）挂上提示行。 */
    public static void registerItemTooltipHint() {
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) ->
                appendGalaxyHint(stack, lines));
    }

    private static String getBladeName(ItemStack stack) {
        return CapabilitySlashBlade.getBladeState(stack)
                .map(s -> {
                    String translationKey = s.getTranslationKey();
                    // "item.shizuku.mosmicblade" → "shizuku:mosmicblade"
                    // （去 "item." 前缀后把第一个 '.' 换成 ':'，与命名刀注册名一致）
                    if (translationKey.startsWith("item.shizuku.")) {
                        return translationKey.substring("item.".length()).replaceFirst("\\.", ":");
                    }
                    return null;
                })
                .orElse(null);
    }

    private static List<Component> generateTooltipText(ItemStack stack) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(stack.getHoverName());
        List<Component> itemTooltip = new ArrayList<>();
        stack.getItem().appendHoverText(stack, Item.TooltipContext.EMPTY, net.minecraft.world.item.component.TooltipDisplay.DEFAULT, itemTooltip::add, TooltipFlag.NORMAL);
        tooltip.addAll(itemTooltip);
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("锋利:不可估量"));
        tooltip.add(Component.translatable("力量:不可估量"));
        tooltip.add(Component.translatable("可爱:不可估量"));
        tooltip.add(Component.translatable("魅力:不可估量"));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("shift + sa释放后可击杀怪物并清除掉落物"));
        tooltip.add(Component.translatable("shift + alt 可开启坐标位移"));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("相见时难别亦难，东风无力百花残"));
        tooltip.add(Component.translatable("春蚕到死丝方尽，蜡炬成灰泪始干"));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("  猫羽雫 攻击伤害"));
        tooltip.add(Component.empty());
        return tooltip;
    }
}
