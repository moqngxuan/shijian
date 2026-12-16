# 诗笺小友 · Android 版

## v0.2.2 更新：界面焕新 + 桌面宠物 + 文字识诗

- **界面配色**：紫色主题换为雅致的「青墨 + 宣纸暖白 + 赭石」中国风配色，图标同步更新。
- **防重复下载**：全量诗库下载完成后按钮自动置灰并显示「已下载」，状态持久化，重启后仍锁定；只有清除应用数据导致文件丢失才会恢复可下载。已下载全量库会在启动时自动从本地加载。
- **桌面宠物**：悬浮窗升级为桌面宠物——待机时轻轻呼吸浮动、定时眨眼；轻点切换表情（平静/开心/困倦）并冒出俏皮话气泡，长按朗读今日诗笺，拖动可换位置。
- **免费 AI 教程**：设置页内置「免费云端 AI 作诗 · 配置教程」，分步讲解如何获取智谱 GLM-4-Flash 免费 Key 并填入，含隐私与费用说明，以及豆包/百炼备选方案。
- **文字识诗**：扩展意象词库，新增「正文关键词检索」通道——输入简单描述（如「明月」「思乡」「送别」「喝酒」）即可直接命中真实古诗，命中结果优先展示。

下载：https://github.com/moqngxuan/shijian/releases/tag/v0.2.2

---

## v0.2.1 更新：修复冷启动闪退

- **数据库容错**：Room 增加 `fallbackToDestructiveMigration()` 并在文件损坏时自动重建，解决覆盖安装旧版后启动即崩的问题。
- **日期兼容**：移除 `java.time.LocalDate` 改用 `SimpleDateFormat`，并开启 Core Library Desugaring，规避部分机型（尤其国产 ROM）上的兼容性闪退。
- **诗库加载容错**：修复「assets 中 `catalog.txt.gz` 被 AAPT 自动解压成 `catalog.txt` 导致诗库每次加载失败」的问题（自动嗅探 gzip/明文）；加载异常时降级到内置精简诗库，绝不让启动崩溃。
- **崩溃可视化**：内置全局异常捕获，若仍发生崩溃，下次打开会显示错误详情页面，方便截图反馈。

下载：https://github.com/moqngxuan/shijian/releases/tag/v0.2.1

---

## v0.2.0 更新：全量诗库 + 格律校验

- **内置诗库**：4.1 万首精选诗词（唐诗全量 + 名家宋词宋诗），gzip 仅 3.6MB，随 APK 分发，秒级加载。
- **全量诗库**：28 万首（全唐诗 5.5 万 + 全宋词 2 万 + 全宋诗 20 万+），设置页一键下载（25.6MB）并切换。源文件来自 [chinese-poetry](https://github.com/chinese-poetry/chinese-poetry)（MIT）。
- **格律校验**：内置平水韵字表（8363 字，源于 [pingshui_rhyme](https://github.com/rbnyng/pingshui_rhyme)），对云端生成的诗做平仄、押韵、字数检查；不合格自动带意见重写一次，再不合格回退集句，用户永远看到合格内容。
- **匹配升级**：内存标签倒排索引，从 4 万/28 万首里按意象、情感、题材快速召回候选。

下载：https://github.com/moqngxuan/shijian/releases/tag/v0.2.0

---


一个把「今日遭遇 + 屏幕使用时长 + 读书感悟」转成古诗词卡片的 Android 应用。采用**双轨策略**：

- **L1 原句**：从内置古诗库按意象/情感检索，带作者出处与匹配理由。
- **L2/L3 原创或集句**：配置云端大模型后生成原创绝句；未配置或失败时自动回退为古人集句。
- **桌面宠物小友**：前台服务 + `TYPE_APPLICATION_OVERLAY`，待机呼吸/眨眼动画，轻点切换表情并说俏皮话，长按朗读今日诗句，可拖动。

> 这是可编译的工程骨架与可运行的 MVP 流程，不是已上架成品。距离商用还需要：完整标注诗库、格律校验器、云端中转服务、隐私合规、国产 ROM 兼容测试。

> **拿安装包 / 下载：** 见 [`BUILD_AND_DOWNLOAD.md`](BUILD_AND_DOWNLOAD.md)。配套下载页为 `download.html`，自动构建配置为 `.github/workflows/build-apk.yml`。

---

## 1. 技术栈

- Kotlin 2.0.21 + Jetpack Compose + Material 3
- Room（今日记录、读书笔记、诗笺历史）
- OkHttp（OpenAI 兼容接口）
- `UsageStatsManager`（屏幕使用时长）
- `WindowManager.TYPE_APPLICATION_OVERLAY` + 前台服务（悬浮窗）

---

## 2. 编译

1. 用 Android Studio 打开本目录（建议 Ladybug 或更新版本）。
2. 安装 JDK 17。
3. 若提示缺少 `gradle-wrapper.jar`，用 Android Studio 打开会自动生成；或先安装 Gradle 后执行 `gradle wrapper`。
4. 等待 Gradle 同步，点击 Run 安装到 Android 8.0（API 26）及以上真机。
5. 首次启动会申请通知权限；悬浮窗和用量权限需到「设置」页手动开启。

命令行（可选）：

```bash
./gradlew assembleDebug
```

---

## 3. 使用流程

1. **今日**：填写今日遭遇、屏幕使用分钟数，点「保存今日」。
2. **笔记**：添加书名与读书感悟，可多条。
3. **诗笺**：点「生成诗笺」，得到两张卡片：
   - 古人「原句」卡
   - 「原创/集句」卡
4. **设置**：配置云端模型、偏爱的诗人、悬浮窗与权限。

---

## 4. 云端模型配置（免费额度参考，2026-12 口径，随时变化）

所有平台均兼容 OpenAI SDK，只改 Base URL 与模型名即可。

| 平台 | Base URL | 模型示例 | 免费情况 |
|---|---|---|---|
| 智谱 GLM | `https://open.bigmodel.cn/api/paas/v4/` | `glm-4-flash` / `glm-4.7-flash` | Flash 系列长期免费，并发较低 |
| 火山方舟豆包 | `https://ark.cn-beijing.volces.com/api/v3/` | 控制台开通的模型 ID | 每日刷新额度，需手动开通模型 |
| 阿里云百炼 | `https://dashscope.aliyuncs.com/compatible-mode/v1/` | `qwen-plus` 等 | 新用户额度，约 90 天，按模型发放 |
| DeepSeek | `https://api.deepseek.com/v1/` | `deepseek-chat` | 新用户赠送额度，约 30 天 |

**重要**：

- API Key 只保存在本机 `SharedPreferences`，**不要把它打包进 APK**。
- 生产环境应加一层自己的云函数中转，由中转保管 Key、做限流与多供应商切换。
- 免费层的额度、商用条款、并发限制会变，接入前以各家控制台为准。

---

## 5. 权限说明

| 能力 | 权限 | 用户路径 |
|---|---|---|
| 屏幕使用时长 | `PACKAGE_USAGE_STATS` | 设置 → 应用 → 特殊应用权限 → 使用情况访问 |
| 悬浮窗 | `SYSTEM_ALERT_WINDOW` | 设置 → 应用 → 显示在其他应用上层 |
| 前景服务通知 | `POST_NOTIFICATIONS` | 首次启动弹窗申请（Android 13+） |
| 联网 | `INTERNET` | 安装时授予 |

国产 ROM（小米/OPPO/vivo/华为）常还有独立的「悬浮窗管理」开关，必须同时打开，否则悬浮窗可能不显示。

---

## 6. 目录结构

```
app/src/main/java/com/example/shijian/
├── MainActivity.kt
├── ShijianApp.kt
├── data/          # Room 实体、DAO、诗词样例库、设置、云端服务、仓库
├── domain/        # 情景抽取、古诗匹配、双轨生成器
├── service/       # 悬浮窗 Service、UsageStats 工具
└── ui/            # Compose 页面、主题、Q版小人组件
```

核心链路：

```
今日输入/笔记/屏幕时长
  → SceneExtractor（现代情景 → 古典意象/情感）
  → PoemMatcher（标签召回 + 打分）
  → PoemGenerator
       ├─ 原句卡：检索结果
       └─ 原创/集句卡：云端 AI 生成，失败回退集句
  → 历史入库 + 悬浮窗刷新
```

---

## 7. MVP 边界与后续

已实现：

- 情景标签抽取与古诗检索打分
- 双卡输出与失败回退
- 读书笔记、诗笺历史
- Q 版小人悬浮窗（可拖动、点击看诗）
- 屏幕使用时长读取

尚未实现（建议后续迭代）：

1. 全量诗库（当前仅 25 首样例）与意象标注导入。
2. 真正的格律校验器（平仄、韵部、对仗）与重排。
3. 云端中转服务与多供应商自动降级。
4. 每日定时生成、桌面小组件、Live Activity（iOS 版本）。
5. 隐私脱敏、用户协议、应用商店审核材料。
