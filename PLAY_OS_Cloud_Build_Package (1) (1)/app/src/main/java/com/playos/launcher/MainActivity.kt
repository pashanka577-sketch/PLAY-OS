package com.playos.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private val games = mutableListOf<Pair<String, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 9, 20)
        window.navigationBarColor = Color.rgb(7, 9, 20)
        buildUi()
        loadApps()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(Color.rgb(7, 9, 20))
        }
        val title = TextView(this).apply {
            text = "PLAY·OS"
            textSize = 30f
            setTextColor(Color.WHITE)
            letterSpacing = .12f
        }
        root.addView(title)
        val subtitle = TextView(this).apply {
            text = "YOUR GAMING SPACE"
            textSize = 11f
            letterSpacing = .22f
            setTextColor(Color.rgb(105, 190, 255))
        }
        root.addView(subtitle)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val refresh = makeButton("ОБНОВИТЬ") { loadApps() }
        val playSearch = makeButton("НАЙТИ ИГРУ") {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=games&c=apps"))
            try { startActivity(i) } catch (_: Exception) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=games&c=apps")))
            }
        }
        actions.addView(refresh, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(playSearch, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions)
        val heading = TextView(this).apply {
            text = "МОЯ БИБЛИОТЕКА"
            textSize = 13f
            setTextColor(Color.rgb(120, 190, 255))
            setPadding(0, 26, 0, 12)
        }
        root.addView(heading)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(30, 48, 85))
            setOnClickListener { action() }
        }

    private fun loadApps() {
        list.removeAllViews()
        games.clear()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        for (info in apps) {
            val label = info.loadLabel(packageManager).toString()
            val pkg = info.activityInfo.packageName
            if (pkg == packageName) continue
            games.add(label to pkg)
            val row = TextView(this).apply {
                text = "▶   $label"
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(16, 18, 16, 18)
                setBackgroundColor(Color.rgb(17, 23, 42))
                setOnClickListener {
                    packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                }
            }
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = 8
            list.addView(row, lp)
        }
        if (games.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Приложения не найдены"
                setTextColor(Color.LTGRAY)
                gravity = Gravity.CENTER
                setPadding(8, 30, 8, 30)
            })
        }
    }
}
