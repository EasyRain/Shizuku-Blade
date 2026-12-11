package com.buwan.shizuku.config;

import com.buwan.shizuku.sa.JudgmentConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 命令可读写的配置项 —— <b>从 ForgeConfigSpec 自动派生</b>，不手写清单。
 *
 * <p>这样以后往 {@code JudgmentConfig} / {@code JudgmentVisuals} 里加新配置项时，
 * {@code /shizuku config} 会自动多出对应子命令，不用回来改这里（唯一的额外成本是
 * 想给新整数项做范围校验的话，往 {@link #INT_RANGES} 里补一条；不补也能用，只是不做范围检查）。</p>
 *
 * <p>名字取配置路径的<b>最后一段</b>（如 {@code observationTicks}），完整路径
 * （{@code unleashedJudgment.observationTicks}）也能当别名用。同名冲突时以先收集到的为准，
 * 并加后缀 {@code #2} 区分。</p>
 */
public final class ConfigCatalog {

    public enum Side { SERVER, CLIENT }

    public interface Option {
        String name();

        String fullPath();

        Side side();

        Object current();

        String read();

        String hint();

        boolean isList();

        List<String> asList();

        void setList(List<String> values);

        /** 整数是否在允许范围内；非整数项返回 true。 */
        boolean inRange(int value);

        /** 写入一个值（Integer / Boolean / List&lt;String&gt;），并保存到磁盘。 */
        void apply(Object value);

        /** 只改内存里的镜像值、<b>不写文件</b>（客户端收到服务端广播时用）。 */
        void applyRemote(Object value);
    }

    /** 已知整数配置的范围（自动派生拿不到 ValueSpec 的 range，这里按需补充；新项不补也能用）。 */
    private static final Map<String, int[]> INT_RANGES = Map.of(
        "meowStoneDropPercent", new int[] {0, 100},
        "observationTicks", new int[] {1, Integer.MAX_VALUE},
        "phaseTicks", new int[] {0, Integer.MAX_VALUE},
        "phaseRadius", new int[] {1, 320}
    );

    private static Map<String, Option> cached;

    private ConfigCatalog() {
    }

    public static List<Option> all() {
        return List.copyOf(byName().values());
    }

    public static Option find(String nameOrPath) {
        if (nameOrPath == null) {
            return null;
        }
        Map<String, Option> map = byName();
        Option direct = map.get(nameOrPath.toLowerCase(Locale.ROOT));
        if (direct != null) {
            return direct;
        }
        for (Option option : map.values()) {
            if (option.fullPath().equalsIgnoreCase(nameOrPath)) {
                return option;
            }
        }
        return null;
    }

    private static Map<String, Option> byName() {
        if (cached == null) {
            Map<String, Option> map = new LinkedHashMap<>();
            collect(JudgmentConfig.SPEC, Side.SERVER, map);
            // 客户端配置只在客户端 JVM 里存在（专用服务器没有 shizuku-client.toml）
            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType()
                    == net.fabricmc.api.EnvType.CLIENT) {
                collect(com.buwan.shizuku.client.JudgmentVisuals.CONFIG, Side.CLIENT, map);
            }
            cached = map;
        }
        return cached;
    }

    private static void collect(ForgeConfigSpec spec, Side side, Map<String, Option> out) {
        walk(spec.getValues(), side, out);
    }

    private static void walk(UnmodifiableConfig config, Side side, Map<String, Option> out) {
        for (Map.Entry<String, Object> entry : config.valueMap().entrySet()) {
            Object value = entry.getValue();
            if (value instanceof UnmodifiableConfig nested) {
                walk(nested, side, out);
            } else if (value instanceof ForgeConfigSpec.ConfigValue<?> configValue) {
                SpecOption option = new SpecOption(side, configValue);
                String key = option.name().toLowerCase(Locale.ROOT);
                if (out.containsKey(key)) {
                    key = key + "#" + (out.size() + 1);
                }
                out.put(key, option);
            }
        }
    }

    private static final class SpecOption implements Option {

        private final Side side;
        private final ForgeConfigSpec.ConfigValue<?> value;
        private final List<String> path;

        private SpecOption(Side side, ForgeConfigSpec.ConfigValue<?> value) {
            this.side = side;
            this.value = value;
            this.path = value.getPath();
        }

        @Override
        public String name() {
            return path.get(path.size() - 1);
        }

        @Override
        public String fullPath() {
            return String.join(".", path);
        }

        @Override
        public Side side() {
            return side;
        }

        @Override
        public Object current() {
            return value.get();
        }

        @Override
        public String read() {
            Object current = current();
            if (current instanceof List<?> list) {
                if (list.isEmpty()) {
                    return "(空)";
                }
                List<String> parts = new ArrayList<>();
                for (Object item : list) {
                    parts.add(String.valueOf(item));
                }
                return String.join(", ", parts);
            }
            return String.valueOf(current);
        }

        @Override
        public String hint() {
            Object current = current();
            if (current instanceof List<?>) {
                return "add <值> | remove <值> | clear";
            }
            if (current instanceof Boolean) {
                return "true|false";
            }
            if (current instanceof Integer) {
                int[] range = INT_RANGES.get(name());
                return range == null ? "整数" : range[0] + "~" + range[1];
            }
            return current == null ? "?" : current.getClass().getSimpleName();
        }

        @Override
        public boolean isList() {
            return current() instanceof List<?>;
        }

        @Override
        public List<String> asList() {
            List<String> result = new ArrayList<>();
            if (current() instanceof List<?> list) {
                for (Object item : list) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }

        @Override
        public void setList(List<String> values) {
            apply(List.copyOf(values));
        }

        @Override
        public boolean inRange(int candidate) {
            int[] range = INT_RANGES.get(name());
            return range == null || (candidate >= range[0] && candidate <= range[1]);
        }

        @Override
        @SuppressWarnings("unchecked")
        public void apply(Object newValue) {
            ((ForgeConfigSpec.ConfigValue<Object>) value).set(newValue);
            value.save();
        }

        @Override
        @SuppressWarnings("unchecked")
        public void applyRemote(Object newValue) {
            ((ForgeConfigSpec.ConfigValue<Object>) value).set(newValue);
        }
    }
}
