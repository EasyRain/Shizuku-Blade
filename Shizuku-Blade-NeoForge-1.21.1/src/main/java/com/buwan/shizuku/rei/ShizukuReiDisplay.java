package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.compat.RecipeViewData;
import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * REI 中一条雫工作台配方的展示：输入槽按 9x9 网格里的实际位置排布，输出槽取解析后的命名刀。
 *
 * <p>只存在客户端（由 {@code DisplayRegistry.registerRecipeFiller} 从客户端的 RecipeManager 构造），
 * 不需要网络序列化。</p>
 */
public class ShizukuReiDisplay implements Display {

    private final ITierCraftingRecipe recipe;
    private final RecipeViewData.Layout layout;
    private final List<EntryIngredient> inputEntries;
    private final List<EntryIngredient> outputEntries;
    private final ResourceLocation recipeId;

    public ShizukuReiDisplay(RecipeHolder<ITierCraftingRecipe> holder) {
        ITierCraftingRecipe recipe = holder.value();
        this.recipe = recipe;
        ClientLevel level = Minecraft.getInstance().level;
        RegistryAccess access = level != null ? level.registryAccess() : RegistryAccess.EMPTY;
        this.layout = RecipeViewData.build(recipe, access);
        this.recipeId = holder.id();
        this.inputEntries = layout.inputs().stream()
                .map(slot -> EntryIngredient.of(slot.stacks().stream().map(EntryStacks::of).toList()))
                .toList();
        ItemStack output = layout.output();
        this.outputEntries = List.of(EntryIngredient.of(EntryStacks.of(
                output == null ? ItemStack.EMPTY : output)));
    }

    public ITierCraftingRecipe recipe() {
        return recipe;
    }

    public RecipeViewData.Layout layout() {
        return layout;
    }

    public List<EntryIngredient> inputEntries() {
        return inputEntries;
    }

    public List<EntryIngredient> outputEntries() {
        return outputEntries;
    }

    @Override
    public List<EntryIngredient> getInputEntries() {
        return inputEntries;
    }

    @Override
    public List<EntryIngredient> getOutputEntries() {
        return outputEntries;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return ShizukuReiCategory.ID;
    }

    @Override
    public Optional<ResourceLocation> getDisplayLocation() {
        return Optional.ofNullable(recipeId);
    }
}
