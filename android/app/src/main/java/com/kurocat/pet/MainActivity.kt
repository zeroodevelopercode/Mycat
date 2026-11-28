package com.kurocat.pet

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity(), KuroPetListener {

    private var previewWebView: WebView? = null
    private var previewReady = false

    private lateinit var overlayStatusBadge: TextView
    private lateinit var overlayPermBtn: TextView
    private lateinit var a11yStatusBadge: TextView
    private lateinit var a11yPermBtn: TextView
    private lateinit var mainToggleBtn: TextView
    private lateinit var scaleValueText: TextView
    private lateinit var scaleSeekBar: SeekBar
    private lateinit var opacityValueText: TextView
    private lateinit var opacitySeekBar: SeekBar
    private lateinit var swTouchThrough: SwitchCompat
    private lateinit var swPrivacy: SwitchCompat
    private lateinit var swBubbles: SwitchCompat
    private lateinit var swSound: SwitchCompat
    private lateinit var swTypingSound: SwitchCompat
    private lateinit var swHeadphones: SwitchCompat
    private lateinit var swFpsEco: SwitchCompat

    private val skinButtons = mutableMapOf<String, TextView>()
    private lateinit var btnLayout65: TextView
    private lateinit var btnLayout108: TextView
    private lateinit var btnOrientCat: TextView
    private lateinit var btnOrientViewer: TextView
    private lateinit var btnTailSmart: TextView
    private lateinit var btnTailEdge: TextView
    private lateinit var btnTailOff: TextView

    private var inAppPrivacyActive = false
    private var updatingUi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        KuroEventBus.register(this)
        requestNotificationPermissionIfNeeded()
        refreshAllUi()
    }

    override fun onResume() {
        super.onResume()
        previewWebView?.onResume()
        refreshAllUi()
    }

    override fun onPause() {
        previewWebView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        KuroEventBus.unregister(this)
        previewWebView?.destroy()
        previewWebView = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics)
            .roundToInt()

    private fun roundedBg(fill: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        if (KuroEventBus.accessibilityConnected.get()) return true
        val expected = ComponentName(this, KuroAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    private fun buildUi(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF0B0E15.toInt())
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(
                dp(18) + bars.left,
                dp(16) + bars.top,
                dp(18) + bars.right,
                dp(28) + bars.bottom
            )
            insets
        }
        scroll.addView(
            root,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "🐈‍⬛ KuroCat Android"
            setTextColor(0xFFF4F6FA.toInt())
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
        })
        titleCol.addView(TextView(this).apply {
            text = "v5.1.3 · Transparent floating typing pet · Free and open source"
            setTextColor(0xFF8F9DB5.toInt())
            textSize = 12.5f
            setPadding(0, dp(2), 0, 0)
        })
        header.addView(titleCol)
        header.addView(TextView(this).apply {
            text = "7 skins"
            setTextColor(0xFF0B0E15.toInt())
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = roundedBg(0xFFC8F538.toInt(), 99)
            setPadding(dp(11), dp(5), dp(11), dp(5))
        })
        root.addView(header)

        // Live Interactive Preview Card (mount WebView right after first frame so app opens instantaneously!)
        val previewCard = FrameLayout(this).apply {
            background = roundedBg(0xFF131824.toInt(), 20, 0x33FFFFFF, 1)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(235)).apply {
                topMargin = dp(14)
            }
        }
        val loadingLabel = TextView(this).apply {
            text = "🐈‍⬛ Waking up KuroCat..."
            setTextColor(0xFF8F9DB5.toInt())
            textSize = 13.5f
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        previewCard.addView(loadingLabel)
        val previewBadge = TextView(this).apply {
            text = "Live preview · Tap the nose, chin, or tail, or swipe to pet"
            setTextColor(0xFFA9B7CE.toInt())
            textSize = 11.5f
            background = roundedBg(0x9910141F.toInt(), 99, 0x26FFFFFF, 1)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                setMargins(dp(12), dp(10), 0, 0)
            }
        }
        previewCard.addView(previewBadge)
        previewCard.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            val assetLoader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
                .build()
            val rubSlop = dp(8).toFloat()
            val rubSlopSq = rubSlop * rubSlop
            var downX = 0f
            var downY = 0f
            var downAt = 0L
            var rubbing = false
            var lastMoveJsAt = 0L
            val wv = WebView(this).apply {
                setBackgroundColor(Color.TRANSPARENT)
                overScrollMode = View.OVER_SCROLL_NEVER
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest
                    ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                    override fun onPageFinished(view: WebView?, url: String?) {
                        previewReady = true
                        loadingLabel.visibility = View.GONE
                        android.util.Log.i("KuroCat", "previewReady url=$url")
                        syncPreviewJs()
                    }
                }
                loadUrl("https://appassets.androidplatform.net/assets/web/android-web.html")
                setOnTouchListener { v, ev ->
                    val w = v.width.coerceAtLeast(1).toFloat()
                    val h = v.height.coerceAtLeast(1).toFloat()
                    val nx = (ev.x / w).coerceIn(0f, 1f)
                    val ny = (ev.y / h).coerceIn(0f, 1f)
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                            downX = ev.x
                            downY = ev.y
                            downAt = System.currentTimeMillis()
                            rubbing = false
                            lastMoveJsAt = 0L
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = ev.x - downX
                            val dy = ev.y - downY
                            if (!rubbing && (dx * dx + dy * dy) >= rubSlopSq) {
                                rubbing = true
                            }
                            if (rubbing) {
                                val now = System.currentTimeMillis()
                                if (now - lastMoveJsAt >= 30L) {
                                    lastMoveJsAt = now
                                    evalPreviewJs("window.KuroAndroid && window.KuroAndroid.petMove($nx, $ny, true);")
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            if (rubbing) {
                                rubbing = false
                                evalPreviewJs("window.KuroAndroid && window.KuroAndroid.petMove(-1, -1, false);")
                            } else {
                                val dt = System.currentTimeMillis() - downAt
                                if (dt < 450L) {
                                    evalPreviewJs("window.KuroAndroid && window.KuroAndroid.tapAt($nx, $ny);")
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            if (rubbing) {
                                rubbing = false
                                evalPreviewJs("window.KuroAndroid && window.KuroAndroid.petMove(-1, -1, false);")
                            }
                            true
                        }
                        else -> false
                    }
                }
            }
            previewWebView = wv
            previewCard.addView(
                wv,
                0,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }, 120L)
        root.addView(previewCard)

        // Primary Start / Stop Floating Pet Button
        mainToggleBtn = TextView(this).apply {
            text = "🚀 Start floating desktop pet"
            gravity = Gravity.CENTER
            textSize = 16.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF0B0E15.toInt())
            background = roundedBg(0xFFC8F538.toInt(), 16)
            setPadding(dp(16), dp(15), dp(16), dp(15))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
            setOnClickListener { onClickMainToggle() }
        }
        root.addView(mainToggleBtn)

        // 2-Step Permission Setup Card
        val permCard = makeCard(root, "Two steps to enable the full experience (first-time setup only)")
        val (ovBadge, ovBtn) = addPermissionRow(
            permCard,
            "1. Display over other apps",
            "Keep the cat / whale companion transparent and on top of any app or screen",
            "Enable"
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
        overlayStatusBadge = ovBadge
        overlayPermBtn = ovBtn

        addDivider(permCard)

        val (a11yBadge, a11yBtn) = addPermissionRow(
            permCard,
            "2. Accessibility typing sync (recommended)",
            "Syncs typing activity and automatically covers the pet's eyes in password fields (text is never read or uploaded)",
            "Enable"
        ) {
            Toast.makeText(this, "Enable KuroCat under Downloaded apps / Installed services", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        a11yStatusBadge = a11yBadge
        a11yPermBtn = a11yBtn

        // Skin Picker Card
        val skinCard = makeCard(root, "Choose a look (6 cats + 🐳 BigFish whale companion)")
        val skinScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val skinRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        KuroPrefs.SKINS.forEachIndexed { idx, skin ->
            val btn = TextView(this).apply {
                text = "${skin.emoji} ${skin.name}"
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(9), dp(14), dp(9))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (idx > 0) leftMargin = dp(8)
                }
                setOnClickListener {
                    KuroPrefs.setBreed(this@MainActivity, skin.id)
                    KuroEventBus.postSettingsChanged()
                    refreshAllUi()
                }
            }
            skinButtons[skin.id] = btn
            skinRow.addView(btn)
        }
        skinScroll.addView(skinRow)
        skinCard.addView(skinScroll)

        // Keyboard Layout & Scale Card
        val styleCard = makeCard(root, "Keyboard layout, orientation, and floating pet size")

        val segRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        btnLayout65 = makeSegButton("65% Compact") {
            KuroPrefs.setLayout(this, "65")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        btnLayout108 = makeSegButton("108 Full-size") {
            KuroPrefs.setLayout(this, "108")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        btnOrientCat = makeSegButton("Cat-facing") {
            KuroPrefs.setOrientation(this, "cat")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        btnOrientViewer = makeSegButton("Viewer-facing") {
            KuroPrefs.setOrientation(this, "viewer")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        segRow.addView(btnLayout65)
        segRow.addView(btnLayout108)
        segRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(8), 1) })
        segRow.addView(btnOrientCat)
        segRow.addView(btnOrientViewer)
        styleCard.addView(segRow)

        val tailLabel = TextView(this).apply {
            text = "Tail typing mode"
            setTextColor(0xFFE6ECF7.toInt())
            textSize = 13.5f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }
        styleCard.addView(tailLabel)

        val tailSegRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }
        btnTailSmart = makeSegButton("Smart") {
            KuroPrefs.setTailKeyMode(this, "smart")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        btnTailEdge = makeSegButton("Edge") {
            KuroPrefs.setTailKeyMode(this, "edge")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        btnTailOff = makeSegButton("Off") {
            KuroPrefs.setTailKeyMode(this, "off")
            KuroEventBus.postSettingsChanged()
            refreshAllUi()
        }
        tailSegRow.addView(btnTailSmart)
        tailSegRow.addView(btnTailEdge)
        tailSegRow.addView(btnTailOff)
        styleCard.addView(tailSegRow)

        val scaleHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        }
        scaleHeader.addView(TextView(this).apply {
            text = "Floating pet scale (tap the value to reset)"
            setTextColor(0xFFE6ECF7.toInt())
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        scaleValueText = TextView(this).apply {
            text = "78%"
            setTextColor(0xFFC8F538.toInt())
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            background = roundedBg(0x16C8F538, 8)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            setOnClickListener {
                KuroPrefs.setScale(this@MainActivity, 0.78f)
                KuroEventBus.postSettingsChanged()
                refreshAllUi()
                Toast.makeText(this@MainActivity, "Scale reset to default: 78%", Toast.LENGTH_SHORT).show()
            }
        }
        scaleHeader.addView(scaleValueText)
        styleCard.addView(scaleHeader)

        scaleSeekBar = SeekBar(this).apply {
            max = 105 // 35..140 -> progress + 35
            progress = (KuroPrefs.getScale(this@MainActivity) * 100).roundToInt() - 35
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val pct = (progress + 35).coerceIn(35, 140)
                    scaleValueText.text = "$pct%"
                    if (fromUser) {
                        KuroPrefs.setScale(this@MainActivity, pct / 100f)
                        KuroEventBus.postSettingsChanged()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        styleCard.addView(scaleSeekBar)

        val opacityHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }
        opacityHeader.addView(TextView(this).apply {
            text = "Floating pet opacity (tap the value to reset)"
            setTextColor(0xFFE6ECF7.toInt())
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        opacityValueText = TextView(this).apply {
            text = "100%"
            setTextColor(0xFFC8F538.toInt())
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            background = roundedBg(0x16C8F538, 8)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            setOnClickListener {
                KuroPrefs.setOpacity(this@MainActivity, 1.0f)
                KuroEventBus.postSettingsChanged()
                refreshAllUi()
                Toast.makeText(this@MainActivity, "Opacity reset to default: 100%", Toast.LENGTH_SHORT).show()
            }
        }
        opacityHeader.addView(opacityValueText)
        styleCard.addView(opacityHeader)

        opacitySeekBar = SeekBar(this).apply {
            max = 80 // 20..100 -> progress + 20
            progress = (KuroPrefs.getOpacity(this@MainActivity) * 100).roundToInt() - 20
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val pct = (progress + 20).coerceIn(20, 100)
                    opacityValueText.text = "$pct%"
                    if (fromUser) {
                        KuroPrefs.setOpacity(this@MainActivity, pct / 100f)
                        KuroEventBus.postSettingsChanged()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        styleCard.addView(opacitySeekBar)

        val resetPosRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }
        resetPosRow.addView(TextView(this).apply {
            text = "Return to the default corner if the pet gets moved out of place"
            setTextColor(0xFF8C9AB3.toInt())
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(8)
            }
        })
        resetPosRow.addView(TextView(this).apply {
            text = "Reset floating position"
            setTextColor(0xFFDCE4F2.toInt())
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            background = roundedBg(0x18FFFFFF, 10, 0x26FFFFFF, 1)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener {
                KuroPrefs.clearOverlayPos(this@MainActivity)
                if (KuroEventBus.overlayRunning.get()) {
                    val intent = Intent(this@MainActivity, KuroOverlayService::class.java)
                        .setAction("com.kurocat.pet.ACTION_RESET_POS")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                }
                Toast.makeText(this@MainActivity, "Floating position reset", Toast.LENGTH_SHORT).show()
            }
        })
        styleCard.addView(resetPosRow)

        // Switches Card
        val switchCard = makeCard(root, "Interaction and privacy")
        swTouchThrough = addSwitchRow(
            switchCard,
            "🔒 Enable touch-through mode (does not block typing or taps)",
            "When enabled, touch passes through the pet to the app below. Open the notification shade and tap “Unlock touch-through” to drag the pet again."
        ) { checked ->
            KuroPrefs.setTouchThroughLocked(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swPrivacy = addSwitchRow(
            switchCard,
            "🙈 Automatically close / cover eyes in password fields",
            "When a password field is focused, the cat closes its eyes and BigFish covers its eyes; key bubbles are hidden."
        ) { checked ->
            KuroPrefs.setPrivacyGuardEnabled(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swBubbles = addSwitchRow(
            switchCard,
            "💬 Show floating 3D key bubbles",
            "Cute keycap bubbles appear above the pet while typing."
        ) { checked ->
            KuroPrefs.setShowKeyBubbles(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swSound = addSwitchRow(
            switchCard,
            "🔊 Purring sound when petted",
            "Tap the floating cat or pet it in the preview to play a gentle purring sound."
        ) { checked ->
            KuroPrefs.setSoundEnabled(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swTypingSound = addSwitchRow(
            switchCard,
            "⌨️ Typing and mouse sound effects",
            "Soft mechanical key sounds play while typing (off by default)"
        ) { checked ->
            KuroPrefs.setTypingSoundEnabled(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swHeadphones = addSwitchRow(
            switchCard,
            "🎧 Gaming headset",
            "Give the cat a glowing gaming headset (supports all 6 cat skins)."
        ) { checked ->
            KuroPrefs.setHeadphonesEnabled(this, checked)
            KuroEventBus.postSettingsChanged()
        }
        addDivider(switchCard)
        swFpsEco = addSwitchRow(
            switchCard,
            "🔋 30 FPS battery saver",
            "Reduce the background frame rate to save power during long sessions."
        ) { checked ->
            KuroPrefs.setFpsCap(this, if (checked) 30 else 0)
            KuroEventBus.postSettingsChanged()
        }

        // Built-in Live Test Card (works immediately even before enabling Accessibility!)
        val testCard = makeCard(root, "Test typing and password privacy")
        val normalInput = EditText(this).apply {
            hint = "Type a few characters here to see the cat / whale companion type along above…"
            setHintTextColor(0xFF6B7791.toInt())
            setTextColor(0xFFF4F6FA.toInt())
            textSize = 13.5f
            background = roundedBg(0xFF0D111A.toInt(), 12, 0x2EFFFFFF, 1)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    inAppPrivacyActive = false
                    KuroEventBus.postPrivacyChanged(false)
                    if (count == 0 && before > 0) {
                        KuroEventBus.postTypingBurst(1, "delete")
                    } else if (count > 0) {
                        KuroEventBus.postTypingBurst(count.coerceAtMost(3), "char")
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    inAppPrivacyActive = false
                    KuroEventBus.postPrivacyChanged(false)
                }
            }
        }
        testCard.addView(normalInput)

        val pwdInput = EditText(this).apply {
            hint = "Tap here to test password input: the cat closes its eyes / BigFish covers its eyes…"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setHintTextColor(0xFF6B7791.toInt())
            setTextColor(0xFFF4F6FA.toInt())
            textSize = 13.5f
            background = roundedBg(0xFF0D111A.toInt(), 12, 0x33FFD859, 1)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
            setOnFocusChangeListener { _, hasFocus ->
                inAppPrivacyActive = hasFocus
                KuroEventBus.postPrivacyChanged(hasFocus && KuroPrefs.isPrivacyGuardEnabled(this@MainActivity))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (KuroPrefs.isPrivacyGuardEnabled(this@MainActivity)) {
                        inAppPrivacyActive = true
                        KuroEventBus.postPrivacyChanged(true)
                        KuroEventBus.postPrivacyTyping()
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        testCard.addView(pwdInput)

        // Footer Tip
        root.addView(TextView(this).apply {
            text = "Gestures: hold and drag to move · tap the cat to pet it · double-tap to open settings\nFree and open source · Website: kurocat.org"
            gravity = Gravity.CENTER
            setTextColor(0xFF6F7B94.toInt())
            textSize = 11.5f
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(16), 0, dp(6))
        })

        return scroll
    }

    private fun makeCard(parent: LinearLayout, title: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(0xFF141926.toInt(), 18, 0x22FFFFFF, 1)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(0xFF9FB0CB.toInt())
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(10))
        })
        parent.addView(card)
        return card
    }

    private fun addDivider(parent: LinearLayout) {
        parent.addView(View(this).apply {
            setBackgroundColor(0x18FFFFFF)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
                topMargin = dp(10)
                bottomMargin = dp(10)
            }
        })
    }

    private fun addPermissionRow(
        parent: LinearLayout,
        title: String,
        desc: String,
        btnText: String,
        onClick: () -> Unit
    ): Pair<TextView, TextView> {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(10)
            }
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(this).apply {
            text = title
            setTextColor(0xFFF4F6FA.toInt())
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        val badge = TextView(this).apply {
            text = "Disabled"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(7), dp(2), dp(7), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(8)
            }
        }
        titleRow.addView(badge)
        col.addView(titleRow)
        col.addView(TextView(this).apply {
            text = desc
            setTextColor(0xFF8C9AB3.toInt())
            textSize = 12f
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(col)

        val btn = TextView(this).apply {
            text = btnText
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener { onClick() }
        }
        row.addView(btn)
        parent.addView(row)
        return badge to btn
    }

    private fun makeSegButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), dp(9), dp(6), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun addSwitchRow(
        parent: LinearLayout,
        title: String,
        desc: String,
        onToggle: (Boolean) -> Unit
    ): SwitchCompat {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(10)
            }
        }
        col.addView(TextView(this).apply {
            text = title
            setTextColor(0xFFF0F4FA.toInt())
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })
        col.addView(TextView(this).apply {
            text = desc
            setTextColor(0xFF8795AE.toInt())
            textSize = 11.5f
            setPadding(0, dp(2), 0, 0)
        })
        row.addView(col)

        val sw = SwitchCompat(this).apply {
            setOnCheckedChangeListener { _, isChecked ->
                if (!updatingUi) onToggle(isChecked)
            }
        }
        row.addView(sw)
        parent.addView(row)
        return sw
    }

    private fun onClickMainToggle() {
        val running = KuroEventBus.overlayRunning.get()
        val canDraw = Settings.canDrawOverlays(this)
        android.util.Log.i("KuroCat", "onClickMainToggle running=$running canDraw=$canDraw")
        if (running) {
            KuroOverlayService.stop(this)
            refreshAllUi()
            return
        }
        if (!canDraw) {
            Toast.makeText(this, "Grant the Display over other apps permission before starting the floating pet", Toast.LENGTH_SHORT).show()
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        KuroOverlayService.start(this)
        refreshAllUi()
    }

    private fun refreshAllUi() {
        updatingUi = true
        try {
            val hasOverlay = Settings.canDrawOverlays(this)
        val hasA11y = isAccessibilityEnabled()
        val running = KuroEventBus.overlayRunning.get()

        if (hasOverlay) {
            overlayStatusBadge.text = "✓ Enabled"
            overlayStatusBadge.setTextColor(0xFF0B0E15.toInt())
            overlayStatusBadge.background = roundedBg(0xFFC8F538.toInt(), 99)
            overlayPermBtn.text = "Ready"
            overlayPermBtn.setTextColor(0xFF9AA8C0.toInt())
            overlayPermBtn.background = roundedBg(0x18FFFFFF, 10)
        } else {
            overlayStatusBadge.text = "Required"
            overlayStatusBadge.setTextColor(0xFFFFD859.toInt())
            overlayStatusBadge.background = roundedBg(0x26FFD859, 99)
            overlayPermBtn.text = "Enable"
            overlayPermBtn.setTextColor(0xFF0B0E15.toInt())
            overlayPermBtn.background = roundedBg(0xFFC8F538.toInt(), 10)
        }

        if (hasA11y) {
            a11yStatusBadge.text = "✓ Enabled"
            a11yStatusBadge.setTextColor(0xFF0B0E15.toInt())
            a11yStatusBadge.background = roundedBg(0xFF5CC8FF.toInt(), 99)
            a11yPermBtn.text = "Ready"
            a11yPermBtn.setTextColor(0xFF9AA8C0.toInt())
            a11yPermBtn.background = roundedBg(0x18FFFFFF, 10)
        } else {
            a11yStatusBadge.text = "Disabled"
            a11yStatusBadge.setTextColor(0xFF9AA8C0.toInt())
            a11yStatusBadge.background = roundedBg(0x1AFFFFFF, 99)
            a11yPermBtn.text = "Enable"
            a11yPermBtn.setTextColor(0xFF0B0E15.toInt())
            a11yPermBtn.background = roundedBg(0xFF5CC8FF.toInt(), 10)
        }

        if (running) {
            mainToggleBtn.text = "⏹ Stop floating desktop pet"
            mainToggleBtn.setTextColor(0xFFFF9696.toInt())
            mainToggleBtn.background = roundedBg(0x2BFF5C5C, 16, 0x66FF5C5C, 1)
        } else {
            mainToggleBtn.text = "🚀 Start floating desktop pet"
            mainToggleBtn.setTextColor(0xFF0B0E15.toInt())
            mainToggleBtn.background = roundedBg(0xFFC8F538.toInt(), 16)
        }

        val curBreed = KuroPrefs.getBreed(this)
        KuroPrefs.SKINS.forEach { skin ->
            val tv = skinButtons[skin.id] ?: return@forEach
            if (skin.id == curBreed) {
                tv.setTextColor(0xFF0B0E15.toInt())
                tv.background = roundedBg(skin.accentHex, 12)
            } else {
                tv.setTextColor(0xFFDCE4F2.toInt())
                tv.background = roundedBg(0x14FFFFFF, 12, 0x22FFFFFF, 1)
            }
        }

        val is108 = KuroPrefs.getLayout(this) == "108"
        styleSeg(btnLayout65, !is108)
        styleSeg(btnLayout108, is108)
        val isViewer = KuroPrefs.getOrientation(this) == "viewer"
        styleSeg(btnOrientCat, !isViewer)
        styleSeg(btnOrientViewer, isViewer)
        val tailMode = KuroPrefs.getTailKeyMode(this)
        styleSeg(btnTailSmart, tailMode == "smart")
        styleSeg(btnTailEdge, tailMode == "edge")
        styleSeg(btnTailOff, tailMode == "off")

        val pct = (KuroPrefs.getScale(this) * 100).roundToInt()
        scaleValueText.text = "$pct%"
        if (scaleSeekBar.progress != pct - 35) {
            scaleSeekBar.progress = (pct - 35).coerceIn(0, 105)
        }

        val opacityPct = (KuroPrefs.getOpacity(this) * 100).roundToInt().coerceIn(20, 100)
        opacityValueText.text = "$opacityPct%"
        if (opacitySeekBar.progress != opacityPct - 20) {
            opacitySeekBar.progress = (opacityPct - 20).coerceIn(0, 80)
        }

        if (swTouchThrough.isChecked != KuroPrefs.isTouchThroughLocked(this)) {
            swTouchThrough.isChecked = KuroPrefs.isTouchThroughLocked(this)
        }
        if (swPrivacy.isChecked != KuroPrefs.isPrivacyGuardEnabled(this)) {
            swPrivacy.isChecked = KuroPrefs.isPrivacyGuardEnabled(this)
        }
        if (swBubbles.isChecked != KuroPrefs.isShowKeyBubbles(this)) {
            swBubbles.isChecked = KuroPrefs.isShowKeyBubbles(this)
        }
        if (swSound.isChecked != KuroPrefs.isSoundEnabled(this)) {
            swSound.isChecked = KuroPrefs.isSoundEnabled(this)
        }
        if (swTypingSound.isChecked != KuroPrefs.isTypingSoundEnabled(this)) {
            swTypingSound.isChecked = KuroPrefs.isTypingSoundEnabled(this)
        }
        if (swHeadphones.isChecked != KuroPrefs.isHeadphonesEnabled(this)) {
            swHeadphones.isChecked = KuroPrefs.isHeadphonesEnabled(this)
        }
        val fpsEco = KuroPrefs.getFpsCap(this) == 30
        if (swFpsEco.isChecked != fpsEco) {
            swFpsEco.isChecked = fpsEco
        }
        } finally {
            updatingUi = false
        }

        syncPreviewJs()
    }

    private fun styleSeg(tv: TextView, active: Boolean) {
        if (active) {
            tv.setTextColor(0xFF0B0E15.toInt())
            tv.background = roundedBg(0xFFC8F538.toInt(), 10)
        } else {
            tv.setTextColor(0xFFD1DAEB.toInt())
            tv.background = roundedBg(0x14FFFFFF, 10)
        }
    }

    private fun evalPreviewJs(script: String) {
        if (!previewReady) return
        previewWebView?.evaluateJavascript(script, null)
    }

    private fun syncPreviewJs() {
        val json = KuroPrefs.toJsJson(
            this,
            privacyActive = inAppPrivacyActive || KuroEventBus.privacyActive.get(),
            audioMuted = KuroEventBus.overlayRunning.get()
        )
        val escaped = JSONObject.quote(json)
        evalPreviewJs("window.KuroAndroid && window.KuroAndroid.setSettings($escaped);")
    }

    override fun onTypingBurst(count: Int, kind: String) {
        val safeKind = JSONObject.quote(kind)
        evalPreviewJs("window.KuroAndroid && window.KuroAndroid.onTypingBurst($count, $safeKind);")
    }

    override fun onHardwareKey(vk: Int, isDown: Boolean, repeat: Boolean) {
        if (isDown) {
            evalPreviewJs("window.KuroAndroid && window.KuroAndroid.onKeyDown($vk, $repeat);")
        } else {
            evalPreviewJs("window.KuroAndroid && window.KuroAndroid.onKeyUp($vk);")
        }
    }

    override fun onPrivacyChanged(active: Boolean) {
        val effective = active && KuroPrefs.isPrivacyGuardEnabled(this)
        evalPreviewJs("window.KuroAndroid && window.KuroAndroid.setPrivacyMode($effective);")
    }

    override fun onPrivacyTyping() {
        if (KuroPrefs.isPrivacyGuardEnabled(this)) {
            evalPreviewJs("window.KuroAndroid && window.KuroAndroid.onPrivacyTyping();")
        }
    }

    override fun onSettingsChanged() {
        refreshAllUi()
    }

    override fun onOverlayStateChanged(running: Boolean) {
        refreshAllUi()
    }
}
