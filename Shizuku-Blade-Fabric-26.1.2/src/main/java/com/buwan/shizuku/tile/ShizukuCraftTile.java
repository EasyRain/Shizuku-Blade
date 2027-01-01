package com.buwan.shizuku.tile;

import com.buwan.shizuku.compat.ItemStackHandler;
import com.buwan.shizuku.menu.ShizukuCraftMenu;
import com.buwan.shizuku.registry.ModTileEntities;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ShizukuCraftTile extends BlockEntity implements MenuProvider, ExtendedMenuProvider<BlockPos> {

    public static final int GRID = 9;
    public static final int SLOT_COUNT = 81;

    /** 内容变化时标记方块实体为脏；否则区块不标脏、存档时可能存的是旧数据 → 退出重进物品消失。 */
    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onChange(int slot) {
            ShizukuCraftTile.this.setChanged();
        }
    };

    public ShizukuCraftTile(BlockPos pos, BlockState blockState) {
        super(ModTileEntities.SHIZUKU_CRAFT_TILE.get(), pos, blockState);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.shizuku.shizuku_crafting_table");
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.getBlockPos();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ShizukuCraftMenu(containerId, playerInventory, this.getBlockPos());
    }

    /**
     * 26.1 的方块实体移除副作用：方块被移除（玩家挖掉等）时把 9x9 里的东西掉出来。
     * 旧代码写在 Block#destroy 重写上，但那是空方法、实际没人调用（1.21.1 的 onRemove 在 26.1 改名为
     * affectNeighborsAfterRemoval，内容掉落由 BlockEntity#preRemoveSideEffects 负责）。
     */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            ItemStackHandler handler = this.inventory;
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
            Containers.updateNeighboursAfterDestroy(state, this.level, pos);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        this.inventory.deserialize(input);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        this.inventory.serialize(output);
    }
}
