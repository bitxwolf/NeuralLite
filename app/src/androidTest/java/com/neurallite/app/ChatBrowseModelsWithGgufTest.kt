package com.neurallite.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.neurallite.app.models.ModelCatalog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ChatBrowseModelsWithGgufTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun modelSelectorSheetBrowseModelsWorksWhenGgufExistsOnDisk() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelsDir = context.getExternalFilesDir("models") ?: File(context.filesDir, "models")
        if (!modelsDir.exists()) modelsDir.mkdirs()

        val model = ModelCatalog.models.first()
        val dummyFile = File(modelsDir, ModelCatalog.getFileName(model))
        val preExisted = dummyFile.exists()
        if (!preExisted) {
            val bytes = ByteArray(32).apply {
                this[0] = 'G'.code.toByte()
                this[1] = 'G'.code.toByte()
                this[2] = 'U'.code.toByte()
                this[3] = 'F'.code.toByte()
            }
            dummyFile.writeBytes(bytes)
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("Load ${model.displayName} (${model.quantization})")
                        .fetchSemanticsNodes()
                        .isNotEmpty()
                }
                composeRule.onNodeWithText("Select Model").performClick()
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    composeRule.onAllNodesWithText("Local Chat Model").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText(model.displayName).assertIsDisplayed()
                composeRule.onNodeWithText("Browse Models").assertIsDisplayed().performClick()

                composeRule.waitUntil(timeoutMillis = 5_000) {
                    composeRule.onAllNodesWithText("Model Storage").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Model Storage").assertIsDisplayed()
            }
        } finally {
            if (!preExisted && dummyFile.exists()) {
                dummyFile.delete()
            }
        }
    }
}
