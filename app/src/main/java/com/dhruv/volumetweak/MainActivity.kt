package com.dhruv.volumetweak

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import androidx.appcompat.view.ContextThemeWrapper
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var rootScrollView: ScrollView
    private lateinit var cardHeader: MaterialCardView
    private lateinit var cardMaster: MaterialCardView
    private lateinit var cardThemes: MaterialCardView
    private lateinit var cardGestures: MaterialCardView
    private lateinit var cardConsole: MaterialCardView
    private lateinit var tvThemeCardTitle: TextView

    private lateinit var tvStatus: TextView
    private lateinit var tvNotificationStatus: TextView
    private lateinit var tvAppVersion: TextView
    private lateinit var btnCheckUpdates: View
    private lateinit var tvUpdateStatus: TextView
    private lateinit var btnEnableService: MaterialButton
    private lateinit var btnEnableNotificationService: MaterialButton

    private lateinit var switchMasterKill: MaterialSwitch
    private lateinit var tvMasterStatusTitle: TextView
    private lateinit var tvMasterStatusSubtitle: TextView

    private lateinit var tvRamUsage: TextView
    private lateinit var tvCpuUsage: TextView

    private lateinit var rowGesture1: View
    private lateinit var tvAction1: TextView
    private lateinit var imgActionIcon1: ImageView
    private lateinit var rowGesture2: View
    private lateinit var tvAction2: TextView
    private lateinit var imgActionIcon2: ImageView
    private lateinit var rowGesture3: View
    private lateinit var tvAction3: TextView
    private lateinit var imgActionIcon3: ImageView
    private lateinit var rowGesture4: View
    private lateinit var tvAction4: TextView
    private lateinit var imgActionIcon4: ImageView
    private lateinit var rowSensitivity: View
    private lateinit var tvSensitivity: TextView

    private lateinit var switchCombo: MaterialSwitch
    private lateinit var layoutComboOptions: View
    private lateinit var containerCustomCombos: LinearLayout
    private lateinit var btnAddCustomCombo: MaterialButton

    private lateinit var switchHaptic: MaterialSwitch
    private lateinit var switchProximity: MaterialSwitch
    private lateinit var switchGlyph: MaterialSwitch
    private lateinit var switchAlwaysActive: MaterialSwitch
    private lateinit var switchNativePassthrough: MaterialSwitch
    private lateinit var switchAutoCloudSync: MaterialSwitch
    private lateinit var switchTestMode: MaterialSwitch
    private lateinit var layoutWhitelistSelector: View
    private lateinit var tvWhitelistSummary: TextView

    private lateinit var btnRollbackVersion: View
    private lateinit var tvCurrentThemeName: TextView
    private lateinit var btnThemeRed: MaterialButton
    private lateinit var btnThemeCyan: MaterialButton
    private lateinit var btnThemeMono: MaterialButton
    private lateinit var btnThemeAmber: MaterialButton
    private lateinit var btnThemeGreen: MaterialButton
    private lateinit var btnThemeViolet: MaterialButton
    private lateinit var btnThemeCoral: MaterialButton
    private lateinit var btnThemeFrost: MaterialButton

    private lateinit var tvLogs: TextView
    private lateinit var scrollLogs: ScrollView
    private lateinit var btnClearLogs: View
    private lateinit var btnCopyLogs: View
    private lateinit var btnSendDiagnosticReport: View
    private lateinit var btnUploadCloudLogs: View
    private lateinit var layoutCloudStatusBar: View
    private lateinit var tvCloudLogStatus: TextView
    private lateinit var tvCloudLogAction: TextView

    private val monitorHandler = Handler(Looper.getMainLooper())
    private var monitorRunnable: Runnable? = null
    private var currentVersionName = "1.9.9b"

    private val customCombosList = mutableListOf<CustomCombo>()

    data class AppItem(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LogBuffer.init(this)
        setContentView(R.layout.activity_main)

        // Bind Views
        rootScrollView = findViewById(R.id.rootScrollView)
        cardHeader = findViewById(R.id.cardHeader)
        cardMaster = findViewById(R.id.cardMaster)
        cardThemes = findViewById(R.id.cardThemes)
        cardGestures = findViewById(R.id.cardGestures)
        cardConsole = findViewById(R.id.cardConsole)
        tvThemeCardTitle = findViewById(R.id.tvThemeCardTitle)

        tvStatus = findViewById(R.id.tvStatus)
        tvNotificationStatus = findViewById(R.id.tvNotificationStatus)
        tvAppVersion = findViewById(R.id.tvAppVersion)
        btnCheckUpdates = findViewById(R.id.btnCheckUpdates)
        tvUpdateStatus = findViewById(R.id.tvUpdateStatus)
        btnEnableService = findViewById(R.id.btnEnableService)
        btnEnableNotificationService = findViewById(R.id.btnEnableNotificationService)

        switchMasterKill = findViewById(R.id.switchMasterKill)
        tvMasterStatusTitle = findViewById(R.id.tvMasterStatusTitle)
        tvMasterStatusSubtitle = findViewById(R.id.tvMasterStatusSubtitle)

        tvRamUsage = findViewById(R.id.tvRamUsage)
        tvCpuUsage = findViewById(R.id.tvCpuUsage)

        rowGesture1 = findViewById(R.id.rowGesture1)
        tvAction1 = findViewById(R.id.tvAction1)
        imgActionIcon1 = findViewById(R.id.imgActionIcon1)
        rowGesture2 = findViewById(R.id.rowGesture2)
        tvAction2 = findViewById(R.id.tvAction2)
        imgActionIcon2 = findViewById(R.id.imgActionIcon2)
        rowGesture3 = findViewById(R.id.rowGesture3)
        tvAction3 = findViewById(R.id.tvAction3)
        imgActionIcon3 = findViewById(R.id.imgActionIcon3)
        rowGesture4 = findViewById(R.id.rowGesture4)
        tvAction4 = findViewById(R.id.tvAction4)
        imgActionIcon4 = findViewById(R.id.imgActionIcon4)
        rowSensitivity = findViewById(R.id.rowSensitivity)
        tvSensitivity = findViewById(R.id.tvSensitivity)

        switchCombo = findViewById(R.id.switchCombo)
        layoutComboOptions = findViewById(R.id.layoutComboOptions)
        containerCustomCombos = findViewById(R.id.containerCustomCombos)
        btnAddCustomCombo = findViewById(R.id.btnAddCustomCombo)

        switchHaptic = findViewById(R.id.switchHaptic)
        switchProximity = findViewById(R.id.switchProximity)
        switchGlyph = findViewById(R.id.switchGlyph)
        switchAlwaysActive = findViewById(R.id.switchAlwaysActive)
        switchNativePassthrough = findViewById(R.id.switchNativePassthrough)
        switchAutoCloudSync = findViewById(R.id.switchAutoCloudSync)
        switchTestMode = findViewById(R.id.switchTestMode)
        layoutWhitelistSelector = findViewById(R.id.layoutWhitelistSelector)
        tvWhitelistSummary = findViewById(R.id.tvWhitelistSummary)

        btnRollbackVersion = findViewById(R.id.btnRollbackVersion)
        tvCurrentThemeName = findViewById(R.id.tvCurrentThemeName)
        btnThemeRed = findViewById(R.id.btnThemeRed)
        btnThemeCyan = findViewById(R.id.btnThemeCyan)
        btnThemeMono = findViewById(R.id.btnThemeMono)
        btnThemeAmber = findViewById(R.id.btnThemeAmber)
        btnThemeGreen = findViewById(R.id.btnThemeGreen)
        btnThemeViolet = findViewById(R.id.btnThemeViolet)
        btnThemeCoral = findViewById(R.id.btnThemeCoral)
        btnThemeFrost = findViewById(R.id.btnThemeFrost)

        tvLogs = findViewById(R.id.tvLogs)
        scrollLogs = findViewById(R.id.scrollLogs)
        btnClearLogs = findViewById(R.id.btnClearLogs)
        btnCopyLogs = findViewById(R.id.btnCopyLogs)
        btnSendDiagnosticReport = findViewById(R.id.btnSendDiagnosticReport)
        btnUploadCloudLogs = findViewById(R.id.btnUploadCloudLogs)
        layoutCloudStatusBar = findViewById(R.id.layoutCloudStatusBar)
        tvCloudLogStatus = findViewById(R.id.tvCloudLogStatus)
        tvCloudLogAction = findViewById(R.id.tvCloudLogAction)

        val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)

        // Dynamic Version Display
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            currentVersionName = pInfo.versionName ?: "1.9.7"
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION") pInfo.versionCode.toLong()
            }
            tvAppVersion.text = "v$currentVersionName (Build $vCode)"
        } catch (e: Exception) {
            tvAppVersion.text = "v1.9.7 (Build 17)"
        }

        // Check for Updates
        btnCheckUpdates.setOnClickListener {
            tvUpdateStatus.text = "Checking..."
            UpdateChecker.checkForUpdate(currentVersionName) { result ->
                if (result.hasUpdate) {
                    tvUpdateStatus.text = "Update!"
                    showUpdateAvailableDialog(result)
                } else {
                    tvUpdateStatus.text = "Up to date"
                    val msg = if (result.errorMessage != null) {
                        "Checked: ${result.errorMessage}"
                    } else {
                        "Already on the latest build (v$currentVersionName)"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Discreet Rollback Version Button
        btnRollbackVersion.setOnClickListener {
            showRollbackDialog()
        }

        // Master Kill Switch
        val isSuspended = prefs.getBoolean("service_suspended", false)
        switchMasterKill.isChecked = !isSuspended
        VolumeTweakService.isServiceSuspended = isSuspended
        updateMasterStatusUI(!isSuspended)

        switchMasterKill.setOnCheckedChangeListener { _, isChecked ->
            val suspended = !isChecked
            prefs.edit().putBoolean("service_suspended", suspended).apply()
            VolumeTweakService.isServiceSuspended = suspended
            updateMasterStatusUI(isChecked)
            LogBuffer.log("Master switch: ${if (isChecked) "ACTIVE" else "SUSPENDED"}")
        }

        // Standard Dual-Press Gestures
        val action1 = prefs.getString("action_1_click", "PLAY_PAUSE") ?: "PLAY_PAUSE"
        VolumeTweakService.action1Click = action1
        updateGestureRowUI(1, action1)
        rowGesture1.setOnClickListener {
            handleActionSelection("1 Click Action", VolumeTweakService.action1Click) { selected ->
                prefs.edit().putString("action_1_click", selected).apply()
                VolumeTweakService.action1Click = selected
                VolumeTweakService.instance?.rebuildSequenceMap()
                updateGestureRowUI(1, selected)
                LogBuffer.log("Config: 1 Click -> $selected")
            }
        }

        val action2 = prefs.getString("action_2_clicks", "NEXT") ?: "NEXT"
        VolumeTweakService.action2Clicks = action2
        updateGestureRowUI(2, action2)
        rowGesture2.setOnClickListener {
            handleActionSelection("2 Clicks Action", VolumeTweakService.action2Clicks) { selected ->
                prefs.edit().putString("action_2_clicks", selected).apply()
                VolumeTweakService.action2Clicks = selected
                VolumeTweakService.instance?.rebuildSequenceMap()
                updateGestureRowUI(2, selected)
                LogBuffer.log("Config: 2 Clicks -> $selected")
            }
        }

        val action3 = prefs.getString("action_3_clicks", "PREV") ?: "PREV"
        VolumeTweakService.action3Clicks = action3
        updateGestureRowUI(3, action3)
        rowGesture3.setOnClickListener {
            handleActionSelection("3 Clicks Action", VolumeTweakService.action3Clicks) { selected ->
                prefs.edit().putString("action_3_clicks", selected).apply()
                VolumeTweakService.action3Clicks = selected
                VolumeTweakService.instance?.rebuildSequenceMap()
                updateGestureRowUI(3, selected)
                LogBuffer.log("Config: 3 Clicks -> $selected")
            }
        }

        val action4 = prefs.getString("action_4_clicks", "SKIP_FWD_15") ?: "SKIP_FWD_15"
        VolumeTweakService.action4Clicks = action4
        updateGestureRowUI(4, action4)
        rowGesture4.setOnClickListener {
            handleActionSelection("4 Clicks Action", VolumeTweakService.action4Clicks) { selected ->
                prefs.edit().putString("action_4_clicks", selected).apply()
                VolumeTweakService.action4Clicks = selected
                VolumeTweakService.instance?.rebuildSequenceMap()
                updateGestureRowUI(4, selected)
                LogBuffer.log("Config: 4 Clicks -> $selected")
            }
        }

        // Sensitivity (Dual-Press Window) Customizer with Live Test Pad
        val windowMs = prefs.getLong("dual_press_window", 200L)
        VolumeTweakService.dualPressWindowMs = windowMs
        tvSensitivity.text = formatSensitivityLabel(windowMs)
        rowSensitivity.setOnClickListener {
            showSensitivityDialog(VolumeTweakService.dualPressWindowMs) { selectedMs ->
                prefs.edit().putLong("dual_press_window", selectedMs).apply()
                VolumeTweakService.dualPressWindowMs = selectedMs
                tvSensitivity.text = formatSensitivityLabel(selectedMs)
                LogBuffer.log("Config: Window -> ${selectedMs}ms")
            }
        }

        // Combo Sequences Setup
        val isCombo = prefs.getBoolean("combo_sequences_enabled", true)
        switchCombo.isChecked = isCombo
        VolumeTweakService.comboSequencesEnabled = isCombo
        layoutComboOptions.visibility = if (isCombo) View.VISIBLE else View.GONE

        switchCombo.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("combo_sequences_enabled", isChecked).apply()
            VolumeTweakService.comboSequencesEnabled = isChecked
            VolumeTweakService.instance?.rebuildSequenceMap()
            layoutComboOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            LogBuffer.log("Combo Sequences: ${if (isChecked) "ENABLED" else "DISABLED"}")
        }

        // Load & Render Dynamic Custom Combos
        val savedCombosJson = prefs.getString("custom_combos_json", null)
        customCombosList.clear()
        customCombosList.addAll(CustomCombo.parseList(savedCombosJson))
        VolumeTweakService.customCombos = customCombosList.toList()
        renderCustomCombos()

        btnAddCustomCombo.setOnClickListener {
            showSequenceBuilderDialog()
        }

        // Haptic Feedback Switch
        val isHaptic = prefs.getBoolean("haptic_feedback", true)
        switchHaptic.isChecked = isHaptic
        VolumeTweakService.hapticReactionEnabled = isHaptic
        switchHaptic.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("haptic_feedback", isChecked).apply()
            VolumeTweakService.hapticReactionEnabled = isChecked
            if (isChecked) {
                HapticFeedbackController.vibrate(this, 1)
            }
            LogBuffer.log("Haptic feedback: ${if (isChecked) "ENABLED" else "DISABLED"}")
        }

        // Proximity Sensor Guard Switch
        val isProximity = prefs.getBoolean("proximity_pocket_guard", false)
        switchProximity.isChecked = isProximity
        VolumeTweakService.proximitySensorEnabled = isProximity
        switchProximity.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("proximity_pocket_guard", isChecked).apply()
            VolumeTweakService.proximitySensorEnabled = isChecked
            VolumeTweakService.instance?.setProximityGuardEnabled(isChecked)
            LogBuffer.log("Proximity Guard: ${if (isChecked) "ENABLED" else "DISABLED"}")
        }

        // Always-Active Switch (Gestures work anytime, even without active music playback)
        val isAlwaysActive = prefs.getBoolean("always_active", true)
        switchAlwaysActive.isChecked = isAlwaysActive
        VolumeTweakService.alwaysActiveEnabled = isAlwaysActive
        switchAlwaysActive.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("always_active", isChecked).apply()
            VolumeTweakService.alwaysActiveEnabled = isChecked
            VolumeTweakService.instance?.updateAudioPlaybackMonitoring()
            LogBuffer.log("Always-Active mode: ${if (isChecked) "ENABLED (Gestures trigger anytime)" else "DISABLED (Music playback required)"}")
        }

        // Zero-Overlay / Native Pass-Through Switch
        // Default OFF = Smart Defer (zero volume overlay on Play/Pause dual-press + snappy 75ms hold ramping)
        val isNativePassthrough = prefs.getBoolean("native_volume_passthrough", false)
        switchNativePassthrough.isChecked = isNativePassthrough
        VolumeTweakService.nativeVolumePassthrough = isNativePassthrough
        switchNativePassthrough.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("native_volume_passthrough", isChecked).apply()
            VolumeTweakService.nativeVolumePassthrough = isChecked
            LogBuffer.log(
                if (isChecked) "Mode: Native Pass-Through (0ms screenshot, may flash volume HUD on dual-press)"
                else "Mode: Zero-Overlay Smart Defer (no volume overlay on Play/Pause dual-press)"
            )
        }

        // Auto Cloud Sync Switch
        val isAutoCloudSync = prefs.getBoolean("auto_cloud_sync", true)
        switchAutoCloudSync.isChecked = isAutoCloudSync
        VolumeTweakService.autoCloudSyncEnabled = isAutoCloudSync
        switchAutoCloudSync.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("auto_cloud_sync", isChecked).apply()
            VolumeTweakService.autoCloudSyncEnabled = isChecked
            LogBuffer.log("Auto Cloud Sync: ${if (isChecked) "ENABLED (Glitch auto-upload active)" else "DISABLED"}")
        }

        // Test Mode Switch
        val isTestMode = prefs.getBoolean("test_mode", false)
        switchTestMode.isChecked = isTestMode
        VolumeTweakService.testModeEnabled = isTestMode
        switchTestMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("test_mode", isChecked).apply()
            VolumeTweakService.testModeEnabled = isChecked
            LogBuffer.log("Test mode: ${if (isChecked) "ON (Music bypass active)" else "OFF (Music required)"}")
        }

        // Glyph Switch
        val isGlyph = prefs.getBoolean("glyph_reaction", false)
        switchGlyph.isChecked = isGlyph
        VolumeTweakService.glyphReactionEnabled = isGlyph
        switchGlyph.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("glyph_reaction", isChecked).apply()
            VolumeTweakService.glyphReactionEnabled = isChecked
            LogBuffer.log("Glyph reaction: ${if (isChecked) "ENABLED" else "DISABLED"}")
        }

        // Whitelist Multi-App Configuration
        val savedWhitelist = prefs.getStringSet("target_apps", emptySet()) ?: emptySet()
        VolumeTweakService.targetAppPackages = savedWhitelist
        updateWhitelistSummaryUI(savedWhitelist)

        layoutWhitelistSelector.setOnClickListener {
            showAppPickerDialog()
        }

        btnEnableService.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        btnEnableNotificationService.setOnClickListener {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            startActivity(intent)
        }

        btnClearLogs.setOnClickListener {
            LogBuffer.clear()
        }

        btnCopyLogs.setOnClickListener {
            val text = LogBuffer.getAllLogsText()
            if (text.isNotBlank()) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("VolumeTweakLogs", text)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Logs copied to clipboard", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No logs to copy", Toast.LENGTH_SHORT).show()
            }
        }

        // Diagnostic Report Button
        btnSendDiagnosticReport.setOnClickListener {
            showDiagnosticReportDialog()
        }

        // Upload Cloud Logs Button
        btnUploadCloudLogs.setOnClickListener {
            triggerCloudLogUpload()
        }

        // Cloud Log Quick Status Bar
        layoutCloudStatusBar.setOnClickListener {
            val prefs = getSharedPreferences("volume_tweak_prefs", Context.MODE_PRIVATE)
            val url = prefs.getString("last_cloud_log_url", null)
            if (!url.isNullOrBlank()) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Volume Tweak Cloud Log", url)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Cloud Log URL copied to clipboard!", Toast.LENGTH_SHORT).show()
                showCloudLogSuccessDialog(url)
            } else {
                triggerCloudLogUpload()
            }
        }

        // Theme Customization Controls
        setupThemeControls()
    }

    private fun renderCustomCombos() {
        containerCustomCombos.removeAllViews()
        val inflater = LayoutInflater.from(this)

        if (customCombosList.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No combos added yet. Tap '+ ADD CUSTOM SEQUENCE' below."
                setTextColor(Color.parseColor("#666666"))
                textSize = 12f
                setPadding(0, 16, 0, 16)
            }
            containerCustomCombos.addView(emptyTv)
            return
        }

        for (combo in customCombosList) {
            val itemView = inflater.inflate(R.layout.item_custom_combo, containerCustomCombos, false)

            val tvSequence = itemView.findViewById<TextView>(R.id.tvComboSequence)
            val tvAction = itemView.findViewById<TextView>(R.id.tvComboAction)
            val imgIcon = itemView.findViewById<ImageView>(R.id.imgComboIcon)
            val switchItem = itemView.findViewById<MaterialSwitch>(R.id.switchComboItem)
            val btnDelete = itemView.findViewById<ImageView>(R.id.btnDeleteCombo)
            val layoutRow = itemView.findViewById<View>(R.id.layoutComboRow)

            tvSequence.text = combo.getDisplaySequence()
            tvAction.text = ActionRegistry.getTitle(combo.action)
            imgIcon.setImageResource(ActionRegistry.getIcon(combo.action))
            switchItem.isChecked = combo.isEnabled

            switchItem.setOnCheckedChangeListener { _, isChecked ->
                combo.isEnabled = isChecked
                saveCustomCombosToPrefs()
            }

            layoutRow.setOnClickListener {
                handleActionSelection("Action for ${combo.getDisplaySequence()}", combo.action) { newAction ->
                    combo.action = newAction
                    tvAction.text = ActionRegistry.getTitle(newAction)
                    imgIcon.setImageResource(ActionRegistry.getIcon(newAction))
                    saveCustomCombosToPrefs()
                }
            }

            btnDelete.setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Delete Sequence")
                    .setMessage("Remove sequence '${combo.getDisplaySequence()}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        customCombosList.remove(combo)
                        saveCustomCombosToPrefs()
                        renderCustomCombos()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }

            containerCustomCombos.addView(itemView)
        }
    }

    private fun saveCustomCombosToPrefs() {
        val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val jsonStr = CustomCombo.toJsonList(customCombosList)
        prefs.edit().putString("custom_combos_json", jsonStr).apply()
        VolumeTweakService.customCombos = customCombosList.toList()
        VolumeTweakService.instance?.rebuildSequenceMap()
        LogBuffer.log("[COMBO CONFIG] Saved ${customCombosList.size} sequences")
    }

    private fun showSequenceBuilderDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_sequence_builder, null)
        val builderTokens = mutableListOf("DUAL")
        var chosenAction = "SKIP_FORWARD:15"

        val tvDisplay = dialogView.findViewById<TextView>(R.id.tvBuilderSequenceDisplay)
        val tvActionTitle = dialogView.findViewById<TextView>(R.id.tvBuilderActionTitle)
        val imgActionIcon = dialogView.findViewById<ImageView>(R.id.imgBuilderActionIcon)
        val rowSelectAction = dialogView.findViewById<View>(R.id.rowBuilderSelectAction)

        val btnDual = dialogView.findViewById<MaterialButton>(R.id.btnTokenDual)
        val btnDualHold = dialogView.findViewById<MaterialButton>(R.id.btnTokenDualHold)
        val btnUp = dialogView.findViewById<MaterialButton>(R.id.btnTokenUp)
        val btnUpHold = dialogView.findViewById<MaterialButton>(R.id.btnTokenUpHold)
        val btnDown = dialogView.findViewById<MaterialButton>(R.id.btnTokenDown)
        val btnDownHold = dialogView.findViewById<MaterialButton>(R.id.btnTokenDownHold)
        val btnBackspace = dialogView.findViewById<MaterialButton>(R.id.btnTokenBackspace)
        val btnClear = dialogView.findViewById<MaterialButton>(R.id.btnTokenClear)

        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnBuilderCancel)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnBuilderSave)

        fun updateUI() {
            if (builderTokens.isEmpty()) {
                tvDisplay.text = "No inputs added yet"
                tvDisplay.setTextColor(Color.parseColor("#7A7A7A"))
            } else {
                tvDisplay.text = builderTokens.joinToString(" → ") { CustomCombo.formatToken(it) }
                tvDisplay.setTextColor(Color.WHITE)
            }
            tvActionTitle.text = ActionRegistry.getTitle(chosenAction)
            imgActionIcon.setImageResource(ActionRegistry.getIcon(chosenAction))
        }

        updateUI()

        btnDual.setOnClickListener { builderTokens.add("DUAL"); updateUI() }
        btnDualHold.setOnClickListener { builderTokens.add("DUAL_HOLD"); updateUI() }
        btnUp.setOnClickListener { builderTokens.add("UP"); updateUI() }
        btnUpHold.setOnClickListener { builderTokens.add("UP_HOLD"); updateUI() }
        btnDown.setOnClickListener { builderTokens.add("DOWN"); updateUI() }
        btnDownHold.setOnClickListener { builderTokens.add("DOWN_HOLD"); updateUI() }

        btnBackspace.setOnClickListener {
            if (builderTokens.isNotEmpty()) {
                builderTokens.removeAt(builderTokens.size - 1)
                updateUI()
            }
        }

        btnClear.setOnClickListener {
            builderTokens.clear()
            updateUI()
        }

        rowSelectAction.setOnClickListener {
            handleActionSelection("Select Sequence Action", chosenAction) { selected ->
                chosenAction = selected
                updateUI()
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            if (builderTokens.isEmpty()) {
                Toast.makeText(this, "Please add at least one button step.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newCombo = CustomCombo(
                id = "combo_${System.currentTimeMillis()}",
                tokens = builderTokens.toList(),
                action = chosenAction,
                isEnabled = true
            )
            customCombosList.add(newCombo)
            saveCustomCombosToPrefs()
            renderCustomCombos()
            dialog.dismiss()
            Toast.makeText(this, "Custom sequence added!", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun updateMasterStatusUI(isActive: Boolean) {
        val theme = ThemeManager.getCurrentTheme(this)
        if (isActive) {
            tvMasterStatusTitle.text = "TWEAK ACTIVE"
            tvMasterStatusTitle.setTextColor(theme.getPrimaryColor())
            tvMasterStatusSubtitle.text = "Listening for volume gestures"
        } else {
            tvMasterStatusTitle.text = "TWEAK SUSPENDED"
            tvMasterStatusTitle.setTextColor(Color.parseColor("#888888"))
            tvMasterStatusSubtitle.text = "Volume buttons 100% normal (sleeping)"
        }
    }

    private fun formatSensitivityLabel(ms: Long): String {
        val desc = when {
            ms <= 110L -> "Tight"
            ms <= 170L -> "Balanced"
            ms <= 240L -> "Relaxed"
            else -> "One-Thumb"
        }
        return "$desc (${ms}ms)"
    }

    private fun updateGestureRowUI(index: Int, actionId: String) {
        val title = ActionRegistry.getTitle(actionId)
        val iconRes = ActionRegistry.getIcon(actionId)
        when (index) {
            1 -> {
                tvAction1.text = title
                imgActionIcon1.setImageResource(iconRes)
            }
            2 -> {
                tvAction2.text = title
                imgActionIcon2.setImageResource(iconRes)
            }
            3 -> {
                tvAction3.text = title
                imgActionIcon3.setImageResource(iconRes)
            }
            4 -> {
                tvAction4.text = title
                imgActionIcon4.setImageResource(iconRes)
            }
        }
    }

    private fun handleActionSelection(title: String, currentAction: String, onFinalAction: (String) -> Unit) {
        showActionPicker(title, currentAction) { chosenActionId ->
            val actionDef = ActionRegistry.getAction(chosenActionId)
            if (actionDef != null) {
                if (actionDef.parameterType == ParameterType.PACKAGE_NAME) {
                    showSingleAppPickerDialog(currentAction, onFinalAction)
                } else if (actionDef.parameterType != ParameterType.NONE) {
                    showParameterDialog(chosenActionId, currentAction, onFinalAction)
                } else {
                    onFinalAction(chosenActionId)
                }
            } else {
                onFinalAction(chosenActionId)
            }
        }
    }

    private fun showSingleAppPickerDialog(currentActionStr: String, onComplete: (String) -> Unit) {
        val pm = packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        val appList = mutableListOf<AppItem>()
        appList.add(AppItem("Volume Button Tweak (This App)", packageName))

        for (app in installedApps) {
            val pkg = app.packageName
            if (pkg == packageName) continue
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                val label = pm.getApplicationLabel(app).toString()
                appList.add(AppItem(label, pkg))
            }
        }

        val ourApp = appList.removeAt(0)
        appList.sortBy { it.label.lowercase() }
        appList.add(0, ourApp)

        val appNames = appList.map { it.label }.toTypedArray()
        val currentPkg = ActionRegistry.getParam(currentActionStr) ?: packageName
        val checkedIndex = appList.indexOfFirst { it.packageName == currentPkg }.coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Select App to Launch")
            .setSingleChoiceItems(appNames, checkedIndex) { dialog, which ->
                val selectedPkg = appList[which].packageName
                onComplete("LAUNCH_APP:$selectedPkg")
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showActionPicker(title: String, currentActionId: String, onSelect: (String) -> Unit) {
        val actions = ActionRegistry.ALL_ACTIONS
        val baseCurrent = ActionRegistry.getBaseId(currentActionId)

        val adapter = object : ArrayAdapter<TweakAction>(this, 0, actions) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_action_picker, parent, false)
                val item = getItem(position)!!
                val img = view.findViewById<ImageView>(R.id.imgPickerIcon)
                val tvTitle = view.findViewById<TextView>(R.id.tvPickerTitle)
                val tvDesc = view.findViewById<TextView>(R.id.tvPickerDesc)

                img.setImageResource(item.iconRes)
                tvTitle.text = item.title
                tvDesc.text = item.description

                if (item.id == baseCurrent) {
                    tvTitle.setTextColor(Color.parseColor("#D71921"))
                } else {
                    tvTitle.setTextColor(Color.WHITE)
                }

                return view
            }
        }

        var dialog: AlertDialog? = null
        dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setAdapter(adapter) { _, which ->
                onSelect(actions[which].id)
                dialog?.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
    }

    private fun showParameterDialog(chosenActionId: String, currentActionStr: String, onComplete: (String) -> Unit) {
        val baseId = ActionRegistry.getBaseId(chosenActionId)
        val actionDef = ActionRegistry.getAction(baseId) ?: return onComplete(chosenActionId)
        val currentParam = ActionRegistry.getIntParam(currentActionStr) ?: (actionDef.defaultParam.toIntOrNull() ?: 15)

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_action_parameter, null)
        val imgIcon = dialogView.findViewById<ImageView>(R.id.imgParamActionIcon)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvParamDialogTitle)
        val tvSubtitle = dialogView.findViewById<TextView>(R.id.tvParamDialogSubtitle)
        val tvValueDisplay = dialogView.findViewById<TextView>(R.id.tvParamValueDisplay)
        val seekParam = dialogView.findViewById<SeekBar>(R.id.seekParam)
        val tvMin = dialogView.findViewById<TextView>(R.id.tvParamMin)
        val tvMax = dialogView.findViewById<TextView>(R.id.tvParamMax)
        val containerChips = dialogView.findViewById<LinearLayout>(R.id.containerParamChips)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnParamCancel)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnParamSave)

        imgIcon.setImageResource(actionDef.iconRes)
        tvTitle.text = actionDef.title.uppercase()

        var selectedParamValue = currentParam
        val dp = resources.displayMetrics.density

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        when (actionDef.parameterType) {
            ParameterType.SECONDS -> {
                tvSubtitle.text = "Set how many seconds to skip on each trigger."
                tvMin.text = "5s"
                tvMax.text = "120s"
                seekParam.max = 115
                seekParam.progress = (selectedParamValue - 5).coerceIn(0, 115)

                fun updateSec(sec: Int) {
                    selectedParamValue = sec
                    tvValueDisplay.text = "$sec seconds"
                }
                updateSec(selectedParamValue)

                seekParam.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) updateSec(p + 5)
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })

                val presets = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
                for (p in presets) {
                    val btn = MaterialButton(androidx.appcompat.view.ContextThemeWrapper(this, R.style.Widget_VolumeTweak_PresetChip)).apply {
                        text = "${p}s"
                        minWidth = (56 * dp).toInt()
                        maxLines = 1
                        isSingleLine = true
                        ellipsize = null
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = (8 * dp).toInt()
                        }
                        setOnClickListener {
                            seekParam.progress = (p - 5).coerceIn(0, 115)
                            updateSec(p)
                        }
                    }
                    containerChips.addView(btn)
                }
            }

            ParameterType.PERCENTAGE -> {
                tvSubtitle.text = "Set exact audio playback volume percentage."
                tvMin.text = "0%"
                tvMax.text = "100%"
                seekParam.max = 100
                seekParam.progress = selectedParamValue.coerceIn(0, 100)

                fun updatePct(pct: Int) {
                    selectedParamValue = pct
                    tvValueDisplay.text = "$pct%"
                }
                updatePct(selectedParamValue)

                seekParam.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) updatePct(p)
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })

                val presets = listOf(0, 10, 25, 35, 50, 65, 75, 85, 100)
                for (p in presets) {
                    val btn = MaterialButton(androidx.appcompat.view.ContextThemeWrapper(this, R.style.Widget_VolumeTweak_PresetChip)).apply {
                        text = "${p}%"
                        minWidth = (56 * dp).toInt()
                        maxLines = 1
                        isSingleLine = true
                        ellipsize = null
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = (8 * dp).toInt()
                        }
                        setOnClickListener {
                            seekParam.progress = p
                            updatePct(p)
                        }
                    }
                    containerChips.addView(btn)
                }
            }

            ParameterType.STEP_PERCENT -> {
                tvSubtitle.text = "Set percentage to increment or decrement volume."
                tvMin.text = "-30%"
                tvMax.text = "+30%"
                seekParam.max = 60
                seekParam.progress = (selectedParamValue + 30).coerceIn(0, 60)

                fun updateStep(step: Int) {
                    selectedParamValue = step
                    tvValueDisplay.text = if (step >= 0) "+$step%" else "$step%"
                }
                updateStep(selectedParamValue)

                seekParam.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) updateStep(p - 30)
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })

                val presets = listOf(5, 10, 15, 20, 25, -5, -10, -15, -20, -25)
                for (p in presets) {
                    val btn = MaterialButton(androidx.appcompat.view.ContextThemeWrapper(this, R.style.Widget_VolumeTweak_PresetChip)).apply {
                        text = if (p >= 0) "+$p%" else "$p%"
                        minWidth = (56 * dp).toInt()
                        maxLines = 1
                        isSingleLine = true
                        ellipsize = null
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = (8 * dp).toInt()
                        }
                        setOnClickListener {
                            seekParam.progress = (p + 30).coerceIn(0, 60)
                            updateStep(p)
                        }
                    }
                    containerChips.addView(btn)
                }
            }

            ParameterType.MINUTES -> {
                tvSubtitle.text = "Set countdown timer duration in minutes."
                tvMin.text = "1m"
                tvMax.text = "60m"
                seekParam.max = 59
                seekParam.progress = (selectedParamValue - 1).coerceIn(0, 59)

                fun updateMin(min: Int) {
                    selectedParamValue = min
                    tvValueDisplay.text = "$min min"
                }
                updateMin(selectedParamValue)

                seekParam.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) updateMin(p + 1)
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })

                val presets = listOf(1, 2, 3, 5, 10, 15, 20, 30, 45, 60)
                for (p in presets) {
                    val btn = MaterialButton(androidx.appcompat.view.ContextThemeWrapper(this, R.style.Widget_VolumeTweak_PresetChip)).apply {
                        text = "${p}m"
                        minWidth = (56 * dp).toInt()
                        maxLines = 1
                        isSingleLine = true
                        ellipsize = null
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = (8 * dp).toInt()
                        }
                        setOnClickListener {
                            seekParam.progress = (p - 1).coerceIn(0, 59)
                            updateMin(p)
                        }
                    }
                    containerChips.addView(btn)
                }
            }

            ParameterType.NONE, ParameterType.PACKAGE_NAME -> {
                dialog.dismiss()
                onComplete(chosenActionId)
                return
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnSave.setOnClickListener {
            dialog.dismiss()
            onComplete("${baseId}:${selectedParamValue}")
        }

        dialog.show()
    }

    private fun showSensitivityDialog(currentMs: Long, onSelect: (Long) -> Unit) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_sensitivity_test, null)

        val tvValue = dialogView.findViewById<TextView>(R.id.tvSensitivityMsValue)
        val tvDescriptor = dialogView.findViewById<TextView>(R.id.tvSensitivityDescriptor)
        val seekBar = dialogView.findViewById<SeekBar>(R.id.seekSensitivity)

        val btnPresetTight = dialogView.findViewById<MaterialButton>(R.id.btnPresetTight)
        val btnPresetBalanced = dialogView.findViewById<MaterialButton>(R.id.btnPresetBalanced)
        val btnPresetRelaxed = dialogView.findViewById<MaterialButton>(R.id.btnPresetRelaxed)
        val btnPresetWide = dialogView.findViewById<MaterialButton>(R.id.btnPresetWide)

        val btnPadUp = dialogView.findViewById<MaterialButton>(R.id.btnPadVolUp)
        val btnPadDown = dialogView.findViewById<MaterialButton>(R.id.btnPadVolDown)
        val tvDelta = dialogView.findViewById<TextView>(R.id.tvTestPadDelta)
        val tvVerdict = dialogView.findViewById<TextView>(R.id.tvTestPadVerdict)
        val btnApply = dialogView.findViewById<MaterialButton>(R.id.btnTestPadApply)

        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnSensitivityCancel)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSensitivitySave)

        var selectedMs = currentMs.coerceIn(60L, 400L)

        fun updateUI(ms: Long) {
            selectedMs = ms.coerceIn(60L, 400L)
            tvValue.text = "${selectedMs} ms"
            seekBar.progress = (selectedMs - 60L).toInt()

            val desc = when {
                selectedMs <= 110L -> "TIGHT / RAPID"
                selectedMs <= 170L -> "BALANCED"
                selectedMs <= 240L -> "RELAXED"
                else -> "ONE-THUMB / WIDE"
            }
            tvDescriptor.text = desc
        }

        updateUI(selectedMs)

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    updateUI((progress + 60).toLong())
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnPresetTight.setOnClickListener { updateUI(100L) }
        btnPresetBalanced.setOnClickListener { updateUI(160L) }
        btnPresetRelaxed.setOnClickListener { updateUI(220L) }
        btnPresetWide.setOnClickListener { updateUI(280L) }

        var testUpTime = 0L
        var testDownTime = 0L

        fun evaluateTestPress() {
            if (testUpTime > 0 && testDownTime > 0) {
                val diff = Math.abs(testUpTime - testDownTime)
                if (diff < 1500) {
                    tvDelta.text = "Measured Time Gap: ${diff} ms"
                    if (diff <= selectedMs) {
                        tvVerdict.text = "SUCCESS: Within window! Registered as Dual Press."
                        tvVerdict.setTextColor(Color.parseColor("#4CAF50"))
                        HapticFeedbackController.vibrateTick(this@MainActivity)
                    } else {
                        val lateBy = diff - selectedMs
                        tvVerdict.text = "MISSED: Second key was ${lateBy}ms too late for current slider."
                        tvVerdict.setTextColor(Color.parseColor("#E50914"))
                    }

                    val recommended = (diff + 20L).coerceIn(60L, 400L)
                    btnApply.visibility = View.VISIBLE
                    btnApply.text = "SET SLIDER TO ${recommended}ms (+20ms BUFFER)"
                    btnApply.setOnClickListener {
                        updateUI(recommended)
                        Toast.makeText(this@MainActivity, "Slider updated to ${recommended}ms", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        btnPadUp.setOnClickListener {
            testUpTime = SystemClock.uptimeMillis()
            evaluateTestPress()
        }

        btnPadDown.setOnClickListener {
            testDownTime = SystemClock.uptimeMillis()
            evaluateTestPress()
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Forward physical hardware key presses directly from accessibility service
        VolumeTweakService.testPadListener = { keyCode, isDown ->
            if (isDown) {
                runOnUiThread {
                    if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                        testUpTime = SystemClock.uptimeMillis()
                        btnPadUp.isPressed = true
                        btnPadUp.postDelayed({ btnPadUp.isPressed = false }, 180)
                        evaluateTestPress()
                    } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                        testDownTime = SystemClock.uptimeMillis()
                        btnPadDown.isPressed = true
                        btnPadDown.postDelayed({ btnPadDown.isPressed = false }, 180)
                        evaluateTestPress()
                    }
                }
            }
        }

        dialog.setOnDismissListener {
            VolumeTweakService.testPadListener = null
        }

        dialog.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    testUpTime = SystemClock.uptimeMillis()
                    btnPadUp.isPressed = true
                    btnPadUp.postDelayed({ btnPadUp.isPressed = false }, 180)
                    evaluateTestPress()
                    return@setOnKeyListener true
                } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                    testDownTime = SystemClock.uptimeMillis()
                    btnPadDown.isPressed = true
                    btnPadDown.postDelayed({ btnPadDown.isPressed = false }, 180)
                    evaluateTestPress()
                    return@setOnKeyListener true
                }
            }
            false
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            onSelect(selectedMs)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showUpdateAvailableDialog(result: UpdateChecker.CheckResult) {
        val apkUrl = result.downloadUrl
        if (apkUrl.isNullOrBlank()) {
            Toast.makeText(this, "No download URL available for this update.", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Update Available: ${result.latestVersion}")
            .setMessage("A new version is ready to install!\n\nRelease info:\n${result.releaseNotes ?: "Performance improvements and bug fixes."}")
            .setPositiveButton("Update Now") { _, _ ->
                startInAppUpdate(apkUrl)
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun startInAppUpdate(downloadUrl: String) {
        val dp = resources.displayMetrics.density
        val padding = (20 * dp).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }

        val tvProgress = TextView(this).apply {
            text = "Downloading update... 0%"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            setPadding(0, 0, 0, (12 * dp).toInt())
        }

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = false
            max = 100
            progress = 0
        }

        layout.addView(tvProgress)
        layout.addView(progressBar)

        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Installing Update")
            .setView(layout)
            .setCancelable(false)
            .create()

        progressDialog.show()

        UpdateChecker.downloadAndInstallApk(
            activity = this,
            downloadUrl = downloadUrl,
            onProgress = { percent ->
                progressBar.progress = percent
                tvProgress.text = "Downloading update... $percent%"
            },
            onComplete = {
                progressDialog.dismiss()
            },
            onError = { errMsg ->
                progressDialog.dismiss()
                AlertDialog.Builder(this)
                    .setTitle("Update Notice")
                    .setMessage(errMsg)
                    .setPositiveButton("OK", null)
                    .show()
            }
        )
    }

    private fun updateWhitelistSummaryUI(packages: Set<String>) {
        if (packages.isEmpty()) {
            tvWhitelistSummary.text = "All Media Apps (No Filter)"
        } else {
            val pm = packageManager
            val names = packages.map { pkg ->
                try {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (e: Exception) {
                    pkg
                }
            }
            tvWhitelistSummary.text = if (names.size == 1) {
                names.first()
            } else {
                "${names.take(2).joinToString(", ")} (+${names.size - 2} more)"
            }
        }
    }

    private fun showAppPickerDialog() {
        val pm = packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        val appList = mutableListOf<AppItem>()
        for (app in installedApps) {
            val pkg = app.packageName
            if (pkg == packageName) continue
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                val label = pm.getApplicationLabel(app).toString()
                appList.add(AppItem(label, pkg))
            }
        }

        appList.sortBy { it.label.lowercase() }

        val appNames = appList.map { it.label }.toTypedArray()
        val currentSelected = VolumeTweakService.targetAppPackages.toMutableSet()
        val checkedItems = BooleanArray(appList.size) { i ->
            currentSelected.contains(appList[i].packageName)
        }

        AlertDialog.Builder(this)
            .setTitle("Select Target Media Apps")
            .setMultiChoiceItems(appNames, checkedItems) { _, which, isChecked ->
                val pkg = appList[which].packageName
                if (isChecked) {
                    currentSelected.add(pkg)
                } else {
                    currentSelected.remove(pkg)
                }
            }
            .setPositiveButton("Save") { _, _ ->
                val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
                prefs.edit().putStringSet("target_apps", currentSelected).apply()
                VolumeTweakService.targetAppPackages = currentSelected
                VolumeTweakService.instance?.updateAudioPlaybackMonitoring()
                updateWhitelistSummaryUI(currentSelected)
                LogBuffer.log("Whitelist: ${currentSelected.size} apps selected")
            }
            .setNeutralButton("Clear (All Apps)") { _, _ ->
                val prefs = getSharedPreferences("prefs", Context.MODE_PRIVATE)
                prefs.edit().putStringSet("target_apps", emptySet()).apply()
                VolumeTweakService.targetAppPackages = emptySet()
                VolumeTweakService.instance?.updateAudioPlaybackMonitoring()
                updateWhitelistSummaryUI(emptySet())
                LogBuffer.log("Whitelist cleared: All media apps enabled")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupThemeControls() {
        val current = ThemeManager.getCurrentTheme(this)
        updateThemeUI(current)

        btnThemeRed.setOnClickListener { applyTheme(AppTheme.NOTHING_RED) }
        btnThemeCyan.setOnClickListener { applyTheme(AppTheme.CYBER_CYAN) }
        btnThemeMono.setOnClickListener { applyTheme(AppTheme.NOTHING_MONOCHROME) }
        btnThemeAmber.setOnClickListener { applyTheme(AppTheme.AMBER_GLOW) }
        btnThemeGreen.setOnClickListener { applyTheme(AppTheme.MATRIX_GREEN) }
        btnThemeViolet.setOnClickListener { applyTheme(AppTheme.NEON_VIOLET) }
        btnThemeCoral.setOnClickListener { applyTheme(AppTheme.SUNSET_CORAL) }
        btnThemeFrost.setOnClickListener { applyTheme(AppTheme.NORDIC_FROST) }
    }

    private fun applyTheme(theme: AppTheme) {
        ThemeManager.setTheme(this, theme)
        updateThemeUI(theme)
        LogBuffer.log("Theme active: ${theme.displayName}")
        Toast.makeText(this, "${theme.displayName} Applied", Toast.LENGTH_SHORT).show()
    }

    private fun updateThemeUI(theme: AppTheme) {
        val primary = theme.getPrimaryColor()
        val onPrimary = theme.getOnPrimaryColor()
        val rootBg = theme.getRootBgColor()
        val cardBg = theme.getCardBgColor()
        val surfaceAlt = theme.getSurfaceAltColor()
        val strokeColor = theme.getStrokeColor()
        val density = resources.displayMetrics.density

        tvCurrentThemeName.text = "${theme.displayName}  •  ${theme.subtitle}"
        tvCurrentThemeName.setTextColor(primary)

        // 1. Root & System Bars
        rootScrollView.setBackgroundColor(rootBg)
        window.statusBarColor = rootBg
        window.navigationBarColor = rootBg

        // 2. Console Surface & Text
        scrollLogs.setBackgroundColor(theme.getConsoleBgColor())
        tvLogs.setTextColor(theme.getConsoleTextColor())

        // 3. Key Accent Buttons
        btnEnableService.backgroundTintList = android.content.res.ColorStateList.valueOf(primary)
        btnEnableService.setTextColor(onPrimary)
        btnAddCustomCombo.backgroundTintList = android.content.res.ColorStateList.valueOf(surfaceAlt)
        btnAddCustomCombo.strokeColor = android.content.res.ColorStateList.valueOf(primary)
        btnAddCustomCombo.strokeWidth = (1 * density).toInt()
        btnAddCustomCombo.setTextColor(primary)

        // 4. Build cohesive switch ColorStateLists (eliminates ugly default Material3 purple)
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        val switchThumbColors = android.content.res.ColorStateList(
            states,
            intArrayOf(onPrimary, Color.parseColor("#B0B0B0"))
        )
        val switchTrackColors = android.content.res.ColorStateList(
            states,
            intArrayOf(primary, surfaceAlt)
        )
        val switchTrackDecorColors = android.content.res.ColorStateList(
            states,
            intArrayOf(primary, strokeColor)
        )

        // 5. Recursively theme ALL cards, switches, rounded shapes, and dividers
        val skipIds = setOf(
            R.id.btnThemeRed, R.id.btnThemeCyan, R.id.btnThemeMono, R.id.btnThemeAmber,
            R.id.btnThemeGreen, R.id.btnThemeViolet, R.id.btnThemeCoral, R.id.btnThemeFrost,
            R.id.scrollLogs, R.id.tvLogs, R.id.btnEnableService, R.id.btnAddCustomCombo,
            R.id.tvStatus, R.id.tvNotificationStatus, R.id.tvCurrentThemeName
        )
        applyThemeRecursive(
            rootScrollView,
            cardBg,
            surfaceAlt,
            strokeColor,
            primary,
            switchThumbColors,
            switchTrackColors,
            switchTrackDecorColors,
            skipIds,
            (1 * density).toInt().coerceAtLeast(1)
        )

        // 6. Explicitly ensure header/master/theme/gesture/console cards use crisp surface & stroke
        val allCards = listOf(cardHeader, cardMaster, cardThemes, cardGestures, cardConsole)
        val cardBgState = android.content.res.ColorStateList.valueOf(cardBg)
        for (card in allCards) {
            card.setCardBackgroundColor(cardBgState)
            card.strokeColor = strokeColor
        }

        // 7. Theme Pill Buttons
        val themeButtons = listOf(
            btnThemeRed to AppTheme.NOTHING_RED,
            btnThemeCyan to AppTheme.CYBER_CYAN,
            btnThemeMono to AppTheme.NOTHING_MONOCHROME,
            btnThemeAmber to AppTheme.AMBER_GLOW,
            btnThemeGreen to AppTheme.MATRIX_GREEN,
            btnThemeViolet to AppTheme.NEON_VIOLET,
            btnThemeCoral to AppTheme.SUNSET_CORAL,
            btnThemeFrost to AppTheme.NORDIC_FROST
        )

        for ((btn, t) in themeButtons) {
            if (t == theme) {
                btn.backgroundTintList = android.content.res.ColorStateList.valueOf(t.getPrimaryColor())
                btn.setTextColor(t.getOnPrimaryColor())
                btn.strokeWidth = 0
            } else {
                btn.backgroundTintList = android.content.res.ColorStateList.valueOf(surfaceAlt)
                btn.setTextColor(Color.parseColor("#C8C8C8"))
                btn.strokeColor = android.content.res.ColorStateList.valueOf(t.getPrimaryColor())
                btn.strokeWidth = (1 * density).toInt()
            }
        }

        // 8. Refresh accent-colored status bars if initialized
        if (::tvCloudLogStatus.isInitialized) {
            refreshCloudLogStatusBar()
        }
        if (::layoutCloudStatusBar.isInitialized) {
            layoutCloudStatusBar.setBackgroundColor(surfaceAlt)
        }
        if (::tvMasterStatusTitle.isInitialized && ::switchMasterKill.isInitialized) {
            updateMasterStatusUI(switchMasterKill.isChecked)
        }
    }

    private fun applyThemeRecursive(
        view: View,
        cardBg: Int,
        surfaceAlt: Int,
        strokeColor: Int,
        primaryColor: Int,
        switchThumbColors: android.content.res.ColorStateList,
        switchTrackColors: android.content.res.ColorStateList,
        switchTrackDecorColors: android.content.res.ColorStateList,
        skipIds: Set<Int>,
        strokePx: Int
    ) {
        if (!skipIds.contains(view.id)) {
            when (view) {
                is MaterialCardView -> {
                    view.setCardBackgroundColor(android.content.res.ColorStateList.valueOf(cardBg))
                    view.strokeColor = strokeColor
                }
                is MaterialSwitch -> {
                    view.thumbTintList = switchThumbColors
                    view.trackTintList = switchTrackColors
                    view.trackDecorationTintList = switchTrackDecorColors
                }
                is ImageView -> {
                    // Tint subtle action icons softly while leaving brand logo untouched
                    if (view.id == R.id.imgActionIcon1 || view.id == R.id.imgActionIcon2 ||
                        view.id == R.id.imgActionIcon3 || view.id == R.id.imgActionIcon4
                    ) {
                        view.imageTintList = android.content.res.ColorStateList.valueOf(primaryColor)
                    }
                }
                else -> {
                    val bg = view.background
                    if (bg is android.graphics.drawable.GradientDrawable) {
                        val mutated = bg.mutate() as android.graphics.drawable.GradientDrawable
                        mutated.setColor(surfaceAlt)
                        mutated.setStroke(strokePx, strokeColor)
                        view.background = mutated
                    } else if (view.id == R.id.layoutPermissionBanner ||
                        view.id == R.id.layoutNotificationBanner ||
                        view.id == R.id.layoutWhitelistSelector
                    ) {
                        view.setBackgroundColor(surfaceAlt)
                    }
                }
            }
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyThemeRecursive(
                    view.getChildAt(i),
                    cardBg,
                    surfaceAlt,
                    strokeColor,
                    primaryColor,
                    switchThumbColors,
                    switchTrackColors,
                    switchTrackDecorColors,
                    skipIds,
                    strokePx
                )
            }
        }
    }

    private fun showRollbackDialog() {
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Release History")
            .setMessage("Fetching releases from GitHub...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        UpdateChecker.fetchReleaseHistory { releases, error ->
            progressDialog.dismiss()
            if (error != null || releases.isEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Version Rollback")
                    .setMessage(error ?: "No release history found on GitHub.")
                    .setPositiveButton("OK", null)
                    .show()
                return@fetchReleaseHistory
            }

            val items = releases.map { rel ->
                val dateStr = if (rel.publishedAt.length >= 10) " (${rel.publishedAt.substring(0, 10)})" else ""
                "${rel.tag}$dateStr - ${rel.name}"
            }.toTypedArray()

            AlertDialog.Builder(this)
                .setTitle("Select Version to Rollback")
                .setItems(items) { _, which ->
                    val chosen = releases[which]
                    val apkUrl = chosen.apkUrl
                    if (apkUrl.isNullOrBlank()) {
                        Toast.makeText(this, "No APK asset found for ${chosen.tag}", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }

                    AlertDialog.Builder(this)
                        .setTitle("Rollback to ${chosen.tag}")
                        .setMessage("Download and install ${chosen.tag}?\n\nNotes:\n${chosen.body.take(250)}...")
                        .setPositiveButton("Install ${chosen.tag}") { _, _ ->
                            startInAppUpdate(apkUrl)
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
                .setNegativeButton("Close", null)
                .show()
        }
    }

    private fun showDiagnosticReportDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_diagnostic_report, null)
        val btn1h = dialogView.findViewById<MaterialButton>(R.id.btnRange1h)
        val btn5h = dialogView.findViewById<MaterialButton>(R.id.btnRange5h)
        val btn24h = dialogView.findViewById<MaterialButton>(R.id.btnRange24h)
        val btnAll = dialogView.findViewById<MaterialButton>(R.id.btnRangeAll)
        val tvSummary = dialogView.findViewById<TextView>(R.id.tvReportLogSummary)
        val etNote = dialogView.findViewById<EditText>(R.id.etDiagnosticNote)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnReportCancel)
        val btnReportCloud = dialogView.findViewById<MaterialButton>(R.id.btnReportCloud)
        val btnSend = dialogView.findViewById<MaterialButton>(R.id.btnReportSend)

        var selectedHours: Int? = 24

        fun updateRangeSelection(hours: Int?) {
            selectedHours = hours
            val activeTheme = ThemeManager.getCurrentTheme(this)
            val activeColor = activeTheme.getPrimaryColor()
            val inactiveColor = Color.parseColor("#1E1E1E")
            val activeTextColor = if (activeTheme == AppTheme.NOTHING_MONOCHROME) Color.BLACK else Color.WHITE
            val inactiveTextColor = Color.parseColor("#CCCCCC")

            btn1h.setBackgroundColor(if (hours == 1) activeColor else inactiveColor)
            btn5h.setBackgroundColor(if (hours == 5) activeColor else inactiveColor)
            btn24h.setBackgroundColor(if (hours == 24) activeColor else inactiveColor)
            btnAll.setBackgroundColor(if (hours == null) activeColor else inactiveColor)
            btn1h.setTextColor(if (hours == 1) activeTextColor else inactiveTextColor)
            btn5h.setTextColor(if (hours == 5) activeTextColor else inactiveTextColor)
            btn24h.setTextColor(if (hours == 24) activeTextColor else inactiveTextColor)
            btnAll.setTextColor(if (hours == null) activeTextColor else inactiveTextColor)

            val timeLabel = when (hours) {
                1 -> "past 1 hour"
                5 -> "past 5 hours"
                24 -> "past 24 hours"
                else -> "all-day history"
            }
            tvSummary.text = "Scanning events in $timeLabel..."
            LogBuffer.getLogCountAsync(hours) { count ->
                if (!isFinishing && !isDestroyed && selectedHours == hours) {
                    tvSummary.text = "Found $count recorded events in $timeLabel."
                }
            }
        }

        updateRangeSelection(24)

        btn1h.setOnClickListener { updateRangeSelection(1) }
        btn5h.setOnClickListener { updateRangeSelection(5) }
        btn24h.setOnClickListener { updateRangeSelection(24) }
        btnAll.setOnClickListener { updateRangeSelection(null) }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnReportCloud.setOnClickListener {
            val userNote = etNote.text.toString().trim()
            val progressDialog = AlertDialog.Builder(this)
                .setTitle("Uploading to Cloud")
                .setMessage("Uploading diagnostic log to cloud server...")
                .setCancelable(false)
                .create()
            progressDialog.show()

            CloudLogger.uploadLogs(
                context = this,
                hoursAgo = selectedHours,
                userNote = userNote,
                reason = "DIAGNOSTIC_DIALOG_UPLOAD",
                callback = object : CloudLogger.UploadCallback {
                    override fun onProgress(message: String) {
                        progressDialog.setMessage(message)
                    }

                    override fun onSuccess(url: String) {
                        progressDialog.dismiss()
                        dialog.dismiss()
                        refreshCloudLogStatusBar()
                        showCloudLogSuccessDialog(url)
                    }

                    override fun onError(error: String) {
                        progressDialog.dismiss()
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Cloud Upload Failed")
                            .setMessage(error)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            )
        }

        btnSend.setOnClickListener {
            val userNote = etNote.text.toString().trim()
            val reportText = LogBuffer.generateDiagnosticReport(this, selectedHours, userNote)

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Volume Tweak - Diagnostic Report ($currentVersionName)")
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            dialog.dismiss()
            startActivity(Intent.createChooser(sendIntent, "Share Diagnostic Report"))
            LogBuffer.log("Exported diagnostic report (${selectedHours ?: "All"}h)")
        }

        dialog.show()
    }

    private fun triggerCloudLogUpload() {
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Cloud Log Sync")
            .setMessage("Snapshotting diagnostic report and uploading to cloud...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        CloudLogger.uploadLogs(
            context = this,
            hoursAgo = 24,
            userNote = "Manual 1-Tap Cloud Sync from Event Console",
            reason = "CONSOLE_ONE_TAP",
            callback = object : CloudLogger.UploadCallback {
                override fun onProgress(message: String) {
                    progressDialog.setMessage(message)
                }

                override fun onSuccess(url: String) {
                    progressDialog.dismiss()
                    refreshCloudLogStatusBar()
                    showCloudLogSuccessDialog(url)
                }

                override fun onError(error: String) {
                    progressDialog.dismiss()
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Cloud Upload Failed")
                        .setMessage(error)
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        )
    }

    private fun showCloudLogSuccessDialog(url: String) {
        AlertDialog.Builder(this)
            .setTitle("Cloud Log Generated")
            .setMessage("Direct Cloud Log URL:\n\n$url\n\nLink copied to clipboard! You can share this URL directly with Antigravity to diagnose hardware events.")
            .setPositiveButton("Copy Link") { _, _ ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Volume Tweak Cloud Log", url)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Open in Browser") { _, _ ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(intent)
                } catch (ignored: Exception) {}
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun refreshCloudLogStatusBar() {
        val prefs = getSharedPreferences("volume_tweak_prefs", Context.MODE_PRIVATE)
        val url = prefs.getString("last_cloud_log_url", null)
        val time = prefs.getLong("last_cloud_log_time", 0L)
        if (!url.isNullOrBlank() && time > 0L) {
            val timeDiffSec = (System.currentTimeMillis() - time) / 1000
            val timeStr = when {
                timeDiffSec < 60 -> "Just now"
                timeDiffSec < 3600 -> "${timeDiffSec / 60}m ago"
                timeDiffSec < 86400 -> "${timeDiffSec / 3600}h ago"
                else -> "${timeDiffSec / 86400}d ago"
            }
            tvCloudLogStatus.text = "Cloud Log: $url ($timeStr)"
            tvCloudLogStatus.setTextColor(ThemeManager.getCurrentTheme(this).getPrimaryColor())
            tvCloudLogAction.setTextColor(ThemeManager.getCurrentTheme(this).getPrimaryColor())
            tvCloudLogAction.visibility = View.VISIBLE
        } else {
            tvCloudLogStatus.text = "Cloud Sync: Ready (Tap cloud icon to upload & copy link)"
            tvCloudLogStatus.setTextColor(Color.parseColor("#888888"))
            tvCloudLogAction.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
        refreshCloudLogStatusBar()
        startPerformanceMonitoring()

        LogBuffer.setListener { logList ->
            if (logList.isEmpty()) {
                tvLogs.text = "Awaiting events..."
            } else {
                tvLogs.text = logList.joinToString("\n")
                scrollLogs.post {
                    scrollLogs.fullScroll(ScrollView.FOCUS_DOWN)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        stopPerformanceMonitoring()
        LogBuffer.setListener(null)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        LogBuffer.trimMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPerformanceMonitoring()
        VolumeTweakService.testPadListener = null
    }

    private fun startPerformanceMonitoring() {
        stopPerformanceMonitoring()
        monitorRunnable = object : Runnable {
            private var lastRamText = ""
            private var lastCpuText = ""
            override fun run() {
                val stats = PerformanceMonitor.getMemoryStats()
                val cpuStr = PerformanceMonitor.getCpuUsagePercent()
                val ramText = String.format("RAM %.1f MB", stats.appHeapMb)
                val cpuText = "CPU $cpuStr"
                if (ramText != lastRamText) {
                    lastRamText = ramText
                    tvRamUsage.text = ramText
                }
                if (cpuText != lastCpuText) {
                    lastCpuText = cpuText
                    tvCpuUsage.text = cpuText
                }
                monitorHandler.postDelayed(this, 6000)
            }
        }
        monitorHandler.post(monitorRunnable!!)
    }

    private fun stopPerformanceMonitoring() {
        monitorRunnable?.let { monitorHandler.removeCallbacks(it) }
        monitorRunnable = null
    }

    private fun updateServiceStatus() {
        val isEnabled = isAccessibilityServiceEnabled(this, VolumeTweakService::class.java)
        if (isEnabled) {
            tvStatus.text = "ACTIVE"
            tvStatus.setTextColor(Color.parseColor("#4CAF50"))
            btnEnableService.visibility = View.GONE
        } else {
            tvStatus.text = "DISABLED"
            tvStatus.setTextColor(Color.parseColor("#E50914"))
            btnEnableService.visibility = View.VISIBLE
            btnEnableService.text = "Enable Accessibility Service"
            btnEnableService.isEnabled = true
        }

        val isNotifEnabled = isNotificationServiceEnabled(this)
        if (isNotifEnabled) {
            tvNotificationStatus.text = "ACTIVE"
            tvNotificationStatus.setTextColor(Color.parseColor("#4CAF50"))
            btnEnableNotificationService.visibility = View.GONE
        } else {
            tvNotificationStatus.text = "DISABLED"
            tvNotificationStatus.setTextColor(Color.parseColor("#E50914"))
            btnEnableNotificationService.visibility = View.VISIBLE
            btnEnableNotificationService.text = "Enable Media Seeking (YT Music / Spotify)"
            btnEnableNotificationService.isEnabled = true
        }
    }

    private fun isNotificationServiceEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        return flat != null && flat.contains(context.packageName)
    }

    private fun isAccessibilityServiceEnabled(context: Context, serviceClass: Class<*>): Boolean {
        val expectedComponentName = ComponentName(context, serviceClass)
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val stringSplitter = TextUtils.SimpleStringSplitter(':')
        stringSplitter.setString(enabledServicesSetting)

        while (stringSplitter.hasNext()) {
            val componentNameString = stringSplitter.next()
            val enabledComponentName = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponentName != null && enabledComponentName == expectedComponentName) {
                return true
            }
        }
        return false
    }
}
