package br.com.pocketquiz

import br.com.pocketquiz.ui.i18n.UiTranslations
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLocalizationTest {
    @Test fun languagesUseStablePreferenceCodes() {
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromCode("other"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es"))
    }

    @Test fun staticUiLabelsTranslateToEnglishAndSpanish() {
        assertEquals("Settings", UiTranslations.translate("Configurações", AppLanguage.ENGLISH))
        assertEquals("Configuración", UiTranslations.translate("Configurações", AppLanguage.SPANISH))
        assertEquals("Manage question banks", UiTranslations.translate("Gerenciar bancos de questões", AppLanguage.ENGLISH))
        assertEquals("Gestionar bancos de preguntas", UiTranslations.translate("Gerenciar bancos de questões", AppLanguage.SPANISH))
    }

    @Test fun translatedStatisticsKeepNumbersAndOriginalQuestionText() {
        assertEquals("4 bank(s) · 250 questions", UiTranslations.translate("4 banco(s) · 250 questões", AppLanguage.ENGLISH))
        assertEquals("Página 2 de 6", UiTranslations.translate("Página 2 de 6", AppLanguage.SPANISH))
        val text = "Qual é a fórmula para a área do círculo?"
        assertEquals(text, UiTranslations.translate(text, AppLanguage.ENGLISH))
        assertEquals(text, UiTranslations.translate(text, AppLanguage.SPANISH))
        assertEquals("Configurações", UiTranslations.translate("Configurações", AppLanguage.PORTUGUESE))
    }

    @Test fun newlyAddedUiLabelsAndDynamicTemplatesTranslateCleanly() {
        assertEquals("No topic", UiTranslations.translate("Sem tema", AppLanguage.ENGLISH))
        assertEquals("Sin tema", UiTranslations.translate("Sem tema", AppLanguage.SPANISH))
        assertEquals("Annulled question", UiTranslations.translate("Questão anulada", AppLanguage.ENGLISH))
        assertEquals("Pregunta anulada", UiTranslations.translate("Questão anulada", AppLanguage.SPANISH))
        assertEquals(
            "4/5 correct · 02:10 · 04/12 10:00",
            UiTranslations.translate("4/5 acertos · 02:10 · 04/12 10:00", AppLanguage.ENGLISH)
        )
        assertEquals(
            "4/5 aciertos · 02:10 · 04/12 10:00",
            UiTranslations.translate("4/5 acertos · 02:10 · 04/12 10:00", AppLanguage.SPANISH)
        )
    }
}
