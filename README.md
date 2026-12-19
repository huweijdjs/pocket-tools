# 口袋六件套（Pocket Tools）

六个相互独立、无需联网即可使用的 Android 小软件，放在同一个仓库里统一构建、检查与发版。全部使用 Android 原生 API 与 Java 编写，没有第三方依赖，没有统计 SDK，也没有任何 AI 生成标识。

> 仓库地址：<https://github.com/huweijdjs/pocket-tools>
> 适用系统：Android 8.0（API 26）及以上；开发目标 API 35。已针对 ColorOS 17 / 一加 Ace 5 Ultra 的常规使用场景设计，但**尚未在真机上安装实测**，详见「验证状态与已知不足」。

## 六个软件一览

| # | 名称 | 包名 | 作用 | 需要权限 | 核心逻辑测试 |
|---|------|------|------|----------|--------------|
| 1 | 码卡包 `codecards` | `com.pocketlab.codecards` | 从系统通知中自动抽取取件码、验证码、卡号等短代码并归档 | 无普通权限；需在系统「通知使用权」中手动开启 | 20 / 20 |
| 2 | 资料分析5分钟 `mathdrill` | `com.pocketlab.mathdrill` | 5 种题型 × 10 题的 5 分钟速算训练，自动判分并记录错题 | 无 | 266 / 266 |
| 3 | 考场罗盘 `examcompass` | `com.pocketlab.examcompass` | 考试倒计时与桌面小组件，支持多场考试 | 无 | 19 / 19 |
| 4 | 雾港旧案 `mistharbor` | `com.pocketlab.mistharbor` | 每天一宗纯离线推理案：5 名嫌疑人、3 条证据，任意 2 条锁定真凶 | 无 | 5402 / 5402 |
| 5 | 一平米训练 `onemeter` | `com.pocketlab.onemeter` | 用加速度传感器数深蹲、开合跳、俯卧撑，记录每日总量与最佳一组 | 无 | 9 / 9 |
| 6 | 局域网闪传 `lanflash` | `com.pocketlab.lanflash` | 同一 Wi-Fi 下电脑浏览器与手机互传文件、文字，不经过云端 | `INTERNET`、`ACCESS_NETWORK_STATE`、`ACCESS_WIFI_STATE`（局域网内通信） | 32 / 32 |

六个 APK 共用同一张调试签名证书（SHA-256：`ba2df1b0107015f24f716ce8c9e700efeca3871d9e2470d41e93122cbca69ce8`），安装包文件名固定为 ASCII，便于脚本与 CI 分发：

- `codecards-v1.0.apk`
- `mathdrill-v1.0.apk`
- `examcompass-v1.0.apk`
- `mistharbor-v1.0.apk`
- `onemeter-v1.0.apk`
- `lanflash-v1.0.apk`

## 安装

1. 在 GitHub 仓库的 **Releases** 页面下载需要的 `*-v1.0.apk`，或从 Actions 的构建产物中获取。
2. 传到手机后点击安装。ColorOS 若提示「未知来源」，按系统指引允许对应文件管理器或浏览器安装应用即可。
3. 六个应用相互独立，可以只装其中一个；卸载不会影响其他应用。

## 各软件说明

### 1. 码卡包 `codecards`

- 通过 `NotificationListenerService` 读取通知正文，用正则识别快递取件码、短信验证码、会员卡号/券码等，去重后按时间归档。
- 首次使用：打开应用，点页面上的授权入口跳到系统「通知使用权」列表，找到「码卡包」并开启。
- 只在通知文本里已有的内容上做抽取与归档；不读取网络、不申请存储权限，卡片用 `SharedPreferences` 保存在应用私有目录，不保存原始通知全文。
- 局限：部分应用（如微信内消息）默认不在系统通知中显示完整正文，码卡包只能抽取通知栏实际出现的内容；若系统关闭了某应用通知，也不会产生记录。

### 2. 资料分析5分钟 `mathdrill`

- 5 种题型：百化分、截位直除、增长率、基期量、比重；每组 10 题，限时 300 秒。
- 交卷后给出得分、用时、逐题对错与错题回顾；算法层为纯 Java `DrillEngine`，随机出题与判分逻辑由 JVM 单测覆盖 266 个断言。
- 不联网、无权限，适合碎片时间练题感。

### 3. 考场罗盘 `examcompass`

- 主界面管理多场考试（名称、日期时间），显示倒计时。
- 在桌面添加「考场罗盘」小组件后，由 `AppWidgetProvider` 定时刷新最近一场考试的剩余天数/时间。
- 局限：不同桌面（包括 ColorOS 的桌面）可能限制小组件刷新频率或尺寸，实际显示效果需在真机验证；Android 12+ 没有精确闹钟权限时倒计时只做展示，不主动响铃。

### 4. 雾港旧案 `mistharbor`

- 每天一宗由日期种子生成的案件（同一天同一案），也可点「随机新案」随时换一宗。
- 每局 5 名嫌疑人，每人有外套颜色、随身物、声称位置与口供；3 个调查点对应 3 条现场证据，任意 2 条组合即可唯一锁定真凶。
- 生成器在 JVM 上跑遍全部种子，验证每案必有解、任意 2 条证据指向唯一真凶、口供与巡夜记录自洽等，共 5402 个断言通过。
- 破案或抓错后公布真相，可通过系统分享面板把本局结果发给朋友。

### 5. 一平米训练 `onemeter`

- 使用 `SensorManager` 的加速度传感器，无任何权限；按合加速度相对重力的峰值计数，并设 550 ms 不应期防止抖动重复计数。
- 动作与默认阈值：俯卧撑 2.0 m/s²、深蹲 2.2 m/s²、开合跳 2.8 m/s²；灵敏度低/中/高分别把阈值乘以 1.4 / 1.0 / 0.7。
- 计时、节奏（次/分）、每 10 次提示音；「保存本组」累计到今日总量与历史最佳一组（`SharedPreferences`）。
- 局限：计数依赖动作幅度与手机放置位置，不同人、不同衣袋松紧会有误差，阈值只是经验值，不是医学或健身测量数据；需要实际拿起手机做动作，放桌上不会计数。

### 6. 局域网闪传 `lanflash`

- 打开应用自动在随机端口启动一个极简 HTTP 服务，访问地址形如 `http://<手机局域网IP>:<端口>/t/<32位随机口令>/`。页面上会列出本机全部候选局域网 IP，并允许直接选中复制。
- 电脑浏览器（同一 Wi-Fi/热点）打开该地址后：
  - **电脑 → 手机**：拖拽或点选文件上传（`PUT /upload`）；发送剪贴板文字（`POST /text`，存为 `clip-时间.txt`）；页面下方列出已收到文件并可直接下载回电脑（`GET /file`）。
  - 所有非 `/t/<口令>/` 路径一律 403；文件名会清洗路径分隔符、控制字符与过长名称，下载与转发前再做规范化路径校验，防止目录穿越。
- 手机端列表点按任意文件，通过内置的只读 `ContentProvider`（`com.pocketlab.lanflash.files`，`exported=false`，仅临时授予读取权限）调起系统分享/转发到其他应用。
- 限制：单文件上限 4 GB，文字上限 2 MB；同名上传会覆盖旧文件；明文 HTTP 仅限可信局域网使用（口令随机且退出页面即停服）；部分公共 Wi-Fi 或路由器开启「AP 隔离」时手机与电脑无法互访；没有内置二维码，需手动输入或复制网址。

## 仓库结构

```
.
├── README.md
├── check-all.sh / build-all.sh      根级一键检查、构建
├── .github/workflows/android.yml    CI：检查 → 构建 → 上传产物 → 发版
├── signing/debug.keystore.b64       公共调试签名（与本地脚本共用）
├── dist/                            本地构建产物（未入库）
├── codecards/  mathdrill/  examcompass/  mistharbor/  onemeter/  lanflash/
│   ├── AndroidManifest.xml
│   ├── build.sh                     编译、d8、zipalign、签名
│   ├── check.sh                     纯 JDK 可运行的 JVM 单测
│   ├── res/                         图标与资源配置
│   ├── src/com/pocketlab/<app>/     业务源码
│   └── tools/Test*.java             测试入口
```

## 本地构建与检查

环境：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0。

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK=/path/to/android-sdk

bash check-all.sh    # 依次运行六个工程的 JVM 单测
bash build-all.sh    # 依次生成 dist/*-v1.0.apk 并用 apksigner 签名校验
```

单个工程可 `cd codecards && bash check.sh && bash build.sh`。环境变量 `KEYSTORE_B64` 可覆盖内置调试签名；不设置时脚本使用 `signing/debug.keystore.b64`（别名 `jingping`，口令 `android`）。这只是调试级证书，用于保证六个包签名一致、可覆盖升级，不用于任何敏感发布场景。

## CI 与发布

- 推送到 `main`、提 Pull Request：运行六个检查与构建，上传 `dist/*.apk` 为构建产物。
- 推送到 `main`：读取 `codecards/AndroidManifest.xml` 的 `versionName` 作为标签（当前 `v1.0`），若 GitHub Release 已存在且六个 APK 齐全则跳过，否则重建 Release 并挂上全部 APK。
- 推送 `v*` 标签：额外用 `gh release create` 按标签发布。

## 验证状态与已知不足

**已验证（可复核）**

- 六个工程的 JVM 单测全部通过，共 5748 个断言：20 + 266 + 19 + 5402 + 9 + 32。
- 六个 APK 均由脚本编译、`zipalign` 对齐、`apksigner` 签名并通过 `apksigner verify`，证书指纹一致。
- `lanflash` 的服务端在 JVM 上起真实本地 Socket 测过：无口令/错口令 403、网页 200、上传落盘、列表、下载字节一致、文字保存、路径穿越被清洗、缺 `Content-Length` 返回 411、空文字 400、未知接口 404。
- 逐一检查源码无「豆包」等生成标识；除局域网闪传的 3 个局域网权限外，其余五个应用不声明任何权限。

**未验证（受环境限制，需真机确认）**

- 当前构建环境是没有 KVM 的 Linux 云主机，且无法连接用户手机（`adb devices` 为空），因此**没有任何一个 APK 在真机上安装运行过**，所有界面排版、触控交互与系统策略兼容性都只经过编译与代码审查。
- `codecards`：未验证 ColorOS 17 的通知使用权授权流程、各 App 通知结构差异、卡片列表复制与删除交互。
- `mathdrill`：未验证小屏软键盘遮挡、计时到点自动交卷的界面行为。
- `examcompass`：未验证小组件在 ColorOS 桌面的添加、刷新周期与尺寸适配。
- `mistharbor`：未验证弹窗、分享面板与长文本显示。
- `onemeter`：阈值未在真实人体动作下标定，只验证了合成波形下的计数、抗抖与阈值切换。
- `lanflash`：未验证 ColorOS 后台/省电策略下服务是否被立即冻结、Wi-Fi 下 IP 枚举是否准确、手机浏览器之外各种电脑浏览器的上传表现，以及 `ContentProvider` 临时授权转发到微信等应用的实际效果；部分品牌路由器开启 AP 隔离会导致无法访问，需要改用手机开热点让电脑连接。

**设计上的取舍**

- 体积优先：六个 APK 均为 20–34 KB 级别，全部用系统原生控件在代码中搭建界面，没有引入 AndroidX/Material，因此观感偏简洁而非精致复杂。
- 离线优先：除局域网闪传外没有网络能力，也没有云同步、账号体系与联网题库。
- 码卡包只在通知中已有文本上抽取，不主动读取短信数据库；如需补全，可后续增加短信权限选项，但那会扩大权限面，本次未做。