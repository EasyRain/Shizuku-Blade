package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.compat.RecipeViewData.SlotView;
import com.buwan.shizuku.menu.ShizukuCraftMenu;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * REI 的「+」快速移动物品（雫工作台）。
 *
 * <p><b>为什么不用 {@code SimpleTransferHandler}</b>：它内部用 {@code RecipeFinder.addNormalItem}
 * 统计背包，会<b>直接跳过</b>耐久受损 / 带附魔 / 有自定义名称的物品（原版合成表不区分 NBT，
 * 所以无所谓）；而拔刀剑的刀打怪后 BladeState 的耐久/NBT 会变，导致 REI 永远认不出那把刀。
 * 这里改为用配方自己的 {@link Ingredient#test(ItemStack)} 来匹配（和 {@code ShizukuCraftMenu}
 * 判定配方用的是同一套规则：{@link mods.flammpfeil.slashblade.recipe.RequestDefinition#test(ItemStack)}），
 * 再用原版的容器点击（PICKUP / QUICK_MOVE）把物品搬进 9x9 输入格，不依赖 REI 的服务端填充包。</p>
 */
public class ShizukuReiTransferHandler implements TransferHandler {

    private static final int RESULT_SLOT = 0;
    private static final int FIRST_INPUT = 1;
    private static final int INPUT_COUNT = 81;
    private static final int FIRST_INVENTORY = 82;

    @Override
    public ApplicabilityResult checkApplicable(Context context) {
        AbstractContainerScreen<?> screen = context.getContainerScreen();
        if (screen == null || !(screen.getMenu() instanceof ShizukuCraftMenu)
                || !(context.getDisplay() instanceof ShizukuReiDisplay)) {
            return ApplicabilityResult.createNotApplicable();
        }
        return ApplicabilityResult.createApplicable();
    }

    @Override
    public Result handle(Context context) {
        AbstractContainerScreen<?> screen = context.getContainerScreen();
        if (screen == null || !(screen.getMenu() instanceof ShizukuCraftMenu menu)
                || !(context.getDisplay() instanceof ShizukuReiDisplay display)) {
            return Result.createNotApplicable();
        }
        List<SlotView> wanted = display.layout().inputs();
        List<Integer> missing = findMissing(menu, wanted);
        if (!missing.isEmpty()) {
            Set<Integer> missingIndices = new HashSet<>(missing);
            List<EntryIngredient> missingEntries = new ArrayList<>();
            for (int index : missing) {
                missingEntries.add(display.inputEntries().get(index));
            }
            return Result.createFailed(Component.translatable("error.rei.not.enough.materials"))
                    .renderer((graphics, mouseX, mouseY, delta, widgets, bounds, d) ->
                            renderMissing(graphics, missingIndices, widgets))
                    .tooltipMissing(missingEntries);
        }
        if (!context.isActuallyCrafting()) {
            return Result.createSuccessful();
        }
        Minecraft mc = context.getMinecraft();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            return Result.createNotApplicable();
        }
        mc.setScreen(screen);

        // 1) 先把 9x9 里现有的东西 Shift 点击退回背包
        for (int i = FIRST_INPUT; i < FIRST_INPUT + INPUT_COUNT; i++) {
            if (!menu.slots.get(i).getItem().isEmpty()) {
                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, player);
            }
        }
        // 2) 按配方逐格放入：材料可能来自背包（或刚退回背包的旧输入）
        for (SlotView slot : wanted) {
            int source = findSourceSlot(menu, slot.ingredient());
            if (source < 0) {
                continue;
            }
            int target = FIRST_INPUT + slot.cell();
            if (!menu.slots.get(target).getItem().isEmpty()) {
                continue;
            }
            ItemStack stack = menu.slots.get(source).getItem();
            if (stack.getCount() == 1) {
                click(mc, player, menu, source, 0); // 拿起整叠
                click(mc, player, menu, target, 0); // 放进目标格
            } else {
                click(mc, player, menu, source, 0); // 拿起整叠
                click(mc, player, menu, target, 1); // 右键放 1 个
                click(mc, player, menu, source, 0); // 剩下的放回原位
            }
        }
        return Result.createSuccessful();
    }

    private static void click(Minecraft mc, LocalPlayer player, ShizukuCraftMenu menu, int slot, int button) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, ClickType.PICKUP, player);
    }

    /** 在背包（82..）里找第一个满足该配料的物品槽。 */
    private static int findSourceSlot(ShizukuCraftMenu menu, Ingredient ingredient) {
        for (int i = FIRST_INVENTORY; i < menu.slots.size(); i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty() && ingredient.test(stack)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 缺哪些材料（返回配方输入列表里的下标）：用配方自己的 {@link Ingredient#test(ItemStack)} 逐格模拟扣除。
     * 可用物品 = 背包 + 工作台 9x9 里现有的（现有输入会被退回背包再重新摆放）。
     */
    private static List<Integer> findMissing(ShizukuCraftMenu menu, List<SlotView> wanted) {
        List<ItemStack> pool = new ArrayList<>();
        for (int i = FIRST_INVENTORY; i < menu.slots.size(); i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty()) {
                pool.add(stack.copy());
            }
        }
        for (int i = FIRST_INPUT; i < FIRST_INPUT + INPUT_COUNT; i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty()) {
                pool.add(stack.copy());
            }
        }
        List<Integer> missing = new ArrayList<>();
        for (int index = 0; index < wanted.size(); index++) {
            SlotView slot = wanted.get(index);
            boolean found = false;
            for (ItemStack candidate : pool) {
                if (candidate.getCount() > 0 && slot.ingredient().test(candidate)) {
                    candidate.shrink(1);
                    found = true;
                    break;
                }
            }
            if (!found) {
                missing.add(index);
            }
        }
        return missing;
    }

    /** 在缺材料的输入槽上画红色遮罩（照抄 REI SimpleTransferHandler.renderMissingInput 的画法）。 */
    private static void renderMissing(GuiGraphics graphics, Set<Integer> missingIndices, List<Widget> widgets) {
        int i = 0;
        for (Widget widget : widgets) {
            if (widget instanceof Slot slot && slot.getNoticeMark() == Slot.INPUT) {
                if (missingIndices.contains(i++)) {
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 50);
                    Rectangle innerBounds = slot.getInnerBounds();
                    graphics.fill(innerBounds.x, innerBounds.y, innerBounds.getMaxX(), innerBounds.getMaxY(), 0x40ff0000);
                    graphics.pose().popPose();
                }
            }
        }
    }
}
