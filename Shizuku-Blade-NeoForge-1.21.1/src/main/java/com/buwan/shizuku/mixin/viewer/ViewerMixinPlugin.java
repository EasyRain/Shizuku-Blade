package com.buwan.shizuku.mixin.viewer;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * REI / EMI 的 tooltip mixin 只在对应查看器安装时应用。
 *
 * <p>mixin 配置读取得很早，那时候 {@code ModList.get()} 还没初始化（Forge 1.20.1 上试过，直接 NPE 导致
 * mixin 被拒），所以用更早的 {@link LoadingModList}。只查元数据，不加载任何 REI/EMI 类
 * （mixin prepare 阶段加载引用了 Minecraft 类型的类容易触发提前加载）。</p>
 */
public final class ViewerMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String pkg) {}
    public String getRefMapperConfig() { return null; }

    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // 这个包里的 mixin 只有两类：ReiXxx（REI）和其余全部是 EMI 的（EmiRenderHelperTooltipMixin、
        // SlotWidgetTooltipMixin、RecipeScreenTooltipResetMixin —— 名字不带 Emi 前缀也算 EMI）
        String modId = mixinClassName.contains(".Rei") ? "roughlyenoughitems" : "emi";
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    public void acceptTargets(Set<String> ours, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
