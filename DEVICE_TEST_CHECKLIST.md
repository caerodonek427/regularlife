# 真机测试清单 · 语音录入 & Widget

> 目标：逐项划掉即代表该通路闭环。失败项记录到「异常记录」节。

## 测试设备

- 荣耀 Magic7 AMM-AN00 · Magic OS / Android 16
- OPPO PGX110 · ColorOS V15 / Android 15（2026-04-21 加入）

## 0. 前置

- [x] `./gradlew :app:installDebug` 安装到测试机
- [x] 首次启动授予通知权限 + SCHEDULE_EXACT_ALARM（dumpsys 确认 POST_NOTIFICATIONS + USE_EXACT_ALARM 均 granted）
- [x] 桌面添加「规律生活 · 今日任务」服务卡片（Magic OS 路径：双指捏合 → 服务卡片）

---

## 1. 应用内麦克风（依赖 ROM 是否注册 `ACTION_RECOGNIZE_SPEECH`）

**前置自检**：`adb shell cmd package query-activities -a android.speech.action.RECOGNIZE_SPEECH`
- 无输出 → App 自动隐藏麦克风图标（走 §1.0 兜底路径），下列 1.1–1.5 跳过
- 有输出 → 继续 1.1–1.5

已知结果：
- ColorOS V15 (PGX110)：无 → 图标隐藏 ✅（2026-04-21 验）
- Magic OS / Android 16 (Magic7)：待测

在编辑页标题字段尾部麦克风按钮（仅在有识别器时出现）：

| 用例 | 说句话 | 期望 |
|------|--------|------|
| 1.0 | 机型无 RECOGNIZE_SPEECH resolver | 标题/灵感输入框均不显示麦克风图标 |
| 1.1 | "明天早上8点开会" | 标题=开会，时间=明早 08:00 |
| 1.2 | "每周一三五晚上9点跑步" | 标题=跑步，重复=WEEKLY，周一三五 21:00 |
| 1.3 | "每月1号交房租" | 标题=交房租，重复=MONTHLY，下月 1 号 |
| 1.4 | "下周三下午3点面试" | 标题=面试，时间=下周三 15:00 |
| 1.5 | 标题已有文字时说话 | 识别结果追加到备注，不覆盖标题 |

## 2. 系统分享（跨 OEM 通用兜底）

| 用例 | 操作 | 期望 |
|------|------|------|
| 2.1 | 浏览器选中"明天8点体检" → 分享 → 规律生活 | 打开编辑页，标题="体检"，时间=明早 08:00 |
| 2.2 | 微信长按消息 → 更多 → 分享 → 规律生活 | 同上 |
| 2.3 | 便签选中文本 → 分享 → 规律生活 | 同上 |

## 3. 语音助手「打开 App」（五家 OEM A 档零配置）

对着助手说 **"打开规律生活"**：

| 设备类型 | 助手 | 期望 |
|---------|------|------|
| 3.1 小米/Redmi（HyperOS） | 小爱同学 | App 冷启动到任务列表 |
| 3.2 荣耀（Magic OS） ✅ | YOYO | dumpsys 确认 launchedFromPackage=com.hihonor.magicvoice |
| 3.3 华为（HarmonyOS，Android-based） | 小艺 | 同上 |
| 3.4 OPPO（ColorOS） | 小布 Breeno | 同上 |
| 3.5 vivo（OriginOS） | Jovi | 同上 |
| 3.6 Pixel/原生（海外） | Google Assistant | "Open Regular Life" 启动 |

## 4. Google Assistant BII（可选，B 档）

需 Google 账号 + Assistant 设为系统助手：

- [ ] "Hey Google, create a reminder in Regular Life to call mom at 8pm tomorrow"
- [ ] 命中 `actions.intent.CREATE_REMINDER` 并拉起编辑页预填（若 Google 当下策略走 Keep/Tasks 则视为已知降级，不阻塞）

## 5. 自定义 ACTION_VOICE_CREATE（开发者/未来 OEM 用）

ADB 模拟 OEM 技能平台投送的 Intent：

```bash
adb shell am start \
  -a com.wanglei.regularlife.ACTION_VOICE_CREATE \
  --es title "吃药" \
  --es date "2026-04-21" \
  --es time "08:00"
```

- [x] 自动打开编辑页，标题=吃药，时间=2026-04-21 08:00

## 6. Widget 自动刷新（本轮新增）

桌面放一个今日小组件，App 内做以下操作，**不手动刷新桌面**：

| 用例 | 操作 | 期望桌面变化 |
|------|------|--------------|
| 6.1 | 新建一条今天的任务 | Widget 立刻出现 |
| 6.2 | 长按/滑动完成一条 | Widget 立刻消失或打勾 |
| 6.3 | 删除一条 | Widget 立刻消失 |
| 6.4 | 关闭开关（toggleEnabled off） | Widget 立刻消失 |
| 6.5 | 编辑页改标题保存 | Widget 立刻更新 |

## 7. 冷启动 + 热启动外部 Intent

- [x] App 在后台时 ACTION_VOICE_CREATE → `onNewIntent` 消费（am start 打出 "brought to the front"，编辑页切到新参数）
- [x] App force-stop 后 ACTION_VOICE_CREATE → 冷启动，编辑页预填

---

## 本轮结论（2026-04-20）

**通过**：§0 前置 / §3.2 YOYO / §5 ADB ACTION_VOICE_CREATE / §7.1 热启动 onNewIntent / §7.2 冷启动

**挂起（后续继续）**：
- §1 应用内麦克风
- §2 系统分享
- §6 Widget 自动刷新
- §3.1 / §3.3 / §3.4 / §3.5 / §3.6 需对应品牌真机

## 增补（2026-04-21 · OPPO PGX110）

- ✅ §1.0 兜底通过：ColorOS V15 上 `ACTION_RECOGNIZE_SPEECH` 无 resolver，编辑页 + 灵感输入框均自动隐藏麦克风图标，不再弹"该机型不支持语音输入"的死 Toast
- 代码侧：`VoiceInput.kt` 新增 `rememberVoiceRecognitionAvailable()`，`TaskEditScreen` / `IdeaCaptureSheet` 的 `trailingIcon` 条件渲染
- 用户在 ColorOS 上录入走软键盘自带麦克风（百度输入法 OPPO 版 `com.baidu.input_oppo` 的 IME 路径）
- 后续可在 PGX110 上继续补测 §3.4 小布「打开规律生活」

## 增补（2026-04-21 · Magic7 AMM-AN00 / Magic OS / Android 16）

### ✅ §1 应用内麦克风真路径
`query-activities -a android.speech.action.RECOGNIZE_SPEECH` 命中 `com.google.android.tts / GoogleTTSActivity`。编辑页麦克风图标正常出现，点击拉起 Google 语音识别 UI，识别返回文案 OK。

### ✅ Fix #39 禁用任务可见性回归
关闭任务 Switch 后，任务仍出现在「今天」/「全部」Tab，整卡 alpha=0.55 + 右上「已暂停」灰 chip；点击能进编辑页；重新开启 Switch 恢复正常。`TaskDao.observeActive / observeToday` 移除 `isEnabled = 1`，`findAllActive`（Scheduler 路径）保持原约束。

### ✅ MagicOS 保活 #37 端到端回归（默认策略无手动放行）
操作：App 内建 +25 秒任务 → Home 切后台 → 锁屏 → 放下。

结果：准时响铃 + 震动。logcat 关键信号：
```
04-21 10:09:00.013 D/AlarmReceiver: trigger task=18 title=just test
04-21 10:09:00.043 D/VibrationService: vibrate loop start
04-21 10:09:15.040 D/VibrationService: vibrate stop
```

dumpsys 三连验证（新建任务后立刻采样）：
- `dumpsys alarm`：新任务注册成功，`exactAllowReason=policy_permission flags=0x3`，`idle-options` 里 `backgroundActivityAllowed=2`（走 setAlarmClock 白名单路径）
- `dumpsys activity services`：`ReminderForegroundService isForeground=true foregroundId=9001 types=0x40000000(SPECIAL_USE)`
- `dumpsys jobscheduler`：`RescheduleWorker TIME=+14m35s354ms EXTRA_IS_PERIODIC=true`（15 分钟周期 Job 已排期）

**结论**：Magic OS 默认策略下 2-3 分钟窗口内无需用户手动放行即可响铃。长后台/跨 idle 场景仍建议引导用户走 `MAGICOS_POWER_EXEMPT.md` 四开关。

## 异常记录

| 日期 | 设备 | 用例号 | 现象 | 日志关键字 |
|------|------|--------|------|-----------|
|      |      |        |      |           |
