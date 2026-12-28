package com.buwan.shizuku.client.compat;

import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.crafting.ShapedTableCraftingRecipe;
import com.buwan.shizuku.crafting.ShapelessTableCraftingRecipe;
import com.buwan.shizuku.util.BladeStacks;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import mods.flammpfeil.slashblade.recipe.RequestDefinition;
import mods.flammpfeil.slashblade.recipe.SlashBladeIngredient;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 给非 JEI 的配方查看器（REI / EMI）共用的展示数据（1.21.1 版）：把 {@link ITierCraftingRecipe}
 * 解析成 9x9 输入槽（坐标 + 格位号 + 原始 Ingredient + 展示物品）和输出槽。
 *
 * <p>布局与 JEI 分类保持一致：9x9 网格居中、输出在 (167, 74)、背景贴图 189x163（取自 256x256 的
 * {@code shizuku_crafting_jei.png}）。</p>
 */
public final class RecipeViewData {

    public static final int TEXTURE_WIDTH = 189;
    public static final int TEXTURE_HEIGHT = 163;
    public static final int TEXTURE_SIZE = 256;
    public static final int OUTPUT_X = 167;
    public static final int OUTPUT_Y = 74;

    /** 一个输入槽：左上角 (x, y)、对应 9x9 格位号（0~80，行优先）、原始配料、可展示的物品列表。 */
    public record SlotView(int x, int y, int cell, Ingredient ingredient, List<ItemStack> stacks) {}

    /** 整条配方的展示数据。 */
    public record Layout(List<SlotView> inputs, ItemStack output) {}

    private RecipeViewData() {}

    public static Layout build(ITierCraftingRecipe recipe, HolderLookup.Provider access) {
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
        return new Layout(slots, BladeStacks.canonical(recipe.getResultItem(access), access));
    }

    private static List<ItemStack> stacksFor(Ingredient ingredient, HolderLookup.Provider access) {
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

    /** {@code SlashBladeIngredient#request}（私有字段、无 getter）。 */
    private static final Field REQUEST_FIELD = findRequestField();

    private static Field findRequestField() {
        Class<?> type = SlashBladeIngredient.class;
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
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

    private static ItemStack resolveBladeFor(RequestDefinition request, HolderLookup.Provider access) {
        if (request == null || request.getName() == null) {
            return ItemStack.EMPTY;
        }
        return access.lookupOrThrow(SlashBladeDefinition.REGISTRY_KEY)
                .get(ResourceKey.create(SlashBladeDefinition.REGISTRY_KEY, request.getName()))
                .map(holder -> BladeStacks.canonical(holder.value().getBlade(), access))
                .orElse(ItemStack.EMPTY);
    }
}
