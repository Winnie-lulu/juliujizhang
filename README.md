# 聚流记账

一个原生 Android 记账 App。多条细流汇成一处 —— 记录收入、控制支出、攒下结余。

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3
- **存储**：SQLite（原生 `SQLiteOpenHelper`，无 Room）
- **小组件**：Jetpack Glance
- **架构**：单 Activity + Compose 路由栈 + 单 ViewModel（`StateFlow`）
- **零第三方运行时依赖**：除 AndroidX 外没有引入任何库

---

## 功能

### 四个页签

| 页签 | 作用 |
|---|---|
| **开源** | 记录收入。默认分类：工资 / 收入探索 / 其他收入 |
| **节流** | 记录支出。按「固定 / 非固定」打标签 |
| **历史** | 逐周期的收支对比：收入、支出、其中固定/非固定、结余 |
| **我的** | 攒钱计划、分类、固定支出、设置、关于 |

中间凸起的「＋」直接记账，会根据当前页签决定记收入还是记支出。

### 记账

- 自绘数字键盘，金额以「分」为单位用 `Long` 存储，无浮点误差
- 分类九宫格选择，可增删改
- 备注 40 字以内
- 支持补记（不能选未来日期）

### 记账周期

- 起始日 1–28 任意设置（例：每月 10 日 → 次月 9 日）
- 周期由「账单时间戳 + 当前起始日」**动态计算**，修改起始日会自动重新划分历史周期，账单一条不丢

### 预算分两层

- **本周期预算**：单周期单独设置，存 `budgets` 表
- **默认预算**：兜底所有没有单独设置过的周期
- **分类月预算**：给「食」这类高频分类设月预算，多笔自动累计、超支标红

### 固定支出：三种模式

不同性质的固定支出算法不同，分开处理才算得准：

| 模式 | 适用 | 行为 |
|---|---|---|
| **固定金额** | 手机费、宽带、视频会员 | 每月一致，勾选即记一笔 |
| **金额浮动** | 生活费、补课费 | 设参考值，当月可改实际值；某月不花可「本月跳过」 |
| **按量缴费** | 电费、水费、燃气费 | 一次交多月，登记「金额 + 覆盖月数」，**按天分摊**到各周期 |

按量缴费的分摊逻辑在 `CycleMath.spreadAmountIn`：把总额按天数摊到覆盖区间，再取与各记账周期的重叠部分。这样水电费在每月看到的是真实消耗，而不是交费当月突然一大笔。

### 攒钱计划

可设多个。每个计划按周期记录存入金额，用「水位杯」展示进度：
- 有杯口椭圆、杯壁、杯底弧，是立体杯子
- 实际水位按百分比填充
- 0% 时画一道水痕波纹

### 桌面小组件

4×2 Glance 卡片：本周期剩余预算、进度条、已花/预算、剩余天数，「＋」直达记一笔。

> ⚠️ **已知问题**：小组件在部分真机上仍显示「账本读取超时」。见文末「已知问题」。

---

## 截图

| | |
|---|---|
| ![节流](docs/screenshots/20-expense.png) | ![开源](docs/screenshots/21-income.png) |
| 节流页 | 开源页 |
| ![历史](docs/screenshots/22-history.png) | ![我的](docs/screenshots/23-mine.png) |
| 历史页 | 我的 |
| ![固定支出](docs/screenshots/24-fixed.png) | ![攒钱计划](docs/screenshots/25-savings.png) |
| 固定支出 | 攒钱计划 |
| ![记一笔](docs/screenshots/27-add-expense.png) | ![周期详情](docs/screenshots/30-cycle-detail.png) |
| 记一笔 | 周期详情 |

视觉规范对照：`docs/screenshots/40-flow-mark.png`（水纹标识各尺寸）、`docs/screenshots/10-icon-sheet.png`（全部线稿图标）

---

## 设计

### 配色：水元素

| 用途 | 色值 |
|---|---|
| 底（水面薄雾） | `#F6FAFB` |
| 卡片 | `#FDFEFE` |
| 主色（流水青） | `#3E8EA6` |
| 深流 | `#33697C` |
| 静水深青（文字） | `#1E3A44` |
| 沙岸（强调） | `#C9A87C` |
| 超支 | `#C4614A` |

### 图标：全部手绘

不依赖任何 emoji 字体，不依赖任何图标库运行时：

- **线稿图标**（`ui/icons/DoodleIcons.kt`）：24 个，24×24 网格、圆头描边，用 Compose `Canvas` + `Path` 绘制
- **水纹标识**（`ui/icons/Flow.kt`）：三道汇聚水流 + 蓄水面，构图参考 [lucide](https://lucide.dev) 的 `waves`（MIT）
- **App 图标 / 小组件预览**：纯 VectorDrawable

之所以自己画：emoji 在不同系统/字体下渲染差异极大（某些 API 级别直接显示为方块），而矢量图形任何尺寸、任何设备都一致。

---

## 构建

### 环境

- JDK 17
- Android SDK Platform 35 + Build-Tools 35.0.0
- Gradle 8.9（项目已带 wrapper）
- AGP 8.7.3 / Kotlin 2.0.21

### 命令

```bash
# 需要先在项目根目录建 local.properties 指向你的 SDK
echo "sdk.dir=/path/to/Android/sdk" > local.properties

# 调试包
./gradlew :app:assembleDebug

# 正式包（需自备 keystore，见下）
./gradlew :app:assembleRelease
```

### 关于签名

`app/build.gradle.kts` 里的 `signingConfigs.release` 指向根目录的 `bubble-release.jks`。该文件已在 `.gitignore` 中排除。

自己构建时，二选一：

1. 生成自己的 keystore：
   ```bash
   keytool -genkeypair -keystore bubble-release.jks -alias bubble \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
   然后改 `app/build.gradle.kts` 里的密码与别名。

2. 或直接删掉 `signingConfig` 那一行，用 `assembleDebug`。

---

## 项目结构

```
app/src/main/java/com/sauce/bubbleledger/
├─ MainActivity.kt                  # 入口，处理小组件跳转、onResume 刷新
├─ data/
│  ├─ Models.kt                     # Category / RecordItem / Cycle / FixedExpense / SavingsGoal...
│  ├─ CycleMath.kt                  # 周期与分摊数学（核心，无 Android 依赖，可纯 JVM 测试）
│  ├─ Money.kt                      # 金额格式化/解析（分 ↔ 显示），DecimalFormat 用 ThreadLocal
│  ├─ Prefs.kt                      # 周期起始日、默认预算
│  ├─ DbHelper.kt                   # 建表 + 幂等 schema 校验
│  ├─ SafeDbHelper.kt               # 数据库打不开时自动重建，避免闪退
│  └─ LedgerRepository.kt           # 全部 SQL
├─ ui/
│  ├─ LedgerViewModel.kt            # UiState + 路由栈 + 所有写操作
│  ├─ AppRoot.kt                    # 页面分发 + 底部四页签
│  ├─ icons/                        # 手绘图标（DoodleIcons.kt / Flow.kt）
│  ├─ theme/Theme.kt                # 水元素配色、圆角、字体
│  ├─ components/                   # PaperCard / ProgressBar / MoneyText / TopBar...
│  └─ screens/                      # 12 个页面
└─ widget/
   ├─ WidgetData.kt                 # 小组件只读的几个数
   ├─ BubbleWidget.kt               # Glance 布局
   └─ BubbleWidgetReceiver.kt       # 主动刷新 + 重试
```

---

## 测试

**78 个单元测试，全部通过。**

| 测试类 | 数量 | 覆盖 |
|---|---|---|
| `CycleMathTest` | 7 | 周期归属、跨年、剩余天数、起始日夹紧 |
| `MoneyTest` | 3 | 小数解析、非法输入、千分位、负数 |
| `KeypadTest` | 7 | 自绘键盘的输入规则 |
| `FixedModeTest` | 9 | 三种固定支出模式、按天分摊、跨期归属 |
| `RepositoryV3Test` | 26 | 收入/支出、标签、分类月预算、固定支出、攒钱计划的全部读写 |
| **`SchemaUpgradeTest`** | **3** | **模拟缺列的旧库，验证升级自愈**（见「已知问题」） |
| `MainActivityLaunchTest` | 3 | 真实启动 Activity 不崩溃（冷启动 / 带跳转参数 / 已有数据） |
| `WidgetDiscoveryTest` | 6 | 小组件配置字段完整、`initialLayout` 可 inflate |
| `ScreenShotTest` | 12 | Robolectric 渲染 12 张页面截图 |
| `IconSheetTest` / `WheatRenderTest` | 2 | 图标对照图 |

测试全部跑在 JVM 上（Robolectric），**不需要模拟器**。

```bash
./gradlew :app:testDebugUnitTest
```

截图会输出到 `app/build/screenshots/`。

---

## 踩过的坑（写下来防止重犯）

### 1. 加列必须提升 DB_VERSION

上一版给 `fixed_expenses` 加了 `icon` 列但忘了升 `DB_VERSION`，导致 `onUpgrade` 不执行、老库缺列、查询直接抛 `no such column: icon` —— App 和小部件双双读不出数据。

现在 `onUpgrade` 改成幂等的 `ensureSchema()`：缺表建表、缺列补列，并从 `onCreate` 抽出来复用。`SchemaUpgradeTest` 手工构造缺列的旧库做回归。

### 2. SQLiteOpenHelper 必须缓存

`SafeDbHelper` 第一版在打开成功时忘了存引用，导致**每次数据库访问都重新打开一次**。首页要读 10 次 → 打开 10 次，直接卡死。

### 3. DecimalFormat 不是线程安全的

主线程渲染和 IO 线程的 `buildState` 会同时调用 `Money.format`，共用实例会输出错乱。已改为 `ThreadLocal`。

### 4. 国产 ROM 的小组件陷阱

- `widgetFeatures="reconfigurable"`：如果没有配置 Activity，vivo OriginOS 会把组件卡在 `initialLayout`
- 缺 `previewImage`：MIUI / ColorOS 直接不显示组件
- `initialLayout` 不能指向 Glance 内部布局，某些 ROM 无法 inflate
- `updatePeriodMillis=0`：系统可能完全不给刷新时机

### 5. Robolectric 不能验证小组件是否出现在选择器

`AppWidgetManager.installedProviders` 在 Robolectric 下恒为空（它不解析 manifest 的 receiver）。拿它做断言永远是假阴性。改为直接校验 widget info XML + 真实 inflate `initialLayout`。

### 6. Compose 的几个编译陷阱

- `const val` 不能是 `Color`（只允许 primitives 和 `String`）
- composable lambda 里不能用裸 `return`，要用 `return@Label`
- 调 `OutlinedTextFieldDefaults.colors()` 的函数必须标 `@Composable`

---

## 已知问题

### 小组件在部分真机显示「账本读取超时」

**状态**：未解决。

**现象**：桌面小组件显示「点开更新一下 / 账本读取超时，打开 App 即可恢复」，但打开 App 后也不恢复。

**已做的排查**：
- ✅ 数据库 schema 已修（`SchemaUpgradeTest` 通过）
- ✅ 小组件配置字段已补全（`WidgetDiscoveryTest` 通过）
- ✅ `provideGlance` 加了失败兜底，不再显示占位
- ✅ Receiver 加了主动刷新 + 3 次重试
- ❌ 真机上仍复现

**下一步方向**：怀疑是 Glance 的 `updateAll` 在 vivo OriginOS 的后台限制下被中断。可考虑改用 WorkManager 建一个前台可见的任务，或直接放弃 Glance 改回传统 `RemoteViews`（`RemoteViews` 没有协程和后台调度依赖，更可控）。

### 其他

- 没有数据导出 / 备份 / 云同步
- 没有多币种
- 不支持 CSV 导入

---

## License

个人项目，未指定开源协议。如需使用请先联系仓库所有者。

图标参考来源：
- [lucide](https://lucide.dev) — MIT
- [Tabler Icons](https://tabler.io/icons) — MIT
- [Openclipart](https://openclipart.org) — Public Domain
