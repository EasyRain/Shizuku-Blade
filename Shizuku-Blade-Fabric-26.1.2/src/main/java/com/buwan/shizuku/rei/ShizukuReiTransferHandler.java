package com.buwan.shizuku.rei;

import com.buwan.shizuku.menu.ShizukuCraftMenu;
import com.buwan.shizuku.rei.ShizukuReiDisplay.SlotData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/**
 * REI 的「+」快速移动物品（雫工作台，REI 26.1 版）。
 *
 * <p>26.1 的展示对象是从服务端同步过来的 {@link ShizukuReiDisplay}，客户端手里已经没有
 * {@code Ingredient#test}（26.1 的 Ingredient 只剩物品集合、且配方本体不在客户端）。
 * 所以每个槽位的匹配规则改为：命名刀槽用同步过来的 {@code RequestDefinition#test(ItemStack)}
 * （与配方 / 工作台判定一致，认得出打过怪、改了 NBT 的刀）；普通物品槽按同步过来的
 * EntryIngredient 里的物品类型匹配。</p>
 *
 * <p>找到材料后用原版的容器输入（{@code handleContainerInput} + {@code ContainerInput.PICKUP/QUICK_MOVE}）
 * 把物品搬进 9x9 输入格，不依赖 REI 的服务端填充包。</p>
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
        List<SlotData> wanted = display.slotData();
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
                mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, player);
            }
        }
        // 2) 按配方逐格放入：材料可能来自背包（或刚退回背包的旧输入）
        for (SlotData slot : wanted) {
            int source = findSourceSlot(menu, slot);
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
        mc.gameMode.handleContainerInput(menu.containerId, slot, button, ContainerInput.PICKUP, player);
    }

    /** 在背包（82..）里找第一个满足该槽位要求的物品槽。 */
    private static int findSourceSlot(ShizukuCraftMenu menu, SlotData slot) {
        for (int i = FIRST_INVENTORY; i < menu.slots.size(); i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty() && matches(slot, stack)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 该物品能不能放进这个槽位：
     * 命名刀槽用同步过来的 {@code RequestDefinition#test}（和配方 / 工作台判定同一套规则）；
     * 普通物品槽按 EntryIngredient 里列出的物品类型匹配。
     */
    private static boolean matches(SlotData slot, ItemStack stack) {
        if (slot.request().isPresent()) {
            return slot.request().get().test(stack);
        }
        for (EntryStack<?> entry : slot.ingredient()) {
            if (entry.isEmpty()) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof ItemStack candidate && !candidate.isEmpty()
                    && ItemStack.isSameItem(candidate, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 缺哪些材料（返回配方输入列表里的下标）：逐格模拟扣除。
     * 可用物品 = 背包 + 工作台 9x9 里现有的（现有输入会被退回背包再重新摆放）。
     */
    private static List<Integer> findMissing(ShizukuCraftMenu menu, List<SlotData> wanted) {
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
            SlotData slot = wanted.get(index);
            boolean found = false;
            for (ItemStack candidate : pool) {
                if (candidate.getCount() > 0 && matches(slot, candidate)) {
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

    /** 在缺材料的输入槽上画红色遮罩（照搬 REI SimpleTransferHandler.renderMissingInput 的画法）。 */
    private static void renderMissing(GuiGraphics graphics, Set<Integer> missingIndices, List<Widget> widgets) {
        int i = 0;
        for (Widget widget : widgets) {
            if (widget instanceof Slot slot && slot.getNoticeMark() == Slot.INPUT) {
                if (missingIndices.contains(i++)) {
                    Rectangle innerBounds = slot.getInnerBounds();
                    graphics.fill(innerBounds.x, innerBounds.y, innerBounds.getMaxX(), innerBounds.getMaxY(),
                            0x40ff0000);
                }
            }
        }
    }
}
