package com.buwan.shizuku.emi;

import com.buwan.shizuku.menu.ShizukuCraftMenu;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import java.util.List;
import net.minecraft.world.inventory.Slot;

/**
 * EMI 的「填充配方」支持：让 EMI 的 + 按钮能把材料从背包移动进雫工作台的 9x9 输入格。
 *
 * <p>槽位布局（{@link ShizukuCraftMenu}）：0 = 输出槽，1..81 = 9x9 输入格（行优先），
 * 82..117 = 玩家背包 27 格 + 快捷栏 9 格（共 118 个槽位）。当前两条配方（mosmicblade / ymblade）
 * 都是 9x9 全满、无偏移，配方的输入顺序正好对应这 81 个输入格。</p>
 */
public class ShizukuEmiRecipeHandler implements StandardRecipeHandler<ShizukuCraftMenu> {

    @Override
    public List<Slot> getInputSources(ShizukuCraftMenu menu) {
        // 玩家背包 27 格 + 快捷栏 9 格（82..117）
        return menu.slots.subList(82, menu.slots.size());
    }

    @Override
    public List<Slot> getCraftingSlots(ShizukuCraftMenu menu) {
        // 9x9 输入格（槽位 1..81）
        return menu.slots.subList(1, 82);
    }

    @Override
    public Slot getOutputSlot(ShizukuCraftMenu menu) {
        return menu.slots.get(0);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe.getCategory() == ShizukuEmiPlugin.CRAFTING_TABLE;
    }
}
