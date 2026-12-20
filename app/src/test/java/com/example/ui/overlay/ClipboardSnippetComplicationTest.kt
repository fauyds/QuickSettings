package com.example.ui.overlay

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
import com.example.model.ClipboardSnippetComplicationConfig
import com.example.model.ClipboardSnippetIcon
import com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.isClipboardSnippetComplicationId
import com.example.model.isMultiInstanceSupportedComplication
import com.example.model.nextComplicationInstanceId
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.ClipboardSnippetMicroContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ClipboardSnippetComplicationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clipboardSnippet_multiInstanceIdsStorageCopyAndPortableJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        assertTrue(COMP_CLIPBOARD_SNIPPET_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertTrue(isMultiInstanceSupportedComplication(COMP_CLIPBOARD_SNIPPET_BASE_ID))
        assertTrue(isClipboardSnippetComplicationId("comp_clipboard_snippet__inst_2"))

        val nextId = nextComplicationInstanceId(
            baseId = COMP_CLIPBOARD_SNIPPET_BASE_ID,
            existingIds = setOf(COMP_CLIPBOARD_SNIPPET_BASE_ID, "comp_clipboard_snippet__inst_1")
        )
        assertEquals("comp_clipboard_snippet__inst_2", nextId)

        val inst1 = "comp_clipboard_snippet__inst_1"
        val inst2 = "comp_clipboard_snippet__inst_2"
        ComplicationDataHub.ensureMultiInstanceInitialized(inst1)
        ComplicationDataHub.ensureMultiInstanceInitialized(inst2)

        ComplicationDataHub.updateClipboardSnippetConfig(inst1) {
            ClipboardSnippetComplicationConfig(
                title = "Work Email",
                snippetText = "alex@company.example",
                maskPreview = false,
                iconId = ClipboardSnippetIcon.EMAIL.id,
                customAccentColorArgb = 0xFF00639B.toInt(),
                showToastOnCopy = false
            )
        }
        ComplicationDataHub.updateClipboardSnippetConfig(inst2) {
            ClipboardSnippetComplicationConfig(
                title = "Door PIN",
                snippetText = "9842-SECRET",
                maskPreview = true,
                iconId = ClipboardSnippetIcon.KEY.id,
                customAccentColorArgb = 0xFFC2185B.toInt(),
                showToastOnCopy = false
            )
        }

        val snap = ComplicationDataHub.snapshot.value
        assertEquals("Work Email", snap.clipboardSnippetFor(inst1).title)
        assertEquals("alex@company.example", snap.clipboardSnippetFor(inst1).snippetText)
        assertEquals("Door PIN", snap.clipboardSnippetFor(inst2).title)
        assertEquals("••••••••", snap.clipboardSnippetFor(inst2).previewLine)
        assertNotEquals(snap.clipboardSnippetFor(inst1).snippetText, snap.clipboardSnippetFor(inst2).snippetText)

        // Single-tap copy places text on Android ClipboardManager and flags instanceId as copied
        assertTrue(ComplicationDataHub.copyClipboardSnippet(context, inst1))
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("alex@company.example", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertTrue(inst1 in ComplicationDataHub.clipboardCopiedIds.value)

        // Portable JSON export & import round-trip preserves independent instances
        val portableJson = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.deleteComplicationInstanceData(inst1)
        ComplicationDataHub.deleteComplicationInstanceData(inst2)
        assertEquals("", ComplicationDataHub.snapshot.value.clipboardSnippetFor(inst1).snippetText)

        ComplicationDataHub.importPortableLayoutJson(context, portableJson)
        val restored = ComplicationDataHub.snapshot.value
        assertEquals("Work Email", restored.clipboardSnippetFor(inst1).title)
        assertEquals("alex@company.example", restored.clipboardSnippetFor(inst1).snippetText)
        assertEquals(ClipboardSnippetIcon.EMAIL, restored.clipboardSnippetFor(inst1).resolvedIcon)
        assertEquals("Door PIN", restored.clipboardSnippetFor(inst2).title)
        assertEquals("9842-SECRET", restored.clipboardSnippetFor(inst2).snippetText)
        assertTrue(restored.clipboardSnippetFor(inst2).maskPreview)

        // Micro-window routing
        assertTrue(ComplicationDataHub.opensMicroWindowOnLongClick(inst1))
        assertTrue(ComplicationDataHub.openMicroWindowForTile(inst1))
        assertEquals(ComplicationMicroWindowType.CLIPBOARD_SNIPPET, ComplicationDataHub.activeMicroWindow.value)
        assertEquals(inst1, ComplicationDataHub.activeMicroWindowTileId.value)
        ComplicationDataHub.closeMicroWindow()
    }

    @Test
    fun clipboardSnippetCard_singleTapCopiesAndShowsCopiedFeedbackAndRespectsMasking() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val tileId = "comp_clipboard_snippet__inst_card_test"
        ComplicationDataHub.updateClipboardSnippetConfig(tileId) {
            ClipboardSnippetComplicationConfig(
                title = "Promo Code",
                snippetText = "SAVE50-NOW",
                maskPreview = true,
                iconId = ClipboardSnippetIcon.TAG.id,
                showToastOnCopy = false
            )
        }

        val tile = QsTileModel(
            id = tileId,
            label = "Promo Code",
            subtitle = "••••••••",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.ContentCopy
        )

        // Verify all spans route to CLIPBOARD_SNIPPET widget kind (including 1x1)
        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 1, 1))
        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 2, 1))
        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 2, 2))

        composeRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            val copiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
            QuickPanelTheme {
                ClipboardSnippetComplicationCard(
                    tileId = tileId,
                    config = snap.clipboardSnippetFor(tileId),
                    isCopied = tileId in copiedIds,
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    onCardClick = { ComplicationDataHub.copyClipboardSnippet(context, tileId) },
                    modifier = Modifier.size(width = 180.dp, height = 76.dp)
                )
            }
        }

        // Masked preview hides sensitive snippet text and displays bullets
        composeRule.onNodeWithText("Promo Code").assertIsDisplayed()
        composeRule.onNodeWithText("••••••••").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("SAVE50-NOW", substring = true).fetchSemanticsNodes().size)

        // Single tap copies text to system clipboard and swaps title to "Copied!"
        composeRule.onNodeWithTag("clipboard_snippet_complication_$tileId").performClick()
        composeRule.waitForIdle()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("SAVE50-NOW", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        composeRule.onNodeWithText("Copied!").assertIsDisplayed()
    }

    @Test
    fun clipboardSnippetMicroContent_editsInstanceSettingsIndependently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)

        val instA = "comp_clipboard_snippet__inst_a"
        val instB = "comp_clipboard_snippet__inst_b"
        ComplicationDataHub.updateClipboardSnippetConfig(instA) {
            ClipboardSnippetComplicationConfig(title = "Snippet A", snippetText = "Initial A", maskPreview = false)
        }
        ComplicationDataHub.updateClipboardSnippetConfig(instB) {
            ClipboardSnippetComplicationConfig(title = "Snippet B", snippetText = "Keep B Untouched", maskPreview = false)
        }

        composeRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            QuickPanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ClipboardSnippetMicroContent(
                        instanceId = instA,
                        snapshot = snap,
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("clipboard_snippet_title_input").performScrollTo().performTextReplacement("Home Address")
        composeRule.onNodeWithTag("clipboard_snippet_text_input").performScrollTo().performTextReplacement("123 Main St\nApt 4B")
        composeRule.onNodeWithTag("clipboard_snippet_mask_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("clipboard_snippet_icon_${ClipboardSnippetIcon.LOCATION.id}").performScrollTo().performClick()
        composeRule.onNodeWithTag("clipboard_snippet_accent_2").performScrollTo().performClick()
        composeRule.waitForIdle()

        val updatedA = ComplicationDataHub.snapshot.value.clipboardSnippetFor(instA)
        val untouchedB = ComplicationDataHub.snapshot.value.clipboardSnippetFor(instB)

        assertEquals("Home Address", updatedA.title)
        assertEquals("123 Main St\nApt 4B", updatedA.snippetText)
        assertTrue(updatedA.maskPreview)
        assertEquals(ClipboardSnippetIcon.LOCATION, updatedA.resolvedIcon)
        assertEquals(0xFF006A60.toInt(), updatedA.customAccentColorArgb)

        // Sibling instance remains completely unaffected
        assertEquals("Snippet B", untouchedB.title)
        assertEquals("Keep B Untouched", untouchedB.snippetText)
        assertFalse(untouchedB.maskPreview)
    }
}
