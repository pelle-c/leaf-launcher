package com.example.leaflauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.BaseAdapter
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(16, 19, 16)
    private val panel = Color.rgb(29, 34, 29)
    private val lime = Color.rgb(174, 231, 119)
    private val muted = Color.rgb(153, 164, 151)
    private val preferences by lazy { getSharedPreferences("launcher_apps", MODE_PRIVATE) }
    private var showingPicker = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        buildDashboard()
    }

    @Deprecated("Deprecated in Android, retained for compatibility with the head unit's Android version")
    override fun onBackPressed() {
        if (showingPicker) buildDashboard() else super.onBackPressed()
    }

    private fun buildDashboard() {
        showingPicker = false
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(28), dp(20), dp(28), dp(20))
        }
        val main = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brand = label("LEAF  /  DRIVE", 14f, lime, true)
        val date = label(SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(Date()).uppercase(), 13f, muted)
        header.addView(brand, LinearLayout.LayoutParams(0, dp(36), 1f))
        header.addView(date)
        main.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            setBackgroundColor(panel)
        }
        hero.addView(label("Ready for the road", 27f, Color.WHITE, true))
        hero.addView(label("Your car, navigation and media in one place.", 15f, muted))
        hero.addView(label(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date()), 44f, lime, true))
        main.addView(hero, LinearLayout.LayoutParams(-1, 0, 0.9f).apply { topMargin = dp(18) })

        main.addView(label("YOUR APPS", 12f, muted, true).apply { setPadding(0, dp(18), 0, dp(8)) })
        val grid = GridLayout(this).apply { columnCount = 4 }
        for (index in 1..8) {
            val slot = "app$index"
            val app = selectedApp(slot)
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setBackgroundColor(panel)
                isClickable = true
                isFocusable = true
                setOnClickListener { if (app == null) chooseApp(slot) else launch(app) }
            }
            if (app == null) {
                tile.addView(label("+", 25f, lime, true).apply { gravity = Gravity.CENTER })
            } else {
                tile.addView(ImageView(this).apply {
                    setImageDrawable(app.icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(32), dp(32)))
            }
            tile.addView(label(app?.name ?: "Choose app", 14f, if (app == null) muted else Color.WHITE, app != null).apply {
                gravity = Gravity.CENTER
                maxLines = 1
            })
            val lp = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(84)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(3), dp(4), dp(3))
            }
            grid.addView(tile, lp)
        }
        main.addView(grid)
        root.addView(main, LinearLayout.LayoutParams(0, -1, 1f))

        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, 0, 0)
        }
        listOf("◉" to "MAP", "♫" to "AUDIO", "▦" to "APPS").forEach { (symbol, caption) ->
            val shortcut = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(14), dp(8), dp(14))
                setBackgroundColor(panel)
                addView(label(symbol, 25f, lime, true).apply { gravity = Gravity.CENTER })
                addView(label(caption, 10f, muted, true).apply { gravity = Gravity.CENTER })
                setOnClickListener {
                    when (caption) {
                        "MAP" -> openShortcut("map")
                        "AUDIO" -> openShortcut("audio")
                        else -> buildAppPicker()
                    }
                }
            }
            rail.addView(shortcut, LinearLayout.LayoutParams(dp(88), 0, 1f).apply { setMargins(dp(4), dp(4), 0, dp(4)) })
        }
        root.addView(rail, LinearLayout.LayoutParams(dp(104), -1))
        setContentView(root)
    }

    private fun buildAppPicker() {
        showingPicker = true
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(28), dp(18), dp(28), dp(18))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val back = label("‹  BACK", 14f, lime, true).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { buildDashboard() }
        }
        header.addView(back, LinearLayout.LayoutParams(0, dp(38), 1f))
        header.addView(label("LEAF  /  DRIVE", 13f, muted, true))
        root.addView(header)
        root.addView(label("CHOOSE YOUR APPS", 24f, Color.WHITE, true).apply { setPadding(0, dp(12), 0, dp(4)) })
        root.addView(label("Tap a slot, then select an installed app.", 14f, muted).apply { setPadding(0, 0, 0, dp(12)) })

        val scroll = ScrollView(this)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val slots = listOf("map" to "MAP BUTTON", "audio" to "AUDIO BUTTON") +
            (1..8).map { "app$it" to "APP SLOT $it" }
        slots.forEach { (key, title) ->
            val current = selectedApp(key)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(8), dp(16), dp(8))
                setBackgroundColor(panel)
                isClickable = true
                isFocusable = true
                setOnClickListener { chooseApp(key) }
            }
            if (current != null) {
                row.addView(ImageView(this).apply {
                    setImageDrawable(current.icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(12) })
            }
            val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            textColumn.addView(label(title, 11f, muted, true))
            textColumn.addView(label(current?.name ?: "Tap to choose an app", 16f, Color.WHITE, current != null).apply {
                maxLines = 1
            })
            row.addView(textColumn, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(label("›", 25f, lime, true))
            rows.addView(row, LinearLayout.LayoutParams(-1, dp(53)).apply { setMargins(0, dp(3), 0, dp(3)) })
        }
        scroll.addView(rows)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private data class LaunchApp(
        val name: String,
        val icon: Drawable,
        val component: ComponentName,
        val intent: Intent
    )

    @Suppress("DEPRECATION")
    private fun installedApps(): List<LaunchApp> {
        val pm = packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { ComponentName(it.activityInfo.packageName, it.activityInfo.name).flattenToString() }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
            .map { info ->
                val name = info.loadLabel(pm).toString()
                val icon = info.loadIcon(pm)
                val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                val launchIntent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(component)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                LaunchApp(name, icon, component, launchIntent)
            }
    }

    private fun selectedApp(slot: String): LaunchApp? {
        val stored = preferences.getString(slot, null) ?: return null
        val component = ComponentName.unflattenFromString(stored) ?: return null
        return installedApps().firstOrNull { it.component == component }
    }

    private fun chooseApp(slot: String) {
        val apps = installedApps()
        val adapter = object : BaseAdapter() {
            override fun getCount() = apps.size + 1
            override fun getItem(position: Int): Any = if (position == 0) "No app selected" else apps[position - 1]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(10), dp(16), dp(10))
                }
                if (position == 0) {
                    row.addView(label("×", 23f, muted, true), LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(12) })
                    row.addView(label("No app selected", 16f, Color.WHITE))
                } else {
                    val app = apps[position - 1]
                    row.addView(ImageView(this@MainActivity).apply {
                        setImageDrawable(app.icon)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }, LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(12) })
                    row.addView(label(app.name, 16f, Color.WHITE))
                }
                return row
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Choose app")
            .setAdapter(adapter) { _, which ->
                if (which == 0) preferences.edit().remove(slot).apply()
                else preferences.edit().putString(slot, apps[which - 1].component.flattenToString()).apply()
                if (showingPicker) buildAppPicker() else buildDashboard()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openShortcut(slot: String) {
        val app = selectedApp(slot)
        if (app == null) {
            showingPicker = true
            chooseApp(slot)
        } else launch(app)
    }

    private fun launch(app: LaunchApp) {
        runCatching { startActivity(app.intent) }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
