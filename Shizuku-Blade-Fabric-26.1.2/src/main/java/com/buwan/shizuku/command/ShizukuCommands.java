package com.buwan.shizuku.command;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * {@code /shizuku config ...}：读写 {@link ConfigCatalog} 里自动派生出来的全部配置项。
 *
 * <p>存在的理由：J 键配置页里的「服务端数值」只在单人主机时显示（多人服务器上连 OP 都看不到），
 * 而 Forge 的配置文件又是启动时读一次、{@code /reload} 不会重读。所以给 OP 一条命令，
 * 让它能在服务器上直接改、并且立刻生效（改完会写回对应的 toml）。</p>
 *
 * <pre>
 * /shizuku config                        列出全部项
 * /shizuku config &lt;key&gt;                  看单项（也接受完整路径，如 drops.meowStoneDropPercent）
 * /shizuku config &lt;key&gt; &lt;值&gt;            改 int / bool
 * /shizuku config &lt;key&gt; add|remove &lt;值&gt;  改列表
 * /shizuku config &lt;key&gt; clear            清空列表
 * </pre>
 */
public final class ShizukuCommands {

    private ShizukuCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shizuku")
            .requires(source -> source.permissions().hasPermission(
                new net.minecraft.server.permissions.Permission.HasCommandLevel(
                    net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS)))
            .then(Commands.literal("config")
                .executes(ShizukuCommands::listAll)
                .then(Commands.argument("key", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (Option option : ConfigCatalog.all()) {
                            builder.suggest(option.name());
                        }
                        return builder.buildFuture();
                    })
                    .executes(ShizukuCommands::show)
                    .then(Commands.literal("add")
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                            .executes(ctx -> editList(ctx, true))))
                    .then(Commands.literal("remove")
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                            .executes(ctx -> editList(ctx, false))))
                    .then(Commands.literal("clear")
                        .executes(ShizukuCommands::clearList))
                    .then(Commands.argument("value", StringArgumentType.greedyString())
                        .executes(ShizukuCommands::setValue)))));
    }

    private static int listAll(CommandContext<CommandSourceStack> ctx) {
        for (Option option : ConfigCatalog.all()) {
            ctx.getSource().sendSuccess(() -> Component.literal("[" + option.side().name().toLowerCase()
                + "] " + option.name() + " = " + option.read() + "   (" + option.hint() + ")"), false);
        }
        return 1;
    }

    private static int show(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(option.name() + " = " + option.read()
            + "   (" + option.hint() + ")"), false);
        return 1;
    }

    private static int setValue(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        String raw = StringArgumentType.getString(ctx, "value").trim();
        Object current = option.current();
        if (current instanceof Integer) {
            int value;
            try {
                value = Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                return fail(ctx, Component.translatable("command.shizuku.config.not_a_number", raw));
            }
            if (!option.inRange(value)) {
                return fail(ctx, Component.translatable("command.shizuku.config.out_of_range",
                    option.name(), option.hint()));
            }
            option.apply(value);
            broadcast(option.name());
            return ok(ctx, Component.translatable("command.shizuku.config.set", option.name(), value));
        }
        if (current instanceof Boolean) {
            boolean value;
            if ("true".equalsIgnoreCase(raw)) {
                value = true;
            } else if ("false".equalsIgnoreCase(raw)) {
                value = false;
            } else {
                return fail(ctx, Component.translatable("command.shizuku.config.not_a_bool", raw));
            }
            option.apply(value);
            broadcast(option.name());
            return ok(ctx, Component.translatable("command.shizuku.config.set", option.name(), value));
        }
        if (option.isList()) {
            return fail(ctx, Component.translatable("command.shizuku.config.list_only", option.name()));
        }
        return fail(ctx, Component.translatable("command.shizuku.config.unsupported",
            option.name(), option.hint()));
    }

    private static int editList(CommandContext<CommandSourceStack> ctx, boolean add) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        if (!option.isList()) {
            return fail(ctx, Component.translatable("command.shizuku.config.not_a_list", option.name()));
        }
        String raw = StringArgumentType.getString(ctx, "value").trim();
        List<String> values = option.asList();
        if (add) {
            if (values.stream().anyMatch(raw::equalsIgnoreCase)) {
                return fail(ctx, Component.translatable("command.shizuku.config.list_duplicate", option.name(), raw));
            }
            values.add(raw);
        } else if (!values.removeIf(raw::equalsIgnoreCase)) {
            return fail(ctx, Component.translatable("command.shizuku.config.list_missing", option.name(), raw));
        }
        option.setList(values);
        return ok(ctx, Component.translatable(add ? "command.shizuku.config.list_added"
            : "command.shizuku.config.list_removed", option.name(), raw));
    }

    private static int clearList(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        if (!option.isList()) {
            return fail(ctx, Component.translatable("command.shizuku.config.not_a_list", option.name()));
        }
        option.setList(List.of());
        return ok(ctx, Component.translatable("command.shizuku.config.list_cleared", option.name()));
    }

    private static int unknown(CommandContext<CommandSourceStack> ctx, String name) {
        return fail(ctx, Component.translatable("command.shizuku.config.unknown", name));
    }

    private static int ok(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendSuccess(() -> message, true);
        return 1;
    }

    /** 改完配置后把新值广播给所有客户端（Forge 不会在运行时自动再同步 SERVER 配置）。 */
    private static void broadcast(String key) {
        Option option = ConfigCatalog.find(key);
        if (option != null) {
            com.buwan.shizuku.network.PacketHandler.sendToAll(
                new com.buwan.shizuku.network.ConfigValuePayload(option.name(), option.read()));
        }
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendFailure(message);
        return 0;
    }
}
