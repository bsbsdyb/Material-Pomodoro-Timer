# Material-Pomodoro-Timer

一款严格遵循 **Material Design 3 (Material You)** 的 Android 番茄钟 / 专注计时应用。  
使用 Kotlin + Jetpack Compose + Material 3 构建，支持倒计时、番茄钟、正计时三种专注模式，倒数日事件管理，最近 30 天专注统计，以及从任意种子色实时生成完整 M3 浅色 / 深色配色方案的主题系统。

> A Material Design 3 pomodoro & focus timer for Android, built with Kotlin and Jetpack Compose.

---

## 目录

- [功能特性](#功能特性)
- [界面与设计](#界面与设计)
- [下载与安装](#下载与安装)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [构建指南](#构建指南)
- [测试](#测试)
- [权限说明](#权限说明)
- [版本信息](#版本信息)

---

## 功能特性

### 侧边栏导航

- 常驻窄侧栏（手机 80dp，宽屏 104dp）
- 中部居中放置 **专注 / 倒数日 / 统计**，底部放置 **设置**
- 选中项使用 `secondaryContainer` 指示器，无描边

### 专注（三种模式，均支持自定义时间）

| 模式 | 说明 |
| --- | --- |
| **倒计时** | 默认 25 分钟；提供 5 / 15 / 25 / 45 / 60 分钟预设，以及小时（0–23）+ 分钟（0–59）步进自定义 |
| **番茄钟** | 专注 25 / 短休 5 / 长休 15 / 每 4 个番茄长休，全部可自定义；显示番茄周期圆点 |
| **正计时** | 无限时自由计时，从 00:00 开始，结束即记录 |

- 开始 / 暂停 / 继续 / 结束；倒计时与番茄专注满 1 分钟提前结束按实际时长计入统计，不足 1 分钟提示且不记录；休息阶段可跳过
- 计时完成弹出完成对话框并播放提醒音（可在设置中开关与更换声音）
- 运行中显示常驻通知，提供 **暂停 / 继续 / 结束（跳过）** 快捷操作
- 使用 `SystemClock.elapsedRealtime()` 单调时钟，杀进程 / 重启后按真实时间恢复计时
- 到点提醒由 `AlarmManager.setExactAndAllowWhileIdle` 兜底，息屏、后台同样准时

### 动态圆环（参考 [Material 3 Motion Physics](https://m3.material.io/styles/motion/overview/how-it-works)）

- **进度弧**：使用 effects spring（临界阻尼、无回弹）平滑过渡
- **暂停**：弧色过渡到 `tertiary`，圆环轻微缩小（spatial spring）
- **运行中**：外圈轨道弧以 46°/s 匀速公转，叠加呼吸式径向光晕；暂停 / 空闲时自动停止
- **完成瞬间**：expressive bounce spring 做一次 1.055 → 1 的脉冲
- 遵循系统「移除动画」设置（`ValueAnimator.areAnimatorsEnabled()`），关闭后自动降级为静态

### 倒数日

- 完整事件增删改：标题（≤30 字）、目标日期（M3 日期选择器）、备注（≤80 字）
- 按日期分组展示，显示「N 天后 / 今天 / N 天前」与星期
- 顶部统计「X 个即将到来 · Y 个已过去」，删除带确认对话框
- 空状态与右下角 `ExtendedFloatingActionButton` 添加按钮

### 统计

- **总专注时长** 主卡片（30 / 27 / 24sp 自适应字号）
- **最近 30 天每日专注时长** 柱状图：可点选查看当天分钟数，今天有标记
- 三列指标：30 天累计小时、专注天数、30 天日均分钟
- 无记录时展示空状态，并可一键前往专注
- 时长按自然日归属（以结束时间所在本地日期分桶），先累加秒再四舍五入到分钟

### 设置

- **声音提醒**：倒计时 / 番茄钟开关相互独立；3 个内置提示音（清脆铃、木质敲击、柔和钟声）+ 通过系统文件选择器选择本机音频（持久化 URI 权限）；支持试听
- **主题色**
  - 5 套预设：番茄红 `#B5472E`、青瓷 `#2F6F65`、靛青 `#3F5C9C`、琥珀 `#9A6412`、紫藤 `#6B52A3`
  - **任意色值取色器**：HSV 明度-饱和度面板与色相条可拖动、`#RRGGBB` 十六进制输入校验、实时预览生成的主色 / 容器 / 次色 / 表面色
  - 由种子色算法（类 OKLCH 的感知色调 + 对比度约束）实时生成完整 M3 浅色 / 深色 ColorScheme，深色模式跟随系统
- **调整总专注时长**：输入小时与分钟校准历史累计总数，不改动最近 30 天柱状图

### 视觉规范

- **按钮一律无描边**：主操作 `Button`（primary 填充）、次操作 `FilledTonalButton`（secondaryContainer）、普通操作 `TextButton`、FAB 等，仅靠颜色亮度深浅区分层级；全项目不使用 `OutlinedButton`
- 仅有的描边用于非按钮控件：主题色块选中外圈、单选圆圈、番茄周期圆点
- 自适应布局：内容最大宽度 760dp 居中；专注页圆环尺寸随可用宽度收缩；状态栏 / 导航栏透明 edge-to-edge
- 计时数字使用 `tnum` 等宽数字，避免跳动

---

## 界面与设计

- 设计大纲与可交互原型：[`docs/design-outline.html`](docs/design-outline.html)（单文件 HTML，浏览器直接打开即可查看五套主题、浅 / 深色预览与交互原型）

---

## 下载与安装

### 方式一：GitHub Releases（推荐）

前往 [Releases 页面](https://github.com/bsbsdyb/Material-Pomodoro-Timer/releases) 下载最新版已签名 APK：

- [`Material-Pomodoro-Timer-1.0.0-release.apk`](https://github.com/bsbsdyb/Material-Pomodoro-Timer/releases/download/Material-Pomodoro-Timer/Material-Pomodoro-Timer-1.0.0-release.apk)（约 2.2 MB，Android 8.0+）

### 方式二：仓库内副本

- [`dist/Material-Pomodoro-Timer-1.0.0-release.apk`](dist/Material-Pomodoro-Timer-1.0.0-release.apk)（与 Release 附件为同一文件）

安装方式：

1. 把 APK 传到手机，允许「安装未知来源应用」后点击安装；或
2. 连接电脑后执行：

```bash
adb install -r dist/Material-Pomodoro-Timer-1.0.0-release.apk
```

也可以克隆源码后按下方[构建指南](#构建指南)自行编译。

---

## 技术栈

| 类别 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.1.10 |
| UI | Jetpack Compose（BOM 2025.02.00）+ Material 3 |
| 架构 | 单 Activity + Compose；`TimerController`（StateFlow 状态机）+ 前台服务 |
| 构建 | Android Gradle Plugin 8.7.3，Gradle 8.11.1，KSP 2.1.10-1.0.31 |
| 本地存储 | Room 2.7.0（专注记录、倒数日）+ DataStore Preferences 1.1.3（设置与计时快照） |
| 后台计时 | Foreground Service（`specialUse`）+ 常驻通知 + `AlarmManager` 精确闹钟 |
| 测试 | JUnit 4、Robolectric 4.14.1、Compose UI Test（`ui-test-junit4`） |
| SDK | minSdk 26 / targetSdk 35 / compileSdk 35 |

---

## 项目结构

```text
Material-Pomodoro-Timer/
├── app/
│   ├── build.gradle.kts                 # 模块配置、依赖、签名配置（读取 keystore.properties）
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # 权限、Activity、前台服务、广播接收器
│       │   ├── java/com/material/pomodorotimer/
│       │   │   ├── PomodoroApp.kt       # Application：初始化数据库、设置、通知、声音、控制器
│       │   │   ├── MainActivity.kt      # 单 Activity，edge-to-edge，挂载主题与 AppRoot
│       │   │   ├── data/
│       │   │   │   ├── Entities.kt          # FocusSessionEntity / CountdownEventEntity
│       │   │   │   ├── AppDatabase.kt       # Room 数据库与 DAO
│       │   │   │   ├── SettingsStore.kt     # DataStore 设置项与计时快照
│       │   │   │   └── Stats.kt             # 30 天统计与总时长计算
│       │   │   ├── theme/
│       │   │   │   ├── M3Color.kt           # 种子色 → M3 语义色板算法、预设主题
│       │   │   │   └── Theme.kt             # M3Motion spring 常量、Typography、Shapes、主题
│       │   │   ├── timer/
│       │   │   │   ├── TimerModels.kt       # 模式、状态、阶段、UI 状态模型
│       │   │   │   ├── TimerController.kt   # 核心状态机、持久化、通知、提醒、事件 CRUD
│       │   │   │   ├── TimerService.kt      # 前台服务、通知动作与闹钟接收器
│       │   │   │   ├── TimerNotifications.kt# 通知渠道与通知构建
│       │   │   │   └── SoundPlayer.kt       # 提醒音播放（内置 WAV / 本机音频 URI）
│       │   │   ├── ui/
│       │   │   │   ├── AppRoot.kt               # 侧栏导航、页面切换、弹层与权限请求
│       │   │   │   ├── FocusScreen.kt           # 专注页
│       │   │   │   ├── Components.kt            # 动态圆环、模式分段控件等
│       │   │   │   ├── CountdownDaysScreen.kt   # 倒数日列表
│       │   │   │   ├── StatsScreen.kt           # 统计页与柱状图
│       │   │   │   ├── SettingsScreen.kt        # 设置页
│       │   │   │   ├── TimeSheets.kt            # 时长 / 番茄钟配置 BottomSheet
│       │   │   │   ├── EventSheets.kt           # 倒数日表单、删除确认、声音选择
│       │   │   │   ├── AdjustAndCompletionDialogs.kt # 校准总时长、完成弹窗
│       │   │   │   └── ColorPickerDialog.kt     # 任意色值取色器
│       │   │   └── util/Formatters.kt           # 时间、日期、时长格式化
│       │   └── res/
│       │       ├── drawable/            # 26 个矢量图标、启动图标前景、调色板图标
│       │       ├── mipmap-anydpi-v26/   # 自适应图标（含 monochrome 主题图标）
│       │       ├── raw/                 # 3 个内置提示音（合成 WAV）
│       │       └── values*/             # 字符串、颜色、主题（浅色 / 深色）
│       └── test/java/com/material/pomodorotimer/
│           ├── M3ColorTest.kt           # 色板算法与对比度测试
│           ├── StatsAndFormatTest.kt    # 统计口径与格式化测试
│           └── AppSmokeTest.kt          # Robolectric + Compose 端到端冒烟测试
├── docs/design-outline.html             # 设计大纲与可交互原型
├── dist/                                # 已构建的 release APK
├── gradle/wrapper/                      # Gradle Wrapper
├── keystore/ + keystore.properties      # 本地签名密钥（已 .gitignore，不随仓库发布）
├── build.gradle.kts / settings.gradle.kts / gradle.properties
└── gradlew / gradlew.bat
```

---

## 构建指南

### 环境要求

- JDK 17
- Android SDK Platform 35、Build-Tools 35.0.0（Android Studio 可直接管理）
- Gradle 8.11.1（仓库自带 Wrapper，无需单独安装）

### 使用 Android Studio

1. 克隆仓库后用 Android Studio 打开项目根目录
2. 等待 Gradle 同步完成
3. 连接设备或启动模拟器，点击 Run 即可

### 命令行构建

```bash
# 克隆
git clone https://github.com/bsbsdyb/Material-Pomodoro-Timer.git
cd Material-Pomodoro-Timer

# 调试包
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 单元测试（含 Robolectric UI 冒烟测试）
./gradlew :app:testDebugUnitTest

# 正式包（需要先配置签名，见下）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

> Windows 下如果项目路径包含中文，Gradle 测试工作进程可能无法启动。可将项目放到纯英文路径，或使用 `subst X: "项目路径"` 映射为虚拟盘后在 `X:` 下构建。`gradle.properties` 已包含 `android.overridePathCheck=true` 以允许非 ASCII 路径。

### 配置 release 签名（可选）

仓库不包含签名密钥。未配置时 `assembleRelease` 会生成未签名包。要生成已签名包，请在项目根目录创建 `keystore.properties`：

```properties
storeFile=keystore/release.jks
storePassword=你的密钥库口令
keyAlias=你的密钥别名
keyPassword=你的密钥口令
```

并生成自己的密钥库：

```bash
keytool -genkeypair -v -keystore keystore/release.jks -alias material-pomodoro \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Material Pomodoro Timer, OU=Mobile, O=Material Pomodoro Timer, L=Local, ST=Local, C=CN"
```

`keystore.properties` 与 `keystore/` 已在 `.gitignore` 中排除，不会被提交。

---

## 测试

仓库包含 9 项 JVM 测试，无需真机或模拟器即可运行：

| 测试类 | 数量 | 覆盖内容 |
| --- | --- | --- |
| `M3ColorTest` | 4 | 默认种子生成的语义色值与设计稿一致；5 套预设与任意种子在浅 / 深色下文字对比度 ≥ 4.5:1；预设识别 |
| `StatsAndFormatTest` | 4 | 按结束日分桶与四舍五入；校准总时长不影响 30 天数据；负偏移不低于 0；时间 / 日期格式化 |
| `AppSmokeTest` | 1 | Robolectric + Compose UI 端到端：调整倒计时为 15 分钟 → 开始 / 暂停 / 结束 → 添加倒数日 → 统计空状态 → 声音开关 → 切换预设主题 → 任意取色器输入 `123456` 应用 |

```bash
./gradlew :app:testDebugUnitTest
```

---

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | Android 13+ 首次开始计时时申请，用于展示进行中通知与完成提醒 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | 计时期间以前台服务保活，保证息屏 / 切后台仍准确计时 |
| `SCHEDULE_EXACT_ALARM`（≤ API 32）/ `USE_EXACT_ALARM` | 用精确闹钟在到点时准时触发提醒 |

应用**不申请 `INTERNET` 权限**，完全离线运行，不联网、不上传任何数据。

---

## 版本信息

- 当前版本：`1.0.0`（versionCode 1）
- 应用名：`Material-Pomodoro-Timer`
- 包名：`com.material.pomodorotimer`（debug 包为 `com.material.pomodorotimer.debug`）
- 发布日期：2026-12-20

---

## 许可

本项目未附带开源许可证文件；如需开源请自行添加 `LICENSE`。
