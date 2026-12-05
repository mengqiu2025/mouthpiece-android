# 嘴替 · 界面设计规范 v4（液态玻璃 + 大圆角）

> 当前版本。v1–v3 的 UI 方案与产物已删除，仓库里的界面、截图、文档都只描述 v4。
> 设计基底仍遵循 Apple HIG（大型标题、分组列表、17sp 正文、44dp 热区、语义色），
> 在此基础上叠加 Liquid Glass 的功能层材质与更大的圆角。

---

## 1. 方向

「**Quiet Conversation**」：把嘴替做成一款安静的对话工具。内容（消息、候选回复）是主角，
控件退到功能层；页面按 iOS 的分组列表组织，功能层使用液态玻璃/毛玻璃质感，
一屏一个任务。

- 页面底 = 浅色/深色画布 + 三团模糊色斑（品牌橙、系统蓝、暖黄，低透明度）；
- 功能层 = 半透明玻璃面 + 高光边 + 内高光 + 轻阴影（卡片、浮动栏、输入框、弹层）；
- 内容层 = 文字、气泡、列表、用户数据，保持清晰、不叠玻璃滤镜；
- 强调色 = 品牌橙（浅色 `#C2410C` text，深色 `#FF8A5C` 填充 / `#FFB08F` 文字）；
- 结果页 = iMessage 式对话线程；首页把风格/对象收进 Sheet；设置页是 iOS Settings 分组。

不做：多强调色、全屏磨砂、渐变背景图、emoji 功能图标、纯文字导航、
少于 44dp 的触控目标、用颜色单独传达状态。

---

## 2. 颜色令牌

实现：`ui/theme/Color.kt`（语义色，亮/暗各一套；正文对比度均 ≥4.5:1）。

### 2.1 基础语义色

| 令牌 | 浅色 | 深色 | 说明 |
| --- | --- | --- | --- |
| `bg` | `#F2F2F7` | `#000000` | 页面底 |
| `surface` | `#FFFFFF` | `#1C1C1E` | 实体面（弹窗、浮层底） |
| `surface2` | `#E9E9ED` | `#2C2C2E` | 填充 |
| `surface3` | `#D9D9DE` | `#3A3A3C` | 深填充 / 选中块 |
| `ink` | `#000000` | `#FFFFFF` | 主文本 |
| `ink2` | `#5A5A60` | `#AEAEB2` | 次级文本 |
| `ink3` | `#6E6E73` | `#8E8E93` | 三级文本 / 占位 / chevron |
| `border` | `#C6C6C8` | `#38383A` | 分隔线 |
| `borderStrong` | `#AEAEB2` | `#48484A` | 明确边界 |
| `accent` | `#C2410C` | `#FF8A5C` | tint / 主按钮 / 选中 |
| `accentInk` | `#C2410C` | `#FFB08F` | 橙色文字 |
| `accentSoft` | `#FFF1EC` | `#3A2018` | 橙色浅底 |
| `onAccent` | `#FFFFFF` | `#1A0A02` | 橙底文字 |
| `danger` | `#C41C1C` | `#FF453A` | 破坏性 |
| `dangerSoft` | `#FDECEC` | `#2E1817` | 危险浅底 |
| `success` | `#128A4A` | `#30D158` | 状态点 |
| `snackbarBg/Ink` | `#1C1C1E` / `#FFFFFF` | `#F2F2F7` / `#000000` | 轻提示 |

### 2.2 玻璃令牌

| 令牌 | 浅色 | 深色 | 用途 |
| --- | --- | --- | --- |
| `glassSurface` | `#A6FFFFFF` | `#B31C1C1E` | 玻璃卡片 / 浮动栏 |
| `glassSurfaceStrong` | `#D9FFFFFF` | `#D91C1C1E` | 输入框 / 搜索栏 / 选中块 |
| `glassBorder` | `#A6FFFFFF` | `#33FFFFFF` | 高光描边 |
| `glassHighlight` | `#E6FFFFFF` | `#4DFFFFFF` | 内高光 / 渐变起点 |
| `blobA` | `#1FC2410C` | `#40C2410C` | 品牌橙色斑 |
| `blobB` | `#1A0A84FF` | `#330A84FF` | 蓝色斑 |
| `blobC` | `#14FF9F0A` | `#2630D158` | 暖色/绿色斑 |

规则：颜色按语义用；亮/暗/增大对比度下可读；同一颜色只表达同一件事；
橙色主按钮一屏最多一个；深色跟随系统，不提供 App 内外观开关。

---

## 3. 字体

系统无衬线字体（Android 为 Noto Sans CJK），不打包字体；正文 17sp，最小 11sp 仅 Tab 标签。

| 令牌 | 字号 / 行高 | 字重 | 用途 |
| --- | --- | --- | --- |
| `display` | 34 / 41 | Bold | 页面大标题 |
| `title` | 22 / 28 | Bold | Sheet / 空态标题 |
| `headline` | 17 / 22 | SemiBold | 行标题 / 按钮 |
| `body` | 17 / 22 | Regular | 正文 / 消息 / 回复 |
| `bodyStrong` | 17 / 22 | SemiBold | 强调正文 |
| `lead` | 15 / 20 | Regular | 副标题 |
| `caption` | 13 / 18 | Regular | 辅助说明 |
| `meta` | 13 / 18 | Medium | 时间 / 计数 |
| `label` | 11 / 13 | Medium | Tab 标签 |
| `monoNum` | 13 / 18 | SemiBold | 等宽数字 |
| `button` | 17 / 22 | SemiBold | 按钮 |

字号全部用 `sp`；含文字的容器用 `heightIn` / `wrapContent`，支持字体放大不裁切。

---

## 4. 间距、圆角、尺寸

- 页面左右 16dp；分组之间 20dp；间距刻度 4/8/12/16/20/24/32。
- **圆角（v4 加大）**：分组卡片 / 输入卡片 / 弹窗 **28 / 28 / 20**；
  Sheet 顶部 **36**；按钮 **26**；标签 **12**；分段控件轨道 **20**、选中块 **16**；
  搜索栏 **20**；聊天气泡 **24**；浮动栏 **30**；Tab 图标无底色。
- 高度：主按钮 50dp；分组行 ≥44dp（设置行 52dp）；导航行 44dp；
  分段控件 40dp；开关 51×31；搜索栏 42dp；Tab 栏内容 64dp；触控热区 ≥44×44dp。
- 阴影只用于玻璃功能层（浮动栏 18dp、卡片 8dp、弹窗 24dp）；
  内容卡片靠玻璃面 + 高光边区分，不用粗描边。
- 分隔线 1px `border`，左侧缩进 16dp，不穿过卡片圆角。

---

## 5. 组件规范

实现：`ui/components/base/`；玻璃实现集中在 `MpGlass.kt`。

| 组件 | 规范 |
| --- | --- |
| `MpAmbientBackground` | 页面底 + 模糊色斑；API 31+ 用 `Modifier.blur`，低版本径向渐变；内容层包在其内 |
| `mpGlass` / `MpGlassPanel` | 半透明底 + 高光渐变边 + 内高光 + 阴影；只用于功能层 |
| `MpLargeTitleHeader` | 44dp 导航行 + 34sp Bold 大标题 + 可选副标题；返回为 44dp 玻璃圆钮 |
| `MpSectionHeader` | 13sp ink2，左右 16dp，上 20dp / 下 8dp |
| `MpCard` / `MpGroupCard` | 28dp 圆角玻璃卡片；行间 1px 分隔，左侧缩进 16dp |
| `MpListRow` / `MpListValueRow` | 行高 ≥44dp（设置 52dp）；值右侧省略 + chevron；不写解释 subtitle |
| `MpButtonPrimary` | 50dp、26dp 圆角、橙底反色字 + 高光边；按压 0.97；一屏一个 |
| `MpButtonSecondary` | 玻璃面 + tint 文字，50dp / 26dp |
| `MpTextButton` / `MpInlineAction` | 44dp 热区、tint 文字，用于「粘贴/采用/换一批/复制」 |
| `MpTextField` | 28dp 圆角玻璃面（strong）；label 13sp；错误时 1dp 危险色边 |
| `MpSearchField` | 42dp、20dp 圆角玻璃面、放大镜 17dp |
| `MpSegmented` | 40dp 玻璃轨道（20dp 圆角）；选中块 16dp **纯色实底**（浅色纯白 / 深色 surface3），无边框无阴影；选中块用弹簧动画滑动（约 200–250ms） |
| `MpSwitch` | 51×31，开 = accent，关 = surface3，白钮 + 阴影 |
| `MpTag` | 12dp 圆角、22dp 高、11sp Medium；橙底一律深字 |
| `MpQuotaPill` | 30dp 玻璃胶囊 + 状态点 + 13sp ink2 |
| `MpBottomSheet` | 顶部 36dp 圆角、不透明分组底（避免背后文字透出）、内部字段为玻璃面；Cancel / 标题 / Done |
| `MpDialog` | 280dp 宽、20dp 圆角、实底 + 玻璃高光边；标题 + 按钮（无解释正文） |
| `MpEmptyState` | 56dp 灰色符号 + 22sp Bold 标题 + 可选按钮 |
| `MpToast` / `MpSnackbar` | 反色胶囊、13sp，底部 1.8s |
| `MpNavBar` | 悬浮玻璃胶囊（64dp 高、16dp 边距、30dp 圆角）；图标 25dp + 标签 11sp；选中实心 + tint |
| 图标 | Material Symbols；Tab 选中实心、其余描边；与相邻文字同字重 |

---

## 6. 逐屏布局

### 6.1 生成

- 固定品牌/大标题头部：品牌标 + 嘴替 + 配额胶囊；34sp「不知道怎么回？」；不写副标题。
- 场景选择直接是一条分段控件（与历史页「全部 / 只看收藏」同构，不再套标题 + 卡片 + 内层 Box）。
- 滚动表单：场景分段 → 输入卡（label「对方说了什么」+ 粘贴 + 多行输入 + 计数；无占位示例）
  → 意图提示（标题 + 采用）→「语气」卡（回复风格值行 / 表达强度滑杆 / 说话对象值行 /
  补充要求行）→ 3 个示例快捷按钮。
- 底部悬浮玻璃条：唯一主按钮「生成回复」；键盘弹出时随 `imePadding` 上移。
- 风格/对象选择为玻璃 Sheet，Cancel 丢弃草稿、Done 提交；风格最多 5 个。

### 6.2 结果

- 返回玻璃圆钮 + 34sp「回复备选」。
- 对方灰气泡（左）→「为你写了 N 条」→ 推荐/候选橙色气泡（右，24dp 圆角），
  每条 44dp 复制/分享/收藏；失败只显示标题 + 重试；底部悬浮玻璃「换一批」。
- 只纵向滚动，不做横向分页。

### 6.3 历史

- 大标题「历史」+ 清空；玻璃搜索栏；全部/只看收藏分段。
- 按天分组玻璃卡；行 = 风格标签 + 时间 + 原话 1 行 + 回复 2 行 + 收藏/删除/再用一次。
- 删除、清空走 iOS 风格确认弹窗；空态只有 22sp 标题。

### 6.4 对象

- 大标题 + 玻璃「＋」；分组玻璃卡：首字头像、姓名、关系、语气；tap 打开编辑 Sheet。
- 编辑 Sheet：Cancel / 标题 / Save；称呼必填；底部删除档案 → 确认弹窗。
- 不写页面副标题、footer 或表单示例占位。

### 6.5 设置

- 大标题「设置」+ 7 个分组玻璃卡：额度、会员、AI 服务、通知、隐私、数据、关于。
- 29×29 彩色图标底（额度橙 / AI 蓝 / 通知红 / 隐私绿 / 数据与关于灰）；行 52dp。
- AI 配置只保留一行「AI 服务」（值为模型名），点开统一 Sheet：三个字段 + Cancel/Done。
  不再分别用「接口地址」「API Key 与模型」两行打开同一份表单。
- 开关、权限、确认弹窗、更新检查行为不变。

---

## 7. 动效

- 状态变化必须有过渡：分段选中块用弹簧滑动（200–250ms）、强度滑杆的轨道与圆钮
  用弹簧跟随档位变化、开关 150ms；点击/拖动实时响应，动画不阻塞操作。
- 按压反馈：0.97 缩放 + 150ms 恢复；**禁止** Material 默认深色矩形 ripple，
  玻璃卡片与列表行上只允许轻微缩放/透明度/细描边反馈。
- 轻反馈：复制/收藏/生成成功 = 1.8s Toast + 轻 haptic。
- 不做滚动视差、循环装饰；尊重系统「移除动画」，关闭后功能不变。

---

## 8. 可访问性

- 正文 17sp，最小 11sp 仅 Tab 标签；不用 Light 字重。
- 正文对比度 ≥4.5:1；玻璃面上的文字使用 ink/ink2，不直接压在光斑上。
- 可点目标 ≥44×44dp；图标按钮有无障碍描述；颜色不单独传达状态。
- 支持字体缩放（150% 实测不裁切）；读屏语义：行=按钮、开关 Role.Switch、进度条有范围信息。
- 跟随系统亮暗，无 App 内外观开关。

---

## 9. 文案规则：零解释小字

- 禁止：页面副标题、分组 footer、设置行 subtitle、空态副标题、Sheet 说明段、
  弹窗解释正文、AI/离线状态说明、推荐理由、风格 tagline、帮助/自查提示、
  “例如：…”占位示例、隐私/会员/重置规则说明。
- 只保留：页面/分组/字段名称、按钮文字、用户内容与数据、必要状态值
  （次数/计数/时间/版本/构建号）、极短错误提示（只说哪里错）。
- 交付前逐屏检查删除，不询问；用户明确要求解释文案时例外。

---

## 10. 实现映射

| 层 | 目录 |
| --- | --- |
| 令牌 | `ui/theme/Color.kt`、`Type.kt`、`Shape.kt`、`Dimens.kt`、`Motion.kt`、`Theme.kt` |
| 玻璃 / 背景 | `ui/components/base/MpGlass.kt`（`MpAmbientBackground`、`mpGlass`、`MpGlassPanel`） |
| 通用组件 | `ui/components/base/`（大标题、列表、按钮、输入、分段、开关、Sheet、Alert、Tab 栏等） |
| 页面组件 | `ui/components/{generate,reply,history,persona,settings}/` |
| 页面 | `ui/screens/` |
| 组合根 / 导航 | `ui/AppRoot.kt`、`ui/Tab.kt` |
| 品牌资源 | `res/drawable/ic_launcher_foreground.xml`、`ic_launcher_monochrome.xml`、`ic_notification.xml` |

---

## 11. Android 限制说明

Android 没有系统级实时背景模糊。v4 的毛玻璃观感由
「模糊环境色斑 + 半透明功能层 + 高光描边」组合实现；Sheet 容器使用不透明分组底，
保证背后文字不会透出干扰阅读。这与 HIG `liquid-glass.md` 对 Android 的跨平台建议一致。
