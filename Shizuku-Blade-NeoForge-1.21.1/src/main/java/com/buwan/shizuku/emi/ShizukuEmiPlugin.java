package com.buwan.shizuku.emi;

import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.registry.ModBlocks;
import com.buwan.shizuku.registry.ModMenus;
import com.buwan.shizuku.registry.ModRecipeTypes;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * EMI 插件（1.20.1 Forge）：注册「雫合成」分类、配方和工作台（催化剂）。
 *
 * <p>Forge 上 EMI 通过扫描 {@code @EmiEntrypoint} 注解找到插件类（不是 fabric.mod.json 的 entrypoint）。</p>
 *
 * <p>同时装了 JEI + EMI 时，EMI 内置的 JEMI 会把 JEI 插件也搬进来；EMI 自己的 JEMI 会跳过
 * 已有原生 EMI 插件/分类的模组（按 namespace 和分类 id 判断），所以这里不会和 JEI 分类重复。</p>
 */
@EmiEntrypoint
public class ShizukuEmiPlugin implements EmiPlugin {

    /** 分类 id 与配方类型一致（{@code shizuku:crafting_table_recipe}），JEMI 据此识别「原生已有」。 */
    public static final EmiRecipeCategory CRAFTING_TABLE = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath("shizuku", "crafting_table_recipe"),
            EmiStack.of(new ItemStack((ItemLike) ModBlocks.SHIZUKU_CRAFTING_TABLE.get()))) {
        @Override
        public Component getName() {
            return Component.translatable("jei.category.shizuku.shizuku_crafting_table");
        }
    };

    private static ItemStack workbenchStack() {
        return new ItemStack((ItemLike) ModBlocks.SHIZUKU_CRAFTING_TABLE.get());
    }

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CRAFTING_TABLE);
        registry.addWorkstation(CRAFTING_TABLE, EmiStack.of(workbenchStack()));
        List<net.minecraft.world.item.crafting.RecipeHolder<ITierCraftingRecipe>> recipes = registry.getRecipeManager()
                .getAllRecipesFor(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get());
        for (net.minecraft.world.item.crafting.RecipeHolder<ITierCraftingRecipe> holder : recipes) {
            registry.addRecipe(new ShizukuEmiRecipe(holder));
        }
        // 「填充配方」按钮（把材料从背包移进 9x9 输入格）
        registry.addRecipeHandler(ModMenus.SHIZUKU_CRAFT_TABLE.get(), new ShizukuEmiRecipeHandler());
    }
}
