package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.compat.RecipeViewData;
import com.buwan.shizuku.client.compat.RecipeViewData.SlotView;
import com.buwan.shizuku.registry.ModBlocks;
import com.buwan.shizuku.shizuku;
import java.util.ArrayList;
import java.util.List;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * REI 分类：雫工作台（9x9 输入网格 + 输出槽）。
 *
 * <p>标题沿用 JEI 分类的翻译键，所以 REI 里也显示「雫合成」；
 * 分类 id 与配方类型一致（{@code shizuku:crafting_table_recipe}）。</p>
 */
public class ShizukuReiCategory implements DisplayCategory<ShizukuReiDisplay> {

    public static final CategoryIdentifier<ShizukuReiDisplay> ID =
            CategoryIdentifier.of(shizuku.MODID, "crafting_table_recipe");


    /** 面板四周留 4px（与 REI 自带分类的 recipe base 一致）。 */
    private static final int PADDING = 4;

    @Override
    public CategoryIdentifier<? extends ShizukuReiDisplay> getCategoryIdentifier() {
        return ID;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.category.shizuku.shizuku_crafting_table");
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(new ItemStack((ItemLike) ModBlocks.SHIZUKU_CRAFTING_TABLE.get()));
    }

    @Override
    public int getDisplayWidth(ShizukuReiDisplay display) {
        return RecipeViewData.TEXTURE_WIDTH + PADDING * 2;
    }

    @Override
    public int getDisplayHeight() {
        return RecipeViewData.TEXTURE_HEIGHT + PADDING * 2;
    }

    @Override
    public List<Widget> setupDisplay(ShizukuReiDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int originX = bounds.x + PADDING;
        int originY = bounds.y + PADDING;
        // 底框用 REI 自己的 createRecipeBase，9x9 输入格和产出格也交给 REI 的 Slot 元件自己画
        // （默认的 18x18 原版风格槽位）—— 不再画 JEI 那张自带格子的贴图：既贴近 REI 自己的界面风格，
        // 也避免贴图里 26x24 的产出底框和 REI 的槽位叠成两个格子。槽位坐标沿用与 JEI 相同的布局。
        List<EntryIngredient> inputs = display.inputEntries();
        for (int i = 0; i < display.layout().inputs().size(); i++) {
            SlotView slot = display.layout().inputs().get(i);
            widgets.add(Widgets.createSlot(new Point(originX + slot.x(), originY + slot.y()))
                    .entries(inputs.get(i)).markInput());
        }
        widgets.add(Widgets.createSlot(
                        new Point(originX + RecipeViewData.OUTPUT_X, originY + RecipeViewData.OUTPUT_Y))
                .entries(display.outputEntries().get(0)).markOutput());
        return widgets;
    }
}
