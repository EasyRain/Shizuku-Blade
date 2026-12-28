package com.buwan.shizuku.rei;

import com.buwan.shizuku.crafting.ITierCraftingRecipe;
import com.buwan.shizuku.registry.ModRecipeTypes;
import com.buwan.shizuku.shizuku;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;

/**
 * REI 公共插件（Fabric 26.1.2，入口点 {@code rei_common}）。
 *
 * <p>REI 26.1 起展示对象改在服务端注册并序列化同步：{@link #registerDisplays} 用 RecipeManager 里的
 * 配方填充展示（{@code ServerDisplayRegistry.beginRecipeFiller}），{@link #registerDisplaySerializer}
 * 注册「配方展示 ↔ 网络/存档」的编解码器；客户端只收到反序列化后的 {@link ShizukuReiDisplay}。</p>
 */
public class ShizukuReiCommonPlugin implements REICommonPlugin {

    @Override
    public void registerDisplays(ServerDisplayRegistry registry) {
        registry.beginRecipeFiller(ITierCraftingRecipe.class)
                .filterType(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get())
                .fill(ShizukuReiDisplay::new);
    }

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        registry.register(shizuku.prefix("crafting_table_recipe"), ShizukuReiDisplay.SERIALIZER);
    }
}
