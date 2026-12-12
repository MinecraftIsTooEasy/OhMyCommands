# 强加载与定位

[English](../en/commands.md) | [项目简介](../../README.zh-CN.md)

`/forceLoad`（别名 `/forceload`）和 `/locate` 需要权限等级 2。

## 强加载

坐标沿用旧版 OMC 的**区块 X、Z 坐标**。省略坐标时使用执行者所在区块，范围包含两个端点。

```text
/forceLoad add [区块X 区块Z] [终点区块X 终点区块Z]
/forceLoad remove [区块X 区块Z] [终点区块X 终点区块Z]
/forceLoad get [区块X 区块Z]
/forceLoad query [区块X 区块Z]
/forceLoad clear
/forceLoad remove all
```

`get`、`query` 不带坐标时列出当前维度的强加载区块，带坐标时查询单个区块，查询不会添加强加载。每个维度、单次选择范围均最多允许 256 个区块。重复添加或移除未强加载的区块时，会提示没有发生变化。

显式指定的强加载区块在附近无人时仍接收原生随机方块更新，并可进行计划更新、方块实体和实体更新。MITE 的实体更新要求周围两圈区块已加载，因此 OMC 也会保持这些相邻区块加载；相邻区块不会因此额外接收随机刻。自然刷怪仍遵循 MITE 对附近玩家的要求。存在强加载区块时，无人世界继续更新；移除最后一个后恢复原生空闲行为。玩家正在观察的区块和出生区块仍遵循原有卸载规则。

强加载记录按存档和维度，通过原生 `WorldSavedData` 保存到 `data/ohmycommands_forceload_<维度>.dat`，重启后重新加载相邻区块。旧版 OMC 未保存强加载记录，无法恢复其记录。

现有 `OMCChunkProviderServer` 接口仅可在服务端线程调用：

```java
OMCChunkProviderServer tickets = world.theChunkProviderServer;
long chunk = ChunkCoordIntPair.chunkXZ2Int(10, -5);
tickets.omc$AddChunk(chunk);
boolean forced = tickets.omc$IsChunkForceLoaded(chunk);
tickets.omc$RemoveChunk(chunk);
```

区块坐标有效范围为 `[-1875000, 1874999]`。API 调用者自行控制数量上限。`omc$GetChunks()` 返回不可修改的实时集合，不包含相邻区块；添加、移除操作会加载或释放相邻区块，并标记存档需要保存。不要修改返回的集合。

## 定位

```text
/locate structure minecraft:village
/locate biome minecraft:plains
/locate structure miteitfrb:lich_castle
```

统一使用 `/locate structure <结构>` 或 `/locate biome <群系>`，与高版本 Java 版的子命令格式一致。独立的 `/locateBiome` 命令和 `/locate <名称>` 简写已移除。支持原版结构标识、历史结构名称、原版群系标识、原生群系名称和数字群系 ID。安装 RIC >=1.5.7 时，群系查询和补全还会实时读取 RIC 群系注册表，例如 `miteitfrb:savanna`。群系所属模组在初始化时调用 `RicRegistry.getInstance().registerBiome(biome, id)`，为现有实例注册名称；OMC 不分配 ID，也不改变生成规则。没有注册资源标识的模组群系仍可使用原生名称或数字 ID。`mite:underworld` 表示 MITE 的地下世界群系，原版别名绑定具体实例，不依赖数字槽位。

结构搜索使用当前世界的实际生成器、生成条件和原生结构起点记录。生成条件改变后，已保存的结构起点仍可定位。预测位置遵循村庄前置条件、锦标赛限制、空结构起点、维度可用性和生成器开关。已经完成原生 Anvil 地形装饰、却没有对应结构起点的区块，不会被当作未来生成位置。结果坐标表示结构起始区块的中心，要塞使用原生环状分布位置；定位结果不保证适合安全传送。

原生村庄和散布结构向各方向搜索 100 个放置区域，下界要塞搜索 100 个要塞区域；其他生成器和自定义子类搜索 100 个区块。按水平距离选择最近的有效结构起点，要塞使用其原生环状分布。反馈包含水平距离，单位为格。搜索本身不生成区块，但第三方生成器自己的生成判定或起点代码可能加载地形。

群系搜索使用 MITE 实际的二维群系管理器，按高版本的方式每 32 格进行水平采样，搜索范围为 6400 格，返回最近的匹配采样点。固定群系维度可立即得出结果。MITE 没有现代村民兴趣点注册表，也没有结构、群系标签注册表，因此不适用 `/locate poi` 和 `#标签` 查询。

逐圈搜索仅遍历每圈边界。已保存的结构先检查位置，可能更近时才还原组件，同一起点在一次查询中最多解析一次。固定间距的 `RegionStructure` 在剩余区域不可能存在更近目标时提前结束；子类仍保留完整搜索范围。搜索范围和最近结果规则保持一致。MITE 没有现代版的三维噪声群系源和按需扫描区块 NBT 字段的结构查询接口，实际耗时仍取决于 MITE 的生成器。

安装 RIC >=1.4.1 时，会在查询时读取当前维度已注册的生成器，限于实际执行 RIC 生成钩子的地形提供器；其原生结构名称也会加入 Tab 补全。Creation 的 `Ruins` 别名使用其实际安装的生成器。没有已知区域放置规则的自定义生成器，在相同的 100 区块范围内逐区块搜索。通过 `Structures.register` 注册的自定义 `Structure` 保留自身搜索约定，`getRadiusFeedback(World)` 默认沿用原有范围方法。

`NativeStructure` 接收生成器和结构起点的筛选条件，仅可在世界初始化后的服务端线程调用。结果为方块坐标，未找到时返回 null；查询期间临时替换原生随机数流，完成后还原，区块生成仍由原有提供器负责。`isAvailable(World)` 和 `Structures.getAvailableKeys(World)` 用于查询当前维度的可用项，补全读取实时注册表。`miteitfrb.lich_castle` 等原生存储名称还会获得 `miteitfrb:lich_castle` 命令别名，避免在 Windows 存档文件名中使用冒号。自定义固定间距定位器仍可使用 `RegionStructure`，其坐标与范围反馈均以格为单位，负区域坐标使用向下取整除法。

`/locate` 向执行者发送可翻译的坐标消息。安装 RIC >=1.6.0 时，点击坐标可将 `/tp X ~ Z` 填入输入框，增强参数提示包含实时名称和命名空间；没有此可选 API 时，仍提供原生 Tab 补全和可读坐标。命令不访问系统剪贴板，OMC 不打包 Brigadier。

命令实现可调用 `MiscUtil.completeLastWord(args, "structure", "biome")`，按原生匹配规则和候选顺序取得 `List<String>`。返回列表不可修改，参数处理和游戏效果仍由命令负责。
