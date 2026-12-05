package com.buwan.shizuku.item;

import com.buwan.shizuku.sa.JudgmentConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 喵石掉落判定（与作者 Forge 1.20.1 的 {@code shizuku#isHostileMob} 一一对应）。
 *
 * <p>只认 11 种**原版**敌对生物：模组生物（Cobblemon、灾变等）不算 —— 这是上游原样行为，不是漏写。
 * 概率取 {@link JudgmentConfig#meowStoneDropPercent()}（0~100，默认 1，0 = 关闭）。</p>
 */
public final class MeowStoneDrops {

    private MeowStoneDrops() {
    }

    public static boolean isHostileMob(EntityType<?> type) {
        return type == EntityType.ZOMBIE
            || type == EntityType.SKELETON
            || type == EntityType.CREEPER
            || type == EntityType.SPIDER
            || type == EntityType.CAVE_SPIDER
            || type == EntityType.ENDERMAN
            || type == EntityType.WITCH
            || type == EntityType.BLAZE
            || type == EntityType.GHAST
            || type == EntityType.MAGMA_CUBE
            || type == EntityType.SLIME;
    }

    /** 死亡时判定并掉落；返回是否真的掉了（只为测试/日志方便）。 */
    public static boolean tryDrop(LivingEntity entity, Item stone) {
        if (entity.level().isClientSide() || !isHostileMob(entity.getType())) {
            return false;
        }
        if (entity.getRandom().nextFloat() >= JudgmentConfig.meowStoneDropChance()) {
            return false;
        }
        entity.spawnAtLocation(new ItemStack(stone));
        return true;
    }
}
