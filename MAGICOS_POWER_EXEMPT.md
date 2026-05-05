# Magic OS 省电策略放行（修复"到点不响铃"）

## 根因

Magic OS 的 iAware 后台管控会在 App 切后台几秒后把进程**冻结/清理**，导致：

- `AlarmManager.setAlarmClock` 注册的精准闹钟被**系统回收**
- 即便闹钟能触发，BroadcastReceiver 所在进程已被 freeze，`goAsync()` 协程跑不起来，通知弹不出来
- 重启手机后 `BootReceiver` 也可能被系统延迟调度，过久导致任务已过期

## 症状自检（都是日志铁证）

- `adb logcat` 出现 `I/ActivityManager: freezing <pid> com.wanglei.regularlife`
- `adb shell dumpsys alarm | grep regularlife` **无输出**（闹钟未注册或已被回收）
- `Permission Denial: ... not exported from uid 10317`（尝试 ADB 触发 AlarmReceiver 时，这行是正常的，不是问题）

## 手机上要开的 4 个开关

### 1. 电池 → 应用启动管理 / 启动项

设置 → 电池 → 启动项管理 → 找「规律生活」→ 关闭"自动管理"→ 手动全部打开：
- ✅ 允许自启动
- ✅ 允许关联启动
- ✅ 允许后台活动

### 2. 电池 → 耗电详情 → 忽略电池优化

设置 → 电池 → 更多电池设置 → 忽略电池优化 → 所有应用 → 找「规律生活」→ **允许**

### 3. 通知 → 锁屏通知 + 横幅

设置 → 通知 → 规律生活：
- ✅ 允许通知
- ✅ 允许锁屏通知
- ✅ 允许横幅通知
- ✅ 重要提醒 / 紧急提醒渠道 → 开声音和震动

### 4. 受保护应用 / 内存加速白名单

设置 → 应用 → 应用管理 → 规律生活 → 省流量管理 / 后台冻结 → **关闭冻结**

或在手机管家里把「规律生活」加入"受保护应用"白名单。

## 验证放行是否生效

1. App 内建一条任务，时间设为**现在 +2 分钟**
2. 按 Home 切后台，锁屏
3. 等 2 分钟，应弹通知 + 响铃 + 震动

如果仍不响：

```bash
# 1. 确认闹钟已注册
adb shell "dumpsys alarm | grep regularlife"
# 期望：看到类似 "Alarm..."+ triggerAt 时间戳

# 2. 确认没被冻结
adb logcat | grep -iE "freezing.*regularlife|frozen"
# 期望：无输出

# 3. 到点后确认 AlarmReceiver 跑了
adb logcat | grep AlarmReceiver
# 期望："trigger task=X title=Y"
```

## 长期加固（代码层）

1. ✅ App 首次启动引导用户手动点开上述四个开关 — `DismissibleBanner` + `isBackgroundGuideDismissed` (2026-04-20)
2. ✅ `RescheduleWorker` 从每天改为每 15 分钟兜底补单 (2026-04-20)
3. ✅ 新增 `ReminderForegroundService` + `foregroundServiceType=specialUse` 持续保活，降低被冻结概率 (2026-04-20)
4. 关键渠道用 `IMPORTANCE_HIGH` + `CATEGORY_ALARM`（已做）
5. URGENT 优先级已用 `setFullScreenIntent`（已做）

**真正解决仍需用户在系统设置里手动放行**——这是所有国产 ROM 上第三方提醒类 App 的通病，代码侧只能缓解概率。
