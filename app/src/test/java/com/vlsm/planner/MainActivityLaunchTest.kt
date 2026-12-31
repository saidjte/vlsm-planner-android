package com.vlsm.planner

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Smoke test de lancement : démarre la vraie MainActivity (AppCompatActivity +
 * thème AppCompat + ressources réelles) sous Robolectric. Reproduit la classe
 * de crash « au lancement » (thème, ressources, composition) sans appareil.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityLaunchTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    /** Fige l'aurora avant le lancement : l'animation infinie bloquerait l'idleness. */
    private val freezeAuroraRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                ApplicationProvider.getApplicationContext<Context>()
                    .getSharedPreferences("glass_settings", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("aurora_animate", false)
                    .commit()
                base.evaluate()
            }
        }
    }

    @get:Rule
    val chain: RuleChain = RuleChain
        .outerRule(freezeAuroraRule)
        .around(composeRule)

    @Test
    fun appLaunchesAndShowsDefaultPlan() {
        composeRule.waitForIdle()
        // Le champ CIDR par défaut est affiché -> la composition a réussi.
        composeRule.onNodeWithText("192.168.10.0/24").assertExists()
        // L'en-tête de section est rendu (ressources + Cairo OK).
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.section_base_network)
        ).assertExists()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun capturesPhoneScreenshot() {
        composeRule.waitForIdle()
        captureTo("/tmp/vlsm_phone.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-night")
    fun capturesPhoneDarkScreenshot() {
        composeRule.waitForIdle()
        captureTo("/tmp/vlsm_phone_dark.png")
    }

    private fun captureTo(path: String) {
        var bitmap: android.graphics.Bitmap? = null
        composeRule.activity.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888
            )
            view.draw(android.graphics.Canvas(bmp))
            bitmap = bmp
        }
        val out = File(path)
        out.outputStream().use {
            (bitmap ?: error("capture échouée"))
                .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        assert(out.length() > 0) { "screenshot vide" }
    }

    @Test
    fun capturesScreenshot() {
        composeRule.waitForIdle()
        captureTo("/tmp/vlsm_screen.png")
    }
}
