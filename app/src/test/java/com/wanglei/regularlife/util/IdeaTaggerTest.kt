package com.wanglei.regularlife.util

import org.junit.Assert.assertEquals
import org.junit.Test

class IdeaTaggerTest {

    @Test
    fun `明天开个会讨论项目 命中工作`() {
        assertEquals(listOf("工作"), IdeaTagger.suggestTags("明天开个会讨论项目"))
    }

    @Test
    fun `买菜回家做饭 命中生活`() {
        assertEquals(listOf("生活"), IdeaTagger.suggestTags("买菜回家做饭"))
    }

    @Test
    fun `要读完这本书然后去跑步 命中学习和健康`() {
        // 词典顺序优先: 学习 > 健康
        assertEquals(listOf("学习", "健康"), IdeaTagger.suggestTags("要读完这本书然后去跑步"))
    }

    @Test
    fun `todo 写 PR review 命中工作和 TODO`() {
        assertEquals(listOf("工作", "TODO"), IdeaTagger.suggestTags("todo: 写PR review"))
    }

    @Test
    fun `BUG 需要修 大小写不敏感`() {
        assertEquals(listOf("工作"), IdeaTagger.suggestTags("BUG需要修"))
    }

    @Test
    fun `今天天气真好 无命中`() {
        assertEquals(emptyList<String>(), IdeaTagger.suggestTags("今天天气真好"))
    }

    @Test
    fun `空串 返回空`() {
        assertEquals(emptyList<String>(), IdeaTagger.suggestTags(""))
    }

    @Test
    fun `空白串 返回空`() {
        assertEquals(emptyList<String>(), IdeaTagger.suggestTags("  "))
    }
}
