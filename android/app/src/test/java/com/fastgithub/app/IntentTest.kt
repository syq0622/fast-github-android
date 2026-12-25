package com.fastgithub.app

import com.fastgithub.app.data.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 口语改写只做词典替换，不改写就必须保持原话 */
class IntentTest {

    @Test
    fun phoneDownloader() {
        val r = Intent.of("能装手机的下载器")
        assertEquals("download manager apk android", r.q)
        assertTrue(r.rewritten.contains("download"))
    }

    @Test
    fun englishKept() {
        val r = Intent.of("android player")
        assertEquals("android player", r.q)
        assertEquals("", r.rewritten)
    }

    @Test
    fun pureChineseUnknownKept() {
        val r = Intent.of("看不懂的东西")
        assertEquals("看不懂的东西", r.q)
        assertEquals("", r.rewritten)
    }

    @Test
    fun relaxDropsQualifiers() {
        assertEquals("download manager", Intent.relax("download manager stars:>100 language:Kotlin"))
    }
}
