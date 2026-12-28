package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.screen.ShizukuCraftScreen;
import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.registry.ModBlocks;
import com.buwan.shizuku.registry.ModRecipeTypes;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * REI 插件（1.20.1 Forge）：注册「雫合成」分类、配方、工作台（催化剂）和合成界面的点击区域。
 *
 * <p>REI 不会读取 JEI 插件，所以没有这个类时 REI 用户看不到雫工作台的任何配方。
 * 配方数据与 JEI 分类共用 {@code RecipeViewData}，布局/产物解析完全一致。</p>
 */
@REIPluginClient
public class ShizukuReiPlugin implements REIClientPlugin {

    private static ItemStack workbenchStack() {
        return new ItemStack((ItemLike) ModBlocks.SHIZUKU_CRAFTING_TABLE.get());
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new ShizukuReiCategory());
        // 工作台作为催化剂：在配方界面左上角的「工作台」图标里选它即可只看雫合成
        registry.addWorkstations(ShizukuReiCategory.ID, EntryStacks.of(workbenchStack()));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerDisplays(DisplayRegistry registry) {
        registry.registerRecipeFiller(ITierCraftingRecipe.class,
                ModRecipeTypes.CRAFTING_TABLE_RECIPE.get(), ShizukuReiDisplay::new);
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        // 合成界面里点结果箭头也能直接打开对应配方（坐标同 JEI 插件的 click area）
        registry.registerContainerClickArea(new Rectangle(174, 90, 22, 12),
                ShizukuCraftScreen.class, ShizukuReiCategory.ID);
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        // 「+」快速移动物品：自定义 TransferHandler，用配方自己的 Ingredient#test 匹配
        // （REI 的 SimpleTransferHandler 会跳过受损/附魔/自定义名称的物品，认不出打过怪的刀）
        registry.register(new ShizukuReiTransferHandler());
    }
}
