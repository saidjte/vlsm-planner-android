package com.vlsm.planner

import com.vlsm.planner.ui.lang.LanguageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Exigence produit : les nombres s'affichent en chiffres latins 0123456789
 * dans toutes les langues — y compris l'arabe, qui utilise par défaut des
 * chiffres arabes-orientaux (٠١٢٣). L'app applique le tag BCP 47
 * « ar-u-nu-latn » (arabe + numérotation latine) : ces tests valident le
 * mécanisme sur la JVM, identique à l'ICU d'Android.
 */
class LatinDigitsTest {

    @Test
    fun `le tag ar-u-nu-latn produit des chiffres latins pour les entiers`() {
        val arLatn = Locale.forLanguageTag(LanguageManager.LATIN_DIGITS_ARABIC)
        // La langue reste « ar » : ressources values-ar + mise en page RTL.
        assertEquals("ar", arLatn.language)
        assertEquals("latn", arLatn.getUnicodeLocaleType("nu"))
        assertEquals("1024", String.format(arLatn, "%d", 1024))
        assertEquals("65536", String.format(arLatn, "%d", 65536))
    }

    @Test
    fun `les pourcentages utilises par la jauge restent en chiffres latins`() {
        // Le tag latn force les chiffres ; le séparateur décimal suit le CLDR.
        val formatted = String.format(
            Locale.forLanguageTag(LanguageManager.LATIN_DIGITS_ARABIC), "%.1f", 75.5
        )
        assertTrue("chiffres latins attendus dans « $formatted »", formatted.startsWith("75"))
        // Formateurs explicites de l'app (jauge, PDF, CSV) : Locale.US.
        assertEquals("75.5", "%.1f".format(Locale.US, 75.5))
        assertEquals("75.50", "%.2f".format(Locale.US, 75.5))
    }

    @Test
    fun `needsLatinDigits detecte l'arabe simple et epargne le tag latn`() {
        assertTrue(LanguageManager.needsLatinDigits(Locale.forLanguageTag("ar")))
        assertTrue(LanguageManager.needsLatinDigits(Locale.forLanguageTag("ar-EG")))
        assertFalse(LanguageManager.needsLatinDigits(Locale.forLanguageTag("ar-u-nu-latn")))
        assertFalse(LanguageManager.needsLatinDigits(Locale.forLanguageTag("ar-SA-u-nu-latn")))
        assertFalse(LanguageManager.needsLatinDigits(Locale.FRENCH))
        assertFalse(LanguageManager.needsLatinDigits(Locale.JAPAN))
    }
}
