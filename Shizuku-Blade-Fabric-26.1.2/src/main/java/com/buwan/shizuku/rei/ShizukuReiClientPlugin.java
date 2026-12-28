package com.buwan.shizuku.rei;

import com.buwan.shizuku.client.screen.ShizukuCraftScreen;
import com.buwan.shizuku.registry.ModBlocks;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.ItemStack;

/**
 * REI 客户端插件（Fabric 26.1.2，入口点 {@code rei_client}）。
 *
 * <p>配方展示本身在服务端注册（见 {@link ShizukuReiCommonPlugin}），客户端这里只注册：
 * 分类 + 工作台催化剂、「雫工作台」界面里点结果箭头打开配方的点击区域、
 * 以及「+」快速移动的自定义 TransferHandler。</p>
 */
public class ShizukuReiClientPlugin implements REIClientPlugin {

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new ShizukuReiCategory());
        // 工作台作为催化剂：在配方界面左上角的「工作台」图标里选它即可只看雫合成
        registry.addWorkstations(ShizukuReiCategory.ID,
                EntryStacks.of(new ItemStack(ModBlocks.SHIZUKU_CRAFTING_TABLE.get())));
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        // 合成界面里点结果箭头也能直接打开对应配方（坐标同 JEI 插件的 click area）
        registry.registerContainerClickArea(new Rectangle(174, 90, 22, 12),
                ShizukuCraftScreen.class, ShizukuReiCategory.ID);
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        // 「+」快速移动物品：自定义 TransferHandler，用 RequestDefinition / 物品匹配
        // （REI 的 SimpleTransferHandler 会跳过受损/附魔/自定义名称的物品，认不出打过怪的刀）
        registry.register(new ShizukuReiTransferHandler());
    }
}
