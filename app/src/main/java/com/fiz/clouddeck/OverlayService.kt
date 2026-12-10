package com.fiz.clouddeck

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.SharedPreferences
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.*
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class OverlayService : AccessibilityService() {
    private lateinit var wm: WindowManager
    private var handleView: View? = null
    private var panelView: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private val macrosType = object : TypeToken<MutableList<Macro>>() {}.type
    private var macros: MutableList<Macro> = mutableListOf()
    private var lastForegroundPkg: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("clouddeck_overlay_v1", MODE_PRIVATE)
        loadMacros()
        createHandle()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            if (pkg != packageName && pkg != "com.android.systemui") {
                lastForegroundPkg = pkg
                handleView?.visibility = View.VISIBLE
            }
            if (pkg == "com.android.systemui") {
                handleView?.visibility = View.GONE
                closePanel()
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        handleView?.let { runCatching { wm.removeView(it) } }
        closePanel()
    }

    private fun loadMacros() {
        val json = prefs.getString("macros", "[]") ?: "[]"
        macros = try { gson.fromJson(json, macrosType) ?: mutableListOf() }
                 catch (e: Exception) { mutableListOf() }
    }

    private fun saveMacros() {
        prefs.edit { putString("macros", gson.toJson(macros)) }
    }

    private fun createHandle() {
        val dp = { n: Int -> TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, n.toFloat(), resources.displayMetrics).toInt() }
        val lp = WindowManager.LayoutParams(
            dp(48), dp(48),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = dp(16); lp.y = dp(120)

        val tv = TextView(this).apply {
            text = "◉"
            setTextColor(0xFF7EFFB0.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            gravity = Gravity.CENTER
            setBackgroundColor(0xCC050810.toInt())
            setOnClickListener { openPanel() }
        }

        var sx = 0; var sy = 0; var slx = 0; var sly = 0
        var dragging = false
        tv.setOnTouchListener { v, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = ev.rawX.toInt(); sy = ev.rawY.toInt()
                    slx = lp.x; sly = lp.y; dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX.toInt() - sx
                    val dy = ev.rawY.toInt() - sy
                    if (Math.abs(dx) > 12 || Math.abs(dy) > 12) dragging = true
                    if (dragging) {
                        lp.x = slx + dx
                        lp.y = sly + dy
                        wm.updateViewLayout(v, lp)
                    }
                }
            }
            false
        }

        wm.addView(tv, lp)
        handleView = tv
    }

    private fun openPanel() {
        if (panelView != null) { closePanel(); return }
        val dp = { n: Int -> TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, n.toFloat(), resources.displayMetrics).toInt() }

        val lp = WindowManager.LayoutParams(
            dp(240), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = dp(80); lp.y = dp(120)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xF005060A.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val header = TextView(this).apply {
            text = "Overlay · " + (if (lastForegroundPkg.isNotBlank()) lastForegroundPkg.substringAfterLast('.') else "idle")
            setTextColor(0xFF7EFFB0.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(header)

        for (m in macros.toList()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(2), 0, dp(2))
            }
            val b = Button(this).apply {
                text = m.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(0xFF7EFFB0.toInt())
                setBackgroundColor(0xFF1A2A20.toInt())
                setOnClickListener { runMacro(m) }
                setOnLongClickListener { confirmDelete(m); true }
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(b)
            root.addView(row)
        }

        if (macros.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "Belum ada macro. Tambah ↓"
                setTextColor(0xFF6A7A94.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setPadding(0, dp(4), 0, dp(8))
            })
        }

        val addBtn = Button(this).apply {
            text = "+ Tambah Macro"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(0xFF05060A.toInt())
            setBackgroundColor(0xFF7EFFB0.toInt())
            setOnClickListener { showAddDialog() }
        }
        root.addView(addBtn)

        val closeBtn = Button(this).apply {
            text = "Tutup Panel"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(0xFF6A7A94.toInt())
            setBackgroundColor(0xFF05060A.toInt())
            setOnClickListener { closePanel() }
        }
        root.addView(closeBtn)

        wm.addView(root, lp)
        panelView = root
    }

    private fun closePanel() {
        panelView?.let { runCatching { wm.removeView(it) } }
        panelView = null
    }

    private fun showAddDialog() {
        val opts = arrayOf(
            "Tap di tengah layar",
            "Tap di titik custom (persen)",
            "Swipe custom (persen)",
            "Chain 3 tap (combo)"
        )
        android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Tambah Macro")
            .setItems(opts) { _, i ->
                when (i) {
                    0 -> addQuick("Tap Center", listOf(MacroAction(MacroType.TAP, 0.5f, 0.5f, 0f, 0f, 80)))
                    1 -> promptCustomTap()
                    2 -> promptCustomSwipe()
                    3 -> addQuick("Combo x3", (1..3).map {
                        MacroAction(MacroType.TAP, 0.5f, 0.5f, 0f, 0f, 80)
                    } + MacroAction(MacroType.WAIT, durationMs = 120))
                }
            }.show()
    }

    private fun promptCustomTap() {
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 20)
        }
        val nameEt = EditText(this).apply { hint = "Label macro" }
        val xEt = EditText(this).apply { hint = "X % (0.0 – 1.0)"; setText("0.5") }
        val yEt = EditText(this).apply { hint = "Y % (0.0 – 1.0)"; setText("0.5") }
        ll.addView(nameEt); ll.addView(xEt); ll.addView(yEt)
        android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Tap Custom")
            .setView(ll)
            .setPositiveButton("OK") { _, _ ->
                val x = xEt.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
                val y = yEt.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
                addQuick(nameEt.text.toString().ifBlank { "Tap $x,$y" },
                    listOf(MacroAction(MacroType.TAP, x, y, 0f, 0f, 80)))
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun promptCustomSwipe() {
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 20)
        }
        val nameEt = EditText(this).apply { hint = "Label macro" }
        val x1 = EditText(this).apply { hint = "X1"; setText("0.5") }
        val y1 = EditText(this).apply { hint = "Y1"; setText("0.7") }
        val x2 = EditText(this).apply { hint = "X2"; setText("0.5") }
        val y2 = EditText(this).apply { hint = "Y2"; setText("0.3") }
        ll.addView(nameEt); ll.addView(x1); ll.addView(y1); ll.addView(x2); ll.addView(y2)
        android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Swipe Custom")
            .setView(ll)
            .setPositiveButton("OK") { _, _ ->
                val ax = x1.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
                val ay = y1.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.7f
                val bx = x2.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
                val by = y2.text.toString().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.3f
                addQuick(nameEt.text.toString().ifBlank { "Swipe" },
                    listOf(MacroAction(MacroType.SWIPE, ax, ay, bx, by, 200)))
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun addQuick(label: String, actions: List<MacroAction>) {
        macros.add(Macro(label = label, actions = actions))
        saveMacros()
        closePanel(); openPanel()
    }

    private fun confirmDelete(m: Macro) {
        android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Hapus macro?")
            .setMessage(m.label)
            .setPositiveButton("Hapus") { _, _ ->
                macros.remove(m)
                saveMacros()
                closePanel(); openPanel()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun runMacro(m: Macro) {
        var delay = 0L
        for (a in m.actions) {
            handler.postDelayed({ executeAction(a) }, delay)
            delay += a.durationMs + 60
        }
    }

    private fun executeAction(a: MacroAction) {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        when (a.type) {
            MacroType.TAP -> {
                val path = Path().apply { moveTo(w * a.xPct, h * a.yPct) }
                val g = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(path, 0, a.durationMs.coerceAtLeast(40)))
                    .build()
                dispatchGesture(g, null, null)
            }
            MacroType.SWIPE -> {
                val path = Path().apply {
                    moveTo(w * a.xPct, h * a.yPct)
                    lineTo(w * a.x2Pct, h * a.y2Pct)
                }
                val g = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(path, 0, a.durationMs.coerceAtLeast(120)))
                    .build()
                dispatchGesture(g, null, null)
            }
            MacroType.WAIT -> {}
        }
    }
}
