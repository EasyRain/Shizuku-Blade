package com.buwan.shizuku.client.compat;

import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.crafting.ShapedTableCraftingRecipe;
import com.buwan.shizuku.crafting.ShapelessTableCraftingRecipe;
import java.util.ArrayList;
import java.util.List;
import mods.flammpfeil.slashblade.recipe.RequestDefinition;
import mods.flammpfeil.slashblade.recipe.SlashBladeIngredient;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 给非 JEI 的配方查看器（REI / EMI）共用的展示数据：把 {@link ITierCraftingRecipe}
 * 解析成「输入槽（坐标 + 候选物品）+ 输出槽」。
 *
 * <p>布局和 {@code ShizukuCraftingTableCategory}（JEI）保持一致：9x9 网格居中、输出在
 * (167, 74)、背景贴图 189x163（取自 256x256 的 {@code shizuku_crafting_jei.png}）。</p>
 *
 * <p>拔刀剑配料的 request 是私有字段，和 JEI 那里一样用反射读出来，再去
 * {@code SlashBladeDefinition} 注册表取完整命名刀展示；解析不出来就退回
 * {@code Ingredient#getItems()}。</p>
 */
public final class RecipeViewData {

    public static final int TEXTURE_WIDTH = 189;
    public static final int TEXTURE_HEIGHT = 163;
    public static final int TEXTURE_SIZE = 256;
    public static final int OUTPUT_X = 167;
    public static final int OUTPUT_Y = 74;

    /**
     * 一个输入槽：左上角 (x, y)（相对背景贴图左上角）、对应的 9x9 格位号（0~80，行优先）、
     * 原始配料（用于配方匹配 / 快速移动）和可展示的物品列表。
     */
    public record SlotView(int x, int y, int cell, Ingredient ingredient, List<ItemStack> stacks) {}

    /** 整条配方的展示数据。 */
    public record Layout(List<SlotView> inputs, ItemStack output) {}

    private RecipeViewData() {}

    public static Layout build(ITierCraftingRecipe recipe, RegistryAccess access) {
        NonNullList<Ingredient> inputs = recipe.getIngredients();
        List<SlotView> slots = new ArrayList<>();
        if (recipe instanceof ShapedTableCraftingRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            int offset = Math.floorDiv(9 - width, 2);
            for (int i = 0; i < height; i++) {
                for (int j = 0; j < width; j++) {
                    int index = j + i * width;
                    if (index >= inputs.size()) {
                        continue;
                    }
                    Ingredient ingredient = inputs.get(index);
                    if (!ingredient.isEmpty()) {
                        int cell = (i + offset) * 9 + (j + offset);
                        slots.add(new SlotView(18 * (j + offset) + 1, 18 * (i + offset) + 1, cell,
                                ingredient, stacksFor(ingredient, access)));
                    }
                }
            }
        } else if (recipe instanceof ShapelessTableCraftingRecipe) {
            int index = 0;
            for (Ingredient ingredient : inputs) {
                if (!ingredient.isEmpty()) {
                    slots.add(new SlotView(18 * (index % 9) + 1, 18 * (index / 9) + 1, index,
                            ingredient, stacksFor(ingredient, access)));
                    index++;
                }
            }
        }
        return new Layout(slots, resolveOutput(recipe, access));
    }

    private static List<ItemStack> stacksFor(Ingredient ingredient, RegistryAccess access) {
        RequestDefinition request = requestOf(ingredient);
        ItemStack blade = resolveBladeFor(request, access);
        if (!blade.isEmpty()) {
            return List.of(blade);
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    private static ItemStack resolveOutput(ITierCraftingRecipe recipe, RegistryAccess access) {
        if (recipe instanceof ShapedTableCraftingRecipe shaped && shaped.getOutputBlade() != null) {
            SlashBladeDefinition def = access.registryOrThrow(SlashBladeDefinition.REGISTRY_KEY)
                    .get(shaped.getOutputBlade());
            if (def != null) {
                return def.getBlade();
            }
        }
        return recipe.getResultItem(access);
    }

    private static ItemStack resolveBladeFor(RequestDefinition request, RegistryAccess access) {
        if (request == null || request.getName() == null) {
            return ItemStack.EMPTY;
        }
        SlashBladeDefinition def = access.registryOrThrow(SlashBladeDefinition.REGISTRY_KEY).get(request.getName());
        return def == null ? ItemStack.EMPTY : def.getBlade().copy();
    }

    /** {@code SlashBladeIngredient#request}（私有字段、无 getter）。 */
    private static final java.lang.reflect.Field REQUEST_FIELD = findRequestField();

    private static java.lang.reflect.Field findRequestField() {
        Class<?> type = SlashBladeIngredient.class;
        while (type != null && type != Object.class) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (RequestDefinition.class.isAssignableFrom(field.getType())) {
                    try {
                        field.setAccessible(true);
                        return field;
                    } catch (Throwable ignored) {
                        return null;
                    }
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private static RequestDefinition requestOf(Ingredient ingredient) {
        Object custom = ingredient.getCustomIngredient();
        if (custom == null || REQUEST_FIELD == null) {
            return null;
        }
        try {
            Object value = REQUEST_FIELD.get(custom);
            return value instanceof RequestDefinition def ? def : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

}
