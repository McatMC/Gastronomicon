# Gastronomicon · 天工开物维护版

本仓库 fork 自 [SlimefunGuguProject/Gastronomicon](https://github.com/SlimefunGuguProject/Gastronomicon)（原作者项目：[SchnTgaiSpock/Gastronomicon](https://github.com/SchnTgaiSpock/Gastronomicon)），基于上游 `edc91b0`。`tiangong` 分支是 MiaoMC「天工开物」服务器使用的版本，下方保留上游原有说明。

## 相对上游的改动

### 修复
- **电力厨房换机器人沿用旧原料匹配（刷物品）**：缓存的扣料结果不含机器人与数量，用便宜菜开工后换成贵菜机器人，按便宜菜扣料产出贵菜。现在每次开工按当前配方与实际数量重新匹配。
- **电力厨房、渔网输出已满时吞产物**：开工前不检查输出空间，完工时放不下的成品与空容器被丢弃；拆除时加工中的原料丢失。现在开工前与完工时检查整批产物（含返还的空容器），拆除时退还原料；ticker 改为同步执行。
- **整叠容器类原料被全部消耗**：`ItemUtil.consumeItem` 把整叠蜂蜜瓶、药水瓶等一次清空。现在只扣指定数量，并按数量返还空容器。
- **手动厨具重启后首次制作不扣容器**；产物叠加到已有同类产物时只增加 1 个。现在扣除本次实际配方的容器，完整推入配方产量；原料格未用完时返还的空容器交给玩家，不再覆盖剩余原料。
- **牛奶配方实际要求水桶**：`MILK_BUCKET` 定义为 `WATER_BUCKET`，共 40 条配方受影响。改为 `Material.MILK_BUCKET`。
- **完美食物概率计算错误**：整数除法使前 864 次概率为 0，之后 `randomRound` 取整方向写反，实际概率约 75%；配置 `perfect-food-max-chance` 不生效。现在概率为此前完成次数 / 864.0，上限取配置值（默认 0.25，216 次达到）。
- **机器人训练台**破坏时丢失食物格，可训练任意物品。现在掉落食物格，只接受厨师机器人。
- **野外收获在破坏被取消时仍掉落**：监听改为 `HIGHEST` 并忽略已取消事件。
- **作物被液体冲毁时掉落位置错误、忽略已取消事件**：掉落改在作物位置，监听忽略已取消事件。
- **作物生长/蔓延事件被取消时仍建立方块数据**。
- **果树生长越过岛屿保护、覆盖已有方块**：生长前将计划改动交给保护插件检查，只替换空气、树苗及非实心不可交互方块。
- **熟练度只在关服时保存**：现在每 5 分钟原子保存。
- **渔网、捕兽夹异步访问 Bukkit API**，捕兽夹共享运行状态。改为同步执行，状态按位置记录。

### 调整
- 多用炉、冰箱与三档电动厨房的说明文字改为与实际注册值一致：多用炉、冰箱容量 256 J、每次合成 16 J；电动厨房 I/II/III 为 32/128/512 J/s。
- `config.yml` 中 `perfect-food-max-chance` 的注释改为说明其为概率上限。

## 验证

`lab/CropHarvestCheck.java` 与 `lab/plugin.yml` 是仅用于测试环境的检查插件，验证作物数据、液体冲毁事件与掉落，不得放入正式环境。维护记录见 [docs/tiangong-followup-20261204.md](docs/tiangong-followup-20261204.md)。本版未附 `src/test` 单元测试。

## 构建

`mvn clean package`，产品目标 Java 17。Slimefun 依赖坐标为 `com.github.SlimefunGuguProject:Slimefun4:2024.3.1`（`provided`）。

## 许可证

沿用上游 GPL-3.0，见 LICENSE。

---

> 以下为上游原 README。

# Gastronomicon 美食家

一个粘液科技附属，添加了许多食物。最好和 [异域花园(ExoticGarden)](https://github.com/TheBusyBiscuit/ExoticGarden) 一起使用。

该附属自动向 动力科技(DynaTech) 添加了作物自动化内容。

你可以在 `config.yml` 中关闭插件关联。

## 下载

[下载 Gastronomicon](https://resources.guizhanss.com/plugin/Gastronomicon)

## 玩法

请查阅Wiki <https://schn.pages.dev/gastronomicon>

## 需求

- Paper 或衍生服务端
- Slimefun DEV 1040 (RC 33) 或更新版本
- Minecraft 1.17+
- Java 17+

*ExoticGarden 不是必须的，但强烈建议安装!*

## API

API 文档可以在 Wiki 中查询 <https://schn.pages.dev/gastronomicon/custom-food>

## 更新日志

见原文[https://github.com/SchnTgaiSpock/Gastronomicon#changelog]

## 鸣谢

头颅纹理来自 [minecraft-heads.com](https://minecraft-heads.com/)

[![minecraft-heads banner](https://images.minecraft-heads.com/banners/minecraft-heads.webp)](https://minecraft-heads.com/)
