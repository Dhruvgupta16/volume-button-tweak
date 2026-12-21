package com.dhruv.volumetweak

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class VolumeTweakService : AccessibilityService(), SensorEventListener {

    private lateinit var audioManager: AudioManager
    private lateinit var powerManager: PowerManager
    private var telecomManager: android.telecom.TelecomManager? = null
    private var telephonyManager: android.telephony.TelephonyManager? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())

    private var sensorManager: SensorManager? = null
    private var proximitySensor: Sensor? = null
    private var isProximityCovered = false
    private var isProximityListenerRegistered = false

    private lateinit var audioPromptHelper: AudioPromptHelper

    // Camera Hardware & Shutter Interception Guard
    private var cameraManager: CameraManager? = null
    private val activeCameraIds = mutableSetOf<String>()
    private var currentForegroundPackage: String? = null
    private var cameraCallback: CameraManager.AvailabilityCallback? = null

    // Button Physical State & System Passthrough Tracking
    private var lastVolUpTime: Long = 0
    private var lastVolDownTime: Long = 0
    private var lastVolUpReleaseTime: Long = 0
    private var lastVolDownReleaseTime: Long = 0
    private var isVolUpPressed = false
    private var isVolDownPressed = false
    private var volUpPassedDownToSystem = false
    private var volDownPassedDownToSystem = false
    private var chordFirstKeyDownCode = 0
    private var chordFirstKeyInitialVol = -1
    private var lastHardwareKeyEventTime: Long = 0
    private var lastRepeatVolumeStepTime: Long = 0

    // Stuck-Key Safety Watchdog
    private var stuckKeyWatchdogRunnable: Runnable? = null
    private val STUCK_KEY_WATCHDOG_TIMEOUT_MS = 2500L

    // Deferral & Continuous Ramp
    private var pendingSinglePressRunnable: Runnable? = null
    private var pendingSinglePressKeyCode: Int = 0
    private var continuousRampRunnable: Runnable? = null
    private var sleepTimerRunnable: Runnable? = null

    // Universal Sequence Engine State
    private val currentSequence = mutableListOf<String>()
    private var isSequenceActive = false
    private var isDualPressActive = false
    private var isDualTokenEmitted = false
    private var isHoldTriggered = false
    private var activeHoldRunnable: Runnable? = null
    private var pendingSequenceTimeoutRunnable: Runnable? = null
    private var pendingSequenceTapRunnable: Runnable? = null
    private var lastActionExecuteTime: Long = 0

    // Session memory to support resume when music was paused via tweak
    private var lastTweakActionTime: Long = 0

    // Actively detected playing media app & zero-reflection caches
    private var detectedPlayingPackage: String? = null
    private var audioPlaybackCallback: AudioManager.AudioPlaybackCallback? = null
    private val uidPackageCache = HashMap<Int, String>(16)
    private var isActiveMethod: java.lang.reflect.Method? = null
    private var getClientUidMethod: java.lang.reflect.Method? = null
    private var cachedInCallState = false
    private var lastCallCheckTimeMs = 0L
    private var cachedSequenceMap: Map<List<String>, String> = emptyMap()

    companion object {
        @Volatile
        var instance: VolumeTweakService? = null

        var isServiceSuspended: Boolean = false
        var alwaysActiveEnabled: Boolean = true
        var nativeVolumePassthrough: Boolean = false
        var autoCloudSyncEnabled: Boolean = true
        var testModeEnabled: Boolean = false
        var glyphReactionEnabled: Boolean = false
        var hapticReactionEnabled: Boolean = true
        var proximitySensorEnabled: Boolean = false
        var targetAppPackages: Set<String> = emptySet()
        var testPadListener: ((keyCode: Int, isDown: Boolean) -> Unit)? = null

        // Standard Dual-Press Multi-Click Gestures
        var action1Click: String = "PLAY_PAUSE"
        var action2Clicks: String = "NEXT"
        var action3Clicks: String = "PREV"
        var action4Clicks: String = "SKIP_FWD_15"

        // Dynamic Custom Combos
        var comboSequencesEnabled: Boolean = true
        var customCombos: List<CustomCombo> = CustomCombo.getDefaultCombos()

        // Configurable Timings
        var dualPressWindowMs: Long = 200L
        var pauseSessionTimeoutMs: Long = 30000L

        private const val HOLD_THRESHOLD_MS = 450L
        private const val SEQUENCE_STEP_TIMEOUT_MS = 650L
        private const val INITIAL_HOLD_RAMP_DELAY_MS = 180L
        private const val CONTINUOUS_RAMP_INTERVAL_MS = 75L
        private const val POST_ACTION_COOLDOWN_MS = 350L

        fun reloadPreferences(context: Context) {
            val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            isServiceSuspended = prefs.getBoolean("service_suspended", false)
            alwaysActiveEnabled = prefs.getBoolean("always_active", true)
            nativeVolumePassthrough = prefs.getBoolean("native_volume_passthrough", false)
            autoCloudSyncEnabled = prefs.getBoolean("auto_cloud_sync", true)
            glyphReactionEnabled = prefs.getBoolean("glyph_reaction", false)
            hapticReactionEnabled = prefs.getBoolean("haptic_feedback", true)
            proximitySensorEnabled = prefs.getBoolean("proximity_pocket_guard", false)
            testModeEnabled = prefs.getBoolean("test_mode", false)

            action1Click = prefs.getString("action_1_click", "PLAY_PAUSE") ?: "PLAY_PAUSE"
            action2Clicks = prefs.getString("action_2_clicks", "NEXT") ?: "NEXT"
            action3Clicks = prefs.getString("action_3_clicks", "PREV") ?: "PREV"
            action4Clicks = prefs.getString("action_4_clicks", "SKIP_FWD_15") ?: "SKIP_FWD_15"

            comboSequencesEnabled = prefs.getBoolean("combo_sequences_enabled", true)
            val combosJson = prefs.getString("custom_combos_json", null)
            customCombos = CustomCombo.parseList(combosJson)

            dualPressWindowMs = prefs.getLong("dual_press_window", 200L)
            targetAppPackages = prefs.getStringSet("target_apps", emptySet()) ?: emptySet()
            LogBuffer.log("[CONFIG] Preferences reloaded (${customCombos.size} combos loaded)")
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        LogBuffer.init(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        telecomManager = getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VolumeTweak:WakeLock")
        wakeLock?.setReferenceCounted(false)
        GlyphController.init(this)
        HapticFeedbackController.init(this)
        audioPromptHelper = AudioPromptHelper(this)

        reloadPreferences(this)
        rebuildSequenceMap()
        initProximitySensor()
        initCameraMonitoring()
        updateAudioPlaybackMonitoring()
        LogBuffer.log("Universal Sequence Service created and ready")
    }

    fun rebuildSequenceMap() {
        val map = HashMap<List<String>, String>(8)
        map[listOf("DUAL")] = action1Click
        map[listOf("DUAL", "DUAL")] = action2Clicks
        map[listOf("DUAL", "DUAL", "DUAL")] = action3Clicks
        map[listOf("DUAL", "DUAL", "DUAL", "DUAL")] = action4Clicks
        if (comboSequencesEnabled) {
            for (combo in customCombos) {
                if (combo.isEnabled && combo.tokens.isNotEmpty()) {
                    map[combo.tokens] = combo.action
                }
            }
        }
        cachedSequenceMap = map
    }

    private fun initCameraMonitoring() {
        try {
            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val cb = object : CameraManager.AvailabilityCallback() {
                    override fun onCameraUnavailable(cameraId: String) {
                        super.onCameraUnavailable(cameraId)
                        // Ignore our own flashlight/torch toggling the camera hardware
                        if (!GlyphController.isTorchOn) {
                            activeCameraIds.add(cameraId)
                            LogBuffer.log("[CAMERA] Active (ID $cameraId) - Camera shutter passthrough active")
                        }
                    }

                    override fun onCameraAvailable(cameraId: String) {
                        super.onCameraAvailable(cameraId)
                        activeCameraIds.remove(cameraId)
                    }
                }
                cameraCallback = cb
                cameraManager?.registerAvailabilityCallback(cb, handler)
            }
        } catch (e: Exception) {
            LogBuffer.log("[CAMERA] Monitor note: ${e.message}")
        }
    }

    private fun isCameraActive(): Boolean {
        if (activeCameraIds.isNotEmpty() && !GlyphController.isTorchOn) return true
        val pkg = currentForegroundPackage?.lowercase() ?: ""
        return pkg == "com.nothing.camera" ||
                pkg == "com.google.android.googlecamera" ||
                pkg == "net.sourceforge.opencamera" ||
                pkg.contains("camera") ||
                pkg.contains(".cam.") ||
                pkg.endsWith(".cam")
    }

    private fun initProximitySensor() {
        try {
            sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            setProximityGuardEnabled(proximitySensorEnabled)
        } catch (e: Exception) {
            LogBuffer.log("Proximity init note: ${e.message}")
        }
    }

    fun setProximityGuardEnabled(enabled: Boolean) {
        proximitySensorEnabled = enabled
        val sm = sensorManager ?: return
        val sensor = proximitySensor ?: return
        try {
            if (enabled && !isProximityListenerRegistered) {
                sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                isProximityListenerRegistered = true
                LogBuffer.log("[SENSOR] Proximity guard listener registered")
            } else if (!enabled && isProximityListenerRegistered) {
                sm.unregisterListener(this, sensor)
                isProximityListenerRegistered = false
                isProximityCovered = false
                LogBuffer.log("[SENSOR] Proximity guard listener unregistered")
            }
        } catch (e: Exception) {
            LogBuffer.log("[SENSOR] Proximity toggle note: ${e.message}")
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_PROXIMITY) {
            val distance = event.values[0]
            val maxRange = proximitySensor?.maximumRange ?: 5f
            isProximityCovered = distance < maxRange
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun updateAudioPlaybackMonitoring() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val needsCallback = !alwaysActiveEnabled || targetAppPackages.isNotEmpty()
        try {
            if (!needsCallback) {
                // Zero-CPU mode: completely unregister callback when Always-Active + All Apps
                audioPlaybackCallback?.let {
                    audioManager.unregisterAudioPlaybackCallback(it)
                    audioPlaybackCallback = null
                }
                detectedPlayingPackage = null
                return
            }
            if (audioPlaybackCallback != null) return

            // Cache reflection Method lookups ONCE (never inside the hot callback loop)
            if (isActiveMethod == null) {
                isActiveMethod = try {
                    AudioPlaybackConfiguration::class.java.getMethod("isActive")
                } catch (e: Exception) { null }
            }
            if (getClientUidMethod == null) {
                getClientUidMethod = try {
                    AudioPlaybackConfiguration::class.java.getMethod("getClientUid")
                } catch (e: Exception) { null }
            }

            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
                    super.onPlaybackConfigChanged(configs)
                    var foundActivePkg: String? = null
                    val activeM = isActiveMethod
                    val uidM = getClientUidMethod
                    for (config in configs) {
                        val isPlaying = try {
                            if (activeM != null) (activeM.invoke(config) as? Boolean) == true else true
                        } catch (e: Exception) { true }

                        if (!isPlaying) continue

                        val isMediaUsage = try {
                            config.audioAttributes.usage == AudioAttributes.USAGE_MEDIA
                        } catch (e: Exception) { true }

                        if (!isMediaUsage) continue

                        val uid = try {
                            uidM?.invoke(config) as? Int
                        } catch (e: Exception) { null }

                        if (uid != null) {
                            val cachedPkg = uidPackageCache[uid]
                            if (cachedPkg != null) {
                                foundActivePkg = cachedPkg
                                break
                            }
                            val pkgs = packageManager.getPackagesForUid(uid)
                            if (!pkgs.isNullOrEmpty()) {
                                val pkg = pkgs[0]
                                if (uidPackageCache.size > 48) uidPackageCache.clear()
                                uidPackageCache[uid] = pkg
                                foundActivePkg = pkg
                                break
                            }
                        }
                    }
                    if (foundActivePkg != detectedPlayingPackage) {
                        detectedPlayingPackage = foundActivePkg
                    }
                }
            }
            audioPlaybackCallback = cb
            audioManager.registerAudioPlaybackCallback(cb, handler)
        } catch (e: Exception) {
            LogBuffer.log("[AUDIO] Callback init note: ${e.message}")
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = info
            LogBuffer.log("Service connected: Key filter active (low-overhead mode)")
        } catch (e: Exception) {
            LogBuffer.log("Service connect notice: ${e.message}")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (pkg != null) {
                currentForegroundPackage = pkg
            }
            if (!isDualPressActive && !isSequenceActive &&
                (isVolUpPressed || isVolDownPressed || volUpPassedDownToSystem || volDownPassedDownToSystem || chordFirstKeyDownCode != 0)
            ) {
                isVolUpPressed = false
                isVolDownPressed = false
                volUpPassedDownToSystem = false
                volDownPassedDownToSystem = false
                chordFirstKeyDownCode = 0
                disarmStuckKeyWatchdog()
            }
        }
    }

    override fun onInterrupt() {
        LogBuffer.log("Service interrupted")
        isVolUpPressed = false
        isVolDownPressed = false
        volUpPassedDownToSystem = false
        volDownPassedDownToSystem = false
        isDualPressActive = false
        isDualTokenEmitted = false
        isHoldTriggered = false
        chordFirstKeyDownCode = 0
        disarmStuckKeyWatchdog()
        cancelContinuousVolumeRamp()
        cancelPendingSinglePress()
        cancelPendingSequenceTap()
    }

    private fun isCallOrRingingActive(forceRefresh: Boolean): Boolean {
        val now = SystemClock.uptimeMillis()
        if (!forceRefresh && (now - lastCallCheckTimeMs) < 400L) {
            return cachedInCallState
        }
        lastCallCheckTimeMs = now

        val mode = audioManager.mode
        val isModeCall = mode == AudioManager.MODE_IN_CALL ||
                mode == AudioManager.MODE_IN_COMMUNICATION ||
                mode == AudioManager.MODE_RINGTONE ||
                mode == AudioManager.MODE_CALL_SCREENING
        if (isModeCall) {
            cachedInCallState = true
            return true
        }

        val isInTelecomCall = try {
            telecomManager?.isInCall == true
        } catch (e: Exception) {
            false
        }
        if (isInTelecomCall) {
            cachedInCallState = true
            return true
        }

        val isTelephonyInCall = try {
            @Suppress("DEPRECATION")
            telephonyManager?.callState != android.telephony.TelephonyManager.CALL_STATE_IDLE
        } catch (e: Exception) {
            false
        }

        cachedInCallState = isTelephonyInCall
        return isTelephonyInCall
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        // Direct stream to live Hardware Test Pad if active
        val testListener = testPadListener
        if (testListener != null) {
            val keyCode = event.keyCode
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                testListener.invoke(keyCode, event.action == KeyEvent.ACTION_DOWN)
                return true
            }
        }

        // Master Kill Switch: If suspended, pass all keys through with 0 overhead
        if (isServiceSuspended) {
            return false
        }

        val keyCode = event.keyCode
        val action = event.action

        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return super.onKeyEvent(event)
        }

        // Camera Active Detection: Physical volume keys must natively trigger camera shutter!
        if (isCameraActive()) {
            return super.onKeyEvent(event)
        }

        // Active Phone Call / VoIP / Ringing: Pass directly to Android so call volume adjusts natively (1 step, zero double-step)
        // Only force fresh Binder IPC on initial ACTION_DOWN to keep hold/repeats zero-overhead
        if (isCallOrRingingActive(action == KeyEvent.ACTION_DOWN && event.repeatCount == 0)) {
            return super.onKeyEvent(event)
        }

        val currentTime = SystemClock.uptimeMillis()
        lastHardwareKeyEventTime = currentTime

        // Post-Action Cooldown: swallow any bouncing releases or trailing taps immediately following an executed gesture
        if (currentTime - lastActionExecuteTime < POST_ACTION_COOLDOWN_MS) {
            if (action == KeyEvent.ACTION_UP) {
                val wasVolUp = (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
                if (wasVolUp) isVolUpPressed = false else isVolDownPressed = false

                val wasPassed = if (wasVolUp) volUpPassedDownToSystem else volDownPassedDownToSystem
                if (wasVolUp) volUpPassedDownToSystem = false else volDownPassedDownToSystem = false

                if (!isVolUpPressed && !isVolDownPressed) {
                    isDualPressActive = false
                    isDualTokenEmitted = false
                    isHoldTriggered = false
                    chordFirstKeyDownCode = 0
                    disarmStuckKeyWatchdog()
                }

                if (wasPassed && nativeVolumePassthrough) {
                    return super.onKeyEvent(event)
                }
            }
            return true
        }

        val isMusicActive = audioManager.isMusicActive
        val timeSinceLastAction = currentTime - lastTweakActionTime
        val isRecentPauseSession = timeSinceLastAction < pauseSessionTimeoutMs
        val isEligibleMediaState = alwaysActiveEnabled || isMusicActive || isRecentPauseSession || testModeEnabled

        val passesWhitelist = isAppWhitelisted()
        val passesProximity = !proximitySensorEnabled || isProximityCovered
        val isEnabledForAction = isEligibleMediaState && passesWhitelist && passesProximity

        if (!isEnabledForAction) {
            // Reset gesture states if media is inactive
            if (isSequenceActive) {
                resetSequenceState()
            }
            isVolUpPressed = false
            isVolDownPressed = false
            volUpPassedDownToSystem = false
            volDownPassedDownToSystem = false
            chordFirstKeyDownCode = 0
            isDualPressActive = false
            isDualTokenEmitted = false
            cancelContinuousVolumeRamp()
            cancelPendingSinglePress()
            cancelPendingSequenceTap()
            disarmStuckKeyWatchdog()
            return false
        }

        // Keep CPU awake only on initial screen-off pocket press
        if (action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 && !powerManager.isInteractive) {
            wakeLock?.acquire(1000)
        }

        if (action == KeyEvent.ACTION_DOWN) {
            // Guard: If dual press is already active, consume ALL repeat/subsequent ACTION_DOWN events
            // to prevent hardware repeat events from leaking through to Android and corrupting key state!
            if (isDualPressActive) {
                return true
            }

            // Pause idle sequence timeout immediately whenever buttons are being pressed or held
            pendingSequenceTimeoutRunnable?.let { handler.removeCallbacks(it) }
            pendingSequenceTimeoutRunnable = null
            cancelPendingSequenceTap()

            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                isVolUpPressed = true
                lastVolUpTime = currentTime
            } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                isVolDownPressed = true
                lastVolDownTime = currentTime
            }

            val timeDiff = if (lastVolUpTime > 0L && lastVolDownTime > 0L) {
                Math.abs(lastVolUpTime - lastVolDownTime)
            } else {
                Long.MAX_VALUE
            }

            val isSimultaneousDown = isVolUpPressed && isVolDownPressed
            val isSuccessiveRoll = (timeDiff <= dualPressWindowMs) &&
                    (currentTime - Math.min(lastVolUpTime, lastVolDownTime) <= dualPressWindowMs)

            // 1. Dual-Press Detection (Simultaneous or rapid one-thumb rocker roll within window)
            if ((isSimultaneousDown || isSuccessiveRoll) && timeDiff <= dualPressWindowMs && !isDualPressActive) {
                // Invalidate timestamps so a trailing key doesn't re-trigger dual press
                lastVolUpTime = 0L
                lastVolDownTime = 0L
                lastVolUpReleaseTime = 0L
                lastVolDownReleaseTime = 0L

                cancelPendingSinglePress()
                cancelPendingSequenceTap()
                cancelContinuousVolumeRamp()
                cancelActiveHoldTimer()

                isDualPressActive = true
                isDualTokenEmitted = false
                isHoldTriggered = false

                // Compensate the 1-step volume change ONLY if a key was actually passed down to Android
                // and the stream volume actually changed (prevents dropping from 100% to 99% or bumping from 0%!)
                if (nativeVolumePassthrough && (volUpPassedDownToSystem || volDownPassedDownToSystem)) {
                    try {
                        val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        if (chordFirstKeyInitialVol >= 0 && currentVol != chordFirstKeyInitialVol) {
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, chordFirstKeyInitialVol, 0)
                        } else if (chordFirstKeyInitialVol < 0) {
                            val compDir = if (chordFirstKeyDownCode == KeyEvent.KEYCODE_VOLUME_UP) {
                                AudioManager.ADJUST_LOWER
                            } else if (chordFirstKeyDownCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                                AudioManager.ADJUST_RAISE
                            } else {
                                0
                            }
                            if (compDir != 0) {
                                audioManager.adjustSuggestedStreamVolume(compDir, AudioManager.USE_DEFAULT_STREAM_TYPE, 0)
                            }
                        }
                    } catch (ignored: Exception) {}
                }
                chordFirstKeyInitialVol = -1

                armStuckKeyWatchdog()

                // Start Dual Hold Timer (500ms) only if both keys are physically down
                if (isVolUpPressed && isVolDownPressed) {
                    activeHoldRunnable = Runnable {
                        if (isVolUpPressed && isVolDownPressed) {
                            isHoldTriggered = true
                            isDualTokenEmitted = true
                            HapticFeedbackController.vibrateTick(this@VolumeTweakService)
                            LogBuffer.log("[INPUT] Token: DUAL_HOLD")
                            appendTokenAndEvaluate("DUAL_HOLD")
                        }
                    }
                    handler.postDelayed(activeHoldRunnable!!, HOLD_THRESHOLD_MS + 50L)
                }
                return true
            }

            // 2. Chained Key During Active Sequence Mode (Combos)
            if (isSequenceActive) {
                // Do not reset hold timer on hardware auto-repeat events
                if (event.repeatCount > 0) {
                    return true
                }
                cancelActiveHoldTimer()
                isHoldTriggered = false

                val holdToken = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) "UP_HOLD" else "DOWN_HOLD"
                activeHoldRunnable = Runnable {
                    val isStillDown = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) isVolUpPressed else isVolDownPressed
                    if (isStillDown) {
                        isHoldTriggered = true
                        HapticFeedbackController.vibrateTick(this@VolumeTweakService)
                        LogBuffer.log("[INPUT] Token: $holdToken")
                        appendTokenAndEvaluate(holdToken)
                    }
                }
                handler.postDelayed(activeHoldRunnable!!, HOLD_THRESHOLD_MS)
                armStuckKeyWatchdog()
                return true
            }

            // 3. Normal Volume Button Handling
            if (nativeVolumePassthrough) {
                if (chordFirstKeyDownCode == 0) {
                    chordFirstKeyDownCode = keyCode
                    chordFirstKeyInitialVol = try {
                        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    } catch (e: Exception) {
                        -1
                    }
                }
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    volUpPassedDownToSystem = true
                } else {
                    volDownPassedDownToSystem = true
                }
                armStuckKeyWatchdog()
                return super.onKeyEvent(event)
            } else {
                // Deferred Mode with Hold Support
                if (event.repeatCount > 0) {
                    if (currentTime - lastRepeatVolumeStepTime >= 100L) {
                        adjustVolume(keyCode)
                        lastRepeatVolumeStepTime = currentTime
                    }
                    return true
                }

                if (continuousRampRunnable != null) {
                    return true
                }

                // If user taps the SAME button rapidly, flush previous pending press immediately
                if (pendingSinglePressRunnable != null && pendingSinglePressKeyCode == keyCode) {
                    adjustVolume(keyCode)
                    cancelPendingSinglePress()
                }

                cancelPendingSinglePress()
                scheduleDeferredSinglePress(keyCode)
                armStuckKeyWatchdog()
                return true
            }

        } else if (action == KeyEvent.ACTION_UP) {
            val wasVolUp = (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
            if (wasVolUp) {
                isVolUpPressed = false
                lastVolUpReleaseTime = currentTime
            } else {
                isVolDownPressed = false
                lastVolDownReleaseTime = currentTime
            }

            // Cancel any pending hold timer immediately upon release
            cancelActiveHoldTimer()

            // 1. Releasing from Dual Press
            if (isDualPressActive) {
                cancelPendingSequenceTap()
                if (!isHoldTriggered && !isDualTokenEmitted) {
                    isDualTokenEmitted = true
                    LogBuffer.log("[INPUT] Token: DUAL")
                    appendTokenAndEvaluate("DUAL")
                }

                val wasPassed = if (wasVolUp) volUpPassedDownToSystem else volDownPassedDownToSystem
                if (wasVolUp) volUpPassedDownToSystem = false else volDownPassedDownToSystem = false

                if (!isVolUpPressed && !isVolDownPressed) {
                    isDualPressActive = false
                    isDualTokenEmitted = false
                    isHoldTriggered = false
                    chordFirstKeyDownCode = 0
                    disarmStuckKeyWatchdog()
                }

                // CRITICAL FIX: Deliver ACTION_UP to Android if ACTION_DOWN was sent, clearing Android's internal key state
                if (wasPassed && nativeVolumePassthrough) {
                    return super.onKeyEvent(event)
                }
                return true
            }

            // 2. Releasing from Chained Key in Sequence Mode
            if (isSequenceActive) {
                if (!isHoldTriggered) {
                    val tapToken = if (wasVolUp) "UP" else "DOWN"
                    cancelPendingSequenceTap()
                    val runnable = Runnable {
                        LogBuffer.log("[INPUT] Token: $tapToken")
                        appendTokenAndEvaluate(tapToken)
                        pendingSequenceTapRunnable = null
                    }
                    pendingSequenceTapRunnable = runnable
                    handler.postDelayed(runnable, dualPressWindowMs + 15L)
                }
                isHoldTriggered = false
                if (!isVolUpPressed && !isVolDownPressed) {
                    disarmStuckKeyWatchdog()
                }
                return true
            }

            // 3. Normal Volume Key Release
            cancelContinuousVolumeRamp()
            if (wasVolUp) {
                volUpPassedDownToSystem = false
                lastVolUpTime = 0L
            } else {
                volDownPassedDownToSystem = false
                lastVolDownTime = 0L
            }
            if (!isVolUpPressed && !isVolDownPressed) {
                chordFirstKeyDownCode = 0
                chordFirstKeyInitialVol = -1
                disarmStuckKeyWatchdog()
            }
            if (nativeVolumePassthrough) {
                return super.onKeyEvent(event)
            }
            return true
        }

        return false
    }

    private fun cancelPendingSequenceTap() {
        pendingSequenceTapRunnable?.let {
            handler.removeCallbacks(it)
            pendingSequenceTapRunnable = null
        }
    }

    private fun cancelActiveHoldTimer() {
        activeHoldRunnable?.let {
            handler.removeCallbacks(it)
            activeHoldRunnable = null
        }
    }

    private fun scheduleDeferredSinglePress(keyCode: Int) {
        cancelPendingSinglePress()
        pendingSinglePressKeyCode = keyCode
        // Tight chord window so single taps feel near-instant while dual presses NEVER show the volume overlay
        val deferMs = dualPressWindowMs.coerceIn(90L, 160L)
        val runnable = Runnable {
            adjustVolume(keyCode)
            pendingSinglePressRunnable = null
            pendingSinglePressKeyCode = 0

            val isStillPressed = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) isVolUpPressed else isVolDownPressed
            if (isStillPressed && !isDualPressActive && !isSequenceActive) {
                startContinuousVolumeRamp(keyCode)
            }
        }
        pendingSinglePressRunnable = runnable
        handler.postDelayed(runnable, deferMs)
    }

    private fun startContinuousVolumeRamp(keyCode: Int) {
        cancelContinuousVolumeRamp()
        val direction = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        val rampStartTime = SystemClock.uptimeMillis()
        continuousRampRunnable = object : Runnable {
            override fun run() {
                val now = SystemClock.uptimeMillis()
                val isStillPressed = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) isVolUpPressed else isVolDownPressed
                val exceededMaxDuration = (now - rampStartTime) > 3500L

                if (isStillPressed && !isDualPressActive && !isSequenceActive && !exceededMaxDuration) {
                    audioManager.adjustSuggestedStreamVolume(direction, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI)
                    handler.postDelayed(this, CONTINUOUS_RAMP_INTERVAL_MS)
                } else {
                    isVolUpPressed = false
                    isVolDownPressed = false
                    cancelContinuousVolumeRamp()
                }
            }
        }
        handler.postDelayed(continuousRampRunnable!!, INITIAL_HOLD_RAMP_DELAY_MS)
    }

    private fun cancelContinuousVolumeRamp() {
        continuousRampRunnable?.let {
            handler.removeCallbacks(it)
            continuousRampRunnable = null
        }
    }

    private fun cancelPendingSinglePress() {
        pendingSinglePressRunnable?.let {
            handler.removeCallbacks(it)
            pendingSinglePressRunnable = null
            pendingSinglePressKeyCode = 0
        }
    }

    private fun armStuckKeyWatchdog() {
        disarmStuckKeyWatchdog()
        stuckKeyWatchdogRunnable = Runnable {
            val now = SystemClock.uptimeMillis()
            val isAnyDown = isVolUpPressed || isVolDownPressed || volUpPassedDownToSystem || volDownPassedDownToSystem
            val timeSinceLastKey = now - lastHardwareKeyEventTime
            if (isAnyDown && timeSinceLastKey >= 2000L) {
                LogBuffer.log("[WATCHDOG] Force-releasing stuck key state (Up=$isVolUpPressed, Down=$isVolDownPressed, Dual=$isDualPressActive, Passthrough=$volUpPassedDownToSystem/$volDownPassedDownToSystem)")
                isVolUpPressed = false
                isVolDownPressed = false
                volUpPassedDownToSystem = false
                volDownPassedDownToSystem = false
                isDualPressActive = false
                isDualTokenEmitted = false
                isHoldTriggered = false
                chordFirstKeyDownCode = 0
                cancelContinuousVolumeRamp()
                cancelPendingSinglePress()
                cancelPendingSequenceTap()

                if (autoCloudSyncEnabled) {
                    CloudLogger.uploadLogs(
                        context = this@VolumeTweakService,
                        hoursAgo = 1,
                        userNote = "Automated Watchdog Recovery: Hardware volume key state cleared after 2000ms idle",
                        reason = "WATCHDOG_STUCK_KEY"
                    )
                }
            }
        }
        handler.postDelayed(stuckKeyWatchdogRunnable!!, STUCK_KEY_WATCHDOG_TIMEOUT_MS)
    }

    private fun disarmStuckKeyWatchdog() {
        stuckKeyWatchdogRunnable?.let {
            handler.removeCallbacks(it)
            stuckKeyWatchdogRunnable = null
        }
    }

    private fun adjustVolume(keyCode: Int) {
        val direction = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            AudioManager.ADJUST_RAISE
        } else {
            AudioManager.ADJUST_LOWER
        }
        audioManager.adjustSuggestedStreamVolume(
            direction,
            AudioManager.USE_DEFAULT_STREAM_TYPE,
            AudioManager.FLAG_SHOW_UI
        )
    }

    /**
     * Sequence Evaluation Engine
     */
    private fun appendTokenAndEvaluate(token: String) {
        currentSequence.add(token)
        isSequenceActive = true
        lastTweakActionTime = SystemClock.uptimeMillis()

        pendingSequenceTimeoutRunnable?.let { handler.removeCallbacks(it) }

        // Use prebuilt sequence lookup map (zero allocations per token)
        val sequenceActionMap = cachedSequenceMap.ifEmpty {
            rebuildSequenceMap()
            cachedSequenceMap
        }

        val exactMatchAction = sequenceActionMap[currentSequence]

        // Check if currentSequence is a prefix of any registered sequence that has more tokens
        val hasLongerExtension = sequenceActionMap.keys.any { key ->
            key.size > currentSequence.size && key.subList(0, currentSequence.size) == currentSequence
        }

        if (!hasLongerExtension) {
            // Leaf node: Cannot be extended any further!
            if (exactMatchAction != null) {
                LogBuffer.log("[SEQUENCE MATCH] ${currentSequence.joinToString(" → ")} -> $exactMatchAction")
                executeConfiguredAction(exactMatchAction)
            } else {
                LogBuffer.log("[SEQUENCE UNMATCHED] ${currentSequence.joinToString(" → ")}")
            }
            resetSequenceState()
        } else {
            // Prefix of longer sequence: wait up to SEQUENCE_STEP_TIMEOUT_MS for follow-up tokens
            pendingSequenceTimeoutRunnable = Runnable {
                if (exactMatchAction != null) {
                    LogBuffer.log("[SEQUENCE TIMEOUT MATCH] ${currentSequence.joinToString(" → ")} -> $exactMatchAction")
                    executeConfiguredAction(exactMatchAction)
                } else {
                    LogBuffer.log("[SEQUENCE TIMEOUT] Incomplete sequence: ${currentSequence.joinToString(" → ")}")
                }
                resetSequenceState()
            }
            handler.postDelayed(pendingSequenceTimeoutRunnable!!, SEQUENCE_STEP_TIMEOUT_MS)
        }
    }

    private fun resetSequenceState() {
        pendingSequenceTimeoutRunnable?.let { handler.removeCallbacks(it) }
        pendingSequenceTimeoutRunnable = null
        cancelPendingSequenceTap()
        currentSequence.clear()
        isSequenceActive = false
    }

    private fun executeConfiguredAction(actionId: String) {
        lastActionExecuteTime = SystemClock.uptimeMillis()
        cancelContinuousVolumeRamp()
        cancelPendingSinglePress()
        cancelPendingSequenceTap()

        if (glyphReactionEnabled) {
            GlyphController.pulse(1)
        }
        if (hapticReactionEnabled) {
            HapticFeedbackController.vibrate(this, 1)
        }

        LogBuffer.log("[ACTION EXECUTE] $actionId")

        val baseAction = actionId.substringBefore(":")
        val param = actionId.substringAfter(":", "").toIntOrNull()

        when (baseAction) {
            "PLAY_PAUSE" -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "NEXT" -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
            "PREV" -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            "STOP" -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_STOP)

            "SKIP_FORWARD", "SKIP_FWD_15" -> {
                val sec = param ?: 15
                skipForward(sec)
            }
            "SKIP_BACKWARD", "SKIP_BWD_15" -> {
                val sec = param ?: 15
                skipBackward(sec)
            }
            "LIKE_TRACK" -> {
                val success = MediaNotificationListener.likeCurrentTrack(this)
                HapticFeedbackController.vibrateTick(this)
                LogBuffer.log("[ACTION] Like track (Success: $success)")
            }

            "CYCLE_PLAYBACK_SPEED" -> {
                val newSpeed = MediaNotificationListener.cyclePlaybackSpeed(this)
                HapticFeedbackController.vibrateTick(this)
                audioPromptHelper.speak("Playback speed ${newSpeed}x")
                LogBuffer.log("[ACTION] Cycle speed -> ${newSpeed}x")
            }
            "SAFE_VOLUME_CAP" -> {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val safeVol = Math.round(maxVol * 0.75f)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, safeVol, AudioManager.FLAG_SHOW_UI)
                audioPromptHelper.speak("Ear protection active, volume capped at 75 percent")
                LogBuffer.log("[ACTION] Safe volume cap applied: $safeVol/$maxVol")
            }
            "SHOW_VOLUME_PANEL" -> {
                audioManager.adjustSuggestedStreamVolume(
                    AudioManager.ADJUST_SAME,
                    AudioManager.USE_DEFAULT_STREAM_TYPE,
                    AudioManager.FLAG_SHOW_UI
                )
                LogBuffer.log("[ACTION] Volume panel displayed")
            }
            "SLEEP_TIMER_STOP" -> {
                val existing = sleepTimerRunnable
                if (existing != null) {
                    handler.removeCallbacks(existing)
                    sleepTimerRunnable = null
                    audioPromptHelper.speak("Sleep timer cancelled")
                    LogBuffer.log("[ACTION] Sleep timer cancelled")
                } else {
                    val minutes = (param ?: 30).coerceIn(1, 240)
                    val runnable = Runnable {
                        sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE)
                        sleepTimerRunnable = null
                        LogBuffer.log("[ACTION] Sleep timer expired (${minutes}m) - media paused")
                    }
                    sleepTimerRunnable = runnable
                    handler.postDelayed(runnable, minutes * 60_000L)
                    audioPromptHelper.speak("Sleep timer set for $minutes minutes")
                    LogBuffer.log("[ACTION] Sleep timer started for ${minutes}m")
                }
            }
            "TOGGLE_DND" -> {
                try {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    if (!nm.isNotificationPolicyAccessGranted) {
                        val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                        LogBuffer.log("[ACTION] DND permission required - opened settings")
                    } else {
                        val currentFilter = nm.currentInterruptionFilter
                        val nextFilter = if (currentFilter == android.app.NotificationManager.INTERRUPTION_FILTER_ALL) {
                            android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        } else {
                            android.app.NotificationManager.INTERRUPTION_FILTER_ALL
                        }
                        nm.setInterruptionFilter(nextFilter)
                        val stateStr = if (nextFilter == android.app.NotificationManager.INTERRUPTION_FILTER_ALL) "OFF" else "ON"
                        LogBuffer.log("[ACTION] Do Not Disturb: $stateStr")
                    }
                } catch (e: Exception) {
                    LogBuffer.log("[ACTION DND ERROR] ${e.message}")
                }
            }

            "SET_VOLUME" -> {
                val pct = (param ?: 50).coerceIn(0, 100)
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetVol = Math.round(maxVol * (pct / 100f)).coerceIn(0, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, AudioManager.FLAG_SHOW_UI)
                LogBuffer.log("[ACTION] Set volume to $pct% ($targetVol/$maxVol)")
            }
            "STEP_VOLUME" -> {
                val stepPct = param ?: 10
                val dir = if (stepPct >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val count = Math.max(1, Math.round(maxVol * (Math.abs(stepPct) / 100f)))
                repeat(count) {
                    audioManager.adjustSuggestedStreamVolume(dir, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI)
                }
                LogBuffer.log("[ACTION] Step volume ${if (stepPct >= 0) "+$stepPct" else "$stepPct"}% ($count steps)")
            }
            "MUTE" -> {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_TOGGLE_MUTE,
                    AudioManager.FLAG_SHOW_UI
                )
            }

            "TTS_TRACK_INFO" -> {
                val track = MediaNotificationListener.getCurrentTrackInfo(this)
                audioPromptHelper.speakTrackInfo(track?.first, track?.second)
            }
            "TTS_TIME" -> audioPromptHelper.speakTime()
            "TTS_BATTERY" -> audioPromptHelper.speakBattery()
            "TTS_LAST_NOTIFICATION" -> {
                val notif = MediaNotificationListener.getLastNotificationText()
                audioPromptHelper.speakNotification(notif)
            }

            "LAUNCH_APP" -> {
                val targetPkg = if (actionId.contains(":")) actionId.substringAfter(":") else "com.dhruv.volumetweak"
                val launchIntent = packageManager.getLaunchIntentForPackage(targetPkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    LogBuffer.log("[ACTION] Launched app: $targetPkg")
                } else {
                    LogBuffer.log("[ACTION ERROR] App not found: $targetPkg")
                }
            }

            "TOGGLE_RINGER_MODE" -> {
                val currentMode = audioManager.ringerMode
                val nextMode = when (currentMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                try {
                    audioManager.ringerMode = nextMode
                    val modeName = when (nextMode) {
                        AudioManager.RINGER_MODE_NORMAL -> {
                            HapticFeedbackController.vibrate(this, 1)
                            "NORMAL (RING)"
                        }
                        AudioManager.RINGER_MODE_VIBRATE -> {
                            HapticFeedbackController.vibrate(this, 2)
                            "VIBRATE"
                        }
                        else -> {
                            HapticFeedbackController.vibrate(this, 3)
                            "SILENT"
                        }
                    }
                    LogBuffer.log("[ACTION] Ringer mode changed to $modeName")
                } catch (e: Exception) {
                    LogBuffer.log("[ACTION RINGER ERROR] ${e.message}")
                }
            }

            "COPY_TRACK_NAME" -> {
                val track = MediaNotificationListener.getCurrentTrackInfo(this)
                if (track != null) {
                    val text = "${track.first} - ${track.second}"
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("TrackName", text))
                    HapticFeedbackController.vibrateTick(this)
                    LogBuffer.log("[ACTION] Copied track: $text")
                } else {
                    LogBuffer.log("[ACTION] No active track to copy")
                }
            }

            "FLASHLIGHT_TOGGLE" -> {
                val isOn = GlyphController.toggleTorch()
                LogBuffer.log("[ACTION] Flashlight ${if (isOn) "ON" else "OFF"}")
            }
            "FLASHLIGHT_TIMER" -> {
                val sec = param ?: 30
                GlyphController.turnOnTorch()
                LogBuffer.log("[ACTION] Flashlight ON for ${sec}s timer")
                handler.postDelayed({
                    GlyphController.turnOffTorch()
                    LogBuffer.log("[ACTION] Flashlight auto-off timer expired")
                }, sec * 1000L)
            }
            "FLASHLIGHT_PULSE" -> GlyphController.pulse(2)

            "VOICE_ASSISTANT" -> {
                try {
                    val intent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    LogBuffer.log("Voice Assistant error: ${e.message}")
                }
            }

            "TAKE_SCREENSHOT" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    handler.postDelayed({
                        performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
                    }, 150L)
                }
            }
            "LOCK_SCREEN" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            "NOTIFICATIONS" -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            "QUICK_SETTINGS" -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

            "POWER_MENU" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
                }
            }
            "SPLIT_SCREEN" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                }
            }
            "OPEN_CAMERA" -> {
                try {
                    val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    LogBuffer.log("Open camera error: ${e.message}")
                }
            }
            "TOGGLE_VOICE_RECORDER" -> {
                try {
                    val intent = Intent(android.provider.MediaStore.Audio.Media.RECORD_SOUND_ACTION).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                    LogBuffer.log("[ACTION] Opened Voice Recorder")
                } catch (e: Exception) {
                    LogBuffer.log("[ACTION ERROR] Voice recorder launch: ${e.message}")
                }
            }
            "TRIGGER_ALARM" -> {
                try {
                    val intent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    LogBuffer.log("Open alarms error: ${e.message}")
                }
            }
            "TRIGGER_TIMER" -> {
                try {
                    val minutes = param ?: 5
                    val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                        putExtra(android.provider.AlarmClock.EXTRA_LENGTH, minutes * 60)
                        putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "Volume Tweak Timer")
                        putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                    LogBuffer.log("[ACTION] Started timer for ${minutes}m")
                } catch (e: Exception) {
                    val fallback = Intent(android.provider.AlarmClock.ACTION_SHOW_TIMERS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(fallback)
                }
            }
            "CALCULATOR" -> {
                try {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_CALCULATOR)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    LogBuffer.log("Open calculator error: ${e.message}")
                }
            }

            else -> sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    private fun skipForward(seconds: Int = 15) {
        val handled = MediaNotificationListener.seekActiveSession(this, seconds)
        if (!handled) {
            val count = (seconds / 15).coerceIn(1, 10)
            sendChainedMediaKey(272, count) // 272 = KEYCODE_MEDIA_SKIP_FORWARD
        }
        LogBuffer.log("[ACTION] Skipped forward ${seconds}s (MediaSession seek: $handled)")
    }

    private fun skipBackward(seconds: Int = 15) {
        val handled = MediaNotificationListener.seekActiveSession(this, -seconds)
        if (!handled) {
            val count = (seconds / 15).coerceIn(1, 10)
            sendChainedMediaKey(273, count) // 273 = KEYCODE_MEDIA_SKIP_BACKWARD
        }
        LogBuffer.log("[ACTION] Rewound ${seconds}s (MediaSession seek: $handled)")
    }

    private fun sendChainedMediaKey(keyCode: Int, repeatCount: Int, currentIndex: Int = 0) {
        if (currentIndex >= repeatCount) return
        sendMediaKeyEvent(keyCode, holdDurationMs = 50L) {
            if (currentIndex + 1 < repeatCount) {
                handler.postDelayed({
                    sendChainedMediaKey(keyCode, repeatCount, currentIndex + 1)
                }, 100L)
            }
        }
    }

    private fun sendMediaKeyEvent(keyCode: Int, holdDurationMs: Long = 50L, onComplete: (() -> Unit)? = null) {
        val downTime = SystemClock.uptimeMillis()
        val downEvent = KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0)
        audioManager.dispatchMediaKeyEvent(downEvent)

        if (holdDurationMs > 0) {
            handler.postDelayed({
                val upTime = SystemClock.uptimeMillis()
                val upEvent = KeyEvent(downTime, upTime, KeyEvent.ACTION_UP, keyCode, 0)
                audioManager.dispatchMediaKeyEvent(upEvent)
                onComplete?.invoke()
            }, holdDurationMs)
        } else {
            val upTime = SystemClock.uptimeMillis()
            val upEvent = KeyEvent(downTime, upTime, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(upEvent)
            onComplete?.invoke()
        }
    }

    private fun isAppWhitelisted(): Boolean {
        if (targetAppPackages.isEmpty() || testModeEnabled) {
            return true
        }

        // 1. Fast in-memory check: audio playback configuration detected package (0ms, no IPC)
        val detectedPkg = detectedPlayingPackage
        if (detectedPkg != null && targetAppPackages.contains(detectedPkg)) {
            return true
        }

        // 2. Fast in-memory check: foreground package tracked via TYPE_WINDOW_STATE_CHANGED (0ms, no IPC)
        val fgPkg = currentForegroundPackage
        if (fgPkg != null && targetAppPackages.contains(fgPkg)) {
            return true
        }

        // 3. Fallback IPC check: MediaSession active playing package (only when fast checks miss)
        val sessionPkg = MediaNotificationListener.getActivePlayingPackage(this)
        if (sessionPkg != null && targetAppPackages.contains(sessionPkg)) {
            return true
        }

        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        disarmStuckKeyWatchdog()
        cancelContinuousVolumeRamp()
        cancelPendingSinglePress()
        cancelPendingSequenceTap()
        cancelActiveHoldTimer()
        sleepTimerRunnable?.let {
            handler.removeCallbacks(it)
            sleepTimerRunnable = null
        }
        if (isProximityListenerRegistered) {
            sensorManager?.unregisterListener(this)
            isProximityListenerRegistered = false
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioPlaybackCallback?.let { audioManager.unregisterAudioPlaybackCallback(it) }
                audioPlaybackCallback = null
            }
        } catch (ignored: Exception) {}
        uidPackageCache.clear()
        try {
            cameraCallback?.let { cameraManager?.unregisterAvailabilityCallback(it) }
        } catch (ignored: Exception) {}
        activeCameraIds.clear()
        audioPromptHelper.shutdown()
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
    }
}
