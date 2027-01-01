**雫拔刀剑**（Nekoha Shizuku Blade）—— SlashBlade: Resharped 附属的多平台移植，刀名沿用原版的日式命名。本 Release 收录四个平台的包。

## 下载

| 平台 | jar | 必需前置（实测版本） |
| --- | --- | --- |
| Minecraft **1.21.1 · NeoForge** | `shizuku-blade-1.21.1-neoforge-3.9.0.jar` | SlashBlade 2.0.5-1.21.1 以上 |
| Minecraft **1.21.1 · Fabric** | `shizuku-blade-1.21.1-fabric-3.9.0.jar` | Fabric API + SlashBlade-Refabricated `1.5.1-Resharped-2.0.5` + Forge Config API Port |
| Minecraft **1.20.1 · Fabric** | `shizuku-blade-1.20.1-fabric-3.9.0.jar` | Fabric API + SlashBlade-Refabricated `1.4.0-Resharped-1.9.65` + Forge Config API Port |
| Minecraft **26.1.2 · Fabric** | `shizuku-blade-26.1.2-fabric-3.9.0.jar` | Fabric API + SlashBlade-Refabricated `1.5.1-Resharped-2.0.5` + Forge Config API Port |

> 1.20.1 Forge 版由原作者维护，本 Release 不包含。

**Java 要求**：1.20.1 → 17+；1.21.1 → 21+；26.1.2 → 25+。

## 本次更新（自 v3.8.0 起）

### 工作台
- **物品持久化**：修退出存档 / 重进后工作台 9×9 里的物品丢失（内容变化现在会正确标记方块实体与区块为脏并保存）。
- **破坏掉落**：1.21.1 NeoForge / Fabric 修工作台被挖后**本体不掉落**（1.21 起战利品表目录为 `loot_table`）；26.1.2 Fabric 同时修好**本体与 9×9 内容**的掉落。

### 星河刀（mosmicblade）tooltip
- 星河刀不再使用自定义渐变大面板 tooltip，**改为原版 tooltip + 一行灰色提示**「按 Shift + X 开启星河领域」。之后也保持原版样式。
- 无铭「有名」等其他刀的自定义 tooltip 不变。

### REI / EMI 配方查看器原生支持
- 新增「**雫合成**」配方分类：显示两条工作台配方（9×9 布局同 JEI）、工作台作为催化剂、在工作台界面点结果箭头可直接打开对应配方。
- **「+」一键摆料**：按命名刀要求匹配材料并自动摆入 9×9 输入格；缺料时显示红框与缺料明细。
- 修复 REI 的 JEI 兼容层（REIPC）显示工作台配方时的 `setupDisplay` 崩溃。
- **配方页 tooltip**：REI / EMI 的配方页与侧边栏中，无铭「有名」等带自定义 tooltip 的刀也能正确显示自定义 tooltip（不再退化原版或两个重叠）。
- 配方页的槽位改用 REI / EMI 各自的槽位样式（不再出现产出格叠两层）。
- **26.1.2 Fabric** 适配 REI 26.1 新架构（新的服务端显示注册 + 序列化同步），现在也能在 REI 中正常查看配方。

### 配置与稳定性（对应上游 PR #10，已并入 3.9.0）
- 新增 `/shizuku config` 命令（OP 权限、自动列出可改配置项，支持增删改查）。
- 游戏内配置页权限控制：无权限时整页隐藏；单人 / 作弊可改；联机 OP 通过服务端包修改并广播给所有客户端。
- 修复「精妙背包」触发的 `AirItem` 强转崩溃。
- 修复专用服务器启动时报 `Attempted to load class Screen for invalid dist DEDICATED_SERVER`。
- 修复 1.21.1 配置界面的背景虚化问题与语言文件尾部逗号导致的翻译失效。

### 其他修复
- 1.21.1 三个 Fabric 端之前从未掉落喵石的问题修复；NeoForge 喵石爆率改为读配置。
- JEI 分类 uid 与配方类型对齐，消除 `Unknown recipe category` 警告。
- 合成波淡入参数与上游统一（`U_Fade`，150 ms）。

## 已知限制

- **开光影（Iris shaderpack）时**，时停球 / 囚笼球在**天空背景处**会被光影的后期天空重绘稀释到约 5%（背后是实心方块处完全正常）。成因在光影自身的后期 pass，本 mod 侧无法用状态规避。
- 26.1.2 端没有阴间 boss 类模组，击杀相关分支无法实机验证（代码与 1.20.1 同源且有兜底）。
- **EMI 目前没有 26.1.2 版本**，26.1.2 端只支持 REI；JEI 保持原样。

## 安装

- 每个实例**只放一个** shizuku 包；同 mod 的新旧 jar 共存会因 `module.ResolutionException` 崩端。
- 前置 SlashBlade-Refabricated 必须与游戏 / 加载器版本对应（见上表）。
