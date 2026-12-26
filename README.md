<div align="center">

# GitCove

**一个用 Kotlin 与 Jetpack Compose 从零写成的 GitHub 安卓客户端**

简体中文界面 · Material 3 深浅双主题 · 直连 GitHub 官方 REST API · 零假数据

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-brightgreen)
![Target](https://img.shields.io/badge/compileSdk-35-3DDC84?logo=android&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-8.7.3-02303A?logo=gradle&logoColor=white)

[![Release](https://img.shields.io/github/v/release/caodax/GitCove?color=6366f1&label=release)](https://github.com/caodax/GitCove/releases/latest)
[![License](https://img.shields.io/github/license/caodax/GitCove?color=22c55e)](https://github.com/caodax/GitCove/blob/main/LICENSE)
[![Download](https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD-APK-3DDC84?logo=android&logoColor=white)](https://github.com/caodax/GitCove/releases/latest)

</div>

GitCove 不是把网页套个壳，也不是拿示例数据凑出来的界面。它用 Kotlin 与 Jetpack Compose 从第一行开始写起，所有列表、详情、分页、错误提示都直连 `api.github.com`，你在屏幕上看到的每一条仓库、每一次提交、每一个通知，都是真实的 GitHub 数据。

界面覆盖：探索首页、搜索、仓库详情、议题与 PR、账号与个人主页、通知、关注动态、设置与关于。

> **English** — GitCove is an unofficial GitHub client for Android, built from scratch with Kotlin and Jetpack Compose. It talks straight to the official GitHub REST API: no WebView wrapper, no mocked data. Browse trending repositories, search repos / users / issues, read READMEs rendered by GitHub, preview file trees and source (Base64 decoded), switch branches, follow commit history, like & fork, check notifications, and read your feed via `received_events`. Sign in with a personal access token; the token is encrypted with Android Keystore (AES-GCM) and never leaves the device. UI strings are Simplified Chinese. Not affiliated with GitHub, Inc.

## 核心能力 · What it does

| 模块 | 做了什么 |
|---|---|
| **探索** | 热门仓库（星标 > 3 万）、近 30 天新晋趋势、按语言筛选；下拉刷新、触底分页、首页缓存 24 小时 |
| **搜索** | 仓库 / 用户 / 议题与 PR 三类切换，本地记录最近 30 条搜索历史 |
| **仓库详情** | README 由 GitHub 渲染成 HTML 直接展示、文件树与代码预览（Base64 解码）、提交历史、分支切换、语言占比、开源协议、议题列表 |
| **协作** | 星标、派生、Watch 关注状态实时同步；议题与 PR 详情、评论分页加载 |
| **通知与动态** | 全部 / 未读筛选、单条与全部标为已读、点击直达对应议题；关注动态基于 `received_events` 拉取并转成中文描述 |
| **账号** | 个人访问令牌登录，个人主页、我的仓库、星标、粉丝、关注 |

## 直接下载安装 · Download

不想自己编译，可以直接装打包好的版本：

**[⬇ 下载 GitCove v1.0.0 APK](https://github.com/caodax/GitCove/releases/latest/download/app-debug.apk)** · 18.9 MB · 适用 Android 8.0 及以上

安装后首次启动，在「设置 → 账号」填入 GitHub 个人访问令牌（Personal Access Token）即可登录。令牌建议只勾选 `repo`、`read:user`、`notifications` 三项权限，它只保存在手机本地，经 Android Keystore 加密。

> 当前为 Debug 签名版本，体积偏大但可直接安装；后续会提供更小的签名 Release 版本。

## 三十秒上手 · Quick Start

```bash
git clone <本仓库地址>
cd GitHubClient
gradlew.bat assembleDebug          # macOS / Linux 用 ./gradlew
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

不填令牌也能浏览热门、搜索与仓库详情（匿名额度每小时 60 次）；填写个人访问令牌后额度提升至 5000 次/小时，并解锁星标、通知、动态等功能。令牌只保存在手机本机，经 Android Keystore 的 AES-GCM 加密，不存在明文兜底，也不硬编码在代码里。

## 关于安全与边界 · Security & Scope

- **无假数据**：全部内容来自 GitHub 官方 REST API。
- **无硬编码令牌**：工程、资源、构建脚本中不含任何密钥；`.gitignore` 已排除 `local.properties`。
- **如实说明限制**：搜索最多翻到第 50 页（GitHub 上限 1000 条）、超过 1MB 的文件无法在线预览、匿名访问会触发限流——这些都是 GitHub 的策略，不是应用故障。

> **免责声明**：GitCove 是个人学习作品，与 GitHub, Inc. 没有任何隶属、赞助或合作关系。项目名称与图标均为原创，未使用 GitHub 官方商标；「GitHub」仅用于客观描述本应用所连接的服务。请在使用时遵守 GitHub 服务条款。

---

## 一、技术选型 · Tech Stack

| 方面 | 选型 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.0.21 | Android 官方首选语言 |
| UI | Jetpack Compose + Material 3 | 官方现代声明式 UI，深色/浅色主题一套代码 |
| 架构 | MVVM + 单向数据流（UiState） | 加载中 / 空数据 / 失败 / 限流 都有统一状态 |
| 网络 | Retrofit 2.11.0 + OkHttp 4.12.0 + kotlinx.serialization 1.7.3 | 官方生态、类型安全、无反射坑 |
| 图片 | Coil 2.7.0 | Compose 原生支持、轻量 |
| 依赖注入 | Hilt 2.53.1（KSP） | Google 官方推荐 |
| 本地存储 | Room 2.6.1（搜索历史 + 首页缓存）+ DataStore 1.1.1（主题设置） | 官方组件 |
| 令牌安全 | Android Keystore（AES-GCM）加密后存入应用私有 SharedPreferences | 不依赖已废弃的 security-crypto 库 |
| 分页 | 自研 `ListLoader`（下拉刷新 + 触底加载 + 到底提示） | 比 Paging 3 更直观，行为完全可控 |
| README 渲染 | GitHub API 直接返回 HTML（`Accept: application/vnd.github.html+json`）+ WebView | 不需要第三方 Markdown 解析库，效果与 GitHub 一致 |
| 登录方式 | Personal Access Token（个人访问令牌） | 比 OAuth 简单：无需自建回调服务器、无需 Client Secret，小白也能完成 |

**为什么不用 GitHub OAuth 网页登录？**  
OAuth 需要注册 OAuth App 并准备一个能接收回调的重定向地址（通常要自建服务器），普通用户很难配置。个人访问令牌只需要在 GitHub 网页上点几下复制一串字符，粘贴到 App 里即可，而且令牌随时可以吊销，更稳妥。

---

## 二、环境要求 · Requirements

| 软件 | 版本要求 | 说明 |
|---|---|---|
| Android Studio | **Ladybug 2024.2.1 或更新**（Koala Feature Drop 也可尝试，但建议 Ladybug 及以上） | 官网 developer.android.com/studio 下载 |
| JDK | 17（Android Studio 自带，不用单独装） | 如果单独装 JDK，请用 17 |
| Gradle | 8.9（工程自带 Wrapper，首次会联网下载） | 不用手动装 |
| Android Gradle Plugin | 8.7.3（工程已写好） | 不用改 |
| Kotlin | 2.0.21（工程已写好） | 不用改 |
| Android SDK | **compileSdk 35（Android 15）**、build-tools 35.0.0 | 首次同步时 Android Studio 会提示安装，点安装即可 |
| 手机系统 | Android 7.0（API 24）及以上 | 模拟器同样可用 |
| 网络 | 能访问 `api.github.com` 与 Maven 仓库 | 首次同步需要下载依赖 |

> 工程里所有依赖版本都集中在 `gradle/libs.versions.toml`，这些版本互相兼容、已实际编译通过。请不要单独升级其中某一个版本（例如只把 Kotlin 升到 2.2），否则容易出现版本不匹配报错。

---

## 三、导入步骤（一步一步照做） · Import Step by Step

1. 把整个 `GitHubClient` 文件夹复制到电脑上任意位置，**路径里尽量不要有中文和空格**（例如 `D:\AndroidProjects\GitHubClient`）。
2. 打开 Android Studio。
3. 点 **Open**（打开），选中 `GitHubClient` 这个文件夹（选到能看到 `settings.gradle.kts` 的那一层），点 **OK**。
4. 如果弹出「Trust Project（是否信任项目）」，点 **Trust Project**。
5. 等待右下角进度条走完（第一次会下载 Gradle 8.9 和所有依赖，可能需要 5～20 分钟，取决于网速）。
6. 如果提示安装 **Android SDK Platform 35** 或 **Build-Tools 35.0.0**，点 **Install** / **OK**，等它装完。
7. 如果弹窗提示「Gradle JDK」，选择 **jbr-17** 或 **Embedded JDK（17）** 即可。
8. 顶栏出现绿色三角形运行按钮、左侧项目树没有红色波浪线，说明导入成功。

---

## 四、获取并填写令牌（Token） · Personal Access Token

### 4.1 在 GitHub 网页上生成令牌 · Generate on GitHub

1. 用电脑或手机浏览器打开 `https://github.com`，登录你的账号（没有账号先注册）。
2. 点右上角头像 → **Settings**（设置）。
3. 在左侧菜单拉到最下面，点 **Developer settings**。
4. 点 **Personal access tokens** → **Tokens (classic)**。
5. 点右上角 **Generate new token** → 选择 **Generate new token (classic)**。
6. 可能要求输入密码或验证码，照做即可。
7. **Note**（备注）随便填：`AndroidClient`。
8. **Expiration**（有效期）选 `90 days` 或更长（过期后需要重新生成）。
9. **Select scopes**（权限）至少勾选：
   - `repo`（必须，用于星标、派生、读取仓库）
   - `read:user`（读取个人资料）
   - `notifications`（读取和标记通知）
   - 其余保持默认即可。
10. 拉到最下面点绿色按钮 **Generate token**。
11. 页面会出现一串以 `ghp_` 开头的字符，点旁边的复制按钮。**这串字符只显示这一次**，关掉页面就看不到了，请立刻粘贴到 App 里或妥善保存。
12. 安全提醒：这串字符相当于密码，不要发给别人、不要发到群里、不要上传到代码仓库。

### 4.2 在 App 里填写 · Paste into the app

1. 打开 App，底部导航点 **我的**。
2. 在「粘贴令牌（通常以 ghp_ 开头）」输入框里长按 → 粘贴。
3. 点 **保存并登录**。
4. 验证成功后会自动显示你的头像、昵称和「仓库 / 星标 / 粉丝 / 关注」四个列表。
5. 令牌保存在手机本机的应用私有目录中，使用 Android 系统密钥库（Keystore）的 AES-GCM 加密；**卸载 App 或在设置里退出登录会清除它**。

> 不填令牌也能用：首页热门/趋势、搜索、仓库详情、议题与 PR、他人主页都可以匿名浏览。  
> 但匿名访问 GitHub API 的额度很低（每小时 60 次请求），很容易触发限流，**建议填写令牌**（每小时 5000 次请求，搜索接口每分钟 30 次）。

---

## 五、编译与安装到手机 · Build & Install

### 5.1 用 Android Studio 安装（推荐）· Android Studio (recommended)

**手机端准备：**

1. 打开手机 **设置** → **关于手机** → 连续点击 **版本号** 7 次，直到提示「您已处于开发者模式」。
2. 返回 **设置** → **系统** → **开发者选项**（不同品牌位置略有差异，可在设置顶部搜索「开发者选项」）。
3. 打开 **USB 调试**；小米/OPPO/vivo 等品牌还需要打开 **USB 安装** 或 **允许通过 USB 安装应用**。
4. 用数据线把手机连到电脑，手机弹出「允许 USB 调试吗？」时点 **允许**（建议勾选「一律允许」）。

**电脑端运行：**

5. 回到 Android Studio，顶部设备下拉框应该能看到你的手机型号（如果看不到，拔插数据线或点下拉框里的 Refresh）。
6. 点绿色三角形 **Run** 按钮（或按 `Shift + F10`）。
7. 首次会在手机上弹出「是否安装此应用」，点 **安装 / 继续**。
8. 安装完成后 App 自动打开，看到「探索」首页即成功。

如果不想用真机，可以创建模拟器：**Device Manager → Create Device**，选一个手机型号和 API 34/35 系统镜像，完成后同样点 Run。

### 5.2 用命令行编译（可选）· Command line (optional)

在工程根目录（有 `gradlew` 的那个目录）执行：

```bash
# Windows 用 gradlew.bat，macOS / Linux 用 ./gradlew
gradlew.bat assembleDebug
```

- 编译成功后会生成 APK：`app/build/outputs/apk/debug/app-debug.apk`
- 安装到已连接的手机：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- 如果只想打发布包（会自动混淆瘦身，未配置签名，不能直接安装，需要自己在 `app/build.gradle.kts` 里加签名配置）：

```bash
gradlew.bat assembleRelease
```

> 命令行编译需要环境变量 `JAVA_HOME` 指向 JDK 17、`ANDROID_HOME` 指向 Android SDK 目录；在 Android Studio 里编译则不需要手动设置。

---

## 六、常见报错及解决办法 · Troubleshooting

| 报错 / 现象 | 原因 | 解决办法 |
|---|---|---|
| `Unsupported class file major version 65` / `Unsupported class file major version 61` | JDK 版本不对（用了 21 或 11） | File → Settings → Build Tools → Gradle → **Gradle JDK** 选 17（jbr-17） |
| `Failed to install the following Android SDK packages ... platforms;android-35` | 没装 Android 15 平台 | 点提示里的链接安装，或 Tools → SDK Manager → Android 15 (API 35) 勾选安装 |
| 同步卡在 `Downloading https://services.gradle.org/...` 很久 | 首次下载 Gradle 或依赖 | 等；如果完全不动，检查网络/代理，或在 `gradle-wrapper.properties` 把 `-bin.zip` 换成腾讯镜像地址 |
| `Could not resolve com.google.dagger:hilt-...` | 依赖没下载成功 | File → Invalidate Caches / Restart，然后重新 Sync；确认网络能访问 Maven Central 和 Google Maven |
| `Minimum supported Gradle version is 8.9` | 用了很老的 Android Studio 自带 Gradle | 使用 Ladybug 及以上版本的 Android Studio，或安装 Gradle 8.9 |
| `SDK location not found` | 没有设置 SDK 路径 | 在 Android Studio 里打开一次工程并 Sync，会自动生成 `local.properties`；或手动新建 `local.properties` 写 `sdk.dir=你的SDK路径` |
| 安装时报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 手机上有同包名但签名不同的旧 App | 先卸载旧版本再 Run，或执行 `adb uninstall com.gitcove.app` |
| 安装时报 `INSTALL_FAILED_USER_RESTRICTED` | 手机没开「USB 安装」 | 开发者选项里打开「USB 安装」「USB 调试（安全设置）」后重试 |
| 打开后一直转圈 / 提示「网络连接失败」 | 手机没网，或处于无网络环境 | 检查手机网络；模拟器需要在有网的电脑上运行 |
| 提示「访问过于频繁 / 触发限流」 | GitHub 接口限流 | 填好令牌可大幅提高额度；匿名搜索每小时仅 10 次左右，等界面提示的时间后再试 |
| 提示「登录已失效或令牌无效」 | 令牌过期、被吊销或复制不完整 | 重新生成令牌，在「我的」页面粘贴并保存 |
| 首页能看但 Star / Fork 提示「请先登录」 | 这些操作必须登录 | 到「我的」页面填写令牌登录 |
| 通知 / 动态页提示「登录后才能查看」 | 这两个页面必须带令牌访问 | 同上 |
| 深色模式下 README 仍是白底 | WebView 未刷新 | 退出仓库详情重新进入，或在设置里切换一次主题 |
| 编译 release 包时报缺少签名 / 混淆错误 | release 需要签名配置 | 学习阶段用 debug 包即可；需要 release 时自行配置 `signingConfigs` |

---

## 七、功能与实现对应关系 · Feature Map

| 模块 | 位置 | 说明 |
|---|---|---|
| 首页 / 探索 | `ui/home/` | 热门（星标 > 3 万）、趋势（近 30 天创建且星标 > 20，用 GitHub 搜索接口实现）、语言筛选、下拉刷新、触底分页、第一页缓存 24 小时 |
| 搜索 | `ui/search/` | 仓库 / 用户 / 议题与 PR 三类切换，Room 存最近 30 条搜索历史，可单条删除或清空 |
| 仓库详情 | `ui/repo/` | README（官方返回 HTML）、星标 / 派生 / Watch 关注（`GET /repos/{owner}/{repo}/subscription` 实时同步状态，需登录）、星标数实时加减、文件树与文件内容预览（Base64 解码，二进制与超 1MB 友好提示，超长截断）、提交历史分页、分支切换（底部分支列表）、语言占比条、开源协议、作者入口、仓库议题（开启 / 已关闭） |
| 账号 | `ui/account/` | 粘贴个人访问令牌登录、个人主页、我的仓库、星标列表、粉丝、关注 |
| 他人主页 | `ui/user/` | 用户资料 + 公开仓库 / 粉丝 / 关注 |
| 议题与 PR | `ui/issues/`、`ui/repo/RepoDetailScreen.kt` | 列表筛选（开启 / 已关闭）、PR 标识、详情（正文、标签、指派、状态）、评论分页加载 |
| 通知 | `ui/notifications/` | 全部 / 未读筛选、点击标为已读、全部标为已读、点击跳转对应议题或仓库 |
| 关注动态 | `ui/feed/` | 拉取 `GET /users/{username}/received_events`，按事件类型生成中文描述；不做轮询，进入页面或下拉时更新 |
| 设置 | `ui/settings/`、`ui/about/` | 跟随系统 / 浅色 / 深色主题（DataStore 持久化）、清除本地缓存并显示缓存大小、退出登录（弹窗确认）、关于页 |

### 全局状态反馈 · Global UI Feedback

- **加载中**：统一的 `LoadingView`（转圈 + 「加载中…」）
- **空数据**：统一的 `EmptyView`（图标 + 中文说明 + 刷新按钮）
- **网络失败**：统一的 `ErrorView`（中文原因 + 「重试」按钮）；已有数据时下拉刷新失败会保留列表并弹出提示
- **限流**：识别 403 + `x-ratelimit-remaining: 0`、429，以及响应头 `retry-after`，显示「访问过于频繁」和预计恢复倒计时
- **分页到底**：列表底部显示「正在加载更多…」/「没有更多了」
- **401**：自动清除失效令牌，回到登录页并提示重新填写
- **404**：README 不存在不当作错误（显示「该项目没有 README 文件」），其他资源显示「资源不存在或已被删除」

### 数据真实性 · Data Authenticity

- 所有列表与详情都直接请求 `https://api.github.com`，**没有任何写死的假数据**。
- 令牌只存在本机，不写在代码、资源或 Gradle 脚本中；工程里也没有任何 `local.properties` 密钥注入。

### 已知限制（如实说明）· Known Limitations

- 令牌登录只能使用「classic」类型的个人访问令牌；GitHub 新版 fine-grained token 部分接口（如通知）支持不完整，建议用 classic。
- 匿名访问时 Star / Fork / 关注、通知、动态不可用，且极易触发限流，这是 GitHub 官方策略，不是 App 故障。
- 搜索接口最多只能翻到第 50 页（GitHub 限制 1000 条结果）。
- 文件内容预览通过 Base64 解码，GitHub 对超过 1MB 的文件不返回内容，此时会显示「文件超过 1MB，无法在线预览」。
- 分支列表最多取前 100 个；提交历史每页 20 条。
- README 中的图片来自网络，需要联网；README 内链接会跳到系统浏览器打开。
- 通知未做轮询与角标提醒，进入通知页或下拉刷新时更新。
- 仅在 Android 7.0+ 真机/模拟器上运行；未适配平板横屏专门布局（界面可正常拉伸）。

---

## 八、目录结构 · Project Layout

```
GitHubClient/
├─ settings.gradle.kts              # 工程设置：仓库源、模块
├─ build.gradle.kts                 # 根构建脚本：声明插件
├─ gradle.properties                # Gradle 内存、AndroidX 开关
├─ gradlew / gradlew.bat            # Gradle 启动脚本
├─ gradle/
│  ├─ libs.versions.toml            # 全部依赖版本（改版本只改这里）
│  └─ wrapper/                      # Gradle Wrapper（固定 8.9）
├─ README.md                        # 本文件
├─ 验收清单.md                       # 逐条验收步骤
└─ app/
   ├─ build.gradle.kts              # App 模块：compileSdk 35、minSdk 24、依赖
   ├─ proguard-rules.pro            # 混淆保留规则（Retrofit / 序列化）
   └─ src/main/
      ├─ AndroidManifest.xml        # 网络权限、Application、Activity
      ├─ res/
      │  ├─ values/strings.xml      # 全部中文文案（无硬编码在布局里）
      │  ├─ values/themes.xml       # 浅色启动主题
      │  ├─ values-night/themes.xml # 深色启动主题
      │  ├─ values/colors.xml       # 自适应图标背景色（#111718）
      │  ├─ mipmap-*/ic_launcher.png            # 应用图标（各密度）
      │  ├─ mipmap-*/ic_launcher_round.png      # 圆形图标
      │  ├─ mipmap-*/ic_launcher_foreground.png # 自适应图标前景
      │  └─ mipmap-anydpi-v26/ic_launcher.xml   # 自适应图标声明（含圆形）
      └─ java/com/gitcove/app/
         ├─ GitHubApp.kt            # Application，启用 Hilt
         ├─ MainActivity.kt         # 唯一 Activity，读取主题并挂载 Compose
         ├─ di/AppModule.kt         # Hilt 模块：Json、OkHttp、Retrofit、Room、DAO
         ├─ data/
         │  ├─ ApiResult.kt         # 统一结果类型 Ok / Error 与 AppError
         │  ├─ GitHubRepository.kt  # 全部接口调用封装、错误处理、首页缓存读写
         │  ├─ remote/
         │  │  ├─ Models.kt         # 所有 JSON 数据模型
         │  │  ├─ GitHubApi.kt      # Retrofit 接口定义
         │  │  ├─ AuthInterceptor.kt# 统一请求头 + 注入令牌
         │  │  └─ ErrorMapper.kt    # 把 HTTP 状态码 / 限流转成中文提示
         │  └─ local/
         │     ├─ TokenStore.kt     # Keystore AES-GCM 加密保存令牌，无明文兜底
         │     ├─ AppDatabase.kt    # Room 数据库：搜索历史、缓存
         │     └─ SettingsStore.kt  # DataStore 保存主题模式
         └─ ui/
            ├─ theme/Theme.kt       # 明暗两套配色、状态栏图标颜色
            ├─ navigation/AppNavigation.kt # 路由表、底部导航、NavHost
            ├─ common/
            │  ├─ UiState.kt        # Loading / Empty / Error / Success
            │  ├─ ListLoader.kt     # 通用分页加载器
            │  ├─ PagedListViewModel.kt # 分页 ViewModel 基类
            │  ├─ StateViews.kt     # 顶栏、加载、空、错误、登录提示、PagedContent
            │  ├─ Cards.kt          # 头像、仓库卡片、用户卡片、议题卡片、个人资料头
            │  ├─ Formatters.kt     # 数字/大小/相对时间/颜色/URL 解析
            │  └─ HtmlContent.kt    # README 网页容器（适配深浅色）
            ├─ home/                # 首页 ViewModel + 界面
            ├─ search/              # 搜索 ViewModel + 界面
            ├─ repo/                # 仓库详情 ViewModel + 界面
            ├─ issues/              # 议题/PR 详情 ViewModel + 界面
            ├─ account/             # 我的页面 ViewModel + 界面
            ├─ user/                # 他人主页 ViewModel + 界面
            ├─ notifications/       # 通知 ViewModel + 界面
            ├─ feed/                # 关注动态 ViewModel + 界面
            ├─ settings/            # 设置 ViewModel + 界面
            └─ about/               # 关于页面
```

---

## 九、代码规范说明 · Code Conventions

- 所有用户可见文字均来自 `res/values/strings.xml`（包括 Toast、错误提示、空状态、倒计时）。
- 网络错误不抛异常到界面，统一转成 `ApiResult.Error`，由界面展示中文原因。
- 页面状态统一用 `UiState`：`Loading`、`Empty`、`Error`、`Success`。
- 代码注释使用中文，标识符使用英文。

## English Documentation

Everything above is written in Simplified Chinese. This section repeats the same information in English for international readers.

### What it is

GitCove is an unofficial GitHub client for Android, written from scratch in Kotlin with Jetpack Compose. It calls the official GitHub REST API directly — there is no WebView wrapper and no mocked data: every repository, commit and notification on screen comes from `api.github.com`.

### Tech stack

| Layer | Choice |
|---|---|
| Language / UI | Kotlin 2.0.21, Jetpack Compose (Material 3), Navigation Compose |
| Architecture | MVVM, single Activity, Hilt DI, coroutines + Flow, Retrofit + Kotlinx Serialization |
| Local storage | Room (search history, home cache), DataStore (theme mode), Android Keystore AES-GCM (token) |
| Images | Coil |
| Build | AGP 8.7.3, Gradle 8.9, JDK 17, compileSdk 35, minSdk 24 |

### Requirements

Android Studio Ladybug or newer with JDK 17, Android SDK 35, and network access to Google Maven and Maven Central. The app itself runs on Android 7.0 (API 24) and above.

### Build and run

```bash
git clone https://github.com/caodax/GitCove.git
cd GitCove
gradlew.bat assembleDebug          # ./gradlew on macOS / Linux
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Personal access token

Create a classic personal access token on GitHub (Settings → Developer settings → Personal access tokens) with `repo`, `read:user` and `notifications` scopes, then paste it on the 「我的」(Profile) page inside the app. The token is encrypted with Android Keystore AES-GCM, is never written in plain text, and is removed when you sign out. Without a token the app still browses trending repositories, search and repository details, but is limited to 60 requests per hour and cannot use stars, notifications or the feed.

### Feature map

| Module | Behaviour |
|---|---|
| Home / Explore | Trending repositories (stars > 30k), repositories created in the last 30 days, filter by language, pull to refresh, pagination, 24-hour cache of the first page |
| Search | Repositories / users / issues & pull requests, plus 30 locally stored recent queries |
| Repository detail | README rendered by GitHub as HTML, file tree and Base64-decoded source preview, commit history, branch switching, language breakdown, license, issue list |
| Collaboration | Star, fork and Watch state synced through `GET /repos/{owner}/{repo}/subscription`; issue and PR detail with paged comments |
| Notifications & feed | All / unread filter, mark one or all as read, deep link to the related issue; feed built on `GET /users/{username}/received_events` |
| Account | Token sign-in, profile, own repositories, starred repositories, followers, following |

### Known limitations

- Classic personal access tokens are recommended; some endpoints behave inconsistently with fine-grained tokens.
- Anonymous use triggers GitHub rate limits quickly (60 requests/hour); this is GitHub policy, not an app fault.
- Search is capped at 50 pages (GitHub limits results to 1000).
- Files larger than 1 MB cannot be previewed, because GitHub does not return their content.
- Notifications are not polled in the background; they refresh when you open the page or pull to refresh.
- The UI is Simplified Chinese only.

### Disclaimer

GitCove is a personal learning project. It is not affiliated with, sponsored by, or endorsed by GitHub, Inc. The project name and icon are original works; the “GitHub” word mark is used only to describe objectively which service the app connects to. The Octocat and the GitHub logo are registered trademarks of GitHub, Inc. and are not used here. Please use the app in compliance with the GitHub Terms of Service.
