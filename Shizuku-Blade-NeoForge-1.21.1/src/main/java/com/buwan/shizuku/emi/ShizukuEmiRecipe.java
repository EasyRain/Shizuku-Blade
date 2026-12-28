package com.buwan.shizuku.emi;

import com.buwan.shizuku.client.compat.RecipeViewData;
import com.buwan.shizuku.client.compat.RecipeViewData.SlotView;
import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.shizuku;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** EMI 中一条雫工作台配方：9x9 输入网格 + 输出槽，布局与 JEI 分类一致。 */
public class ShizukuEmiRecipe implements EmiRecipe {

    private static final ResourceLocation TEXTURE = shizuku.prefix("textures/gui/jei/shizuku_crafting_jei.png");

    private final ITierCraftingRecipe recipe;
    private final RecipeHolder<ITierCraftingRecipe> holder;
    private final RecipeViewData.Layout layout;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;
    private final ResourceLocation id;

    public ShizukuEmiRecipe(RecipeHolder<ITierCraftingRecipe> holder) {
        ITierCraftingRecipe recipe = holder.value();
        this.recipe = recipe;
        this.holder = holder;
        this.id = holder.id();
        ClientLevel level = Minecraft.getInstance().level;
        RegistryAccess access = level != null ? level.registryAccess() : RegistryAccess.EMPTY;
        this.layout = RecipeViewData.build(recipe, access);

        List<EmiIngredient> in = new ArrayList<>();
        for (SlotView slot : layout.inputs()) {
            List<EmiStack> stacks = new ArrayList<>();
            for (ItemStack stack : slot.stacks()) {
                if (!stack.isEmpty()) {
                    stacks.add(EmiStack.of(stack));
                }
            }
            in.add(EmiIngredient.of(stacks));
        }
        this.inputs = List.copyOf(in);

        ItemStack output = layout.output();
        this.outputs = output == null || output.isEmpty() ? List.of() : List.of(EmiStack.of(output));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return ShizukuEmiPlugin.CRAFTING_TABLE;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return RecipeViewData.TEXTURE_WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return RecipeViewData.TEXTURE_HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // 贴图 256x256，只取左上 189x163；EMI 的 7 参 addTexture 按 256 贴图计算，正好对得上
        widgets.addTexture(TEXTURE, 0, 0, 0, 0, RecipeViewData.TEXTURE_WIDTH, RecipeViewData.TEXTURE_HEIGHT);
        for (int i = 0; i < layout.inputs().size(); i++) {
            SlotView slot = layout.inputs().get(i);
            widgets.addSlot(inputs.get(i), slot.x(), slot.y());
        }
        if (!outputs.isEmpty()) {
            widgets.addSlot(outputs.get(0), RecipeViewData.OUTPUT_X, RecipeViewData.OUTPUT_Y).recipeContext(this);
        }
    }

    @Override
    public RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
}
