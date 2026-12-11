# 待办清单（TODO）

> **这份文件回答「现在该动手做什么」；「需求是什么、怎么算做完」看 [docs/功能清单.md](docs/功能清单.md)。**
>
> - 每条都带功能 ID 回链，ID 的唯一权威在功能清单里；这里只做**执行视图**（按里程碑拆到可动手的粒度）。
> - 顺序即建议开工顺序；同一节内的条目按依赖排列，不建议跳着做。
> - 维护规则见文末 —— **完成一项必须两处同时改**，否则视为未完成（RULES.md §11）。

图例：`- [ ]` 待办 / `- [x]` 已完成（末尾标版本）/ `⏸` 暂缓（标原因）

当前进度：**85 / 89 条功能，4 / 4 项决策** ｜ 当前版本以 `AppVersion.CURRENT_VERSION` 为准（不硬编码，见 RULES §10.2）｜ **M3 已完成**，当前在 **M4 打磨**（§5.1 六条全部完成，LIVE-24 回看已补，LIVE-27/28、PLAY-11、SET-10、SET-14 按聚合订阅仓库与用户反馈补齐，剩 LIVE-21 / VOD-09 / PLAY-06 / SYS-06 与验收）

---

## 0. M0 开工前决策（已拍板 2026-10-21）

| 编号 | 决策项 | 结论 | 影响面 |
|---|---|---|---|
| D-01 | 最低支持的 Android 版本 | **21（Android 5.0）**，同时做 21~23 兼容分支（21 天然覆盖 24） | 全部模块 |
| D-02 | 是否内置软解内核（VLC / IJK，约 +20 MB） | **内置 VLC(libvlc)**，LGPL 动态链接；IJK 只留接口 | PLAY-01/02、发版 |
| D-03 | 影视源配置格式是否与手机端共用一份 | **共用一份**，电视端独有字段作可选扩展 | VOD-01、源导入导出 |
| D-04 | 开源许可证 | **Apache-2.0**（已落 `LICENSE` + README 徽章） | 依赖选型、README |

- [x] **D-01** `minSdk = 21`，已写进 README「技术栈」、RULES §4 与架构文档 §9
- [x] **D-02** 内置 VLC 软解，已写进 RULES §4、README「技术栈」与架构文档 §9
- [x] **D-03** 影视源格式与手机端共用，已写进架构文档 §4
- [x] **D-04** 许可证 Apache-2.0，已落地 `LICENSE` 文件与 README 徽章

---

## 1. M0 工程骨架 → `v0.1.1.0` ✅ 已完成

> 目标：**能装、能启动、遥控器能走通「播放页（占位）→ 主页 → 切模式」这条树**。
> 不接任何真实内容，播放页放占位画面即可，但**启动路由必须已经按 RULES §6.6 搭好**（先落播放页，不是主页）。

- [x] **SYS-01** 多模块骨架 ｜ P0（v0.1.1.0）
  - [x] `settings.gradle.kts` 注册 `:app` + `core:{model,version,database,network,player,designsystem}` + `feature:{iptv,vod,search,settings}`（共 11 个模块）
  - [x] `gradle/libs.versions.toml` 统一版本（Kotlin / Compose BOM / tv-material / Media3 / Room / OkHttp / Coil / WorkManager）
  - [x] 各模块 `build.gradle.kts` 与依赖方向约束（feature → core，禁止反向）
  - [x] `./gradlew :app:assembleDebug` 通过
- [x] **SYS-01** TV 清单与入口 ｜ P0（v0.1.1.0）
  - [x] `AndroidManifest`：`LEANBACK_LAUNCHER` + `android.software.leanback` + `touchscreen required=false`
  - [x] 横屏锁定、`android:banner` 资源
  - [x] 单 Activity + Compose NavHost
  - [x] **启动路由骨架**：`AppStartDestination` —— 合规提示未同意 → 提示页；否则 → 直播播放页（占位）；无源 → 添加源引导。**禁止**默认落主页（RULES §6.6）
- [x] **SYS-08** 品牌资源 ｜ P1（v0.1.1.0）
  - [x] 应用名（磊毛TV）、图标（含 TV banner 320×180）、启动图
  - [x] 主题色与 `TvTheme`（深色优先，电视环境默认暗色）
  - [x] 桌面入口：`LEANBACK_LAUNCHER` + `LAUNCHER` 并存（v0.5.0.1）—— 只声明前者时，
        小米 / 海信 / TCL / 当贝这类国产桌面不为应用建图标位，装完点不进去（RULES §1「桌面入口」）
- [x] **SYS-09** 首次启动合规提示 ｜ P0（v0.1.1.0）
  - [x] 首启弹窗：本项目不提供任何源、请使用你有权访问的源（RULES §2.4）
  - [x] 同意后**立即重走落点判定、直达播放页**（不回主页）；设置页可再次查看
- [x] **SYS-02** TV 焦点组件库 ｜ P0（v0.1.1.0）
  - [x] `FocusableCard`（焦点描边 ≥3dp + 1.05 缩放，可配）
  - [x] `FocusRing`（统一焦点视觉，禁止各页自绘）
  - [x] `SafeAreaContainer`（四边 ≥5% 安全区）
  - [x] `TvTypography`（1080p 基准 + 全局字号缩放系数）
- [x] **HOME-01** 主页骨架 ｜ P0（v0.1.1.0）
  - [x] 左侧竖向导航（直播/电影/电视剧/动漫/综艺/体育/搜索/设置）
  - [x] 右侧内容区占位 + 焦点在导航与内容区之间左右移动
  - [x] 每个页面显式初始焦点（RULES §6.2）
- [x] **HOME-02** 模式开关 ｜ P0（v0.1.1.0）
  - [x] 导航栏顶部「直播 / 影视」开关项，OK 切换
  - [x] `ModeRepository` + `StateFlow<AppMode>`；内容区按模式渲染不同 feature 占位
  - [x] 切模式后焦点回到开关本身（不是内容区第一项）
- [x] **HOME-11** 播放页为根页的返回栈 ｜ P1（v0.1.1.0）
  - [x] 播放页 → 返回 → 主页；主页 → 返回 → 退出确认；子页返回回主页
  - [x] 播放页控制条可见时，返回先收起控制条（PLAY-04 已实现，`playerBackAction` 单测钉住）
  - [x] 主页导航项「直播」回到播放页时**不重建播放器**（继续播当前频道）
- [x] **HOME-03** 模式记忆 ｜ P0（v0.1.1.0）
  - [x] DataStore 持久化「上次模式 + 上次导航项」，重启恢复
- [x] **HOME-07** 空态 ｜ P1（v0.1.1.0）
  - [x] 无源时的空态页 + 「去添加订阅源」可点入口（先跳占位页）
  - [x] 骨架屏组件（首屏未就绪时不白屏）
- [x] **SYS-03** 版本与更新日志骨架 ｜ P1（v0.1.1.0）
  - [x] `AppVersion`（`CURRENT_VERSION` + `CHANGELOG`），版本号按 RULES §10.2 四段式
  - [x] 应用内更新日志页，支持 `**加粗**` 渲染
- [x] **SYS-10** 版本号单一来源 ｜ P1（v0.1.1.0）
  - [x] `versionName` = `AppVersion.CURRENT_VERSION`，单测钉住两者逐字符相等
  - [x] `CHANGELOG.md` 与 `AppVersion.CHANGELOG` 条目一致性检查（写一条测试或 CI 脚本）
  - [x] README / 文档里不出现硬编码版本号
- [x] **SYS-05** CI ｜ P1（v0.1.1.0）
  - [x] GitHub Actions：`assembleDebug` + `testDebugUnitTest` + `ktlintCheck`
  - [x] PR 必须绿才可合并
- [x] **M0 验收**：TV 模拟器（1080p）冷启动**落在播放页占位**（不是主页）→ 返回主页 → 左右切模式 → 返回退出确认；截图存档（v0.1.1.0）

---

## 2. M1 直播主链路 → `v0.2.0.0`

> 目标：**加一个 M3U 源 → 打开 App 就直接播上次那个台 → 能换台 → 有节目单**。

### 2.1 数据与解析

- [x] **LIVE-01** M3U/M3U8 解析 ｜ P0
  - [x] `#EXTINF` 的 `tvg-id/tvg-name/tvg-logo/group-title`；无分组归「未分组」
  - [x] 单测：正常 / 缺字段 / 超长行 / BOM / 空行
- [x] **LIVE-02** TXT 源解析 ｜ P0
  - [x] `名称,地址` + `#genre#` 分组 + 注释行
  - [x] 单测：畸形行、中英文逗号、行尾空格
- [x] **LIVE-05** 多源并存 ｜ P0
  - [x] Room 表 `source` / `channel` / `channel_line`，`(sourceId, name)` 唯一
  - [x] 源启用/停用、单源刷新、多源频道合并展示
- [x] **LIVE-13** 同名频道合并 + 线路 ｜ P1
  - [x] 合并规则（名称归一 + tvg-id 优先）与单测
  - [x] 播放失败自动切下一条线路；手动切线路入口（←→）
- [x] **LIVE-06** 自定义请求头 ｜ P0
  - [x] 每源 `userAgent` / `referer` / Basic 认证字段；注入到播放（`setDefaultRequestProperties`）与解析请求
  - [x] 添加源对话框可填 `User-Agent`
  - [x] 对话框补 `Referer` 与 Basic 账号密码（高级折叠区，默认收起）

### 2.2 源管理入口

- [x] **LIVE-03** 远程 URL 添加 ｜ P0
  - [x] 添加 → 拉取 → 解析 → 入库；失败给具体原因（超时/404/解析失败）
- [x] **LIVE-04** 本地文件导入 ｜ P0
  - [x] SAF 选择 m3u/txt（TV 上方向键可完成选择）
- [x] **SET-03** 源管理页 ｜ P0
  - [x] 增删、启停、单源刷新、按源汇总结果
  - [x] 源排序（上移/下移）
  - [x] 导入导出 JSON

### 2.3 频道列表与换台

- [x] **HOME-09** 冷启动直达直播播放 ｜ P0
  - [x] 落点优先级：`history` 最近一条直播 → 收藏第一个 → 频道列表第一个（RULES §6.6）
  - [x] 上次频道已被删（源移除/改名）时**静默降级**到下一优先级，不弹错
  - [x] 启动关键路径只读一条记录，禁止全量加载 / 源刷新 / EPG 拉取
- [x] **HOME-10** 启动降级链 ｜ P0
  - [x] 首启：合规提示（只一次）→ 同意后立即重走落点判定，不回主页
  - [x] 无源：添加源引导页；引导页返回 = 退出确认
  - [x] 有源但解析中：播放页骨架 + 顶部「正在载入频道」，10s 超时给「重试 / 去源管理」
- [x] **LIVE-10** 分组频道列表 ｜ P0
  - [x] 左侧分组 / 右侧频道；`LazyColumn` 带 key
  - [ ] 5000 条滚动 jank < 5%（Macrobenchmark 或手工抽帧）——待真机实测
- [x] **LIVE-11** 数字键换台 ｜ P0
  - [x] 数字输入 2s 超时自动跳转；不存在的号给提示
- [x] **LIVE-12** 上下键换台 ｜ P0
  - [x] 播放页 ↑↓ 立即换台，**不弹控制条**
  - [x] 到头翻页（列表首尾循环），只有一个台时不动作
- [x] **LIVE-16** 列表内即时过滤 ｜ P1
  - [x] 按名称过滤（与跨库搜索 SEARCH 段是两件事）
- [x] **LIVE-17** 台标 ｜ P1
  - [x] Coil 加载 + 本地缓存 + 失败占位图
- [x] **LIVE-14** 收藏频道 ｜ P1
- [x] **LIVE-15** 最近观看 ｜ P1
  - [x] `history` 表记录最近观看，冷启动落点用它
  - [x] 「最近观看」列表入口（抽屉里的独立分组）

### 2.4 播放器

- [x] **PLAY-01** Media3 封装 ｜ P0
  - [x] `PlayerController` 接口 + `Media3PlayerController`；HLS/TS/MP4 可播
- [x] **PLAY-02** 硬解优先与降级 ｜ P0（v0.2.9.10 完成）
  - [x] 硬解默认；失败 → 换线路
  - [x] 软解兜底（libVLC 3.6.4，`FallbackPlayerController` 编排：Media3 失败 → VLC 兜底一次；ABI 拆包三产物）
- [x] **PLAY-03** 缓冲策略 ｜ P0
  - [x] 直播低延迟优先（可配档位）
  - [x] 点播独立一组缓冲（起播 3s / 最小 30s / 上限 180s / 卡后 5s），不再被直播的
        30s 上限拖累；`Media3PlayerController` 按播放类型重建内核（v0.5.6.0）
  - [x] 点播起播预算独立：首字节 8s / 单线路 25s（原来沿用直播的 4s+9s，正常下载
        也会在第 9 秒被踢到 VLC 重头加载，「一直缓冲」有一半是这么来的）（v0.5.6.0）
- [x] **PLAY-04** 控制条 ｜ P0
  - [x] 大字号、焦点可达、5s 无操作自动隐藏；控制条可见时返回键先收起
  - [x] 「按 OK 弹出后方向键不动」：初始焦点改为 `requestFocusWhenReady()` 重试到真正拿到
        （原来只等一帧 + `runCatching` 吞异常，低配机上必然落空）；任何按键都会重置
        5 秒自动隐藏计时，操作中不再被收起（v0.5.6.0）
  - [x] 续命的第二处：根节点的 preview 在焦点进了按钮之后收不到按键（KeyInput 挂在
        `focusable()` 内侧），必须在控制条 / 点播按钮行这两个「按钮的直系祖先」上再挂一次
        （v0.5.6.0，设备实测连按 3 次右键 6 秒仍不收起）
- [x] **PLAY-08** 错误恢复 ｜ P0
  - [x] 断流自动重连 N 次；仍失败给「换线路 / 返回」两个明确出口
  - [x] `ERROR_CODE_BEHIND_LIVE_WINDOW` 单独处置：直播窗口滑走不是坏线路，回到直播边缘
        重来（每条线路最多 3 次）。实测同一路频道 4 分钟踩了 13 次全部自愈（v0.5.6.0）
  - [x] 断流（`STATE_ENDED`）重连时续播点必须归零：停在片尾会被当成续播点，
        新流一秒内又播完，表现为画面一闪一闪最后黑住（v0.5.3.0）
  - [x] 纯死线路快速认输：连续 12 条「连响应头都没回」即给失败出口（兜底内核 3 条），
        不再逐条等满时间预算（v0.5.3.0 为 5 条；v0.5.6.4 提到 12 条并把单条预算砍到 2.5s）
- [x] **PLAY-09** 启动秒开 ｜ P0
  - [x] 先出画面，再异步补频道名 / 台标 / EPG
  - [x] 起播不等全量频道列表：`PlayerRoute` 先用已知 id / 最近观看起播，列表随后补上（v0.5.3.0）
  - [x] 实测冷启动到首帧 **477ms**（模拟器 x86 软解 + 本地源，v0.5.3.0）；
        单线路预算 9s、首响应 4s，超出即判死换线

### 2.5 节目单与设置

- [x] **LIVE-20** XMLTV 解析 ｜ P1
  - [x] `start/stop/channel/title/desc`；时区与跨天边界单测
  - [x] 同类合并（`normalizeEpgName` 去中间分隔符）：`CCTV-1 高清` 与 `CCTV1` 归并
  - [x] 源管理页「导入节目单」（SAF 选文件）→ 解析 → 合并 → 落库（Room v3）
  - [x] Android SAX 特性差异：`disallow-doctype-decl` 不支持时不能整次失败
- [x] **LIVE-21** 当前 / 下一节目 ｜ P1
  - [x] 播放页顶部展示「正在播 … 结束 · 下一档 …」，每分钟对表、换台立刻重算
  - [x] 频道列表里显示「此刻在播什么」（0.5.0.10）：一条带 `IN (...)` 的批量查询 +
    内存按归一化名归堆，取开始最晚的那条；分批 400 个名字绕开 SQLite 绑定参数上限；
    没节目单 / 没覆盖这个台时不画（`EpgRepository.nowPlaying` + `latestPerChannel`）
  - [ ] 节目单网格里的展示（归 LIVE-22）
- [x] **LIVE-07** 定时刷新 ｜ P1
  - [x] WorkManager 周期刷新所有启用的直播源（复用 refreshAll）
  - [x] 周期可配（关闭/6h/12h/24h，默认 24h），设置页「自动刷新」入口
  - [x] 启动时后台异步刷一次，不阻塞冷启动落点（§6.6）
- [x] **SET-01** 播放设置 ｜ P0
  - [x] 缓冲档位（低延迟/均衡/抗卡顿，注入播放内核，改后下次启动生效）
  - [x] 快进步长（10s/30s/60s，供点播用）
  - [x] 默认内核：M1 仅 Media3，页面作说明占位（VLC 属 D-02、未引入）
- [x] **SET-06** 关于页 ｜ P0
  - [x] 版本号、更新日志、开源许可、**免责声明**（开源许可新增详情页，Apache-2.0 + VLC LGPL 摘要）
- [x] **M1 验收（自动化部分）**：四条启动路径（上次频道 / 收藏兜底 / 列表兜底 / 无源引导）逐条验 + §9.1 单测全绿 + ktlintCheck + assembleDebug 通过
  - [x] 四条启动路径有单测钉住（`StartDestinationTest` 7 条 + `StartupResolverTest` 4 条）
  - [x] §9.1 要求的解析器/搜索白名单/频道合并/时间轴/播放器契约/版本号单测全齐（24 个测试文件）
  - [ ] §9.2 手工验收：弱网/断网/源失效/遥控器全流程 + 真机/模拟器 1080p —— **待真机实测**
  - [ ] 冷启动 ≤2s、5000 条滚动 jank<5% —— 性能红线待真机（RULES §7）

---

## 3. M2 影视主链路 → `v0.3.0.0`

> 目标：**影视源能出内容 → 详情能选集 → 能播 → 记得住进度**。可先从手机端项目搬适配器。

- [x] **VOD-01** 源适配器 ｜ P0（v0.2.1.0）
  - [x] `VodSourceAdapter` 接口 + 苹果CMS v10 采集接口实现（用户确认的格式：`ac=list` / `ac=detail&t|ids|wd`）
  - [x] 分类 / 列表 / 详情 / 搜索四个能力打通
  - [x] 零依赖 JSON 解析器（嵌套响应，带错误定位与深度限制）
  - [x] 真实源联调（v0.3.0.0：用 `leimaotv-sources` 聚合仓库的 MoonTV 影视源在模拟器实测——
        导入 → 解码 28 个站点 → 目录刷新落库 430 部 → 列表 / 详情 / 选集 / 播放全通）
- [x] **VOD-02** 类型体系 ｜ P0（v0.2.1.0）
  - [x] `ContentType` 十类（电影/电视剧/动漫/综艺/戏曲/体育/短剧/纪录片/资讯/预告片）
  - [x] **与 SEARCH-02 白名单同源**，`contentTypeOfSourceName` 是唯一映射表
  - [x] `media` 表落 `type` 字段（随 VOD-03 建表时一并做）
- [x] **VOD-03** 首页分区与筛选 ｜ P0（v0.2.2.0）
  - [x] 按类型分栏、最近更新、每源一行；年份/地区筛选（筛选项从已有数据反查）
  - [x] 影视详情页跳转（`onSelectMedia` 已接到 `vod_detail` 路由）
- [x] **VOD-04** 详情页 ｜ P0（v0.2.3.0）
  - [x] 简介（三行收起 / 按 OK 展开）、演职员（有则显示）
  - [x] 线路切换 + 选集网格 + 正序/倒序
  - [x] 选集点击起播（`vod_play` 路由；VOD-05 已接上，详情页那行「播放随下个版本开放」提示已删）
- [x] **VOD-05** 选集与自动连播 ｜ P0（v0.2.4.0）
  - [x] 影视播放页：进度条 seek、暂停/继续、上一集/下一集、选集面板
  - [x] 播完自动连播（同线路下一集 → 下一条线路第一集，不按集号跨线硬对齐）
  - [x] 内核加 `Ended` 状态与点播能力（pause/resume/seek/position/duration）
  - [ ] 跳过片头（P2，未做）
- [x] **VOD-06** 进度记忆与继续观看 ｜ P0（v0.2.5.0）
  - [x] 精确到秒：`vod_progress` 表（6→7，纯加法），`(sourceId, sourceKey)` 一部片一条
  - [x] 播放中每 10 秒落一次 + 离开播放页补一次；短于 15 秒不记，看到 95% 算看完并清除
  - [x] 主页「继续观看」入口（HOME-04 依赖此项）
  - [x] 首页 Hero 区的「继续观看」（HOME-04 已接上，v0.2.6.0）
- [x] **VOD-10** 多线路切换 ｜ P1（v0.2.7.0）
  - [x] 详情页线路列表（VOD-04 已有）
  - [x] 播放页「线路」面板：按集号对齐、保留当前位置；只有一条线路时不显示按钮
  - [x] 播放失败页给「换线路」出口
  - [x] 自动换址**已在核心里**：`episodeUrls` 把同一集的所有线路地址组成降级链，
        逐条重试后才进 Failed —— UI 层不重复实现，只负责「看得见、换得动」
  - [x] 顺手修：换线起播后缓冲阶段退出会把进度写成 0（继续观看从头开始）
- [x] **PLAY-07** 音轨 / 字幕轨选择 ｜ P1（v0.2.9.0）
  - [x] 内核侧：`PlayerController.tracks`（`PlaybackTrack{id, kind, label, selected}`）+
        `selectTrack` / `disableTracks`；Media3 侧走 `TrackSelectionOverride`，
        关字幕走「禁用整类」，两条路径分开（关字幕没有目标轨道，不该造假轨道）
  - [x] 影视播放页：控制条「音轨」「字幕」两个面板，字幕面板多一项「关闭字幕」，顶部副标题显示当前字幕状态
  - [x] 直播播放页：右下浮层（不遮画面），多语解说的体育赛事可切音轨
  - [x] 只有一条音轨 / 没有字幕轨时**不显示**按钮，而不是变灰
  - [ ] 记忆「这部片上次选的音轨/字幕」：需要一张偏好表，等有真实源反馈再说
- [x] **VOD-07** 收藏与观看历史 ｜ P1（v0.2.8.0）
  - [x] 收藏：`vod_favorite` 表（`(sourceId, sourceKey)` 主键 + 标题/海报/类型快照，
        **不建 media 外键**）；详情页与播放页各一个「收藏 / 已收藏」按钮
  - [x] 首页「我的收藏」一行，点进去是详情页
  - [x] 观看历史：**不新建表**，给 `vod_progress` 加 `finished` 列 ——
        `finished = 0` 是「继续观看」、`= 1` 是「看过的」，两个列表互补、不会重复
  - [x] 「看完」从删行改成置标记：删掉之后「我看过这部片」这件事在应用里就消失了
  - [x] 删影视源连带清掉它的收藏（与清 media / 进度同一处）
  - [ ] 收藏排序 / 分组（按类型分栏）：收藏少的时候不需要，多了再说
- [x] **VOD-08** 标签搜索 ｜ P1（v0.2.9.1）
  - [x] 解析 `vod_class` → `VodSummary.tags`（半角/全角逗号、顿号、斜杠、竖线、分号都认；
        去重、丢弃 >12 字的整句、每片最多 8 条）
  - [x] `media.tags` 列（DB 8→9 纯加法），`filtered()` 用 `(',' || tags || ',') LIKE '%,tag,%'`
        精确匹配；标签池聚合在仓库层做（SQLite 没有 split），按出现频次排、截 15 个
  - [x] 首页「标签」两行宫格 chip：首项「不限」，与年份/地区可叠加；标签池只跟栏目走
  - [ ] 跨库标签搜索（搜索板块按标签搜）：归 M3 SEARCH-02 一起做，
        白名单过滤要在仓库出口做，不能只在界面上藏
- [ ] **VOD-09** AI 字幕（离线）｜ P1
  - [ ] 取音 → 端侧识别 → 切条 → 挂 SRT（移植手机端 v1.8.7.4 实现）
  - [ ] HLS 线路走「最低码率变体下载后解码」
  - [ ] 模型按需下载与「更换模型」入口（复用同一套模型管理）
- [x] **HOME-04** Hero 区 ｜ P1（v0.2.6.0）
  - [x] 继续观看 → 正在直播 → 今日推荐，停留 3s 轮播；有焦点时暂停，整块单焦点目标
  - [x] 「正在直播」优先取最近看过的台，其次收藏的台；有节目单则带上当前节目名
  - [x] 直播分区用同一份数据的窄条（纵向空间要留给频道列表，不做 168dp 大图）
  - [ ] Hero 预播视频画面（P2，会把带宽和首帧抢走，暂不做）
- [x] **HOME-05** 影视分区 ｜ P1（v0.2.2.0，随 VOD-03 落地：类型分栏 + 最近更新 + 每源一行）
- [x] **HOME-06** 直播分区 ｜ P1（v0.2.0.0）
  - [x] 收藏频道、最近观看横向直达；分组快捷入口点中后完整列表切到该分组
- [x] **HOME-08** 全局菜单（菜单键）｜ P1（v0.1.9.0）
  - [x] 菜单键在任意页面呼出覆盖菜单（搜索 / 源管理 / 设置 / 退出）
  - [x] Activity 层拦截菜单键，全应用统一语义；播放页菜单键「收藏」迁移到控制条按钮
- [x] **M2 验收**（v0.3.0.1，模拟器 1080p 通过；报告见 `docs/M2验收报告.md`）
  - [x] 启动路径四条：有上次频道直达播放并出画 / 上次频道被删落收藏 / 收藏为空落首个频道 /
        删掉全部源落添加源引导页（正式包零内置源实测）
  - [x] 主流程：冷启动 → 播放页 → 返回主页 → 切模式 → 进直播 → 换台 20 次 → 进影视 → 搜索 → 播放 → 逐级退出
  - [x] 换模式不中断播放：切换期间无任何播放器重建日志，Hero 仍显示「正在直播」，回直播即出画
  - [x] 弱网（限速 UMTS）+ 断网：断网时试完全部线路后给失败面板；弱网卡住会自动换线，恢复带宽继续播
  - [x] 直播源失效：失败面板写明「已尝试 N 条线路」，给重试 / 换线路 / 下一个台 / 去源管理
  - [x] 遥控器全流程：全部操作走方向键 / OK / BACK，无触摸
  - [ ] 真机盒子实测（手头没有设备，等有机器再补）

---

## 4. M3 统一搜索 → `v0.4.0.0`

> 目标：直播板块按搜索键，**同时搜到频道和影视**，且结果类型严格受白名单约束。

- [x] **SEARCH-02** 类型白名单（**本项目的核心规则**）｜ P0（v0.2.9.2）
  - [x] `core:model` 定义 `SearchScope` 与 `IPTV_ALLOWED_TYPES`（六类，唯一来源）
  - [x] `SearchRepository` 出口按 scope 过滤（UI 不做唯一防线）——**每一帧**出厂前都过一遍，
        不是只在最终结果上过滤：渐进式下发时中间帧同样能被 UI 直接渲染
  - [x] **全类型单测**：输入含短剧/纪录片/资讯/预告片，断言 IPTV 输出**恰好等于**六类
  - [x] VOD scope 不受限的对照测试
- [x] **SEARCH-01** 跨库检索 ｜ P0（v0.2.9.2）
  - [x] `ChannelSearchSource`（本地 Room，同步）+ `VodSearchSource`（远端并发）——
        落成 `core:data/SearchRepository`：频道走 SQL（去空格后 LIKE、只搜启用的源），
        影视先读 `media` 快照，再对启用的影视源并发回源
  - [x] 结果模型 `SearchHit`（`ch:<id>` / `vod:<源>:<源内 id>`，与收藏/进度同口径）
  - [ ] 搜索界面（SEARCH-03 起）
- [x] **SEARCH-03** 结果分区 ｜ P0（v0.2.9.3）
  - [x] 「直播频道 / 影视」两区：一张纵向网格、段头占满一行并带条数
  - [x] 焦点：**初始给输入框**（结果逐帧补入，抢焦点会打断输入），按 ↓ 进结果区、第一条在最前
- [x] **SEARCH-04** VOD 板块搜索 ｜ P0（v0.2.9.2 数据侧 / v0.2.9.3 界面）
  - [x] 全类型返回，不受白名单限制；且**不查频道表**（影视板块搜出频道是噪音）
  - [x] 板块内入口：影视模式下「搜索」导航项与菜单键搜索用的是同一块内容，scope 跟着模式走
- [x] **SEARCH-06** TV 输入 ｜ P0（v0.4.0.0）
  - [x] **拼音能力补齐**（2026-10-26，未发版）
    - [x] 拼音表改为**多音字全留**（每字最多 4 个读音）：`重` → `zhong,chong`，
          「重庆」打 `chongqing` 也能命中（原来只留首选读音，这条必失败）
    - [x] 匹配算法从「拼成两个字符串再 contains」改成**逐字 DP**：每个字可选某个读音或首字母，
          于是**混拼**（`hunws` / `hnweishi`）也能命中；标点/空格按零宽处理，`CCTV-1` 打 `cctv1` 不断开
    - [x] 参考了 ibaoger/PinyinIME（多音字必须全留）、FRIEDparrot/zh_pinyin_decoder（解码式匹配）、
          iDvel/rime-ice（词组消歧思路）。**rime-ice 的数据没引入**：它 GPL-3.0，本项目 Apache-2.0（RULES §4）
    - [x] 单测 +4 条（多音字 / 混拼 / 标点零宽 / 任意起点）；1000 频道 × 2.6 万字词典搜索仍是 **2ms**
  - [x] 键盘统一：`TvKeypad` 从 feature:search 下沉到 `core:designsystem`，
  - [x] **输入法候选**（2026-10-26）：候选行原来只给「哪个台名像你打的拼音」，
        用户真正要的是「我在打哪个字」。新增 `PinyinIme` + `assets/pinyin_ime.txt`
        （1.5 万拼音 / 267KB）：打 `wo` 出「我/握/窝…」，打 `nihao` 出「你好」，选词即填入并搜索。
        数据由 `scripts/gen-pinyin-ime.py` 合成两份 MIT 数据：phrase-pinyin-data（词组→拼音，
        多音字正确）+ jieba dict（词频，决定「我」排在「窝」前）；单字候选来自 `pinyin_table.txt` 反向索引。
  - [x] 候选行**固定高度**并挪到键盘上方：短屏上原来在键盘下面被挤出可视区，
        而且候选来了又走会让整块键盘上下跳（实测打 `bh` 有候选、再打一个字没候选，后面全按错）
  - [x] 搜索框在自绘键盘展开时设 `readOnly`：可编辑的 BasicTextField 一获得焦点，
  - [x] **连续输入**（2026-10-26）：中文输入法是分段的 —— 选了「我」再打 `ai`，输入框是 `我ai`，
        要出候选的是 `ai` 这一段。新增 `trailingPinyinSegment()`：候选按末尾拼音段出，
        选词也只替换这一段（`我ai` 选「爱」→ `我爱`）。原来拿整串去查拼音，打第二个字永远没提示
  - [x] 单字候选只用**首选读音**：`乃` 在数据里还有 ǎi，全挂上去会让打 `ai` 跳出「乃」这种噪声；
        多音字消歧交给词组（`银行` = yinhang），那才是它真正起作用的地方
        系统输入法就会自己弹出来盖住右半屏（实测）
        搜索页与「添加源 / 节目单地址 / 导入备份」三个弹层共用一套 26 键 + 符号页
  - [x] 输入框 + 系统输入法可用（v0.2.9.3）：遥控器获得焦点即弹输入法（自绘键盘展开时不弹，避免两层键盘打架）
  - [x] **自绘 26 键 + 数字键盘**（v0.4.0.0）：数字行 + QWERTY 三行 + 删除 / 清空；
        按键直接作用在查询串上，遥控器方向键走位即手指走位
  - [x] **拼音词典**（v0.4.0.0）：`scripts/gen-pinyin.py` 从 mozillazg/pinyin-data 生成
        `assets/pinyin_table.txt`（2.6 万字，211KB），运行期解析成四张数组（约 400KB）
  - [x] **全拼 + 简写两套口径**：`hunan` 与 `hnws` 都能搜到「湖南卫视」；英文数字原样参与比对
  - [x] **中文候选词**：打字母时把命中的中文名横排提示（「试试 湖南卫视 …」），
        按 OK 换成中文词再搜 —— 否则九宫格/26 键都是「盲打」
- [x] **SEARCH-09** 并发与超时 ｜ P0（v0.2.9.2）
  - [x] 多源并发（信号量限 4）、单源 8s 超时（`withTimeoutOrNull`）、慢源不阻塞已出结果
  - [x] 慢源 / 报错只把自己记进 `failedSources`（记名不记数：用户要知道是哪条源没查）
- [x] **SEARCH-05** 渐进式结果 ｜ P1（v0.2.9.3）
  - [x] 仓库侧流式发射：本地先出一帧，之后每回来一条源补一帧（v0.2.9.2）
  - [x] 界面按帧整块重画，底部状态行写「正在搜索…（某源还没回来）」，不转圈
  - [x] 本地 < 300ms ——JVM 基准实测 **1ms**（1000 频道 + 2.6 万字词典，M3 验收）
- [x] **SEARCH-07** 搜索历史 ｜ P1（v0.2.9.3）
  - [x] 最近 10 条、新的在前、按归一化口径去重、空白词不记（纯函数 + 8 条单测）
  - [x] 「词 + 删」两个焦点目标，外加「清空搜索历史」；存 DataStore 一行（换行分隔）
- [x] **SEARCH-08** 无结果引导 ｜ P1（v0.2.9.3）
  - [x] 说明「直播板块只搜这六类」+ 一键切影视板块搜全部（保留关键词继续搜）
  - [x] 空态要等 `searching == false` 才出现，否则慢源回来时会「凭空多出结果」
- [x] **M3 验收**（v0.4.0.0 前，2026-10-25）
  - [x] 白名单单测 14 条全绿（SearchRepositoryTest）
  - [x] 手工：六类各一条可搜（动漫 `yequ`→夜曲、电影 `aichidian`→爱痴癫等）；
        白名单外「短剧」`juedian` 在直播板块**搜不到**（提示去影视板块），切影视板块能搜到
  - [x] 本地搜索 1ms（JVM 基准，远低于 300ms）
  - [x] 单源 8s 超时：远端没查完显示「某源没查完，结果可能不全」而不是卡死
  - [x] **顺带修了两个验收暴露的 bug**：候选词 `suggest` 漏了白名单过滤；26 键拼音搜影视
        之前只覆盖频道不覆盖 media（打 `aichidian` 搜不到电影），补了 `mediaPinyinHits`

---

## 5. M4 打磨 → `v1.0.0.0`

### 5.1 本轮新增：直播与影视体验打磨（2026-10-25 排入）

> 用户本轮提了三件事：直播无效源自动切换、影视标签切换（参考磊毛阅读影视板块）、直播观感。
> 拍板结论：自动切换做**三层递进**；观感**三块都改**（拆成三条便于分版本）；筛选改**常驻筛选器行**。
> 追加一条 **VOD-13 戏曲分类**：戏曲在电视端的观众是按「栏目」找的，埋在搜索里等于没有。
> 第 1、2 层（同线路重连 → 换线路）已由 PLAY-08 / LIVE-13 实现，本轮只补第 3 层与记忆。
> 参考源码：`C:\Users\Administrator\WorkBuddy\app\NovelReader\app\src\main\java\com\novelreader\`
> （`ui/screens/video/VideoHomeContent.kt` 的 `FilterDropdownRow` / `FilterDropdown` 是手机端口径，
> `core/util/VideoFilters.kt` 是筛选值定义，`core/util/VideoLineMemory.kt` 是线路记忆）。

- [x] **LIVE-25** 无效源自动切换（三层递进）｜ P0（v0.4.0.0 后）
  - [x] 第 3 层：全部线路失败**自动跳下一个台**（`PlayerScreen` 的 Failed 分支 → `onSwitchChannel(1)`，
        不弹遮挡面板）
  - [x] 跳台上限 3 个台（`AUTO_SKIP_MAX`）；成功播放一次清零；超限才落失败面板，文案「连续 N 个台不可用」
  - [x] 右上角轻提示「该台不可用，已切到下一个台（连续 N 个）」，2s 淡出，不抢焦点、不打断播放
  - [x] 坏线路记忆：LIVE-13 的 `channel_line_quality` 表已承担（按「频道 + 线路」记成功/失败），
        起播时 `LineScheduler.rankByHistory` 把失败线路排后、成功线路优先
  - [x] 记忆落盘裁剪（`ChannelLineQualityRepository.prune`）：上限 200 条 / 180 天过期，
        runCatching 吞异常，读失败退化为空表、绝不打断起播
  - [ ] 坏源降权：同一源连续失败达阈值 → 该源线路整体排后 + 源管理页标记 —— **暂缓**：
        需要 channel_line 表补 sourceId（合并逻辑目前把多源线路混在 channel 下、丢了源归属），
        而线路级失败计数已间接覆盖「坏源线路靠后」；源级精确降权留到数据模型演进时一起做
  - [x] 失败面板的「换线路 / 返回」出口保留（PLAY-08 不回归）
  - [x] 单测：裁剪边界（过期/超量/异常吞掉）4 条；坏线路重排、上次可用优先由 LineSchedulerTest 覆盖
- [x] **VOD-12** 影视常驻筛选器行｜ P1（v0.4.0.0 后）
  - [x] 去掉「筛选」折叠按钮，改**常驻一行**：年份 / 地区 / 标签各自独立下拉，未选显示维度名、
        已选高亮并显示所选值（`core:designsystem/components/FilterBar.kt` 的 `filterLabel`）
  - [x] 弹层用**内联 Box 覆盖**（`zIndex`），**不用 Popup/DropdownMenu**：TV 上 Popup 是独立窗口、
        默认不可聚焦，焦点进不去、onDismissRequest 在焦点系统下误关（实测复现后改的）
  - [x] 标签维度仅在标签池非空时出现；切类型重置筛选已在 app 层 `onSelectType` 里（vodYear/vodArea/vodTag=null）
  - [x] 年份值用 `state.years`（仓库层按当前类型动态给），不写死列表
  - [x] 单测：`FilterLabelTest` 未选/已选/多维度叠加 3 条
- [x] **VOD-13** 戏曲 / 曲艺分类｜ P1（v0.4.1.0）
  - [x] `ContentType.OPERA`（十类），导航栏「戏曲」栏目 + 首页类型 chip + `VOD_HOME_TYPES` 顺序（综艺 → 戏曲 → 体育）
  - [x] 源侧分类名映射：戏曲 / 曲艺 / 京剧 / 越剧 / 黄梅戏 / 豫剧 / 相声 / 评书；**排在综艺之前**，
        否则「戏曲」会被综艺的兜底抢走（`ContentTypeMappingTest` 3 条钉住）
  - [x] **不改 §D 白名单**：RULES §3.1 仍六类，戏曲不在其中；白名单外类型单测从四类扩到五类
        （`SearchWhitelistTest` / `SearchRepositoryTest`），直播板块搜不到戏曲是**有意**的
  - [x] 顺带修 **「每源一行」不按类型过滤**：`MediaDao.bySource` 补 `type` 条件 ——
        之前切类型后这一大块内容纹丝不动，用户以为类型切换失效（2026-10-25 实测反馈）
- [x] **LIVE-26** 直播频道列表观感｜ P1（v0.4.2.0）
  - [x] 左侧分组栏：分组行 44dp，选中态「底色 + 左侧 3dp 竖条 + 主色文字」三重信号、组内计数、长名尾部省略
  - [x] 右侧频道行：行高收敛到 56dp（1080p 一屏 9~10 行）、台标统一 36dp（失败占位同尺寸）、
        频道号定宽、当前台带「正在播」徽标 + 底色
  - [x] 焦点视觉统一走 `FocusableCard`（`FocusRing` 唯一实现，页面不自绘）；
        `FocusableCard` 新增 `containerColor` 参数承担「选中底色」，避免页面自己套一层背景把描边压住
  - [x] 主页板块与播放页抽屉复用同一组件；滚动仍 `LazyColumn` + `key`（5000 条 jank 待真机基准）
- [x] **PLAY-10** 直播播放页 HUD 观感｜ P1（v0.4.2.0）
  - [x] 四层分档：台名 `title` / 分组·线路 `hint` / 正在播 `body` / 下一档 `hint`（页面不单独调字号）；
        `ProgrammeLine` 拆出 `currentCaption` / `nextCaption`，`toCaption` 由两者拼成（原单测不变）
  - [x] 切台 2s 淡出（`HUD_AUTO_HIDE_MS`，与控制条的 5s 分开）；控制条展开时 HUD **收起**
        （原 `hudVisible || controlsVisible` 会让顶部台名与底部按钮行同时占屏）
  - [x] 长台名 HUD 尾部省略；完整台名 + 频道号 + 线路 `x/y` 挪到控制条首行
  - [x] 失败面板 / 节目单 / 抽屉 / 轨道浮层打开时 HUD 一律不出现
- [x] **SET-09** 源管理页源卡片观感｜ P1（v0.4.2.0）
  - [x] 每源一张卡片：名称、类型徽标（直播 / 影视）、条目数（`SourceRepository.entryCounts()`：
        `channel` 与 `media` 各一次 `GROUP BY`）、最近刷新时间（相对时间「5 分钟前刷新」）
  - [x] 健康状态常显（正常 / 慢 / 失效 / 未测），把 `SourceHealthChecker` 的一次性报告**沉淀到卡片**上：
        `SourceHealthStore`（`AppContainer` 持有，会话内内存缓存，不落 Room / DataStore）
  - [x] 失效源置灰但不消失，附上次失败原因与时间，可一键停用（停用按钮文案随状态变）
  - [x] 顺带修两个洞：影视源从不回写刷新时间（卡片永远「从未刷新」）→ `VodCatalogRefresher` 补
        `markRefreshed`；按钮 `enabled=false` 会让焦点跳回第一个按钮（RULES §6.2 第 2 条）→ 改「按下不做事」
- [x] **LIVE-27** 订阅源自带的节目单地址 ｜ P1（未发版）
  - [x] `M3uParser` 认 `x-tvg-url` / `url-tvg` / `tvg-url`；多地址按逗号拆、去重、只收 http(s)
        （`file://` 与相对路径收进来只会让「自动挂节目单」拿着必然抓不到的地址去报错）
  - [x] `EpgAutoBinder`：没配过就登记地址并抓一次；同一地址**不重复抓**（刷新是高频操作，
        每次重下几 MB 不可接受）；用户配过别的地址则**保留用户的**，不静默覆盖
  - [x] 挂载排在频道落库**之后**：节目单要再抓一次网络，不该拖住「台列表已经能用」这件事
  - [x] 状态行只在真挂上 / 抓失败时说话（每次刷新都提示一遍会把真正的失败信息挤掉）
- [x] **LIVE-28** 节目单压缩包（`.xml.gz`）｜ P1（未发版）
  - [x] 抓取层按 `1f 8b` **魔数**嗅探并解压（判据不用后缀/Content-Type：地址会被 CDN 改写）
  - [x] 解压失败退回原始字节，交给解析器判「不是节目单」——报成「网络错误」会把人往网络方向带
  - [x] `HttpBodyTest` 6 条：普通文本 / gz / 指定 charset / 坏包 / 空正文 / 不误判
- [x] **PLAY-11** `rtsp` / `rtmp` 直连软解 ｜ P1（未发版）
  - [x] 判据只看协议头（`rtsp://…/x.smil` 没有可用后缀），不看扩展名
  - [x] 换内核前 `stop()` 另一个：两个内核同时活着就是两路声音（rtsp 台切回 http 台必踩）
  - [x] `FallbackPlayerControllerTest` 3 条：直连软解 / 软解失败不回头试硬解 / 切回 http 停软解
- [x] **LIVE-31** 「全部频道」是默认分组 ｜ P0（v0.5.0.4）
  - [x] 目录顺序抽成 `browserGroups()` 纯函数：全部频道 → 最近观看 → 收藏 → 固定分类
  - [x] 抽屉默认落点改为「全部频道」（原先是「当前台所在组」，实际几乎总是最近观看）
  - [x] `ChannelGroupsTest` 补 3 条：全部频道排第一且含全量 / 无最近观看时不出现 / 最近观看沿用分类编号
- [x] **VOD-14** 推荐栏目一直往下翻 ｜ P0（v0.5.0.4）
  - [x] `VodPager.recommendPage()`：每个源的候选分类排成环，逐屏推进，一圈轮完借第二页
  - [x] `loadMoreVod` 去掉 `!vodRecommend` 排除；一次点击最多连翻 3 页（采集站忽略 pg 参数时去重后为空）
  - [x] 推荐栏目渲染翻页脚；「换一换」对推荐也生效（原来按下去毫无反应）
  - [x] `VodPagerRecommendTest` 4 条钉住 `recommendSlot()` 的环推进
  - [x] **类型栏目也走分类环**（v0.5.4.0）：原来对所有候选分类用同一个 `page` 依次试，
        而候选上限只有 2 个 —— 第 2 页就全军覆没（采集站忽略 `pg` + 环只有两格）。
        改为 `recommendSlot()` 同一套推进，候选上限提到 `PAGER_CANDIDATES_PER_TYPE = 12`
  - [x] `MAX_EMPTY_PAGES` 3 → 6：分类轮转后空分类（体育 / 预告片）会消耗连翻次数
  - [x] `VodCandidatesTest` 5 条钉住「首屏 2 个 / 翻页 12 个」两种口径与顺序
  - [x] 实测（mock 源 999 页）：连翻 14 页到第 280 条不早停，PSS 129MB → 131MB
- [x] **PLAY-15** 点播磁盘缓存 ｜ P0（v0.5.0.4）
  - [x] `PlayerCache`：SimpleCache + LRU 512MB + `FLAG_IGNORE_CACHE_ON_ERROR`
  - [x] 只包点播数据源；直播直连（live playlist 每轮都变，命中旧的那份会卡死）
  - [x] `CacheManager` 增 `clearPlayerCache`：先 release 再删目录（SimpleCache 带索引库）
  - [x] 缓冲档位：均衡 10s/30s、抗卡顿 20s/60s（0.5.3.0 从 60s/120s 收敛）；RULES §7 保留「低于 10s 按回归缺陷处理」，上限改为按内存档位定
- [x] **PLAY-16** 供不上就换线 / 无响应不重等 ｜ P0（v0.5.6.4）
  - [x] 卡顿先查源再改代码：抽真实库实测 `gmxw.7766.org:808/hls/93` 一个 4.2s 分片 5.45MB
        （≈10.4 Mbps），下载 0.82 Mbps —— **13 倍缺口**；同台 `223.78.65.165:9901` 实测 27 Mbps
        不卡。结论：缓冲参数治不了带宽不足，唯一解法是换线
  - [x] `LineStarvation.kt` 双轨判据：码率已知 → `实测 B/s < 码率/8 × 1.15`；码率未知
        （HLS 直播 `Format.bitrate` 实测恒为 0）→ 近 20 个 500ms 周期缓冲占比 ≥ 40%；
        均需**连续 6 拍（3 秒）**成立
  - [x] `DeadLines.kt`：进程级「一个字节都没回」名单（`LinkedHashSet` 上限 256），
        只降级不拉黑（全判死则退回原样），`firstLiveLineIndex` 跳过死线选起始线路
  - [x] 首字节预算分档：有候选 2.5s / 只有一条 4s / 点播 8s；`DEAD_LINE_LIMIT` 5→12、
        `AUTO_SWITCH_LIMIT` 3→5；直播超时**不重试同一条**
  - [x] 跨源同名兜底：`ChannelDao.sameNameLines`（`GROUP BY l.url`、`LIMIT 12`），
        `startChannel` 合并进候选前滤掉 `rtsp://` —— 全库 CCTV5(id=2) 只有一条 0.82 Mbps 的线，
        不兜底就必然黑屏
  - [x] 建流 `runCatching`：`DefaultMediaSourceFactory` 遇 `rtsp://` 反射加载
        `RtspMediaSource$Factory` → `ClassNotFoundException` 崩主线程；配 `unsupportedSkips` 限次防递归
  - [x] 起流轨迹日志「起流：第 k/N 条线路（http）」+ 浮层「第 k/12 条 · 已等待 N 秒」，
        实测一轮 12 条从 40s+ 降到约 20s
  - [x] 单测：`LineStarvationTest` 12 条、`DeadLinesTest` 6 条、`ChannelFocusAnchorTest` 4 条
  - [x] **「12 条线路难道没一条好的？」**：缓冲占比窗口把起播缓冲也算进去了 —— 首帧没出来
        时内核必然在转圈，于是每条线路**一出画就占比过半**，3 秒后被自己换走。改为只在出画
        之后记账（`renderedTicks` + `RENDER_GRACE_TICKS` 4 秒冷静期），并记住
        `renderedLineIndex`：全线试完要落失败面板前先回到那条再试一次（`returnToRenderedLine`）
  - [x] **软解兜底被残缺 playlist 打崩（实测闪退）**：libVLC 的 adaptive demux 对分片时长
        做断言（`SegmentList.cpp:133 assertion "duration"` → abort → SIGABRT），Kotlin 接不住；
        `isPlaylistRejectedByVlc` 起流前预检（HttpURLConnection，128KB / 4s，网络失败不拦），
        不合格按「这条线路播不了」换下一条；`HlsPlaylistSanityTest` 8 条
  - [x] 真源实测（`leimaotv-sources` 的 `dist/live.txt`，852 频道 / 3668 条线路）：
        湖南经视第 4/14 条线路出画 1080p、首帧 4.0s，之后 30 秒稳定不再换线；
        宿主直连探测前 150 条里 34 条返回合法 `#EXTM3U`（其余超时/302 到失效地址），
        CCTV1 的 20 条在本机 `curl` 全超时 —— 那是源不可达，不是判据判错
  - [ ] 在确实有可用线路的台上复验「几秒内自动换线」（本机 CCTV5 全部候选均不可用，
        仅验到「走完一轮后落失败面板」）
- [x] **PLAY-17** 离前台即终止进程（电视端无后台）｜ P0（v0.5.7.0 升级）
  - [x] 根因：播放器是 Application 级单例，`finish()` / HOME 都停不住它；只 `stop()`
        留着进程仍会响（libVLC native 音频线程、绕过闸门的异步自愈）
  - [x] `HostPlaybackPolicy` 纯函数：进后台 `TERMINATE_PROCESS`（编排器停流 + 宿主杀进程，
        两层共用同一条规则）、回前台 `NO_AUTO_RESUME`
  - [x] `FallbackPlayerController.stop()` 清 `currentRequest`、后台不吃内核状态；
        两个内核 `stop()` 各自清 `request`，堵住「迟到一拍的 Failed 把 VLC 拉起来」
  - [x] `MainActivity.onPause` 立刻静音 / `onResume` 重开闸门 / `onStop` 与退出确认
        统一终止进程；动态注册 `ACTION_SCREEN_OFF` + `ACTION_SHUTDOWN` 覆盖待机与关机
  - [x] 终止顺序：编排器停流 → `release()` → `finishAndRemoveTask()` → `killProcess()`，
        不留 native 线程，也不让 AMS 判成崩溃把 Activity 拉回来
  - [x] 模拟器实测（真源 1080p 出画后）：HOME / POWER 待机 / 菜单退出三条路径
        `pidof` 立即为空、静置 25 秒不回来且零起流、退出后桌面无崩溃框；
        `HostPlaybackGuardTest` 8 条
  - [ ] 真机盒子复验三条路径（RULES §9.2 第 8 条）
- [x] **SET-03** 补：导入去重 + 导入后自动刷新 ｜ P0（未发版）
  - [x] `SourceJson.filterNew` 按**地址**去重（含文件内部重复）；`importJson` 返回 `SourceImportSummary`
  - [x] 源管理页导入后自动刷新增的直播源，状态行报「导入 N 个源（M 个已存在，跳过）；刷新完成…」
- [x] **SET-14** 混合导入 / 类型自动识别 ｜ P0（0.5.0.5）
  - [x] `SourceTypeGuesser`：正文 → 地址**硬**特征 → 声明 → 地址**软**特征 → 兜底直播
  - [x] `SourceJson.parseSource` 拿到 url 再定类型：备份里 `type` 常是导出时补的默认值，
        照着声明导入只会得到一条永远刷不出频道的死源
  - [x] 添加对话框默认「自动」，说明文案随选项变化（选影视时给接口样例）
  - [x] `SourceImportSummary.addedVodIds`：直播与影视分开刷，混着跑会让影视源被当播放列表解析
  - [x] `looksLikeSourceBackupText` 按**内容**认备份：改名成 `.txt`、或从聊天软件另存后
        丢了扩展名照样认；`.json` 后缀判定仍保留给「从地址导入」那条路
  - [x] 单测 13 条（`SourceTypeGuesserTest`）+ 2 条（`SourceNameTest` 按内容认备份）
  - [x] 踩到的真实约束：聚合源清单里 `format=moontv` 的影视源挂在 `.txt` 上 ——
        `.txt` 只能是软特征，不能推翻声明（`SourceJsonTest` 的既有用例当场抓住）
- [x] **SET-10** 从地址导入源备份 ｜ P1（未发版）
  - [x] `SourceBackupImporter`：抓 URL → 交 `importJson`（解析 / 去重 / 落库都复用同一条链路）
  - [x] 源管理页「从地址导入备份」+ 对话框；导入后同样自动刷新增的直播源
  - [x] 单测 3 条：抓不到（超时 / 404 分开说）/ 抓到的不是备份 / 正常导入
- [x] **VOD 海报加载兜底**（不新增需求，属 VOD-03 打磨）
  - [x] 新增 `RemoteImage`（core:designsystem）：海报墙 / 继续观看 / 首页主推统一走它，
        **加载失败时显示片名首字**，与「源里没给封面」同一种占位 —— 以前失败只剩一块灰底，
        用户看到的是「这 App 没图片」
  - [x] Coil 在 debug 包打日志（`DebugLogger`）：失败时能直接看到是哪张图、什么原因
  - [x] 实测结论：图片链路本身是通的（`www.mdzypic.com` 那批 `Successful (NETWORK)`），
        但 `pic.youkupic.com` 这个图床对当前网络直接 reset（宿主机 curl 同样失败），
        它供的封面**永远拉不到**，属源侧问题；已用首字兜底，不再显示灰盒子
- [x] **SET-13** 屏幕常亮 ｜ P0（0.5.0.3）
  - [x] `MainActivity` 窗口带 `FLAG_KEEP_SCREEN_ON`；**不用 `WakeLock`** —— 窗口标记在窗口不可见时
        自动作废，WakeLock 忘 release 就是让电视整夜亮着（规则已写进 RULES §7）
  - [x] 启动前同步读一次设置再建内容：首帧就带标记，不给无操作计时器空转的机会
  - [x] 设置页新增「屏幕常亮」开关，默认开；与开机自启动同一套「整行两态」写法（遥控器上没有好聚焦的 Switch）
  - [x] 首页内嵌设置页与独立设置路由读同一份 DataStore，改完 `MainActivity` 立刻跟着改标记
  - [x] 待真机确认：播放页停留超过电视息屏时长（多数默认 15 分钟）不黑屏；按 Home 后电视能正常待机
- [x] **SET-11** 电视端内置键盘 ｜ P0（未发版）
  - [x] `TvKeyboardDialog`：字母 / 数字 / 符号两页 + 大小写 + 退格 / 清空 / 完成；按键走 `FocusableCard`（焦点描边统一）
  - [x] `TvTextField` 改成「按 OK 输入」，**不再唤起系统输入法**：IME 在电视上会吃掉方向键（遥控器出不来）
  - [x] 键盘用 `Popup` 而不是 `Dialog` 叠在弹层上 —— Dialog 套 Dialog 时新窗口会被压在下面（实测：键盘开了但看不见，按键还能打进去）
  - [x] 键盘尺寸按最差情况设计：411dp 高的可视区也放得下（1080p 面板按 420dpi 算）
  - [x] 「添加订阅地址」去掉名称输入框（由地址主机名自动生成，`SourceNameTest` 9 条钉住）
  - [x] 贴成 `.json` 备份地址时自动按备份导入；`SourceRefresher` 对备份 JSON 单列 `BACKUP_JSON` 原因
- [x] **LIVE-08** 远程配置（一个 URL 拉全部设置）｜ P2（未发版）
  - [x] **不新增入口**：直接给「从地址导入备份」的 JSON 加可选 `settings` 段 ——
        同一个「一个 URL 拉源 + 偏好」的诉求，做两遍只会多一个要维护的入口
  - [x] 只收三类安全项：`refreshHours`（0/6/12/24）、`theme`、`fontScale`；
        代理 / 认证 / 开机自启**一律不收**（远程 JSON 不该能改走流量的路径或把用户锁在门外）
  - [x] 解析在 core（`SourceJson.decodeSettings`，纯函数可单测）、落地在 app
        （`RemoteSettingsApplier` → SettingsStore）；取值非法按「这项不改」处理
  - [x] 状态行会写「已应用远程偏好：刷新 12h · 深色 · 大」—— 设置被远程改过，用户有权知道
  - [x] 已知小毛病：弹层刚打开时的**第一次按键**会被窗口聚焦吃掉（要按两次），属 Compose Dialog 窗口切换行为。
        **0.5.0.8 已修「退出确认」**（每按一次返回都会用到，是最高频的那个）：改树内覆盖层 + 预览阶段
        截方向键把焦点钉死在两个按钮之间。实测同一模拟器上 `BACK` 后 100ms 接 `OK`，改前一按无效、改后一次关掉；
        连按 17 次方向键焦点没离开弹层。
  - [x] **0.5.0.9 已修三个源弹层**（`AddSourceDialog` / `AddEpgSourceDialog` / `ImportBackupDialog`）：
        三者统一走树内弹层 `TvModal`，底层在弹层打开期间不组合；再加「两帧后点名请求焦点」
        （一帧不够：第一帧才进组合，第二帧才测量完）。关掉时记下入口 requester，
        等底层重新布局后把焦点还回去（`pendingEntryFocus`）—— 三条关闭路径都要记，
        少记一条就是「取消回来了但焦点还在半空」。
        实测：打开弹层单按一次 `OK` 直接弹键盘；三个入口关闭后焦点各自回到原按钮。
  - [x] **走查确认不用改的两个**：`GlobalMenuOverlay`（单层 Dialog，`MENU` 与方向键间隔 350ms
        连发，焦点照常从「搜索」移到「源管理」）；`TvKeyboardDialog`（从树内弹层里打开，
        方向键与 `OK` 都是一次生效）。结论：吃键不是「Dialog 一律有」，而是
        **「Dialog 打开的同时底层被移除」** 才触发 —— 这一条记进 MEMORY。
- [x] **焦点落点：点左侧导航后停在顶部第一个栏目** ｜ P2（0.5.0.6 走查发现，0.5.0.7 修）
  - 现象：在影视板块点导航「电影」→ 内容确实切成电影，但焦点落在顶部栏目条的**第一个**（推荐）
    上，再按 OK 会切回推荐。
  - 根因：外层只有一个 `focusGroup` 的 requester，请求它就是「组内第一个可聚焦项」= 固定的推荐。
  - 改法（0.5.0.7）：内容区自己声明入口 —— 首页把 `contentEntryFocus` + 「第几次点导航」的
    token 交给 `VodHomeScreen`，影视页把 requester 挂在**当前选中**的 `TypeTab` 上；
    `LaunchedEffect(entryToken, state.recommend, state.selectedType)` 再校正一次，
    因为「点导航 → 切类型」中间隔一次 state 同步，只请求一次会落在旧的 tab 上。
  - 同一个 `FocusRequester` 换挂节点实测不抛异常（Compose 会先 detach 旧的），
    但换挂那一帧可能命中旧节点，所以必须有那一次「跟着 state 收敛」的校正。
  - 模拟器实测：电影 / 动漫 / 推荐 / 设置 / 直播 五个入口落点全部正确。

### 5.2 网页源（2026-12-11 排入，v0.5.8.0 落地）

> 起因：直播端只有「直连流」一条取流路径，源一断台就没了。参考 utao（油桃TV）的做法
> 补一条「打开官网页面看」的路 —— 它的清单（34 组 800 多个台，全部指向各台官网）
> 证明这条路长期可用，而**我们不内置任何清单**（RULES §2.6），只提供播放能力。

- [x] **LIVE-32** 网页源（网页频道清单） ｜ P1（v0.5.8.0）
  - [x] `ChannelKind`（DIRECT / WEB）：取流方式入库，不靠地址后缀猜（`https://x.com/live/1` 与
        「没有扩展名的直连流」长得一模一样，猜必错一边）
  - [x] `WebPlaylistParser`：utao 的 `{data:[{name,vods:[{name,url}]}]}`、根数组、
        分组里平铺频道三种形态都认；纯文本「名称,网址」复用 `TxtParser`
  - [x] 只收 http(s) 页面地址：`.m3u8` / `rtsp` 混进网页源时跳过并计入跳过行数
        （收进来只会得到一个打不开的白屏）
  - [x] `channel.kind` 列（DB v13，纯加法，`DEFAULT 'DIRECT'`）+ `MIGRATION_12_13`
  - [x] 合并键带 kind：网页台不会被同名的直连台吞掉（否则失去官网那条兜底）
  - [x] `SourceType.WEB` + 源管理「网页」徽标 + 添加源「网页」chip；
        `countEnabledLive` / `refreshAll` / 备份导入的直播队列都覆盖 WEB
  - [x] `SourceTypeGuesser`：正文含 `"vods"` 判 WEB；本地文件导入同样认
- [x] **LIVE-33** 网页播放内核（WebView） ｜ P1（v0.5.8.0）
  - [x] `WebPlayerScreen`：`AndroidView(WebView)` + `mediaPlaybackRequiresUserGesture=false`
        + `domStorageEnabled`（站点靠 localStorage 记清晰度/线路）
  - [x] 注入脚本：`<video>` 提成全屏、解除静音、音量 1、`playsinline`，**1.2s 轮询重挂**
        （站点换台/换清晰度会重建 video 元素，只接一次的话第二次换台就黑屏）
  - [x] 全屏 / 网页双模式：全屏盖住站点控件是取舍（遥控器点不了 12px 的齿轮），
        要操作页面就切网页模式
  - [x] 加载进度、主文档失败面板（广告位/统计脚本挂掉不算失败）、重试、离页销毁 WebView
  - [x] 起播分流：`startChannel` 对 WEB 频道先 `player.stop()` 再返回 ——
        不停会出现「网页在播 + 上一个直连台还在响」
- [x] **LIVE-34** 网页遥控器操控 ｜ P2（v0.5.8.0）
  - [x] 全屏模式：↑↓ 换台、OK 开 HUD、←→ 切显示模式、菜单重载、返回逐级退出
  - [x] 网页操控模式：←→ 由脚本按可视元素移动焦点、OK 点击、↑↓ 滚动、返回退出
        （把按键交给 WebView 不行：它把方向键当滚动，页面常常一动不动）
  - [x] 操控模式常驻提示，避免「遥控器失灵」的误判

### 5.3 M4 既有待办（继续照旧）

- [x] **LIVE-22** 时间轴节目单网格 ｜ P1（0.1.2.0）
  - [x] 布局算法纯函数化（`core:model/EpgTimeline`），窗口起点对齐半点、跨窗节目夹取
  - [x] 播放页控制条「节目单」入口；网格进场焦点落在正在播的那块
  - [x] 「现在」竖线每 30s 跟走；OK 露出节目简介；返回逐层收起
- [x] **LIVE-23** EPG 定时刷新 ｜ P2（0.1.2.0）
  - [x] `epg_source` 表存订阅地址（DB v4）；失败原因与更新时间留痕
  - [x] `EpgImporter.importUrl` 走网络抓取，与本地导入共用解析/合并/落库链路
  - [x] WorkManager 24h 周期（幂等 UPDATE 策略）；无地址时空跑不打扰
- [x] **LIVE-24** 回看 / 时移 ｜ P2（0.4.3.0）
  - [x] 能力只在「会拼地址」时才成立：`catchup-source` 带 `${start}` / `${end}` / `${utc}` /
        `${lutc}` / `${duration}` 占位符 → 模板模式；`catchup="flussonic"` / `"xc"` → 按服务端
        固定拼法；**声明了却给不出拼法（`catchup="default"` 无模板）→ 不产出能力**，入口根本不出现
        （功能清单口径：不支持时不显示，而不是点了报错）
  - [x] 时间一律按 **UTC** 拼：`${start}` = `yyyyMMddHHmmss`、`${utc}` = epoch 秒、Xtream 用
        `yyyy-MM-dd:HH-mm`；按本地时区拼会让东八区用户拿到早八小时的节目（单测逐条钉住）
  - [x] 三列落库（`catchupMode` / `catchupTemplate` / `catchupDays`，DB v12 加法迁移）；
        能力挂在 `PlaybackConfig` 上而不是 `Channel` 上 —— 列表里的每个频道不必背它，
        起播那一次主键查询顺手取回
  - [x] 面板档期两种来源：有节目单 → 已播完的节目（按时间倒序、限定回看天数与条数上限）；
        没节目单 → 按整点切最近 N 小时（不含正在走的这一小时），标题位留空不编假名
  - [x] 回看态与直播态分得开：HUD 第二层挂「回看 20:00–21:30」、控制条多一个「回直播」、
        失败面板改成「这一档回看播不了」并把「下一个台」换成「回直播」
  - [x] **回看失败不自动跳台**：判据取自 `playback.item is PlaybackItem.Catchup` 而不是 Compose 状态
        （起播到失败可能同一帧内发生，状态还停在「没在回看」，实测就是回看失败后被甩到别的台）
  - [x] 回看地址不进线路质量表：新增 `PlaybackItem.Catchup`，一次性地址不该污染线路统计
  - [x] 单测 24 条（`CatchupTest` 17 + `M3uParserTest` 5 + `ChannelMergeTest` 2 + `CatchupRangeLabelTest` 3）
  - [x] 模拟器实测（1080p，本地起的测试源）：入口出现 / 面板按小时兜底 / 拼出的地址
        `…?start=20261025080000&end=20261025090000`（logcat 抓到）/ 失败面板不跳台 / 回直播恢复 /
        flussonic 也有入口 / 只有声明没有模板时**没有**入口（截图 `docs/verify/catchup_*.png`）
  - [ ] 带真实节目单的源上验「按节目名选档」：手头没有声明 catchup 且带 EPG 的源，
        逻辑层已由单测覆盖（`catchupEntriesFrom`），面板标题分支待真源确认
- [ ] **LIVE-08** 远程配置 ｜ P2
- [x] **LIVE-09** 订阅源健康检查 ｜ P2（v0.2.9.10）
  - [x] 源管理页「健康检查」按钮：`SourceHealthChecker` 并发探测，源级粒度（响应即算通）
  - [x] 报告含延迟，慢源（>3s）点名；与「刷新」分开（探测只发一次请求）
- [x] **VOD-11** 长按快进与倍速 ｜ P2（v0.2.9.10）
  - [x] 进度条长按 OK 2 倍快进，松手回记忆速度；倍速面板 0.75~3.0
- [x] **PLAY-05** 倍速记忆 ｜ P2（v0.2.9.10）
  - [x] `PlaybackSpeed` 枚举落 `KEY_PLAYBACK_SPEED`；起播恢复，UI 与内核都接 `setSpeed`
- [ ] **PLAY-06** 小窗预览 ｜ P2
- [x] **SET-02** 界面设置 ｜ P1（v0.2.9.10 补完导航栏自动隐藏，全项完成）
  - [x] 主题三档：深色 / 浅色 / 跟随系统；浅色是压深主色的新色板，不是反相
  - [x] 字号四档 0.9 / 1.0 / 1.15 / 1.3 —— 只乘全局系数，页面里不许单独调字号（RULES §6.3）
  - [x] 改完立即生效：主题与字号只在 MainActivity 那一层读，DataStore 一改整棵树重组
  - [x] 冷启动底色跟着主题：`setContent` 之前同步读一次，避免浅色下先闪一帧深色
  - [x] **导航栏自动隐藏**（v0.2.9.10，模拟器实测完成）：焦点进内容区收起为 56dp 窄条，
        按左落窄条即展开。实测抓掉三个坑：onFocusChanged 必须在焦点目标之前；
        focusable+clickable 双焦点目标会让搜索跳过窄条；窄条销毁后的焦点回填与展开
        打架需冷静期。BACK 回首页恢复收起态时强制展开一次防死区
- [x] **SET-04** 网络设置（超时/并发/代理）｜ P1（v0.2.9.6）
  - [x] 超时档位（快速 / 标准 / 宽松）：连接与读取两个数分开，档位同时决定搜索的单源预算
  - [x] 并发档位（保守 2 / 标准 4 / 激进 8）：搜索用它，目录刷新多放 2 条
  - [x] 代理：`主机:端口`，留空即直连；**直连写成 `Proxy.NO_PROXY`**，
        `proxy(null)` 会回落到读系统代理的 ProxySelector，那不叫直连
  - [x] 三项都下次启动生效（OkHttpClient 构造期参数，被播放内核与仓储持有），页面顶部明写
  - [x] 默认值与原写死值一致（10/15s、4/6 条、8s 搜索预算），升级不改老用户行为（单测钉住）
  - [x] 单测 20 条（地址解析与档位 15 + OkHttp 派生 5）
- [x] **SET-05** 缓存管理 ｜ P1（v0.2.9.4）
  - [x] 统计口径是整个 `cacheDir`，再把 `logo_cache` 摘出来算「图片缓存」——
        不用 `diskCache.size`：那个数要 Coil 记过账才准，用户问的是「这 App 占了多少地方」
  - [x] 清理：图片缓存交给 Coil（`DiskCache.clear()` 是带 journal 的，直删目录会记账对不上），
        其余目录交给文件系统；Coil 抛异常不影响其余文件被清掉
  - [x] 回报「已释放 X」而不是「现在是 0」：清完 Coil 立刻重下当前页台标，说成「已清空」是骗人
  - [x] 单测 14 条（格式化 8 + 目录统计/删除 6，用真实临时目录跑）
- [x] **SET-07** 检查更新 ｜ P1（v0.2.9.7）
  - [x] 读 `GET /repos/{owner}/{repo}/releases/latest`，自己解析 JSON（`MiniJson`），不引序列化框架
  - [x] 附件名**精确匹配**（RULES §10.4 第 6 条），不做「包含 apk 就拿」：模糊匹配会抓到上位版本的包，
        装完版本号没变，用户只会以为「更新坏了」
  - [x] 按 ABI 选包：64 位 → 主包 → universal → v7a；32 位**绝不**拿 arm64 包
        （那会得到一个 `INSTALL_FAILED_NO_MATCHING_ABIS`，比「没有可用的包」难解释得多）
  - [x] 六种结论分开报：已最新 / 有新版 / 有新版但缺包 / 还没发过版 / 读不懂 / 网络失败（含 403 限流）
  - [x] 下载进 `cacheDir/updates`，**长度校验**（截断的 APK 交给安装器只报「解析包出问题」）、
        文件名净化（附件名来自网络，`..` 能写到目录外）
  - [x] 交给系统安装器（`FileProvider` 只暴露 updates 目录 + `REQUEST_INSTALL_PACKAGES`），
        不自己调 `PackageInstaller`：应用不该拥有静默替换自己的能力
  - [x] 不做后台定时检查、不在启动路径加请求；进页面查一次，GITHUB 匿名配额 60 次/小时够用
  - [x] 单测 45 条（匹配与选包 10 / 版本比较 8 / JSON 解析 6 / 六种结论 13 / 说明减法与进度 8）
  - [ ] 真机验收：`releases/latest` 目前回 404（仓库还没有 Release），装上后第一次发布才能验完整链路
- [x] **SET-08** 开机自启动开关 ｜ P2（v0.2.9.10）
  - [x] `AndroidManifest` 注册 `RECEIVE_BOOT_COMPLETED` 权限与 `BootReceiver`（同步读开关，仅开启时拉起）
  - [x] DataStore 持久化 `KEY_BOOT_AUTOSTART`；落地走 MainActivity 正常 StartupResolver
  - [x] 设置页开关项（遥控器可操作），默认关闭；首页内嵌设置页与独立路由读同一份真相
  - [x] 模拟器实测：开关切换 + 落库 + Flow 刷新（21~23 兼容分支待真机确认）
- [x] **SYS-04** 崩溃本地留档 ｜ P2（v0.2.9.10）
  - [x] `CrashArchive.install` 装默认未捕获异常链：先写 `files/crash/` 再交系统，留档失败不影响崩溃
  - [x] 最多 5 份按时间淘汰；记录含时间/线程/异常/堆栈/cause 链（防自引用死循环）；不上传
- [ ] **SYS-06** 性能基准 ｜ P2
  - [ ] Macrobenchmark 覆盖 RULES §7 全部指标
- [x] **SYS-07** 发布流水线 ｜ P1（v0.2.9.8）
  - [x] `.github/workflows/release.yml`：推 `v*` tag 即发版，包与附件**不经人手**
  - [x] 签名：**密钥与 `keystore.properties` 都随仓库提交**（决定：签名与密钥一起放在库里），
        发版不需要配任何 secret，换机器也能签；`.gitignore` 只放行 `keystore/leimao-tv.jks` 这一个文件
  - [x] 写了配置却指不到密钥文件时**构建直接失败** —— 不许悄悄产出一个装不上的 unsigned 包
  - [x] 上传前四道闸：tag 与 `versionName` 逐字符相等 / `versionCode` 合 §10.2 公式 /
        `CHANGELOG.md` 有该版本条目 / `apksigner -v` 的 v2 = true；另加包名兜底
  - [x] 附件命名照 §10.4 第 6 条：接入 libVLC（v0.2.9.10）后按 ABI 拆三包 ——
        `leimao-tv-v<版本>.apk`（arm64 主名，含本架构 so）、`-v7a.apk`、`-universal.apk`
        （全 ABI，模拟器与 32 位兜底）。更新器按主名匹配 arm64，v7a 设备装 universal
  - [x] 附 `.sha256`（逐包）；重跑时覆盖附件而不是报「release already exists」
  - [x] `scripts/create-keystore.sh` 生成密钥并打印 base64；`docs/发布流程.md` 写首次配置与排障
  - [x] 本地演练过：正常路径 + 六种失败情形（tag 不符 / code 算错 / 缺日志条目 / 多个 APK /
        非四段版本号 / 密钥读不出来）逐条跑出预期结论
  - [x] **首次真发版已完成**：v0.2.9.8 的 Release 已由流水线自己建好并挂上附件，
        SET-07 的「下载 + 安装」从此能真的闭环（此前 `/releases/latest` 一直回 404）
  - [x] 发布后回下载比对（§10.4 第 7 条）：改成流水线内比对 CI 产物与远端附件 ——
        本地产物与 CI 产物不等价（v0.2.9.8 实测差 1046 字节），不能当基准
  - [x] **回下载改按 asset id 走 asset API（2026-11-07，v0.5.6.4 补发）**：原来拼
        `releases/download/<tag>/<name>` 的 CDN 路径，tag 被删过重建后 CDN 缓存旧 404，
        附件在也判成「上传截断」，连挂四次。现在 API 下载为硬校验、CDN 只观察告警；
        发布前用 API 读 Release 对象（非 draft / tag_name 匹配）、异常只删 Release 重建，
        上传后自检 6 个附件齐全
  - [ ] 若仓库是公开的，考虑改私有：密钥在库里意味着「能 clone 的人就有签名能力」
  - [x] ABI 拆包（v0.2.9.10）：接入 libVLC 后三产物，arm64 主名 + v7a + universal；校验与回下载比对逐包跑
- [ ] **M4 验收**：RULES §7 性能红线逐项实测填表；§9.2 全流程走查；真机 + 模拟器双通过
  - [x] **验收报告已建**：`docs/M4验收报告.md`（功能项状态、自动化结论、红线实测、遗留与建议）
  - [x] 红线里能测的两项**达标**：常驻内存 95MB（≤300MB）、arm64 包 25MB（≤60MB）
  - [x] 顺带修掉两个启动路径问题：libVLC 改**按需创建**（PSS 130 → 95MB）、
        `Application.onCreate` 里读刷新周期的 `runBlocking` 挪到后台（主线程磁盘 IO 违规）
  - [ ] 冷启动 / 换台 / 列表 jank 三项：**模拟器无 GPU，数据不可作判据**，必须真机复测
  - [ ] 弱网 / 断网降级未测
  - [x] **三个弹层改成树内覆盖层**（`TvModal`）：不再用 Dialog 窗口，底层内容在弹层打开时
        **整棵不组合**（锁焦点最可靠的办法是「后面没有可聚焦的东西」），BACK 先关弹层，
        卡片高度也按 411dp 的可视区收好了
  - [ ] 但「打开后第一次按 OK 没反应」**仍然复现**：窗口那条根因去掉了，剩下的原因是
        底层树被移除后焦点要「搬」到新树，第一个按键被用来完成这次搬迁。
        试过立即 / 等一帧 / 120ms 三种时机请求焦点，都无效（2026-10-26 实测）。
        下一步候选：在弹层根节点用 `onPreviewKeyEvent` 拦截第一个 OK，或改成「进编辑页」而非弹层
  - [x] **播放诊断日志**（`PlaybackDiagnostics`）：`adb logcat -s LeimaoPlay` 直接看
        解码器（硬解/软解）、分辨率帧率、丢帧数、缓冲状态 —— 「卡」是解码跟不上还是源在抖，
        一行就能分。release 里 `Log.d` 由 R8 裁掉（本轮补的 `-assumenosideeffects`，RULES §8.6）
  - [x] 实测（模拟器）：解码器 `c2.goldfish.h264.decoder`（**软解**，因为 AVD 里只有
        `c2.goldfish.*`，没有厂商硬解器）；720×576 流、软解初始化 240ms、30 秒内
        **0 丢帧 / 1 次初始缓冲** —— 解码与网络都不卡，观感差主要是标清放大到 2400×1080
        加上模拟器无 GPU 合成。真机上会用厂商硬解（`DefaultRenderersFactory` 默认硬解优先）
  - [x] 本轮 LIVE-24 模拟器走查（2026-10-25，1080p，本地起的测试源）：
        回看入口只对有能力的台出现（`catchup_entry.png` / `catchup_no_entry.png`）、
        面板按整点兜底（`catchup_panel.png`）、失败面板不跳台且给「回直播」（`catchup_fail.png`）、
        回直播恢复出帧（`catchup_backlive.png`）、flussonic 同样有入口（`catchup_flussonic.png`）
  - [x] 顺带修掉一个老洞：失败面板上方向键被当成「换台 / 切线路」吃掉，焦点一步也挪不动 ——
        注释里写了「失败面板可见时 OK 与 ←→ 一律不消费」，代码里漏了这个判断。
        遥控器上除了方向键没有别的手段能按到「重试 / 换线路 / 下一个台 / 去源管理」
  - [x] 本轮 5 条模拟器走查（2026-10-25，1080p）：
        LIVE-26 分组选中态 / 计数 / 56dp 行高 / 「正在播」徽标（截图 `docs/verify/v041_drawer4.png`）；
        PLAY-10 四层 HUD + 2s 淡出 + 控制条展开时 HUD 收起 + 台名进控制条（`v041_hud.png` / `v041_controls.png`）；
        SET-09 卡片四块信息 + 健康检查「慢 5.9s / 正常 748ms」沉淀 + 离开再回状态还在（`v041_health5.png`）；
        VOD-12 常驻筛选行 + 面板 BACK 只收面板（`v041_tag_back.png`）；VOD-13 戏曲栏目与 chip（`v041_vodnav.png`）
  - [ ] LIVE-25 自动跳台的「连续 N 个台不可用」面板未复现：手头聚合源没有连续失效的台，
        需要一条全坏源才能验到上限 3 的停手文案（逻辑层单测已覆盖）
  - [x] 模拟器部分（v0.2.9.10 轮）：SET-02 收起/展开/往返、SET-08 开关与落库、SET-07 更新检查、
        搜索页打开、影视空态、播放页控制条（直播无倍速按钮符合设计）均过；
        视频画面因演示源流 404 无法出帧（降级链工作正常，非代码回归）；
        VOD 倍速面板 UI 走查需有 VOD 源的环境（逻辑层单测已绿）
  - [ ] 真机部分：待真机
  - [x] 本轮 5 条模拟器走查（2026-10-26，debug 包）：源管理页多出「从地址导入备份」入口
        （`docs/verify/v044_import_entry.png`）、对话框标题/说明/输入框/按钮排版正常
        （`docs/verify/v044_import_dialog.png`）
  - [x] **LIVE-27 / LIVE-28 / SET-03 / SET-10 的完整链路已跑通**（2026-10-26，debug 包，2400×1080）：
        从地址导入聚合订阅 → 8 个源（其中 1 条影视源启用、1 条备选停用）→ 5 个直播源刷新成功共
        4168 个频道；**节目单自动挂上**（123 个频道 · 37526 档，来源是订阅 M3U 头部声明的
        `x-tvg-url`，且是 `.xml.gz` —— LIVE-27 与 LIVE-28 一起验到）；影视源卡片在列表末尾
        （`docs/verify/v044_import_result.png` / `v044_vod_cards.png`）。
        上一轮「点不中按钮」的真因是坐标：`input tap` 用逻辑坐标（2400×1080），
        而 `screencap` 的图被缩放过（1080×486），换算要乘 2.22
  - [ ] PLAY-11 的真机验证需要一条能连上的 rtsp 源（本轮收录的那条只在四川电信宽带内可达）
  - [x] **发版链路复核（2026-10-26，v0.4.3.1）**：`Release v0.4.3.1` 由流水线自己建好，
        三份包 + 三份 `.sha256` 全在（arm64 主名 / v7a / universal），`/releases/latest` 指向它；
        从 Release **回下载主包**算 sha256 与附件清单逐字符一致；把下载到的包装进模拟器，
        `versionCode=40301 / versionName=0.4.3.1`，过合规页 → 落到源管理 → 打开「添加订阅地址」
        弹层与输入框都正常（R8 混淆后的界面无异常，截图 `docs/verify/release_0431_*.png`）
  - [x] **release 包的播放链路已验（2026-10-26）**：同一个从 Release 下载的包，加本地源 →
        刷新出 2 个频道 → 起播 CCTV-13 **正常出帧** → 控制条里「回看」按钮在
        （R8 混淆后 libVLC 的 JNI、catchup 解析、焦点链都正常，截图 `release_0431_playing.png`）。
        途中踩到的坑不在应用侧：`adb` 用的是 PATH 里的 WinGet 版本，与模拟器不兼容 ——
        `adb devices` 长期 offline、`screencap` 输出被缩放到 1008×567、`input` 时好时坏；
        换成 SDK 自带的 `platform-tools/adb.exe`（37.0.1）后一切正常。**以后脚本化实测固定用 SDK 的 adb**
  - [x] **低配机基线（4K / 4×A55 / Mali-G31 MP2 / 2GB）在模拟器上复验（2026-11-04，v0.5.5.0）**：
        冷启动 `TotalTime 541ms`，4K 下正常出画，播放 PSS 58MB；
        **反复进出播放页 20 轮**，PSS 64.6 → 74.6 → 71.1 → 69.8MB（先热身后回落，不线性增长），
        证明 `PlayerView` 的解绑确实生效。影视网格、频道列表、首页在 4K 下渲染正常，
        `RemoteImage` 的「片名首字」占位按预期出现（测试源没给海报地址）。
  - [ ] **真机复测仍缺**：模拟器是 x86 + 软件渲染（某些方面比 Mali-G31 更严苛），
        但不是真 A55、真 Mali-G31，也没有真实的 2GB 物理内存压力。
        「完全流畅不闪退」目前只能保证到模拟器层面。
  - [ ] **VLC 兜底内核的画面出口没有端到端验过**：`surfaceToken` 的重建逻辑要
        真的触发一次「Media3 全线路失败 → VLC 接管」才看得到，本地测试源里没有
        「Media3 播不了但 VLC 能播」的流。代码侧已按「先 detach 再 attach」收紧，
        `detachViews()` 缺位属于 native 断言（SIGABRT），只能靠真机遇到时验证。
  - [x] **测试环境坑：宿主机 8000 端口会被别的调试工具占走**（返回
        `502 upstream connect failed` 而不是我们的页面），此时影视翻页会显示
        「没加载出来，按 OK 重试」——**看着像 App 的 bug，其实是源站不通**。
        `testsrc/serve.py` 已支持 `LEIMAO_PORT=8010 python serve.py` 换端口。
  - [ ] v0.4.3.0 的 tag 留在远端但流水线失败（测试编译错误），没有 Release；
        v0.4.3.1 是它的修订版，功能相同。是否需要删掉那条失败的 tag，等有结论再定

---

## 6. 明确不在本期（登记但不做）

- ⏸ 手机 / 平板适配 —— 目标设备是电视，手机端已有独立项目
- ⏸ 云端账号、跨设备同步 —— 违背「不联网也能用」定位
- ⏸ 内置源 / 一键导入热门源 —— 见 RULES §2，红线
- ⏸ 录制、时移落盘 —— 依赖源能力与存储，M4 之后单独评估
- ⏸ 投屏 / DLNA —— 与核心体验无关，长期候选

---

## 7. 维护规则

1. **完成一项 = 三处同时改**（同一次提交）：本文件打勾 → `docs/功能清单.md` 对应条目改 `✅` + 版本号 → `CHANGELOG.md` 记一条。
2. **新增需求**：先在 `docs/功能清单.md` 登记并拿到 ID，再来这里拆执行项。**没有 ID 的需求不实现**。
3. **调整优先级**：改功能清单的 P 列，本文件跟随；不要只改一处。
4. **里程碑发版后**：把已完成的条目标 `- [x] **ID** …（vX.Y.Z.W）`，整节保留；一个版本结束后可折叠到文末「已完成归档」，避免本文件无限变长。
5. **阻塞项**：某项卡住（等决策 / 等外部条件）时，行首加 `⏸` 并写明卡在什么上，不要默默留在待办里。
6. **版本号只认 RULES §10.2 的对应表**：本文件各里程碑标题里的版本号是**引用**，不是定义；对不上时改本文件，不改规则。
7. **规则变更要随版本落进 CHANGELOG**：改 `RULES.md` 单独提交 `rule:`，但 CHANGELOG 的「规则变更」节
   必须挂在**某个版本**下面（§10.4 第 8 条：已发布的版本不许回头改条目）。所以改完规则先在这里记一笔，
   下一版发版时补进那一版的 CHANGELOG。
   > 待补：§9.2「实测工具固定用 SDK 自带的 adb」（2026-10-26 提交 `575a32f`，等下一版的 CHANGELOG）。

---

## 8. 已完成归档

（暂无）
