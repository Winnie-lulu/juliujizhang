# 聚流记账

一个原生 Android 记账 App。多条细流汇成一处 —— 记录收入、控制支出、攒下结余。

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3
- **存储**：SQLite（原生 `SQLiteOpenHelper`，无 Room）
- **小组件**：传统 `RemoteViews`（不用 Glance，原因见「踩过的坑」）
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

### 预算分三层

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

固定支出**只关联分类，不单独设图标** —— 图标对记账没有信息量。

### 攒钱计划

可设多个。每个计划按周期记录存入金额，用「水位杯」展示进度：
- 有杯口椭圆、杯壁、杯底弧，是立体杯子
- 实际水位按百分比填充
- 0% 时画一道水痕波纹

### 桌面小组件

4×2 卡片：本周期剩余预算、进度条、已花/预算、剩余天数，「＋」直达记一笔。

用**传统 RemoteViews**：`onUpdate()` → 同步读库 → 同步 build → `updateAppWidget()`。
没有协程、没有 Worker、没有跨进程调度，只要 `onUpdate` 被调用到就一定渲染成功。

---

## 截图

### 应用内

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

### 桌面小组件

| | |
|---|---|
| ![正常](docs/screenshots/50-widget-normal.png) | ![超支](docs/screenshots/51-widget-over.png) |
| 正常（含待扣固定支出） | 超支 |
| ![未设预算](docs/screenshots/52-widget-nobudget.png) | ![水纹](docs/screenshots/40-flow-mark.png) |
| 未设预算 | 水纹标识 |

视觉规范对照：`docs/screenshots/40-flow-mark.png`（水纹各尺寸）、`docs/screenshots/10-icon-sheet.png`（全部线稿图标）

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

### 图标：全部手绘矢量

不依赖任何 emoji 字体，不依赖任何图标库运行时：

- **线稿图标**（`ui/icons/DoodleIcons.kt`）：24 个，24×24 网格、圆头描边，Compose `Canvas` + `Path`
- **水纹标识**（`ui/icons/Flow.kt`）：三道汇聚水流 + 蓄水面，构图参考 [lucide](https://lucide.dev) 的 `waves`（MIT）
- **App 图标 / 小组件预览**：纯 VectorDrawable

之所以自己画：emoji 在不同系统/字体下渲染差异极大（某些 API 级别直接显示为方块），矢量图形任何尺寸、任何设备都一致。

---

## 构建

### 环境

- JDK 17
- Android SDK Platform 35 + Build-Tools 35.0.0
- Gradle 8.9（项目带 wrapper）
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

`app/build.gradle.kts` 的 `signingConfigs.release` 指向根目录 `bubble-release.jks`，该文件已在 `.gitignore` 排除。

自己构建时二选一：

1. 生成自己的 keystore：
   ```bash
   keytool -genkeypair -keystore bubble-release.jks -alias bubble \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
   然后改 `app/build.gradle.kts` 里的密码与别名。

2. 或删掉 `signingConfig` 那一行，用 `assembleDebug`。

---

## 项目结构

```
app/src/main/java/com/sauce/bubbleledger/
├─ MainActivity.kt                  # 入口，处理小组件跳转、onResume 刷新
├─ data/
│  ├─ Models.kt                     # Category / RecordItem / Cycle / FixedExpense / SavingsGoal...
│  ├─ CycleMath.kt                  # 周期与分摊数学（核心，无 Android 依赖，可纯 JVM 测试）
│  ├─ Money.kt                      # 金额格式化/解析，DecimalFormat 用 ThreadLocal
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
   └─ LedgerWidgetProvider.kt       # RemoteViews 同步渲染
```

---

## 测试

**82 个单元测试，全部通过。**

| 测试类 | 数量 | 覆盖 |
|---|---|---|
| `CycleMathTest` | 7 | 周期归属、跨年、剩余天数、起始日夹紧 |
| `MoneyTest` | 3 | 小数解析、非法输入、千分位、负数 |
| `KeypadTest` | 7 | 自绘键盘的输入规则 |
| `FixedModeTest` | 9 | 三种固定支出模式、按天分摊、跨期归属 |
| `RepositoryV3Test` | 26 | 收入/支出、标签、分类月预算、固定支出、攒钱计划的全部读写 |
| `SchemaUpgradeTest` | 3 | 模拟缺列的旧库，验证升级自愈 |
| `MainActivityLaunchTest` | 3 | 真实启动 Activity 不崩溃 |
| **`WidgetDataTest`** | **5** | **小组件数据读取：空库 / 有账目 / 固定支出 / 收入 / 跨期分摊** |
| **`WidgetRenderTest`** | **6** | **RemoteViews 能 inflate、控件齐全、字段有值** |
| **`WidgetShotTest`** | **3** | **真实渲染三种状态并截图** |
| `ScreenShotTest` | 12 | Robolectric 渲染 12 张页面截图 |
| `IconSheetTest` | 1 | 图标对照图 |

全部跑在 JVM 上（Robolectric），**不需要模拟器**。

```bash
./gradlew :app:testDebugUnitTest
```

截图输出到 `app/build/screenshots/`。

> 注：`app/build.gradle.kts` 里给测试配置了 `maxParallelForks = 1` / `forkEvery = 6`。
> Compose + Robolectric 在小内存机器上并发会 OOM，串行跑更稳。

---

## 踩过的坑

### 1. Glance 在国产 ROM 上不可靠 —— 最终弃用

**症状**：小组件永远停在 `initialLayout`，或显示「读取超时」。

**排查过程**：
- 先怀疑数据层 → 写了 `WidgetDataTest`，5 个场景（空库/有账目/固定支出/收入/跨期分摊）全部正常读取，**数据层没问题**
- 再怀疑 Glance 渲染 → 确认 Glance 的链路是 `GlanceAppWidget → CoroutineWorker → updateAppWidget`，依赖后台协程调度
- vivo OriginOS / MIUI 会把这类后台任务判定为「无用唤醒」并中断，组件就永远停在初始布局

**解决**：换成传统 `RemoteViews`。整条链路变成同步执行，没有协程也没有 Worker。
副作用是 APK 从 7.65 MB 降到 6.1 MB。

### 2. 加列必须提升 DB_VERSION

给 `fixed_expenses` 加了 `icon` 列但忘了升 `DB_VERSION`，导致 `onUpgrade` 不执行、老库缺列、查询直接抛 `no such column: icon` —— App 和小部件双双读不出数据。

现在 `onUpgrade` 改成幂等的 `ensureSchema()`：缺表建表、缺列补列。`SchemaUpgradeTest` 手工构造缺列的旧库做回归。

### 3. SQLiteOpenHelper 必须缓存

`SafeDbHelper` 第一版打开成功时忘了存引用，导致**每次数据库访问都重新打开一次**。首页读 10 次 → 打开 10 次，直接卡死。

### 4. DecimalFormat 不是线程安全的

主线程渲染和 IO 线程的 `buildState` 会同时调用 `Money.format`，共用实例会输出错乱。已改为 `ThreadLocal`。

### 5. RemoteViews 的布局限制

`RemoteViews` 只支持有限的一组 View（`TextView` / `ImageView` / `LinearLayout` / `FrameLayout` / `Button` 等），**裸 `<View>` 会 inflate 失败**（`Error inflating class android.view.View`）。进度条必须用 `ImageView` + `background` 实现。

另外 RemoteViews 不支持 `layout_weight`，进度宽度要用 `setViewLayoutWidth(px, COMPLEX_UNIT_PX)` 按实际像素设置。

### 6. Compose 的几个编译陷阱

- `const val` 不能是 `Color`（只允许 primitives 和 `String`）
- composable lambda 里不能用裸 `return`，要用 `return@Label`
- 调 `OutlinedTextFieldDefaults.colors()` 的函数必须标 `@Composable`

---

## 已知问题

- 没有数据导出 / 备份 / 云同步
- 没有多币种
- 不支持 CSV 导入
- UI 细节仍在打磨（图标、间距、配色统一性）

---

## License

个人项目，未指定开源协议。

图标参考来源：
- [lucide](https://lucide.dev) — MIT
- [Tabler Icons](https://tabler.io/icons) — MIT
- [Openclipart](https://openclipart.org) — Public Domain
