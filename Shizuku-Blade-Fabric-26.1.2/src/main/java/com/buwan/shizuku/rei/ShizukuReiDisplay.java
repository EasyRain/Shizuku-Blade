package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.compat.RecipeViewData;
import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryStacks;
import mods.flammpfeil.slashblade.recipe.RequestDefinition;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * REI 中一条雫工作台配方的展示（REI 26.1 新架构）。
 *
 * <p>26.1 的 REI 改为「服务端注册 + 序列化同步」：展示对象在服务端由
 * {@code ShizukuReiCommonPlugin#registerDisplays(ServerDisplayRegistry)} 从 RecipeManager 的
 * {@link ITierCraftingRecipe} 构造出来，再用已注册的 {@link #SERIALIZER} 编码、同步给客户端；
 * 客户端反序列化后交给 {@link ShizukuReiCategory} 渲染。因此这里的所有字段都必须可序列化，
 * 不能像旧版那样在客户端现场从 {@code Minecraft.getInstance().level} 读配方。</p>
 *
 * <p>字段：输入槽列表（每格带 9x9 格位号、面板坐标、可展示物品、以及命名刀要求 request）、
 * 输出槽、配方 id（{@code location}）。</p>
 */
public class ShizukuReiDisplay implements Display {

    /**
     * 一个输入槽。
     *
     * @param cell       9x9 网格里的格位号（0~80，行优先）——「+」填充时对应菜单的输入槽位
     * @param x          面板内的左上角 x（与 JEI 分类布局一致）
     * @param y          面板内的左上角 y
     * @param ingredient 可展示的物品列表
     * @param request    命名刀要求；没有则为空（普通物品按 ingredient 匹配）
     */
    public record SlotData(int cell, int x, int y, EntryIngredient ingredient, Optional<RequestDefinition> request) {

        public static final Codec<SlotData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.fieldOf("cell").forGetter(SlotData::cell),
                Codec.INT.fieldOf("x").forGetter(SlotData::x),
                Codec.INT.fieldOf("y").forGetter(SlotData::y),
                EntryIngredient.codec().fieldOf("ingredient").forGetter(SlotData::ingredient),
                RequestDefinition.CODEC.optionalFieldOf("request").forGetter(SlotData::request)
        ).apply(inst, SlotData::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, SlotData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SlotData::cell,
                ByteBufCodecs.VAR_INT, SlotData::x,
                ByteBufCodecs.VAR_INT, SlotData::y,
                EntryIngredient.streamCodec(), SlotData::ingredient,
                ByteBufCodecs.optional(RequestDefinition.STREAM_CODEC), SlotData::request,
                SlotData::new);
    }

    public static final DisplaySerializer<ShizukuReiDisplay> SERIALIZER = DisplaySerializer.of(
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    SlotData.CODEC.listOf().fieldOf("slots").forGetter(ShizukuReiDisplay::slotData),
                    EntryIngredient.codec().fieldOf("output").forGetter(ShizukuReiDisplay::output),
                    Identifier.CODEC.optionalFieldOf("location").forGetter(ShizukuReiDisplay::getDisplayLocation)
            ).apply(inst, ShizukuReiDisplay::new)),
            StreamCodec.composite(
                    SlotData.STREAM_CODEC.apply(ByteBufCodecs.list()), ShizukuReiDisplay::slotData,
                    EntryIngredient.streamCodec(), ShizukuReiDisplay::output,
                    ByteBufCodecs.optional(Identifier.STREAM_CODEC), ShizukuReiDisplay::getDisplayLocation,
                    ShizukuReiDisplay::new));

    private final List<SlotData> slotData;
    private final List<EntryIngredient> inputEntries;
    private final EntryIngredient output;
    private final List<EntryIngredient> outputEntries;
    private final Optional<Identifier> location;

    /** 服务端构造：由 RecipeManager 的配方解析成可同步的展示数据。 */
    public ShizukuReiDisplay(RecipeHolder<ITierCraftingRecipe> holder) {
        RegistryAccess access = BasicDisplay.registryAccess();
        RecipeViewData.Layout layout = RecipeViewData.build(holder.value(), access);
        List<SlotData> slots = new ArrayList<>();
        for (RecipeViewData.SlotView slot : layout.inputs()) {
            List<EntryStack<?>> entries = new ArrayList<>();
            for (ItemStack stack : slot.stacks()) {
                if (stack != null && !stack.isEmpty()) {
                    entries.add(EntryStacks.of(stack));
                }
            }
            slots.add(new SlotData(slot.cell(), slot.x(), slot.y(),
                    EntryIngredient.of(entries), Optional.ofNullable(slot.request())));
        }
        this.slotData = List.copyOf(slots);
        this.inputEntries = this.slotData.stream().map(SlotData::ingredient).toList();
        ItemStack out = layout.output();
        this.output = out == null || out.isEmpty()
                ? EntryIngredient.empty()
                : EntryIngredient.of(EntryStacks.of(out));
        this.outputEntries = List.of(this.output);
        this.location = Optional.ofNullable(holder.id()).map(net.minecraft.resources.ResourceKey::identifier);
    }

    /** 反序列化构造（客户端/服务端 codec 与 streamCodec 共用）。 */
    public ShizukuReiDisplay(List<SlotData> slotData, EntryIngredient output, Optional<Identifier> location) {
        this.slotData = List.copyOf(slotData == null ? List.of() : slotData);
        this.inputEntries = this.slotData.stream().map(SlotData::ingredient).toList();
        this.output = output == null ? EntryIngredient.empty() : output;
        this.outputEntries = List.of(this.output);
        this.location = location == null ? Optional.empty() : location;
    }

    public List<SlotData> slotData() {
        return slotData;
    }

    public EntryIngredient output() {
        return output;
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
    public Optional<Identifier> getDisplayLocation() {
        return location;
    }

    @Override
    public DisplaySerializer<? extends Display> getSerializer() {
        return SERIALIZER;
    }
}
