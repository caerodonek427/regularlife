# 语音助手集成说明

## 当前可用的三条路径

### 1. 应用内麦克风（零门槛，全 ROM 可用）
- 新建任务 → 标题右侧麦克风图标 → 调起系统 `RecognizerIntent`
- 说 "明天早上8点开会" → `NaturalTimeParser` 自动解析标题+时间+重复
- 已填标题后继续按麦克风 → 追加到备注

### 2. 系统分享（ACTION_SEND text/plain）
- 任意 App（浏览器、备忘录、微信选中文本、语音助手的"复制/分享"）→ 分享到"规律生活"
- App 入口自动解析文本并跳到预填编辑页

### 3. 五家助手"打开 App"兜底
所有助手都能按 app label `规律生活` 启动 App：
- 小米 **小爱同学**："打开规律生活"
- 华为/荣耀 **YOYO**："打开规律生活"
- OPPO **小布**："打开规律生活"
- vivo **Jovi**："打开规律生活"
- **Google Assistant**：声明了 `actions.intent.CREATE_REMINDER` capability（`res/xml/shortcuts.xml`），说 "Create a reminder in Regular Life"

## 后置：OEM 开放平台"自定义技能"

要让助手直接识别 "**用规律生活提醒我明天8点开会**" 并预填数据，需要在各家开放平台登记技能：

| 厂商 | 平台 | 要求 |
|------|------|------|
| 小米 | xiaoai.mi.com | 开发者资质 + 技能 JSON 审核 + 签名匹配 |
| 华为/荣耀 | AppGallery Connect / HiAI | AGC 账号 + 意图框架 JSON |
| OPPO | open.breeno.oppo.com | OPPO 开放平台 + 技能审核 |
| vivo | dev.vivo.com.cn | vivo 开发者平台 + 技能审核 |

统一对接点已经在 Manifest 中预留好：

```
action = com.wanglei.regularlife.ACTION_VOICE_CREATE
extras:
  title (String) - 提醒标题
  date  (String) - 日期自然语言（可空）
  time  (String) - 时间自然语言（可空）
```

未来接入时，只需把 OEM 技能 JSON 的 intent 映射到上述 action+extras 即可，无需改 App 代码。

## 核心文件速查

- `util/NaturalTimeParser.kt` — 中文短语解析
- `MainActivity.kt:extractDraft` — 外部 Intent → ParsedDraft
- `ui/nav/Navigation.kt:Routes.EDIT_NEW_DRAFT` — 预填路由
- `ui/edit/TaskEditScreen.kt:voiceLauncher` — 应用内麦克风
- `AndroidManifest.xml` — ACTION_SEND + ACTION_VOICE_CREATE intent-filter
- `res/xml/shortcuts.xml` — Google App Actions capability
