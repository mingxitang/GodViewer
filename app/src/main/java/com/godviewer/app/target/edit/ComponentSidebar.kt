package com.godviewer.app.target.edit

import com.godviewer.app.shared.CouiSurface
import android.app.Activity
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.godviewer.app.shared.IGNORE_HOOK
import com.godviewer.app.R
import com.godviewer.app.shared.GvLog
import com.godviewer.app.target.dialog.ModuleDialogPalette
import com.godviewer.app.target.dispatch.ViewDispatcher
import com.godviewer.app.target.hook.ModuleRes
import com.godviewer.app.target.hook.ModuleRes.moduleRes
import com.godviewer.app.target.rule.ViewRuleManager
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

/** A child of the activity window, outside the app's content and rule paths. */
internal class ComponentSidebar private constructor(private val host: Activity) : LinearLayout(host) {
    companion object {
        private var dockLeft = false
        private fun find(activity: Activity): ComponentSidebar? {
            val decor = activity.window?.peekDecorView() as? FrameLayout ?: return null
            for (i in decor.childCount - 1 downTo 0) {
                (decor.getChildAt(i) as? ComponentSidebar)?.let { return it }
            }
            return null
        }

        fun contains(activity: Activity, x: Float, y: Float) =
            find(activity)?.let { ViewHitUtil.pointInView(it, x, y) } == true

        private val resumed = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Activity, Boolean>())

        fun onResume(activity: Activity) {
            resumed.add(activity)
            if (EditMode.isEnabled()) attach(activity) else detach(activity)
        }

        fun onPause(activity: Activity) {
            resumed.remove(activity)
            detach(activity)
        }

        fun syncEditMode() {
            resumed.toList().forEach { if (EditMode.isEnabled()) attach(it) else detach(it) }
        }

        private fun attach(activity: Activity) {
            runCatching {
                if (!ModuleRes.isModuleResReady() || activity.isFinishing || activity.isDestroyed) return
                val decor = activity.window?.decorView as? FrameLayout ?: return
                if (find(activity) != null) return
                val bar = ComponentSidebar(activity)
                decor.addView(bar, bar.position())
            }.onFailure { GvLog.e("Sidebar", "attach failed", it) }
        }

        private fun detach(activity: Activity) {
            runCatching {
                find(activity)?.let { (it.parent as? ViewGroup)?.removeView(it) }
                SelectedViewHighlight.clearIfActivity(activity)
            }.onFailure { GvLog.e("Sidebar", "detach failed", it) }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
    private fun position() = FrameLayout.LayoutParams(dp(60), dp(484)).apply {
        gravity = Gravity.CENTER_VERTICAL or (if (dockLeft) Gravity.LEFT else Gravity.RIGHT)
        setMargins(dp(6), dp(4), dp(6), dp(4))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = (parent as? View)?.measuredHeight?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val height = minOf(dp(484), (room - dp(80)).coerceAtLeast(dp(200)), MeasureSpec.getSize(heightMeasureSpec))
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
    }

    private val accent = ModuleDialogPalette.dialogPrimaryBg
    private val counter = TextView(host)
    private var selected = WeakReference<View>(null)
    private var candidates = emptyList<View>() // Strong references only during a drag.
    private val slider = CouiVerticalSlider(host, accent, ::beginDrag, ::preview) { candidates = emptyList() }

    init {
        tag = IGNORE_HOOK
        orientation = VERTICAL
        isClickable = true
        elevation = dp(8).toFloat()
        setPadding(dp(5), dp(8), dp(5), dp(6))
        background = CouiSurface(ModuleDialogPalette.dialogButtonBg, dp(26).toFloat())
        clipToOutline = true
        counter.apply {
            tag = IGNORE_HOOK
            text = "—"
            textSize = 10f
            gravity = Gravity.CENTER
            setSingleLine()
            setTextColor(ModuleDialogPalette.dialogHint)
        }
        addView(counter, LayoutParams(-1, dp(18)))
        addView(slider, LayoutParams(-1, 0, 5f))
        action(R.string.sidebar_previous, "↑") { step(-1) }
        action(R.string.sidebar_next, "↓") { step(1) }
        action(R.string.sidebar_select, primary = true) { select() }
        action(R.string.undo) {
            if (ViewRuleManager.undoLastOperation(host)) reset() else message(R.string.sidebar_empty_undo)
        }
        action(R.string.sidebar_switch, "⇄") {
            dockLeft = !dockLeft
            layoutParams = position()
        }
    }

    private fun action(id: Int, symbol: String? = null, primary: Boolean = false, block: () -> Unit) {
        val button = TextView(host).apply {
            tag = IGNORE_HOOK
            gravity = Gravity.CENTER
            contentDescription = moduleRes.getText(id)
            text = symbol ?: contentDescription
            textSize = if (symbol == null) 13f else 21f
            isFocusable = true
            setSingleLine()
            setTextColor(if (primary) ModuleDialogPalette.dialogPrimaryText else ModuleDialogPalette.dialogText)
            background = CouiSurface.button(if (primary) accent else ModuleDialogPalette.dialogInputBg)
            setOnClickListener {
                if (!EditMode.isEnabled()) return@setOnClickListener
                runCatching(block).onFailure { GvLog.e("Sidebar", "action failed", it) }
            }
        }
        addView(button, LayoutParams(-1, 0, 1f).apply { topMargin = dp(4) })
    }

    private fun message(id: Int) = Toast.makeText(host, moduleRes.getText(id), Toast.LENGTH_SHORT).show()

    // Include containers and non-clickable leaves. Native views are ordered by visible position.
    private fun collect(): List<View> {
        val root = host.findViewById<ViewGroup>(android.R.id.content) ?: return emptyList()
        val rect = Rect()
        val entries = ArrayList<Triple<Int, Int, View>>()
        fun visit(view: View) {
            if (view.tag == IGNORE_HOOK || view.visibility != VISIBLE || view.alpha <= .01f) return
            if (view !== root && view.getGlobalVisibleRect(rect)) entries.add(Triple(rect.top, rect.left, view))
            if (view is ViewGroup) for (i in 0 until view.childCount) visit(view.getChildAt(i))
        }
        visit(root)
        return entries.sortedWith(compareBy({ it.first }, { it.second })).map { it.third }
    }

    private fun beginDrag(): Int {
        candidates = collect()
        if (candidates.isEmpty()) emptyPage()
        return candidates.size
    }

    private fun preview(index: Int) = show(candidates, index)

    private fun show(page: List<View>, index: Int) {
        val view = page.getOrNull(index) ?: return
        if (!view.isAttachedToWindow || !view.isShown) return
        selected = WeakReference(view)
        counter.text = "${index + 1}/${page.size}"
        slider.update(index, page.size)
        SelectedViewHighlight.show(view, fromSidebar = true)
    }

    private fun step(delta: Int) {
        val page = collect()
        if (page.isEmpty()) return emptyPage()
        val index = page.indexOfFirst { it === selected.get() }
        show(page, stepIndex(index, delta, page.size))
    }

    private fun select() {
        val page = collect()
        if (page.isEmpty()) return emptyPage()
        val index = page.indexOfFirst { it === selected.get() }
        if (index < 0) {
            val hadSelection = selected.get() != null
            show(page, 0)
            if (hadSelection) message(R.string.sidebar_changed)
            return
        }
        show(page, index)
        ViewDispatcher.dispatch(page[index], fromSidebar = true)
    }

    private fun emptyPage() {
        reset()
        message(R.string.sidebar_empty)
    }

    private fun reset() {
        selected.clear()
        counter.text = "—"
        slider.update(0, 0)
        SelectedViewHighlight.clearIfActivity(host)
    }
}
