package com.kingzcheung.xime.service

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.kingzcheung.xime.settings.InputLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #648 建议语言（imeHintLocales）的匹配：第一个开着也能用的语言才算数，zh-Hant、zh-CN 都算中文。 */
class EditorHintLocalesTest {
    private val enabled = setOf(InputLanguage.CHINESE, InputLanguage.ENGLISH, InputLanguage.JAPANESE)

    @Test fun firstUsableLanguageInTheListWins() {
        assertEquals(InputLanguage.JAPANESE, EditorHintLocales.firstLanguage(
            listOf(Locale.forLanguageTag("ja-JP"), Locale.forLanguageTag("en-US")), enabled))
        assertEquals(InputLanguage.CHINESE, EditorHintLocales.firstLanguage(
            listOf(Locale.forLanguageTag("zh-Hant-TW"), Locale.forLanguageTag("en")), enabled))
        assertEquals(InputLanguage.ENGLISH, EditorHintLocales.firstLanguage(
            listOf(Locale.forLanguageTag("und"), Locale.forLanguageTag("en-GB")), enabled))
    }

    @Test fun unsupportedOrDisabledLanguagesAreSkipped() {
        // 韩语没开、未标注语言不支持：都不算，沿用当前语言（null）。
        assertNull(EditorHintLocales.firstLanguage(
            listOf(Locale.forLanguageTag("ko-KR"), Locale.forLanguageTag("und-Zzzz")), enabled))
        // 列表后面还有开着的语言时用后面的。
        assertEquals(InputLanguage.ENGLISH, EditorHintLocales.firstLanguage(
            listOf(Locale.forLanguageTag("ko-KR"), Locale.forLanguageTag("en")), enabled))
        assertNull(EditorHintLocales.firstLanguage(emptyList(), enabled))
    }

    /** 密码、数字、网址这类用途定死的框不听建议：只对普通文本框生效。 */
    @Test fun hintsApplyToPlainTextFieldsOnly() {
        fun text(type: Int) = EditorInfo().apply {
            inputType = type
            packageName = "fixture.invalid"
        }
        assertTrue(EditorHintLocales.applies(text(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)))
        assertTrue(EditorHintLocales.applies(text(InputType.TYPE_CLASS_TEXT)))
        assertFalse(EditorHintLocales.applies(null))
        for (type in listOf(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_CLASS_PHONE, InputType.TYPE_CLASS_NUMBER)) {
            assertFalse(EditorHintLocales.applies(text(type)))
        }
    }
}
