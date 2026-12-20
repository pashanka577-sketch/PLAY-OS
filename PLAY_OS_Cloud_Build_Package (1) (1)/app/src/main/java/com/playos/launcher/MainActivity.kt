import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.Editable
import android.text.TextWatcher

class MainActivity : Activity() {
    private val bg = Color.rgb(5, 8, 18)
    private val panel = Color.rgb(15, 22, 41)
    private val cyan = Color.rgb(58, 218, 245)
    private val violet = Color.rgb(155, 92, 255)
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private val installed = mutableListOf<Pair<String, String>>()

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun shape(color: Int, radius: Int = 15, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
        refreshApps()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(bg)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("PLAY·OS", 27f, Color.WHITE, true).apply { letterSpacing = .07f })
        brand.addView(text("YOUR GAMING SPACE", 9f, cyan, true).apply {
            letterSpacing = .17f
            setPadding(0, dp(1), 0, 0)
        })
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("◉", 23f, cyan, true).apply { gravity = Gravity.CENTER })
        root.addView(top)

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(15), dp(15), dp(15))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(18, 42, 78), Color.rgb(23, 25, 62), Color.rgb(13, 17, 34))
            ).apply { cornerRadius = dp(18).toFloat(); setStroke(dp(1), Color.rgb(51, 112, 170)) }
        }
        welcome.addView(text("ТВОЁ ИГРОВОЕ ПРОСТРАНСТВО", 10f, cyan, true))
        welcome.addView(text("Готов к игре?", 22f, Color.WHITE, true).apply { setPadding(0, dp(6), 0, dp(3)) })
        welcome.addView(text("Все твои игры — в одном месте.", 11f, Color.rgb(181, 196, 224)))
        root.addView(welcome, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(17); bottomMargin = dp(12)
        })

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(actionButton("↻", "Обновить") { refreshApps() },
            LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(5) })
        buttons.addView(actionButton("＋", "Найти игру") { openStore() },
            LinearLayout.LayoutParams(0, dp(54), 1f).apply { leftMargin = dp(5) })
        root.addView(buttons)

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(19), 0, dp(9))
        }
        titleRow.addView(text("МОЯ БИБЛИОТЕКА", 14f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        titleRow.addView(text("ИГРЫ И ПРИЛОЖЕНИЯ", 8f, cyan, true))
        root.addView(titleRow)

        search = EditText(this).apply {
            hint = "⌕  Поиск по библиотеке"
            setHintTextColor(Color.rgb(120, 137, 170))
            setTextColor(Color.WHITE)
            textSize = 13f
            singleLine = true
            setPadding(dp(14), 0, dp(14), 0)
            background = shape(Color.rgb(11, 17, 32), 13, Color.rgb(43, 59, 94))
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(45)).apply { bottomMargin = dp(10) })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { isFillViewport = false }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render(s.toString()) }
            override fun afterTextChanged(s: Editable?) {}
        })

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(8), dp(5), dp(5))
            background = shape(Color.rgb(11, 17, 32), 15, Color.rgb(37, 53, 87))
        }
        listOf("⌂\nГлавная", "▦\nИгры", "◈\nПрофиль", "⚙\nНастройки").forEachIndexed { index, item ->
            bottom.addView(text(item, 9f, if (index == 0) cyan else Color.rgb(165, 178, 204), index == 0).apply {
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(3), dp(4), dp(3))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(8) })
        setContentView(root)
    }

    private fun actionButton(symbol: String, title: String, action: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = shape(Color.rgb(17, 30, 55), 13, Color.rgb(48, 105, 160))
            setOnClickListener { action() }
        }
        row.addView(text(symbol, 19f, cyan, true))
        row.addView(text(title, 11f, Color.WHITE, true).apply { setPadding(dp(8), 0, 0, 0) })
        return row
    }

    private fun refreshApps() {
        installed.clear()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(intent, 0).forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg != packageName) installed.add(info.loadLabel(packageManager).toString() to pkg)
        }
        installed.sortBy { it.first.lowercase() }
        render(search.text.toString())
    }

    private fun render(query: String) {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val results = installed.filter { it.first.contains(query, true) }
        if (results.isEmpty()) {
            list.addView(text("Пока ничего не найдено.\nНажми «Обновить», чтобы загрузить библиотеку.", 12f, Color.LTGRAY)
                .apply { setPadding(dp(8), dp(22), dp(8), dp(22)) })
        }
        results.forEach { (name, pkg) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = shape(panel, 13, Color.rgb(34, 49, 82))
                setOnClickListener {
                    packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                }
            }
            val icon = TextView(this).apply {
                text = "▶"
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(cyan)
                background = shape(Color.rgb(27, 44, 76), 10)
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(37), dp(37)))
            row.addView(text(name, 13f, Color.WHITE, true).apply {
                setPadding(dp(12), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(text("›", 22f, violet, true))
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
    }

    private fun openStore() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=games&c=apps")))
        } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=games&c=apps")))
        }
    }
}
