package com.buwan.shizuku.client.tooltip;

import com.buwan.shizuku.util.tooltip.ICustomTooltip;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import net.minecraft.client.gui.Font;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = "shizuku", value = Dist.CLIENT)
public class TooltipEventHandler {
    @SubscribeEvent
    public static void onTooltipRender(RenderTooltipEvent.Pre event) {
        if (tryRender(event.getGraphics(), event.getItemStack(), event.getFont(), event.getX(), event.getY())) {
            event.setCanceled(true);
        }
    }

    /** 原版/查看器构造 tooltip 时（ItemStack.getTooltipLines）都会触发 ItemTooltipEvent。 */
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        appendGalaxyHint(event.getItemStack(), event.getToolTip());
    }

    /**
     * 给 REI / EMI 这类「自绘 tooltip」的配方查看器用：命中自定义 tooltip 的物品就沿用自己的绘制器画出来并返回 true。
     * 它们的 tooltip 不走原版 {@code GuiGraphics.renderTooltip}，所以 NeoForge 的 {@code RenderTooltipEvent} 不会触发。
     */
    public static boolean tryRender(GuiGraphics graphics, ItemStack stack, Font font, int x, int y) {
        if (stack == null || stack.isEmpty() || isGalaxyBlade(stack)) {
            return false;
        }
        if (!(stack.getItem() instanceof ICustomTooltip customTooltipItem)) {
            return false;
        }
        ICustomTooltip.TooltipType tooltipType = customTooltipItem.getTooltipType();
        List<Component> textLines = generateTooltipText(stack);
        ShizukuTooltipRenderer.renderCustomTooltip(graphics, textLines, x, y, font, tooltipType);
        return true;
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

    private static String getBladeName(ItemStack stack) {
        return BladeStateAccess.of(stack)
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
        stack.getItem().appendHoverText(stack, Item.TooltipContext.EMPTY, itemTooltip, TooltipFlag.NORMAL);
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
