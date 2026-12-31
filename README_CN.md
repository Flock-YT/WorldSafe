[English](README.md) | **中文**

# WorldSafe

<img src="assets/branding/worldsafe-logo.png" alt="WorldSafe logo" width="160" height="160">

WorldSafe 可按世界或维度设置保护规则。默认开启苦力怕和 TNT 的方块保护，保留爆炸伤害。

[下载 WorldSafe](https://github.com/Flock-YT/WorldSafe/releases) · [Bukkit 插件](#bukkit-插件) · [Fabric 模组](#fabric-模组) · [功能版本表](#功能版本表)

## Bukkit 插件

适用于 Minecraft **1.8.8～26.4.1** 的 Bukkit、Spigot 和 Paper 服务器。

1. 将 `WorldSafe-bukkit-<version>.jar` 放入服务端的 `plugins` 目录，重启服务器。
2. 打开 `plugins/WorldSafe/config.yml`，按实际**世界名**配置保护范围。默认世界为 `world`、`world_nether` 和 `world_the_end`。
3. 保存后执行 `/worldsafe reload`。管理命令需要 `worldsafe.admin` 权限，默认授予 OP。

以下配置可防止 `world` 和 `survival` 两个世界的耕地被踩坏。

```yaml
cropTrampleProtection:
  - world
  - survival
```

## Fabric 模组

支持 Minecraft **1.14～26.4.1** 的[指定正式版](fabric/versions.lock.json)，需要 **Fabric Loader 0.19.5 或更高版本**，无需 Fabric API。

<details>
<summary>查看各游戏版本需要的 Java 版本</summary>

| Minecraft | 最低 Java 版本 |
| --- | --- |
| 1.14～1.16.5 | 8 |
| 1.17～1.17.1 | 16 |
| 1.18～1.20.4 | 17 |
| 1.20.5～1.21.11 | 21 |
| 26.1～26.4.1 | 25 |

</details>

1. 将 `WorldSafe-fabric-<version>.jar` 放入服务端的 `mods` 目录并重启服务器。单人游戏或局域网联机由房主安装到本地游戏的 `mods` 目录，其他玩家无需安装。
2. 启动服务器或进入单人世界后，编辑 `config/worldsafe/config.yml`。按**维度 ID** 配置保护范围，默认包括主世界、下界和末地。
3. 保存后执行 `/worldsafe reload`。控制台、权限等级 2 及以上的 OP 和单人世界房主可以使用管理命令。

以下配置可防止主世界的耕地被踩坏。

```yaml
cropTrampleProtection:
  - minecraft:overworld
```

| 维度 | 维度 ID | 兼容别名 |
| --- | --- | --- |
| 主世界 | `minecraft:overworld` | `world` |
| 下界 | `minecraft:the_nether` | `world_nether` |
| 末地 | `minecraft:the_end` | `world_the_end` |

自定义维度使用完整 ID，例如 `example:moon`。

## 功能版本表

按需将下列配置项添加到 `config.yml`。每项保护只对列出的世界或维度生效，未配置的功能默认关闭。分组标题表示最低游戏版本，不支持的功能会自动跳过。

<details>
<summary>命令、总开关与统计设置</summary>

- `/worldsafe help` 查看帮助，`/worldsafe reload` 重载配置。重载失败时保留原设置。
- `enabled: false` 关闭所有保护。
- Bukkit 默认开启 bStats，可用 `enabled-bstats: false` 关闭。Fabric 不上传统计数据。
- 启动时配置无效会导致 Bukkit 插件被停用，或 Fabric 服务器及单人世界无法启动。

</details>

<details open>
<summary><strong>Minecraft 1.8.8+ · 爆炸、火焰、耕地和生物</strong></summary>

### 完全阻止爆炸

- **`bedExplosionCancel`** - 阻止普通床爆炸。Bukkit 服请勿在此项下填写主世界。Fabric 版按原版维度规则判断。稻草床本身不会爆炸。
- **`tntExplosionCancel`** - 完全禁止 TNT 和 TNT 矿车爆炸。
- **`creeperExplosionCancel`** - 完全禁止苦力怕爆炸。
- **`endCrystalExplosionCancel`** - 完全禁止末地水晶爆炸。
- **`ghastExplosionCancel`** - 禁止恶魂火球爆炸并取消火球伤害。
- **`witherExplosionCancel`** - 完全禁止凋零和凋零头颅爆炸。

### 保护方块和装饰实体，保留爆炸伤害

- **`bedExplosionProtection`** - 保护普通床爆炸周围的方块，但保留爆炸伤害。稻草床不会爆炸，因此不属于此功能的处理范围。
- **`tntExplosionProtection`** - 禁止 TNT 和 TNT 矿车爆炸破坏方块。
- **`creeperExplosionProtection`** - 禁止苦力怕爆炸破坏方块和装饰实体。
- **`endCrystalExplosionPrevention`** - 禁止末地水晶爆炸破坏方块。
- **`ghastExplosionProtection`** - 禁止恶魂火球破坏方块，但保留火球伤害。
- **`witherExplosionProtection`** - 禁止凋零和凋零头颅破坏方块。

### 其他保护

- **`cropTrampleProtection`** - 防止耕地被踩踏成泥土。
- **`dragonEggTeleportationPrevention`** - 防止触碰龙蛋时龙蛋瞬移。
- **`fireSpreadPrevention`** - 阻止火焰蔓延和烧毁附近方块。Fabric 版还会阻止蔓延的火焰引燃 TNT，火焰仍可自然熄灭。
- **`fireIgnitionPrevention`** - 防止火球、闪电、爆炸、末地水晶和燃烧的箭点燃方块。
- **`enderDragonBlockDestructionProtection`** - 防止末影龙破坏方块。
- **`enderManBlockPickupProtection`** - 防止末影人拾取或移动方块。
- **`silverfishBlockChangeProtection`** - 防止蠹虫钻入或破坏虫蚀方块。
- **`rabbitCropEatingProtection`** - 防止兔子啃食作物。
- **`sheepGrassEatingProtection`** - 防止绵羊吃草。
- **`villagerCropModificationProtection`** - 防止村民收割或种植作物。
- **`mobDoorBreakProtection`** - 防止生物破门。
- **`snowGolemSnowTrailPrevention`** - 防止雪傀儡留下雪迹。

</details>

<details>
<summary><strong>Minecraft 1.13+ · 海龟蛋和幻翼</strong></summary>

- **`turtleEggTrampleProtection`** - 防止玩家和生物踩碎海龟蛋。
- **`phantomDamagePrevention`** - 防止幻翼对玩家或其他实体造成伤害。

</details>

<details>
<summary><strong>Minecraft 1.14+ · 劫掠兽、狐狸和凋零玫瑰</strong></summary>

- **`ravagerBlockDestructionProtection`** - 防止劫掠兽破坏方块。
- **`foxBerryHarvestProtection`** - 防止狐狸采摘甜浆果和发光浆果。
- **`witherRoseFormationPrevention`** - 防止生成凋零玫瑰。

</details>

<details>
<summary><strong>Minecraft 1.16+ · 重生锚</strong></summary>

### 完全阻止爆炸

- **`respawnAnchorExplosionCancel`** - 防止有充能的重生锚在下界以外的维度爆炸。

### 保护方块和装饰实体，保留爆炸伤害

- **`respawnAnchorExplosionPrevention`** - 防止重生锚爆炸破坏方块，但保留爆炸伤害。

</details>

<details>
<summary><strong>Minecraft 1.20.3+ · 装饰陶罐</strong></summary>

- **`decoratedPotProjectileProtection`** - 防止投射物击碎装饰陶罐。

</details>

<details>
<summary><strong>Minecraft 1.21+ · 风弹和盘丝效果</strong></summary>

- **`windChargeBlockDestructionProtection`** - 防止玩家和旋风人的风弹击碎装饰陶罐、紫颂花等易碎方块，保留伤害和击退。
- **`breezeWindChargeImpactCancel`** - 取消旋风人的风弹冲击，不影响玩家发射的风弹。在非 Paper 的 Bukkit 或 Spigot 服上，仍可能受到伤害或击退。
- **`weavingCobwebFormationPrevention`** - 防止盘丝效果生成蜘蛛网。

</details>

<details>
<summary><strong>Minecraft 26.2+ · 硫磺立方体</strong></summary>

### 完全阻止爆炸

- **`sulfurCubeExplosionCancel`** - 阻止硫磺立方体吞入 TNT 后爆炸。在非 Paper 的 Bukkit 或 Spigot 服上，仍可能受到伤害或击退。

### 保护方块和装饰实体，保留爆炸伤害

- **`sulfurCubeExplosionProtection`** - 防止硫磺立方体爆炸破坏方块，但保留爆炸伤害。

</details>

<details>
<summary><strong>Minecraft 26.4+ · 脆冰和硫磺立方体</strong></summary>

- **`brittleIceTrampleProtection`** - 防止玩家和生物踩裂脆冰。
- **`sulfurCubeWaterFreezingPrevention`** - 防止寒冷硫磺立方体将水冻成霜冰。

</details>

## 项目信息

<details>
<summary>兼容性测试范围</summary>

Bukkit 插件和共享代码使用 Java 8 字节码，基于 Spigot 1.8.8 API 构建。请按服务端版本选择运行所需的 Java 版本。

Fabric 的[自动检查](.github/workflows/fabric-compatibility.yml)会逐版本编译并离线验证模组能否接入游戏代码。各版本在游戏内实际测试的功能范围有所不同。

</details>

下方 bStats 图表仅统计 Bukkit 插件的安装情况。

![WorldSafe Plugin Installation Chart](https://bstats.org/signatures/bukkit/WorldSafe.svg)

[构建与开发指南](CONTRIBUTING.md)

WorldSafe 采用 [MIT 许可证](LICENSE)。

[日期版本发布手册](docs/RELEASING.md)
