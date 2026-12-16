# 诗笺小友 · 安装包生成与下载方法

## ✅ 安装包已构建完成（v0.2.2）

### v0.2.2 新特性
- 青墨中国风配色，界面焕新
- 全量诗库下载后按钮置灰防重复，状态持久化，启动时自动加载已下载全量库
- 悬浮窗升级为桌面宠物：待机呼吸/眨眼、轻点表情互动、长按朗读诗句
- 设置页内置「免费云端 AI 作诗配置教程」
- 文字识诗：简单描述（明月/思乡/送别等）直接命中真实古诗

### 历史版本特性
- v0.2.1：修复冷启动闪退（DB 迁移/日期兼容/诗库降级/崩溃可视化）
- v0.2.0：内置 4.1 万首精选诗词、可选下载全量 28 万首诗库、平水韵格律校验


工程已通过 GitHub Actions 成功编译，APK 已发布到 Release，可直接下载安装：

- **直接下载 APK**：https://github.com/moqngxuan/shijian/releases/download/v0.2.2/app-debug.apk
- **Release 页面**：https://github.com/moqngxuan/shijian/releases/tag/v0.2.2
- **下载页（本地打开 `download.html`）**：已预填仓库并加入一键下载按钮
- 文件大小约 20.4 MB，Android 8.0（API 26）及以上，Debug 签名可直接安装

安装后首次启动会申请通知权限；悬浮窗和屏幕时长权限需到应用「设置」页手动开启。若想接入 AI 作诗，还需在设置页填入云端模型的 Base URL、模型名和 API Key（不填则自动用「古诗检索 + 集句」）。

以下为构建方法的完整说明（供后续重新出包或自行修改后使用）。

---

## 方法一：GitHub Actions 自动构建（推荐）

工程里已内置 `.github/workflows/build-apk.yml`，推送到 GitHub 后会自动构建 APK，并支持发布成可直接下载的 Release。

### 1. 上传工程

在 GitHub 新建一个仓库（例如 `shijian`），把当前目录内容全部推送上去：

```bash
git init
git add .
git commit -m "初始提交：诗笺小友 Android MVP"
git branch -M main
git remote add origin https://github.com/你的用户名/shijian.git
git push -u origin main
```

> 如果还没有 `.git`，上面命令可用；如果已有，跳过 `git init`。

### 2. 自动构建

推送后进入仓库 **Actions** 页面，会看到 `Build Android APK` 工作流正在运行。构建完成后有两种取包方式：

- **Artifacts（临时）**：进入这次构建详情，下载 `shijian-debug-apk`。
- **Release（长期下载）**：打标签触发发布：

```bash
git tag v0.2.0
git push origin v0.2.0
```

标签推送后，工作流会把 `app-debug.apk` 自动发布到 `v0.2.0` 的 Release 页面，得到永久下载链接。

### 3. 用下载页取包

打开本目录的 `download.html`，输入 `你的用户名/shijian`，点「查找安装包」，即可列出最新 Release 里的 APK 并下载。

---

## 方法二：Android Studio 本地构建

1. 安装 **Android Studio**（Ladybug 或更新版本）和 **JDK 17**。
2. 打开本目录作为项目。
3. 首次打开会让 Gradle 同步，并自动补齐 `gradle-wrapper.jar`。
4. 菜单：`Build → Build Bundle(s) / APK(s) → Build APK(s)`。
5. 构建完成后，APK 位于：

```
app/build/outputs/apk/debug/app-debug.apk
```

把该文件传到手机安装即可（手机需允许「安装未知来源应用」）。

---

## 方法三：命令行本地构建

需要本机已安装 JDK 17 和 Android SDK，并配置 `ANDROID_HOME`。

```bash
# 首次生成 wrapper（若 Android Studio 已生成可跳过）
gradle wrapper --gradle-version 8.9 --distribution-type bin

# 构建 Debug APK
./gradlew assembleDebug
```

输出路径同样是：

```
app/build/outputs/apk/debug/app-debug.apk
```

Windows 下用 `gradlew.bat assembleDebug`。

---

## 安装包说明

- 当前产出的是 **Debug APK**：使用 Android 默认调试签名，可以直接安装测试。
- Debug APK **不能上架 Google Play / 国内应用商店**；正式上架需要配置正式签名、用户协议、隐私政策和审核材料。
- 应用首次启动会申请通知权限；悬浮窗与屏幕时长权限需要到应用内「设置」页手动开启。

---

## 如果构建失败

1. **缺少 SDK 35**：在 Android Studio 的 SDK Manager 安装 `Android 15 (API 35)` 和 `Build-Tools 35.0.0`。
2. **Gradle 同步失败**：确认使用 Gradle 8.9 + JDK 17，删除 `.gradle` 缓存后重试。
3. **KSP / Room 报错**：确认 `app/build.gradle.kts` 中 KSP 版本为 `2.0.21-1.0.25`，与 Kotlin 2.0.21 匹配。
4. **GitHub Actions 失败**：进入 Actions 构建日志查看具体步骤；最常见是 SDK 平台未安装或许可证未接受。
