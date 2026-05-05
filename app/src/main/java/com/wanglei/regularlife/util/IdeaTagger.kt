package com.wanglei.regularlife.util

/**
 * 关键字词典分类：对灵感内容做子串匹配，最多返回 2 个 tag。
 * mapOf 保留插入顺序，词典顺序即优先级：工作 > 生活 > 学习 > TODO > 健康。
 */
object IdeaTagger {

    private val dictionary: Map<String, List<String>> = mapOf(
        "工作" to listOf("会议", "项目", "bug", "pr", "邮件", "需求", "代码", "评审"),
        "生活" to listOf("买", "吃", "家", "房", "租", "账单", "水电", "快递"),
        "学习" to listOf("书", "课程", "论文", "学", "教程", "文档", "练习"),
        "TODO" to listOf("todo", "待办", "要做", "记得", "别忘", "稍后"),
        "健康" to listOf("跑步", "健身", "医院", "药", "体检", "睡眠", "运动")
    )

    fun suggestTags(content: String): List<String> {
        if (content.isBlank()) return emptyList()
        val lower = content.lowercase()
        val matched = mutableListOf<String>()
        for ((tag, keywords) in dictionary) {
            if (keywords.any { lower.contains(it) }) {
                matched += tag
                if (matched.size == 2) break
            }
        }
        return matched
    }
}
