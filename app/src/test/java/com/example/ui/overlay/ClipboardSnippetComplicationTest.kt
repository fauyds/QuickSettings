package com.example.ui.overlay

import android.content.ClipData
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.COMP_CLIPBOARD_SNIPPET_BASE_ID
import com.example.model.ClipboardHistoryEntry
import com.example.model.ClipboardSnippetComplicationConfig
import com.example.model.ClipboardSnippetIcon
import com.example.model.MULTI_INSTANCE_COMPLICATION_BASE_IDS
import com.example.model.QsTileModel
import com.example.model.TileCategory
import com.example.model.TileState
import com.example.model.isClipboardSnippetComplicationId
import com.example.model.isMultiInstanceSupportedComplication
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationMicroWindowType
import com.example.ui.theme.QuickPanelTheme
import com.example.ui.tile.ClipboardSnippetMicroContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun clipboard_isBasicSingleInstanceComplicationAndPersistsHistoryAndConfig() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        ComplicationDataHub.clearClipboardHistory(keepPinned = false)

        // Moved to Basic Complications (no multi-instance support)
        assertFalse(COMP_CLIPBOARD_SNIPPET_BASE_ID in MULTI_INSTANCE_COMPLICATION_BASE_IDS)
        assertFalse(isMultiInstanceSupportedComplication(COMP_CLIPBOARD_SNIPPET_BASE_ID))
        assertTrue(isClipboardSnippetComplicationId(COMP_CLIPBOARD_SNIPPET_BASE_ID))
        assertEquals("Clipboard", ClipboardSnippetComplicationConfig.DEFAULT_TITLE)

        // Captures system clipboard text and saves previous copied texts in reverse chronological order
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("text", "First copied line"))
        assertTrue(ComplicationDataHub.captureSystemClipboard(context))
        clipboard.setPrimaryClip(ClipData.newPlainText("text", "Second copied line"))
        assertTrue(ComplicationDataHub.captureSystemClipboard(context))
        assertTrue(ComplicationDataHub.recordClipboardText("Third copied line", copiedAtMs = System.currentTimeMillis() + 50L))

        // Duplicate re-copy promotes entry without creating duplicate rows
        assertTrue(ComplicationDataHub.recordClipboardText("First copied line", copiedAtMs = System.currentTimeMillis() + 100L))

        val history = ComplicationDataHub.snapshot.value.clipboardHistory
        assertEquals(3, history.size)
        assertEquals("First copied line", history[0].text)
        assertEquals("Third copied line", history[1].text)
        assertEquals("Second copied line", history[2].text)

        // Pin & clear unpinned keeps pinned entry intact
        ComplicationDataHub.toggleClipboardHistoryPin(history[2].id)
        ComplicationDataHub.clearClipboardHistory(keepPinned = true)
        val afterClear = ComplicationDataHub.snapshot.value.clipboardHistory
        assertEquals(1, afterClear.size)
        assertEquals("Second copied line", afterClear.first().text)
        assertTrue(afterClear.first().isPinned)

        // Copy history entry to Android ClipboardManager
        ComplicationDataHub.copyClipboardHistoryText(context, "Restored Paste", COMP_CLIPBOARD_SNIPPET_BASE_ID)
        assertEquals("Restored Paste", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertTrue(COMP_CLIPBOARD_SNIPPET_BASE_ID in ComplicationDataHub.clipboardCopiedIds.value)

        // Config + history round-trip through Portable Layout JSON
        ComplicationDataHub.updateClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID) {
            ClipboardSnippetComplicationConfig(
                title = "Clipboard Vault",
                maskPreview = true,
                iconId = ClipboardSnippetIcon.KEY.id,
                customAccentColorArgb = 0xFFC2185B.toInt(),
                showToastOnCopy = false
            )
        }
        val portableJson = ComplicationDataHub.exportPortableLayoutJson(context)
        ComplicationDataHub.clearClipboardHistory(keepPinned = false)
        ComplicationDataHub.deleteComplicationInstanceData(COMP_CLIPBOARD_SNIPPET_BASE_ID)
        assertEquals(0, ComplicationDataHub.snapshot.value.clipboardHistory.size)

        ComplicationDataHub.importPortableLayoutJson(context, portableJson)
        val restored = ComplicationDataHub.snapshot.value
        assertEquals("Clipboard Vault", restored.clipboardSnippetFor(COMP_CLIPBOARD_SNIPPET_BASE_ID).title)
        assertTrue(restored.clipboardSnippetFor(COMP_CLIPBOARD_SNIPPET_BASE_ID).maskPreview)
        assertEquals(ClipboardSnippetIcon.KEY, restored.clipboardSnippetFor(COMP_CLIPBOARD_SNIPPET_BASE_ID).resolvedIcon)
        assertTrue(restored.clipboardHistory.any { it.text == "Restored Paste" })
        assertTrue(restored.clipboardHistory.any { it.text == "Second copied line" && it.isPinned })

        // Single-tap & long-click micro-window routing
        assertTrue(ComplicationDataHub.opensMicroWindowOnLongClick(COMP_CLIPBOARD_SNIPPET_BASE_ID))
        assertTrue(ComplicationDataHub.openMicroWindowForTile(COMP_CLIPBOARD_SNIPPET_BASE_ID))
        assertEquals(ComplicationMicroWindowType.CLIPBOARD_SNIPPET, ComplicationDataHub.activeMicroWindow.value)
        assertEquals(COMP_CLIPBOARD_SNIPPET_BASE_ID, ComplicationDataHub.activeMicroWindowTileId.value)
        ComplicationDataHub.closeMicroWindow()
    }

    @Test
    fun clipboardCard_displaysSavedClipsCopiesSelectedItemAndRespectsMasking() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        ComplicationDataHub.clearClipboardHistory(keepPinned = false)

        val tileId = COMP_CLIPBOARD_SNIPPET_BASE_ID
        val maskedConfig = ClipboardSnippetComplicationConfig(
            title = "Clipboard",
            maskPreview = true,
            iconId = ClipboardSnippetIcon.TAG.id,
            showToastOnCopy = false
        )
        val unmaskedConfig = maskedConfig.copy(maskPreview = false)
        val savedEntries = listOf(
            ClipboardHistoryEntry(id = "c1", text = "SAVE50-NOW", copiedAtMs = 200L, isPinned = true),
            ClipboardHistoryEntry(id = "c2", text = "Backup Code", copiedAtMs = 100L)
        )

        val tile = QsTileModel(
            id = tileId,
            label = "Clipboard",
            subtitle = "2 saved",
            state = TileState.ACTIVE,
            category = TileCategory.COMPLICATION,
            iconVector = Icons.Default.ContentCopy
        )

        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 1, 1))
        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 2, 1))
        assertEquals(RichComplicationWidgetKind.CLIPBOARD_SNIPPET, resolveRichComplicationWidgetKind(tile.id, 2, 2))

        var maskEnabled by mutableStateOf(true)
        composeRule.setContent {
            val copiedIds by ComplicationDataHub.clipboardCopiedIds.collectAsState()
            QuickPanelTheme {
                ClipboardSnippetComplicationCard(
                    tileId = tileId,
                    config = if (maskEnabled) maskedConfig else unmaskedConfig,
                    history = savedEntries,
                    isCopied = tileId in copiedIds,
                    cornerDp = 20f,
                    accentColor = Color(0xFF4285F4),
                    inactiveTrackColor = Color(0xFF333333),
                    isInteractive = true,
                    onCopyText = { text, isSensitive ->
                        ComplicationDataHub.copyClipboardHistoryText(context, text, tileId, isSensitive)
                    },
                    onCardClick = {
                        ComplicationDataHub.openMicroWindowForTile(tileId)
                    },
                    modifier = Modifier.size(width = 210.dp, height = 160.dp)
                )
            }
        }

        // Masked mode hides clipboard contents on 2x2 tile while displaying saved count
        composeRule.onNodeWithText("Clipboard").assertIsDisplayed()
        composeRule.onNodeWithText("•••••••• (2 saved)").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("SAVE50-NOW", substring = true).fetchSemanticsNodes().size)

        // Switching off masking reveals saved clipboard rows; tapping copies directly
        composeRule.runOnIdle { maskEnabled = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SAVE50-NOW").assertIsDisplayed()
        composeRule.onNodeWithText("Backup Code").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("Backup Code", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        composeRule.onAllNodesWithText("Copied!").onFirst().assertIsDisplayed()
    }

    @Test
    fun clipboardMicroContent_addsPinsDeletesHistoryAndEditsSettings() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplicationDataHub.init(context)
        ComplicationDataHub.clearClipboardHistory(keepPinned = false)
        ComplicationDataHub.updateClipboardSnippetConfig(COMP_CLIPBOARD_SNIPPET_BASE_ID) {
            ClipboardSnippetComplicationConfig(title = "Clipboard", maskPreview = false, showToastOnCopy = false)
        }
        ComplicationDataHub.recordClipboardText("Alpha Item", copiedAtMs = 100L)

        composeRule.setContent {
            val snap by ComplicationDataHub.snapshot.collectAsState()
            QuickPanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ClipboardSnippetMicroContent(
                        instanceId = COMP_CLIPBOARD_SNIPPET_BASE_ID,
                        snapshot = snap,
                        onDismiss = {}
                    )
                }
            }
        }

        // Add new text item via micro window input + save button
        composeRule.onNodeWithTag("clipboard_add_entry_input").performScrollTo().performTextReplacement("Beta Item")
        composeRule.onNodeWithTag("clipboard_add_entry_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val historyAfterAdd = ComplicationDataHub.snapshot.value.clipboardHistory
        assertEquals(2, historyAfterAdd.size)
        assertEquals("Beta Item", historyAfterAdd.first().text)

        // Pin Alpha Item & delete Beta Item
        val alphaId = historyAfterAdd.first { it.text == "Alpha Item" }.id
        val betaId = historyAfterAdd.first { it.text == "Beta Item" }.id
        composeRule.onNodeWithTag("clipboard_pin_$alphaId").performScrollTo().performClick()
        composeRule.onNodeWithTag("clipboard_delete_$betaId").performScrollTo().performClick()
        composeRule.waitForIdle()

        val historyAfterOps = ComplicationDataHub.snapshot.value.clipboardHistory
        assertEquals(1, historyAfterOps.size)
        assertEquals("Alpha Item", historyAfterOps.first().text)
        assertTrue(historyAfterOps.first().isPinned)

        // Update tile title, mask toggle, and icon (accent picker removed from Configure Clipboard)
        composeRule.onNodeWithTag("clipboard_snippet_title_input").performScrollTo().performTextReplacement("My Clipboard")
        composeRule.onNodeWithTag("clipboard_snippet_mask_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("clipboard_snippet_icon_${ClipboardSnippetIcon.LOCATION.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("clipboard_snippet_accent_default").assertDoesNotExist()
        composeRule.onNodeWithTag("clipboard_snippet_accent_0").assertDoesNotExist()

        val updatedCfg = ComplicationDataHub.snapshot.value.clipboardSnippetFor(COMP_CLIPBOARD_SNIPPET_BASE_ID)
        assertEquals("My Clipboard", updatedCfg.title)
        assertTrue(updatedCfg.maskPreview)
        assertEquals(ClipboardSnippetIcon.LOCATION, updatedCfg.resolvedIcon)
    }
}
