package com.buwan.shizuku.mixin.viewer;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * REI / EMI 的 tooltip mixin 只在对应查看器安装时应用。
 *
 * <p><b>重要约束</b>（与 {@code JeiMixinPlugin} 相同）：这里只能用
 * {@link FabricLoader#isModLoaded(String)} 这类元数据查询，绝对不能加载任何 REI/EMI/Minecraft 类 ——
 * 该插件运行在 mixin 的 prepare 阶段，提前加载引用了 Minecraft 类型的类会导致别的 mixin 目标
 * "loaded too early" 从而启动崩溃。</p>
 *
 * <p>查看器改签名时的保险在配置的 {@code injectors.defaultRequire = 0}：注入失败只记日志，游戏照常运行，
 * tooltip 退化为原版样式。</p>
 */
public final class ViewerMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String pkg) {}
    public String getRefMapperConfig() { return null; }

    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // 这个包里的 mixin 只有两类：ReiXxx（REI）和其余全部是 EMI 的（EmiRenderHelperTooltipMixin、
        // SlotWidgetTooltipMixin、RecipeScreenTooltipResetMixin —— 名字不带 Emi 前缀也算 EMI）
        String modId = mixinClassName.contains(".Rei") ? "roughlyenoughitems" : "emi";
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public void acceptTargets(Set<String> ours, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
