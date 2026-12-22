# Antigravity 汉化

面向 Google **Antigravity** 安卓版（`com.google.android.apps.antigravity`）的 LSPosed 简体中文汉化模块。

- **运行时资源替换**：不修改目标 APK，不重打包。
- **完整资源覆盖**：内置 1,950 条字符串、20 组复数、1 个字符串数组译文。
- **libxposed API 102**：使用 LSPosed 官方现代 API，target 37 / min 34。
- **Material 3 模块界面**：中文状态页，支持 Android 12+ 动态取色与深浅色。
- **纯 Java / 无原生库**：发布包标记为 `arm64-v8a`，与目标的 arm64 版本配套。
- **无网络权限**：模块不联网、不上传任何数据。

## 下载与安装

最新版 APK 在 [GitHub Releases](https://github.com/hhhmb763-collab/AntigravityZh/releases) 发布，文件名形如：

```
AntigravityZh-v1.0.0-arm64-v8a.apk
```

环境要求：

- Android 14 及以上；
- 已安装并激活 LSPosed（支持 libxposed API 102 的 2.x 版本）；
- 目标应用 **Antigravity 2026.12.18.1048586977**。

启用步骤：

1. 安装 APK。
2. 打开 LSPosed 管理器，启用 **Antigravity 汉化**。
3. 在模块作用域中勾选 **Antigravity**。
4. 强行停止 Antigravity，再重新打开。
5. 可打开本模块查看目标版本与启用步骤；点击按钮可复制步骤或打开仓库。

## 翻译范围

| 类别 | 内容 |
|---|---|
| 智能体 | 对话、子智能体、智能体集群、步骤计划、工具调用、思考状态 |
| 远程控制 | 电脑配对、QR 配对、设备认证、连接状态、远程浏览器 |
| 云端环境 | 云端智能体、环境唤醒、沙盒预览、GitHub 仓库、分支、工作树 |
| 插件与技能 | 插件安装/启用/连接、技能、账号、环境切换 |
| 凭据与设置 | 网络密钥、环境变量、权限预设、外观、用量、套餐、遥测 |
| 产物 | 图片、PDF、视频、HTML 预览、差异审阅、评论、Markdown 表格 |
| 系统入口 | 通知、快捷设置磁贴、快捷方式、通知快捷回复 |
| 框架字符串 | 目标 APK 自带中文包已覆盖的 357 条 AndroidX/Material/媒体库字符串也纳入统一映射，确保系统语言为英文时仍显示中文 |

## 工作原理

模块入口为 `com.ggmanovo.antigravityzh.XposedEntry`，声明在：

```
META-INF/xposed/java_init.list
META-INF/xposed/module.prop
META-INF/xposed/scope.list
```

注入目标进程后，`ResourceLocalizer` 拦截 `android.content.res.Resources` 的以下方法：

- `getString(int)` / `getString(int, Object...)`
- `getText(int)` / `getText(int, CharSequence)`
- `getQuantityString(int, int)` / `getQuantityString(int, int, Object...)`
- `getQuantityText(int, int)`
- `getStringArray(int)`

每次读取先用资源 ID 解析出 `类型/资源名`，再查内置中文表。格式化和复数选择失败、未命中的字符串都会回退到原始实现，异常模式为 `protective`，不会因译文格式问题中断目标应用。

翻译表由 [tools/generate_translations.py](tools/generate_translations.py) 从 [translations/](translations) 生成到 `app/src/main/java/com/ggmanovo/antigravityzh/Zh*.java`。

## 构建

### 本地构建

需要 JDK 21、Android SDK Platform 37.0 与 Build-Tools 37.0.0。Gradle wrapper 为 9.6.0，AGP 为 9.3.1。

```bash
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"

# 可选：本地签名；不设置时生成未签名 release APK
export SIGNING_KEYSTORE_FILE=/path/to/release.jks
export SIGNING_KEYSTORE_PASSWORD='...'
export SIGNING_KEY_ALIAS='ggmanovo'
export SIGNING_KEY_PASSWORD='...'

./gradlew :app:assembleRelease
```

产物位于 `app/build/outputs/apk/release/`。

### GitHub Actions 云端构建

`.github/workflows/release.yml` 在以下情况自动运行：

- 推送到 `main`；
- 手动触发 `workflow_dispatch`。

每次运行自动完成：

1. 安装 JDK 21、Android 37 平台和 Build-Tools 37.0.0；
2. 从仓库 Secrets 解码签名密钥；
3. 生成版本号 `1.0.<GITHUB_RUN_NUMBER>`；
4. 构建并签名 `arm64-v8a` Release APK；
5. 校验 APK 签名、`META-INF/xposed/*` 元数据；
6. 创建 GitHub Release，标签为 `v1.0.<GITHUB_RUN_NUMBER>`；
7. 上传工作流 Artifact。

仓库需要配置以下 Secrets：

| Secret | 用途 |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | JKS 文件的 Base64 内容 |
| `ANDROID_KEYSTORE_PASSWORD` | keystore 密码 |
| `ANDROID_KEY_ALIAS` | 签名别名（`ggmanovo`） |
| `ANDROID_KEY_PASSWORD` | 密钥密码 |

签名密钥不进入仓库、不进入构建缓存，只在 workflow 运行期间写入 `$RUNNER_TEMP`。

## 翻译维护

```bash
python3 tools/generate_translations.py   # 从 JSON 生成 Java 表
python3 tools/check_translations.py      # 检查计数、printf 与 ICU 结构
```

- `translations/strings_zh.json`：`资源名 -> 简体中文`。
- `translations/plurals_zh.json`：`复数资源名 -> {one, other}`。
- `translations/arrays_zh.json`：字符串数组译文。

键名来自目标版本反编译后的 `res/values` 资源名，不依赖固定的 `0x7f......` 资源 ID；因此同一版本不同 split 组合下仍能按名称匹配。新增目标版本字符串时，先更新 JSON，再运行生成器并重新构建。

## 已知限制

- 只汉化通过 Android `Resources` 读取的字符串资源；Kotlin/Java 中硬编码的英文、服务端下发的文本、系统界面和第三方网页内容不在范围内。
- 未命中映射的字符串原样返回，因而新版本新增字符串不会导致崩溃，但在补充翻译前会保持原文。
- 模块界面与目标应用界面是两套独立 `Resources`；模块 UI 使用 Material 3，不依赖目标应用主题。
- 如果目标应用未来绕过 `Resources` 直接读取 APK 内资源表，需要更新 Hook 点。
- 发布包没有原生库，ABI 过滤仅用于明确标识 arm64 目标；理论上可在其他 ABI 上运行，但只提供 `arm64-v8a` 发布版。

## 目录结构

```
app/                           Android 模块应用
  src/main/java/.../           Xposed 入口、资源 Hook、Material 3 活动、生成的译文表
  src/main/resources/META-INF/xposed/   LSPosed/libxposed 元数据
  src/main/res/                Material 3 中文界面资源
translations/                  可维护的 JSON 译文源
tools/                         译文生成与检查脚本
.github/workflows/release.yml  云端构建与自动发布
```

## License

[MIT](LICENSE)
