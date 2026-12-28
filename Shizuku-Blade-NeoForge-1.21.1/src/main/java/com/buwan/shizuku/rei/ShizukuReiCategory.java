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
import net.minecraft.resources.ResourceLocation;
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

    private static final ResourceLocation TEXTURE = shizuku.prefix("textures/gui/jei/shizuku_crafting_jei.png");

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
        // 贴图本身是 256x256，只有左上 189x163 是面板；这里显式传贴图尺寸，避免按 256 拉伸错位
        widgets.add(Widgets.createTexturedWidget(TEXTURE, originX, originY, 0, 0,
                RecipeViewData.TEXTURE_WIDTH, RecipeViewData.TEXTURE_HEIGHT,
                RecipeViewData.TEXTURE_SIZE, RecipeViewData.TEXTURE_SIZE));

        List<EntryIngredient> inputs = display.inputEntries();
        for (int i = 0; i < display.layout().inputs().size(); i++) {
            SlotView slot = display.layout().inputs().get(i);
            // 面板贴图（189x163 的 shizuku_crafting_jei.png）里已经画好了 9x9 格子与 26x24 的产出底框；
            // REI 的 Slot 默认还会再叠一个 18x18 的原版槽位背景（输入格正好重合，产出格就变成大小两个框）。
            // 关掉 REI 的槽位背景，只保留贴图里的格子。
            widgets.add(Widgets.createSlot(new Point(originX + slot.x(), originY + slot.y()))
                    .entries(inputs.get(i)).disableBackground().markInput());
        }
        widgets.add(Widgets.createSlot(
                        new Point(originX + RecipeViewData.OUTPUT_X, originY + RecipeViewData.OUTPUT_Y))
                .entries(display.outputEntries().get(0)).disableBackground().markOutput());
        return widgets;
    }
}
