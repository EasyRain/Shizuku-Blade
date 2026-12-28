package com.buwan.shizuku.client.compat;

import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.crafting.ShapedTableCraftingRecipe;
import com.buwan.shizuku.crafting.ShapelessTableCraftingRecipe;
import com.buwan.shizuku.util.BladeStacks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mods.flammpfeil.slashblade.recipe.RequestDefinition;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 给 REI（26.1）共用的展示数据：把 {@link ITierCraftingRecipe} 解析成 9x9 输入槽
 * （坐标 + 格位号 + 原始 Ingredient + 命名刀要求 + 可展示的物品列表）和输出槽。
 *
 * <p>26.1 的 {@link Ingredient} 不再携带命名刀 request（只按物品匹配），命名刀要求由配方自己
 * 另存（{@link ShapedTableCraftingRecipe#requestAt(int)}），这里把 request 一并带给展示层，
 * 既用于展示命名刀、也用于 REI 的「+」填充时按 RequestDefinition 匹配玩家背包里的刀。</p>
 *
 * <p>布局与 JEI 分类保持一致：9x9 网格居中、输出在 (167, 74)、背景贴图 189x163（取自 256x256 的
 * {@code shizuku_crafting_jei.png}）。</p>
 *
 * <p>纯公共侧代码（服务端也会调用），不能引用任何客户端类。</p>
 */
public final class RecipeViewData {

    public static final int TEXTURE_WIDTH = 189;
    public static final int TEXTURE_HEIGHT = 163;
    public static final int TEXTURE_SIZE = 256;
    public static final int OUTPUT_X = 167;
    public static final int OUTPUT_Y = 74;

    /** 一个输入槽：左上角 (x, y)、对应 9x9 格位号（0~80，行优先）、原始配料、命名刀要求（可空）、可展示的物品列表。 */
    public record SlotView(int x, int y, int cell, Ingredient ingredient, RequestDefinition request,
                           List<ItemStack> stacks) {}

    /** 整条配方的展示数据。 */
    public record Layout(List<SlotView> inputs, ItemStack output) {}

    private RecipeViewData() {}

    public static Layout build(ITierCraftingRecipe recipe, RegistryAccess access) {
        List<Optional<Ingredient>> inputs = recipe.ingredientSlots();
        if (inputs == null) {
            inputs = List.of();
        }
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
                    Ingredient ingredient = inputs.get(index).orElse(null);
                    if (ingredient != null) {
                        int cell = (i + offset) * 9 + (j + offset);
                        RequestDefinition request = shaped.requestAt(index);
                        slots.add(new SlotView(18 * (j + offset) + 1, 18 * (i + offset) + 1, cell,
                                ingredient, request, stacksFor(ingredient, request, access)));
                    }
                }
            }
        } else if (recipe instanceof ShapelessTableCraftingRecipe) {
            int index = 0;
            for (Optional<Ingredient> slot : inputs) {
                if (slot.isPresent()) {
                    slots.add(new SlotView(18 * (index % 9) + 1, 18 * (index / 9) + 1, index,
                            slot.get(), null, stacksFor(slot.get(), null, access)));
                    index++;
                }
            }
        }

        ItemStack output = ItemStack.EMPTY;
        if (recipe instanceof ShapedTableCraftingRecipe shaped) {
            if (access != null) {
                output = shaped.buildResult(access);
            }
        } else if (recipe instanceof ShapelessTableCraftingRecipe shapeless) {
            output = shapeless.buildResult();
        }
        return new Layout(slots, BladeStacks.canonical(output, access));
    }

    private static List<ItemStack> stacksFor(Ingredient ingredient, RequestDefinition request, RegistryAccess access) {
        if (request != null) {
            ItemStack blade = resolveBlade(request, access);
            if (!blade.isEmpty()) {
                return List.of(BladeStacks.canonical(blade, access));
            }
        }
        List<ItemStack> stacks = new ArrayList<>();
        ingredient.items().forEach(holder -> {
            ItemStack stack = new ItemStack(holder.value());
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        });
        return stacks;
    }

    /** 按定义注册表键取完整命名刀；取不到返回 EMPTY（此时退回原始配料）。 */
    private static ItemStack resolveBlade(RequestDefinition request, RegistryAccess access) {
        if (request == null || request.getName() == null || access == null) {
            return ItemStack.EMPTY;
        }
        return access.lookupOrThrow(SlashBladeDefinition.REGISTRY_KEY)
                .get(ResourceKey.create(SlashBladeDefinition.REGISTRY_KEY, request.getName()))
                .map(holder -> holder.value().getBlade())
                .orElse(ItemStack.EMPTY);
    }
}
