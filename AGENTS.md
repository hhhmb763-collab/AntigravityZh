# 项目维护说明

## 目标

为 `com.google.android.apps.antigravity` 版本 `2026.12.18.1048586977` 提供 LSPosed 简体中文模块。只做运行时字符串替换，不修改、不重打包目标 APK。模块 App 自身使用 Google Material 3。

## 目录

- `app/`：Android 应用与 Xposed 入口。
  - `XposedEntry.java`：libxposed API 102 入口，在目标包 `onPackageReady` 注入。
  - `ResourceLocalizer.java`：Hook `android.content.res.Resources` 的字符串/复数/数组读取。
  - `ZhStrings.java` / `ZhPlurals.java` / `ZhArrays.java`：生成文件，勿手改。
  - `MainActivity.java` / `ModuleApp.java`：Material 3 状态页与动态取色。
  - `src/main/resources/META-INF/xposed/`：`java_init.list`、`module.prop`、`scope.list`。
- `translations/`：翻译源数据；`strings_zh.json` 含 1950 个字符串键，`plurals_zh.json` 含 20 组复数。
- `tools/generate_translations.py`：从 JSON 重新生成 Java 表。
- `tools/check_translations.py`：检查计数、printf/ICU 结构、生成文件存在性。
- `.github/workflows/release.yml`：push `main` 或手动触发，签名、校验、自动创建 Release，产物为 arm64-v8a APK。

## 构建约束

- JDK 21，Gradle 9.6.0 wrapper，AGP 9.3.1；`compileSdk/targetSdk 37`，`minSdk 34`，`buildToolsVersion 37.0.0`。
- 使用 LSPosed 现代 API：`compileOnly("io.github.libxposed:api:102.0.0")`；`module.prop` 为 `minApiVersion=102`、`targetApiVersion=102`。
- 模块包为 `com.ggmanovo.antigravityzh`；Xposed 入口类名必须与 `META-INF/xposed/java_init.list` 一致。
- Release 关闭 minify/shrink，避免混淆入口类或移除 `META-INF/xposed/*`。
- 签名只从环境变量读取：`SIGNING_KEYSTORE_FILE`、`SIGNING_KEYSTORE_PASSWORD`、`SIGNING_KEY_ALIAS`、`SIGNING_KEY_PASSWORD`。不要把 JKS 或密码提交到仓库。
- CI 使用同一套固定发布密钥：`ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD` 四个 Secrets。
- 发布 APK 命名：`AntigravityZh-v<versionName>-arm64-v8a.apk`；Release 标签：`v<versionName>`；版本自动为 `1.0.<GITHUB_RUN_NUMBER>`。

## 本地检查（不跑 Gradle，省资源）

```bash
python3 tools/check_translations.py
python3 tools/generate_translations.py
javac -source 17 -target 17 \
  -classpath "$ANDROID_HOME/platforms/android-37.0/android.jar:tmp/libs/libxposed/classes.jar" \
  -d tmp/javac-check \
  app/src/main/java/com/ggmanovo/antigravityzh/{XposedEntry,ResourceLocalizer,ZhStrings,ZhPlurals,ZhArrays}.java
```

本地不要求完整 Gradle 构建；正式 APK 由 GitHub Actions 构建。若本地确实需要出包，设置上面四个 `SIGNING_*` 环境变量后执行 `./gradlew :app:assembleRelease`，生成物位于 `app/build/outputs/apk/release/`。

## 译文约定

- 锁定术语：agent=智能体，subagent=子智能体，worker=工作智能体，swarm=智能体集群，orchestrator=编排器，conversation=对话，run=运行/运行记录，thread=新对话，artifact=产物，review=审阅，remote control=远程控制，cloud environment=云端环境，sandbox=沙盒，plugin=插件，skill=技能，secret=密钥，network secret=网络密钥，environment variable=环境变量，permission preset=权限预设，effort=推理强度，credential=凭据，computer=电脑，device=设备。
- 保留 `Antigravity`、`Google`、`GitHub`、`Google One AI Pro`、`Google One AI Ultra`、`API`、`MCP`、`HTML`、`PDF`、`HTTP`、`HTTPS`、`localhost`、`WebView`、`Git`、`HEAD`、`Basic`、`Bearer`、`Cookie` 等产品/技术名。
- 必须保留所有 printf 占位符、ICU MessageFormat 结构、`<a href=...>` 链接标签、换行符和 Unicode 双向控制符（`U+2068`/`U+2069`）。
- 不得把外层 Android 字符串转义双引号写入最终运行文本；JSON 中只保存实际展示文本。
- `app_name`、产品名和纯技术资源（矢量路径、字体名、motion easing）保持原值。

## 排障

- 模块列表不显示：检查 `java_init.list` 是否包含 FQCN、`module.prop` 是否 `targetApiVersion=102`、APK 中是否打包 `META-INF/xposed/*`（workflow 会 `unzip -l` 校验）。
- 不生效：确认 LSPosed 已启用模块、作用域勾选 target、已强行停止目标应用；模块安装/更新后必须重启目标进程。
- 崩溃：查看 LSPosed 日志中的 `AntigravityZh` 标签；异常模式为 `protective`，可在 `ResourceLocalizer` 中先只保留 `getString(int)` 定位。
- 新版本新增字符串：补充 `translations/strings_zh.json`，运行生成器；未命中的键自动回退原文。
