package com.linernotes.app.core.lyric

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAnnotationCuratorTest {

    @Test
    fun testIsAlreadyChinese_detectsChineseAndIgnoresCredits() {
        val pureChinese = "窗外的麻雀，在电线杆上多嘴\n你说这一句，很有夏天的感觉"
        assertTrue(AiAnnotationCurator.isAlreadyChinese(pureChinese))

        // English lyrics with Chinese NetEase production credits must NOT be treated as Chinese
        val englishWithCredits = """
            作词 : Kendrick Lamar
            作曲 : Sounwave / Jack Antonoff
            音频工程师 : Jonathan Turner
            [00:12.34] Everything them say about me is true
            [00:16.50] I'm a finesseer, I'm a believer
        """.trimIndent()
        assertFalse(AiAnnotationCurator.isAlreadyChinese(englishWithCredits))
    }

    @Test
    fun testIsAlreadyChinese_rejectsShortJapaneseAndKoreanWithKanji() {
        assertFalse(AiAnnotationCurator.isAlreadyChinese("桜の季節"))
        assertFalse(AiAnnotationCurator.isAlreadyChinese("東京の夜"))
        assertFalse(AiAnnotationCurator.isAlreadyChinese("夢を叶える"))
        assertFalse(AiAnnotationCurator.isAlreadyChinese("사랑의 記憶"))
    }

    @Test
    fun testIsProductionCreditLine() {
        assertTrue(AiAnnotationCurator.isProductionCreditLine("[00:01.00] 作词 : 方文山"))
        assertTrue(AiAnnotationCurator.isProductionCreditLine("Produced by: Jack Antonoff"))
        assertFalse(AiAnnotationCurator.isProductionCreditLine("[00:15.00] I want you to stay"))
    }
}
