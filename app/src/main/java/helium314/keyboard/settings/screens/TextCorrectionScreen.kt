// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import android.content.Context
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.edit
import helium314.keyboard.latin.R
import helium314.keyboard.latin.personalization.AutoCorrectTuner
import helium314.keyboard.latin.personalization.CorrectionStats
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.fineTuneExpanded
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.SettingsWithoutKey
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.Theme
import helium314.keyboard.settings.initPreview
import helium314.keyboard.settings.preferences.ExpandablePreference
import helium314.keyboard.settings.preferences.LearnedCasingPreference
import helium314.keyboard.settings.preferences.ListPreference
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.settings.preferences.SliderPreference
import helium314.keyboard.settings.preferences.SwitchPreference
import helium314.keyboard.settings.previewDark
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun TextCorrectionScreen(
    onClickBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val activity = ctx.getActivity() as? SettingsActivity
    val prefChanged = (activity?.prefChanged ?: MutableStateFlow(0)).collectAsState()

    val autocorrectEnabled = prefs.getBoolean(Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION)
    val fineTuneAutocorrectExpanded = fineTuneExpanded(prefs, Settings.PREF_EXPAND_FINE_TUNE_AUTOCORRECT, Defaults.PREF_EXPAND_FINE_TUNE_AUTOCORRECT)

    val items = remember(autocorrectEnabled, fineTuneAutocorrectExpanded, prefChanged.value) {
        listOf(
            // Corrections
            R.string.settings_category_correction,
            Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
            Settings.PREF_AUTO_CORRECTION,
            if (autocorrectEnabled) Settings.PREF_AUTO_CORRECT_AGGRESSIVENESS else null,
            SettingsWithoutKey.CORRECTION_STATS,
            if (autocorrectEnabled) Settings.PREF_AUTO_CORRECT_TRIGGER else null,
            if (autocorrectEnabled) Settings.PREF_AUTO_CORRECT_WORDS_WITH_NUMBERS else null,
            if (autocorrectEnabled) Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT else null,
            if (autocorrectEnabled) Settings.PREF_AUTO_CORRECT_INDICATOR_UNDERLINE else null,
            if (autocorrectEnabled) Settings.PREF_LEARN_TYPOS else null,
            if (autocorrectEnabled) Settings.PREF_LEARNED_TYPOS else null,
            Settings.PREF_BACKSPACE_REPEAT_DELETES_WORDS,
            if (autocorrectEnabled) Settings.PREF_EXPAND_FINE_TUNE_AUTOCORRECT else null,
            if (autocorrectEnabled && fineTuneAutocorrectExpanded) Settings.PREF_AUTO_CORRECT_THRESHOLD else null,
            if (autocorrectEnabled && fineTuneAutocorrectExpanded) Settings.PREF_MORE_AUTO_CORRECTION else null,
            if (autocorrectEnabled && fineTuneAutocorrectExpanded) Settings.PREF_AUTOCORRECT_SHORTCUTS else null,

            // Capitalization
            R.string.auto_cap,
            Settings.PREF_AUTO_CAP,
            Settings.PREF_FORCE_AUTO_CAPS,
            Settings.PREF_SHIFT_RECAPITALIZES_WORD,
            Settings.PREF_LEARN_CASING,
            Settings.PREF_LEARNED_CASING,

            // Space
            R.string.settings_category_space,
            Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD,
            Settings.PREF_AUTO_PAIR_SYMBOLS,
            Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION,
            Settings.PREF_AUTOSPACE_AFTER_EMOJI,
            Settings.PREF_AUTOSPACE_AFTER_SUGGESTION,
            Settings.PREF_IMMEDIATE_AUTO_SPACE,
            Settings.PREF_SHIFT_REMOVES_AUTOSPACE,
            Settings.PREF_PRESERVE_SPACE_BEFORE_PUNCTUATION,

            // Switch keyboard after
            R.string.switch_keyboard_after,
            Settings.PREF_ABC_AFTER_SYMBOL_SPACE,
            Settings.PREF_ABC_AFTER_NUMPAD_SPACE,
            Settings.PREF_ABC_AFTER_EMOJI,
            Settings.PREF_ABC_AFTER_CLIP,
            Settings.PREF_ABC_ON_REOPEN,
            Settings.PREF_ABC_AFTER_CLIP_ENTER,

            // Typing heatmap
            R.string.typing_heatmap_category,
            Settings.PREF_TYPING_HEATMAP,
            Settings.PREF_TYPING_ADAPT,
            Settings.PREF_TYPING_ADAPT_STRENGTH,
            Settings.PREF_SILENT_KEY_CORRECTION,
            SettingsWithoutKey.SCREEN_NAV_TYPING_HEATMAP,
            SettingsWithoutKey.LEARN_FROM_TEXT
        )
    }

    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.settings_screen_correction),
        settings = items
    )
}

fun createCorrectionSettings(context: Context) = listOf(
    Setting(context, SettingsWithoutKey.LEARN_FROM_TEXT, R.string.learn_from_text_title, R.string.learn_from_text_summary) {
        LearnFromTextPreference(it)
    },
    Setting(context, Settings.PREF_TYPING_HEATMAP, R.string.typing_heatmap_collect, R.string.typing_heatmap_collect_summary) {
        SwitchPreference(it, Defaults.PREF_TYPING_HEATMAP)
    },
    Setting(context, Settings.PREF_TYPING_ADAPT, R.string.typing_adapt, R.string.typing_adapt_summary) {
        SwitchPreference(it, Defaults.PREF_TYPING_ADAPT)
    },
    Setting(context, Settings.PREF_SILENT_KEY_CORRECTION, R.string.silent_key_correction, R.string.silent_key_correction_summary) {
        SwitchPreference(it, Defaults.PREF_SILENT_KEY_CORRECTION)
    },
    Setting(context, Settings.PREF_TYPING_ADAPT_STRENGTH, R.string.typing_adapt_strength) { setting ->
        SliderPreference(
            name = setting.title,
            key = setting.key,
            default = Defaults.PREF_TYPING_ADAPT_STRENGTH,
            range = 0f..5f,
            stepSize = 1,
            description = { value ->
                when (value) {
                    0 -> stringResource(R.string.typing_adapt_strength_auto)
                    1 -> stringResource(R.string.typing_adapt_strength_1)
                    2 -> stringResource(R.string.typing_adapt_strength_2)
                    3 -> stringResource(R.string.typing_adapt_strength_3)
                    4 -> stringResource(R.string.typing_adapt_strength_4)
                    else -> stringResource(R.string.typing_adapt_strength_5)
                }
            }
        )
    },

    Setting(context, Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
        R.string.prefs_block_potentially_offensive_title, R.string.prefs_block_potentially_offensive_summary
    ) {
        SwitchPreference(it, Defaults.PREF_BLOCK_POTENTIALLY_OFFENSIVE)
    },
    Setting(context, Settings.PREF_AUTO_CORRECTION,
        R.string.autocorrect, R.string.auto_correction_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTO_CORRECTION)
    },
    Setting(context, Settings.PREF_AUTO_CORRECT_AGGRESSIVENESS,
        R.string.auto_correct_aggressiveness_title
    ) { setting ->
        val ctx = LocalContext.current
        val prefs = ctx.prefs()
        val defaultLevel = Settings.readAutoCorrectAggressiveness(prefs)
        SliderPreference(
            name = setting.title,
            key = setting.key,
            default = defaultLevel,
            range = 0f..4f,
            stepSize = 1,
            onConfirmed = { value ->
                // LeanType+ automatic: starts from the current threshold, see CorrectionStats
                if (value.toInt() != CorrectionStats.AUTO_LEVEL)
                    Settings.applyAutoCorrectAggressivenessPreset(prefs, value.toInt())
                CorrectionStats.resetWindow(ctx)
            },
            description = { value ->
                when (value.toInt()) {
                    CorrectionStats.AUTO_LEVEL -> stringResource(R.string.auto_correct_aggressiveness_auto,
                        autoCorrectStepName(prefs.getFloat(Settings.PREF_AUTO_CORRECT_THRESHOLD, Defaults.PREF_AUTO_CORRECT_THRESHOLD)))
                    Settings.AUTO_CORRECT_LEVEL_MODEST -> stringResource(R.string.auto_correct_aggressiveness_desc_1)
                    Settings.AUTO_CORRECT_LEVEL_AGGRESSIVE -> stringResource(R.string.auto_correct_aggressiveness_desc_3)
                    Settings.AUTO_CORRECT_LEVEL_VERY_AGGRESSIVE -> stringResource(R.string.auto_correct_aggressiveness_desc_4)
                    else -> stringResource(R.string.auto_correct_aggressiveness_desc_2)
                }
            }
        )
    },
    Setting(context, SettingsWithoutKey.CORRECTION_STATS, R.string.correction_stats_title) {
        CorrectionStatsPreference(it)
    },
    Setting(context, Settings.PREF_EXPAND_FINE_TUNE_AUTOCORRECT,
        R.string.fine_tune_autocorrect_title, R.string.fine_tune_autocorrect_summary
    ) {
        ExpandablePreference(it, Defaults.PREF_EXPAND_FINE_TUNE_AUTOCORRECT)
    },
    Setting(context, Settings.PREF_AUTO_CORRECT_TRIGGER, R.string.auto_correction_trigger) {
        val items = listOf(
            stringResource(R.string.auto_correction_trigger_both) to "both",
            stringResource(R.string.auto_correction_trigger_space) to "space",
            stringResource(R.string.auto_correction_trigger_punctuation) to "punctuation",
        )
        ListPreference(it, items, Defaults.PREF_AUTO_CORRECT_TRIGGER)
    },
    Setting(context, Settings.PREF_MORE_AUTO_CORRECTION,
        R.string.more_autocorrect, R.string.more_autocorrect_summary
    ) { setting ->
        val prefs = LocalContext.current.prefs()
        SwitchPreference(
            setting = setting,
            default = Defaults.PREF_MORE_AUTO_CORRECTION,
            onCheckedChange = { more ->
                val threshold = prefs.getFloat(Settings.PREF_AUTO_CORRECT_THRESHOLD, Defaults.PREF_AUTO_CORRECT_THRESHOLD)
                val level = when {
                    threshold < 0f -> Settings.AUTO_CORRECT_LEVEL_VERY_AGGRESSIVE
                    more -> Settings.AUTO_CORRECT_LEVEL_AGGRESSIVE
                    threshold >= 0.18f -> Settings.AUTO_CORRECT_LEVEL_MODEST
                    else -> Settings.AUTO_CORRECT_LEVEL_BALANCED
                }
                prefs.edit { putInt(Settings.PREF_AUTO_CORRECT_AGGRESSIVENESS, level) }
            }
        )
    },
    Setting(context, Settings.PREF_AUTOCORRECT_SHORTCUTS,
        R.string.auto_correct_shortcuts, R.string.auto_correct_shortcuts_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTOCORRECT_SHORTCUTS)
    },
    Setting(context, Settings.PREF_AUTO_CORRECT_THRESHOLD, R.string.auto_correction_confidence) { setting ->
        val items = listOf(
            stringResource(R.string.auto_correction_threshold_mode_modest) to 0.185f,
            stringResource(R.string.auto_correction_threshold_mode_aggressive) to 0.067f,
            stringResource(R.string.auto_correction_threshold_mode_very_aggressive) to -1f,
        )
        val prefs = LocalContext.current.prefs()
        ListPreference(
            setting = setting,
            items = items,
            default = Defaults.PREF_AUTO_CORRECT_THRESHOLD,
            onChanged = { threshold ->
                val more = prefs.getBoolean(Settings.PREF_MORE_AUTO_CORRECTION, Defaults.PREF_MORE_AUTO_CORRECTION)
                val level = when {
                    threshold < 0f -> Settings.AUTO_CORRECT_LEVEL_VERY_AGGRESSIVE
                    more -> Settings.AUTO_CORRECT_LEVEL_AGGRESSIVE
                    threshold >= 0.18f -> Settings.AUTO_CORRECT_LEVEL_MODEST
                    else -> Settings.AUTO_CORRECT_LEVEL_BALANCED
                }
                prefs.edit { putInt(Settings.PREF_AUTO_CORRECT_AGGRESSIVENESS, level) }
            }
        )
    },
    Setting(Settings.PREF_AUTO_CORRECT_WORDS_WITH_NUMBERS, // "Auto-correction: Numbers", from existing strings
        "${context.getString(R.string.autocorrect)}: ${context.getString(R.string.layout_number)}"
    ) {
        SwitchPreference(it, Defaults.PREF_AUTO_CORRECT_WORDS_WITH_NUMBERS)
    },
    Setting(context, Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT, R.string.backspace_reverts_autocorrect) {
        SwitchPreference(it, Defaults.PREF_BACKSPACE_REVERTS_AUTOCORRECT)
    },
    Setting(context, Settings.PREF_AUTO_CORRECT_INDICATOR_UNDERLINE,
        R.string.auto_correct_indicator_underline_title, R.string.auto_correct_indicator_underline_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTO_CORRECT_INDICATOR_UNDERLINE)
    },
    Setting(context, Settings.PREF_LEARN_TYPOS, R.string.learn_typos, R.string.learn_typos_summary) {
        SwitchPreference(it, Defaults.PREF_LEARN_TYPOS)
    },
    Setting(context, Settings.PREF_LEARNED_TYPOS, R.string.learned_typos) {
        helium314.keyboard.settings.preferences.LearnedTyposPreference(it)
    },
    Setting(context, Settings.PREF_BACKSPACE_REPEAT_DELETES_WORDS,
        R.string.backspace_repeat_deletes_words, R.string.backspace_repeat_deletes_words_summary
    ) {
        SwitchPreference(it, Defaults.PREF_BACKSPACE_REPEAT_DELETES_WORDS)
    },
    Setting(context, Settings.PREF_AUTO_CAP,
        R.string.auto_cap, R.string.auto_cap_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTO_CAP)
    },
    Setting(context, Settings.PREF_FORCE_AUTO_CAPS, R.string.force_auto_caps_title, R.string.force_auto_caps_summary) {
        SwitchPreference(it, Defaults.PREF_FORCE_AUTO_CAPS)
    },
    Setting(context, Settings.PREF_SHIFT_RECAPITALIZES_WORD,
        R.string.shift_recapitalizes_word, R.string.shift_recapitalizes_word_summary
    ) {
        SwitchPreference(it, Defaults.PREF_SHIFT_RECAPITALIZES_WORD)
    },
    Setting(context, Settings.PREF_LEARN_CASING, R.string.learn_casing, R.string.learn_casing_summary) {
        val prefs = LocalContext.current.prefs()
        SwitchPreference(it, Defaults.PREF_LEARN_CASING,
            enabled = prefs.getBoolean(Settings.PREF_SHIFT_RECAPITALIZES_WORD, Defaults.PREF_SHIFT_RECAPITALIZES_WORD))
    },
    Setting(context, Settings.PREF_LEARNED_CASING, R.string.learned_casing) {
        LearnedCasingPreference(it)
    },
    Setting(context, Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD,
        R.string.use_double_space_period, R.string.use_double_space_period_summary
    ) {
        SwitchPreference(it, Defaults.PREF_KEY_USE_DOUBLE_SPACE_PERIOD)
    },
    Setting(context, Settings.PREF_AUTO_PAIR_SYMBOLS,
        R.string.auto_pair_symbols_title, R.string.auto_pair_symbols_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTO_PAIR_SYMBOLS)
    },
    Setting(context, Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION,
        R.string.autospace_after_punctuation, R.string.autospace_after_punctuation_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTOSPACE_AFTER_PUNCTUATION)
    },
    Setting(context, Settings.PREF_AUTOSPACE_AFTER_EMOJI,
        R.string.autospace_after_emoji, R.string.autospace_after_emoji_summary
    ) {
        SwitchPreference(it, Defaults.PREF_AUTOSPACE_AFTER_EMOJI)
    },
    Setting(context, Settings.PREF_AUTOSPACE_AFTER_SUGGESTION, R.string.autospace_after_suggestion) {
        SwitchPreference(it, Defaults.PREF_AUTOSPACE_AFTER_SUGGESTION)
    },
    Setting(context, Settings.PREF_IMMEDIATE_AUTO_SPACE, R.string.immediate_auto_space, R.string.immediate_auto_space_summary) {
        val prefs = LocalContext.current.prefs()
        SwitchPreference(
            it,
            Defaults.PREF_IMMEDIATE_AUTO_SPACE,
            enabled = prefs.getBoolean(Settings.PREF_AUTOSPACE_AFTER_SUGGESTION, Defaults.PREF_AUTOSPACE_AFTER_SUGGESTION)
        )
    },
    Setting(context, Settings.PREF_SHIFT_REMOVES_AUTOSPACE, R.string.shift_removes_autospace, R.string.shift_removes_autospace_summary) {
        SwitchPreference(it, Defaults.PREF_SHIFT_REMOVES_AUTOSPACE)
    },
    Setting(context, Settings.PREF_PRESERVE_SPACE_BEFORE_PUNCTUATION, R.string.preserve_space_before_punctuation, R.string.preserve_space_before_punctuation_summary) {
        SwitchPreference(it, Defaults.PREF_PRESERVE_SPACE_BEFORE_PUNCTUATION)
    },
    Setting(context, Settings.PREF_ABC_AFTER_SYMBOL_SPACE,
        R.string.switch_keyboard_after, R.string.after_symbol_and_space)
    {
        SwitchPreference(it, Defaults.PREF_ABC_AFTER_SYMBOL_SPACE)
    },
    Setting(context, Settings.PREF_ABC_AFTER_NUMPAD_SPACE,
        R.string.switch_keyboard_after, R.string.after_numpad_and_space)
    {
        SwitchPreference(it, Defaults.PREF_ABC_AFTER_NUMPAD_SPACE)
    },
    Setting(context, Settings.PREF_ABC_AFTER_EMOJI, R.string.switch_keyboard_after, R.string.after_emoji) {
        SwitchPreference(it, Defaults.PREF_ABC_AFTER_EMOJI)
    },
    Setting(context, Settings.PREF_ABC_AFTER_CLIP, R.string.switch_keyboard_after, R.string.after_clip) {
        SwitchPreference(it, Defaults.PREF_ABC_AFTER_CLIP)
    },
    Setting(context, Settings.PREF_ABC_ON_REOPEN, R.string.switch_keyboard_after, R.string.after_keyboard_reopen) {
        SwitchPreference(it, Defaults.PREF_ABC_ON_REOPEN)
    },
    Setting(context, Settings.PREF_ABC_AFTER_CLIP_ENTER, R.string.switch_keyboard_after, R.string.after_clip_enter) {
        SwitchPreference(it, Defaults.PREF_ABC_AFTER_CLIP_ENTER)
    },
)

@Preview
@Composable
private fun PreferencePreview() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            TextCorrectionScreen { }
        }
    }
}

/** LeanType+: give the keyboard own texts to learn words and word pairs from, see [helium314.keyboard.latin.personalization.TextLearner] */
@Composable
private fun LearnFromTextPreference(setting: Setting) {
    val ctx = LocalContext.current
    var showDialog by rememberSaveable { mutableStateOf(false) }
    fun queue(text: String) {
        val words = helium314.keyboard.latin.personalization.TextLearner.queue(ctx, text)
        val message = if (words == 0) ctx.getString(R.string.learn_from_text_nothing)
            else ctx.getString(R.string.learn_from_text_queued, words)
        android.widget.Toast.makeText(ctx, message, android.widget.Toast.LENGTH_LONG).show()
    }
    val loadFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // only the start of a large file: the text is limited anyway, and a huge file must not crash the app
        val text = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(helium314.keyboard.latin.personalization.TextLearner.MAX_CHARS * 4)
                var length = 0
                while (length < buffer.size) {
                    val read = input.read(buffer, length, buffer.size - length)
                    if (read < 0) break
                    length += read
                }
                buffer.decodeToString(0, length)
            }
        }.getOrNull()
        if (text == null) android.widget.Toast.makeText(ctx, R.string.learn_from_text_nothing, android.widget.Toast.LENGTH_LONG).show()
        else queue(text)
        showDialog = false
    }
    Preference(name = setting.title, description = setting.description, onClick = { showDialog = true })
    if (showDialog) {
        helium314.keyboard.settings.dialogs.TextInputDialog(
            onDismissRequest = { showDialog = false },
            onConfirmed = { queue(it) },
            title = { Text(setting.title) },
            confirmButtonText = stringResource(R.string.learn_from_text_learn),
            neutralButtonText = stringResource(R.string.learn_from_text_file),
            onNeutral = { loadFile.launch(arrayOf("text/*")) },
            textInputLabel = { Text(stringResource(R.string.learn_from_text_hint)) },
            singleLine = false,
        )
    }
}

/** LeanType+: name of the step the automatic autocorrection strength uses for [threshold] */
@Composable
private fun autoCorrectStepName(threshold: Float): String = when (AutoCorrectTuner.stepFor(threshold)) {
    0 -> stringResource(R.string.auto_correct_step_0)
    1 -> stringResource(R.string.auto_correct_step_1)
    2 -> stringResource(R.string.auto_correct_step_2)
    else -> stringResource(R.string.auto_correct_step_3)
}

/** LeanType+: what the autocorrection did in the last 30 days, see [CorrectionStats] */
@Composable
private fun CorrectionStatsPreference(setting: Setting) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val counts = remember(refresh, showDialog) { CorrectionStats.lastDays(ctx) }
    val words = counts?.get(CorrectionStats.WORDS) ?: 0
    val corrections = counts?.let { AutoCorrectTuner.corrections(it) } ?: 0
    val takenBack = counts?.let { AutoCorrectTuner.takenBack(it) } ?: 0
    fun percent(part: Int, whole: Int) = if (whole == 0) 0f else part * 100f / whole
    val summary = if (counts == null || words == 0) stringResource(R.string.correction_stats_empty)
        else stringResource(R.string.correction_stats_summary, words, counts[CorrectionStats.AUTOCORRECTED],
            takenBack, percent(takenBack, corrections), counts[CorrectionStats.MISSED])
    Preference(name = setting.title, description = summary, onClick = { showDialog = true })
    if (!showDialog) return
    val details = buildString {
        if (counts != null) {
            append(stringResource(R.string.correction_stats_details, words, counts[CorrectionStats.AUTOCORRECTED],
                counts[CorrectionStats.REVERTED], counts[CorrectionStats.UNDONE], counts[CorrectionStats.KEPT_TYPED],
                percent(takenBack, corrections), counts[CorrectionStats.MISSED], percent(counts[CorrectionStats.MISSED], words),
                counts[CorrectionStats.COMPLETIONS], counts[CorrectionStats.PREDICTIONS]))
            append("\n\n")
        }
        val autoOn = prefs.getBoolean(Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION)
                && prefs.getInt(Settings.PREF_AUTO_CORRECT_AGGRESSIVENESS, Defaults.PREF_AUTO_CORRECT_AGGRESSIVENESS) == CorrectionStats.AUTO_LEVEL
        if (autoOn) {
            val current = autoCorrectStepName(prefs.getFloat(Settings.PREF_AUTO_CORRECT_THRESHOLD, Defaults.PREF_AUTO_CORRECT_THRESHOLD))
            val change = CorrectionStats.lastChange(ctx)
            if (change == null) {
                append(stringResource(R.string.correction_stats_auto_unchanged, current))
            } else {
                val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(CorrectionStats.dayToMillis(change[0])))
                val from = autoCorrectStepName(AutoCorrectTuner.STEPS[change[1].coerceIn(0, AutoCorrectTuner.STEPS.size - 1)])
                val to = autoCorrectStepName(AutoCorrectTuner.STEPS[change[2].coerceIn(0, AutoCorrectTuner.STEPS.size - 1)])
                val reason = if (change[3] == AutoCorrectTuner.REASON_TAKEN_BACK) stringResource(R.string.correction_stats_reason_taken_back)
                    else stringResource(R.string.correction_stats_reason_missed)
                append(stringResource(R.string.correction_stats_auto_changed, date, from, to, reason))
            }
            append("\n\n")
        }
        append(stringResource(R.string.correction_stats_privacy))
    }
    helium314.keyboard.settings.dialogs.ConfirmationDialog(
        onDismissRequest = { showDialog = false },
        onConfirmed = {
            CorrectionStats.reset(ctx)
            refresh++
        },
        title = { Text(setting.title) },
        content = { Text(details) },
        confirmButtonText = stringResource(R.string.correction_stats_reset),
        cancelButtonText = stringResource(R.string.dialog_close),
    )
}
