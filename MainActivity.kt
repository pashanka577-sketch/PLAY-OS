import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.*
import android.content.pm.ResolveInfo

class MainActivity : Activity() {
    private val deep = Color.rgb(4, 7, 19)
    private val white = Color.rgb(245, 248, 255)
    private val muted = Color.rgb(164, 181, 216)
    private val cyan = Color.rgb(86, 207, 255)
    private val violet = Color.rgb(171, 111, 255)
    private val prefs by lazy { getSharedPreferences("play_os", MODE_PRIVATE) }

    private lateinit var backgroundView: LiquidBackdrop
    private lateinit var search: EditText
    private lateinit var appGrid: LinearLayout
    private lateinit var continueRow: LinearLayout
    private lateinit var scroll: ScrollView
    private var favoritesOnly = false
    private var themeIndex = 0
    private var panelOpacity = 82
    private var installed = mutableListOf<ResolveInfo>()
    private val favorites = mutableSetOf<String>()
    private val launched = mutableListOf<String>()

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun alpha(color: Int, amount: Int) = Color.argb(amount.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun glass(radius: Int = 22, accent: Int = cyan, opacity: Int = panelOpacity): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.argb((opacity * 2.35f).toInt().coerceAtMost(238), 39, 66, 119),
                Color.argb((opacity * 2.05f).toInt().coerceAtMost(228), 16, 25, 54),
                Color.argb((opacity * 2.20f).toInt().coerceAtMost(232), 34, 24, 67)
            )
        ).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.argb(155, Color.red(accent), Color.green(accent), Color.blue(accent)))
        }

    private fun softGlass(radius: Int = 16): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.argb((panelOpacity * 1.65f).toInt().coerceAtMost(235), 12, 20, 43))
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.argb(125, 99, 145, 216))
        }

    private fun label(value: String, size: Float, color: Int = white, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = true
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(4, 7, 19)
        window.navigationBarColor = Color.rgb(5, 8, 20)
        window.decorView.systemUiVisibility = 0
        themeIndex = prefs.getInt("theme", 0)
        panelOpacity = prefs.getInt("opacity", 82)
        favorites.addAll(prefs.getStringSet("favorites", emptySet()) ?: emptySet())
        launched.addAll(prefs.getString("launched", "")!!.split("|").filter { it.isNotBlank() })
        buildScreen()
        refreshApps()
    }

    private fun buildScreen() {
        val frame = FrameLayout(this)
        backgroundView = LiquidBackdrop(this).apply { theme = themeIndex }
        frame.addView(backgroundView, FrameLayout.LayoutParams(-1, -1))

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(7), dp(16), dp(8))
        }
        scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(7))
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        content.addView(buildHeader())
        content.addView(buildShortcuts(), LinearLayout.LayoutParams(-1, dp(86)).apply { topMargin = dp(15) })
        content.addView(buildSearch(), LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(15) })
        content.addView(buildContinueSection(), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(17) })
        content.addView(buildLibrarySection(), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(15) })
        content.addView(buildQuickSection(), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(15); bottomMargin = dp(5) })
        scroll.addView(content)
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        shell.addView(buildBottomBar(), LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(5) })
        frame.addView(shell)
        setContentView(frame)
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3), dp(8), dp(3), dp(3))
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("PLAY·OS", 29f, white, true).apply { letterSpacing = .045f })
        brand.addView(label("ТВОЙ ИГРОВОЙ МИР", 9f, cyan, true).apply {
            letterSpacing = .15f
            setPadding(dp(2), 0, 0, 0)
        })
        row.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        val profile = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(8), dp(11), dp(8))
            background = glass(19, violet, 68)
            setOnClickListener { showProfile() }
        }
        val avatar = label("◉", 23f, cyan, true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(24, 78, 125), Color.rgb(62, 35, 105))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), alpha(cyan, 180))
            }
        }
        profile.addView(avatar, LinearLayout.LayoutParams(dp(42), dp(42)))
        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), 0, 0, 0) }
        details.addView(label("PLAYER  ✦", 10f, white, true))
        details.addView(label("Уровень 1", 10f, muted).apply { setPadding(0, dp(3), 0, 0) })
        details.addView(label("PLAY·OS", 8f, cyan, true).apply { setPadding(0, dp(2), 0, 0) })
        profile.addView(details)
        row.addView(profile)
        return row
    }

    private fun buildShortcuts(): View {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = glass(24, cyan, 62)
            setPadding(dp(5), dp(6), dp(5), dp(6))
        }
        val items = listOf(
            Triple("⌘", "БИБЛИОТЕКА") { scrollToLibrary() },
            Triple("☆", "ИЗБРАННОЕ") { favoritesOnly = !favoritesOnly; renderApps(search.text.toString()); scrollToLibrary() },
            Triple("♙", "ПРОФИЛЬ") { showProfile() },
            Triple("⚙", "НАСТРОЙКИ") { showSettings() }
        )
        items.forEachIndexed { index, item ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(5), dp(2), dp(3))
                if (index == 0) background = glass(16, cyan, 92)
                setOnClickListener { item.third.invoke() }
            }
            cell.addView(label(item.first, 25f, if (index == 0) cyan else Color.rgb(190, 207, 241), true).apply { gravity = Gravity.CENTER })
            cell.addView(label(item.second, 8f, if (index == 0) white else muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            })
            panel.addView(cell, LinearLayout.LayoutParams(0, -1, 1f).apply {
                if (index > 0) leftMargin = dp(2)
                if (index < 3) rightMargin = dp(2)
            })
        }
        return panel
    }

    private fun buildSearch(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glass(20, cyan, 68)
            setPadding(dp(13), 0, dp(10), 0)
        }
        wrap.addView(label("⌕", 26f, cyan).apply { gravity = Gravity.CENTER })
        search = EditText(this).apply {
            hint = "Поиск игр и приложений"
            setHintTextColor(Color.rgb(137, 156, 193))
            setTextColor(white)
            textSize = 13f
            singleLine = true
            background = null
            setPadding(dp(8), 0, dp(4), 0)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
        }
        wrap.addView(search, LinearLayout.LayoutParams(0, -1, 1f))
        row.addView(wrap, LinearLayout.LayoutParams(0, dp(52), 1f))
        val filter = TextView(this).apply {
            text = "☷"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            background = glass(18, violet, 80)
            setOnClickListener { showFilter() }
        }
        row.addView(filter, LinearLayout.LayoutParams(dp(55), dp(52)).apply { leftMargin = dp(8) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
        return row
    }

    private fun heading(title: String, action: String = "Все  ›", onClick: (() -> Unit)? = null): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(3), dp(2), dp(3), dp(9)) }
        row.addView(label(title, 15f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label(action, 11f, cyan, true).apply {
            gravity = Gravity.CENTER
            if (onClick != null) setOnClickListener { onClick.invoke() }
        })
        return row
    }

    private fun buildContinueSection(): View {
        val section = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        section.addView(heading("Продолжить", "Все  ›") { favoritesOnly = false; renderApps(""); scrollToLibrary() })
        val horizontal = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER }
        continueRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }
        horizontal.addView(continueRow)
        section.addView(horizontal)
        return section
    }

    private fun buildLibrarySection(): View {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glass(24, violet, 48)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        section.addView(heading("Установленные игры", "Обновить  ↻") { refreshApps() })
        appGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        section.addView(appGrid)
        return section
    }

    private fun buildQuickSection(): View {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glass(23, cyan, 56)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        section.addView(label("Быстрый доступ", 15f, white, true).apply { setPadding(dp(2), 0, 0, dp(10)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val buttons = listOf(
            Triple("✧", "ФОН") { showBackgrounds() },
            Triple("↻", "ОБНОВИТЬ") { refreshApps() },
            Triple("＋", "ДОБАВИТЬ") { openStore() }
        )
        buttons.forEachIndexed { index, item ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = softGlass(17)
                setPadding(dp(3), dp(10), dp(3), dp(10))
                setOnClickListener { item.third.invoke() }
            }
            tile.addView(label(item.first, 24f, if (index == 0) violet else cyan, true).apply { gravity = Gravity.CENTER })
            tile.addView(label(item.second, 8f, white, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0) })
            row.addView(tile, LinearLayout.LayoutParams(0, dp(78), 1f).apply {
                if (index > 0) leftMargin = dp(5)
                if (index < 2) rightMargin = dp(5)
            })
        }
        section.addView(row)
        return section
    }

    private fun buildBottomBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = glass(23, cyan, 78)
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        val items = listOf("⌂" to "Главная", "▦" to "Библиотека", "♧" to "Сообщество", "◇" to "PRO")
        items.forEachIndexed { index, pair ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener {
                    when (index) {
                        0 -> { favoritesOnly = false; scroll.smoothScrollTo(0, 0); renderApps(search.text.toString()) }
                        1 -> { favoritesOnly = false; renderApps(search.text.toString()); scrollToLibrary() }
                        2 -> showInfo("Сообщество", "Раздел сообщества появится в следующем обновлении PLAY·OS.")
                        3 -> showInfo("PLAY·OS PRO", "Экран подписки пока демонстрационный. Покупки и списания не выполняются.")
                    }
                }
            }
            cell.addView(label(pair.first, 22f, if (index == 0) cyan else muted, index == 0).apply { gravity = Gravity.CENTER })
            cell.addView(label(pair.second, 9f, if (index == 0) white else muted, index == 0).apply { gravity = Gravity.CENTER; setPadding(0, dp(1), 0, 0) })
            bar.addView(cell, LinearLayout.LayoutParams(0, -1, 1f))
        }
        return bar
    }

    private fun scrollToLibrary() {
        if (!::appGrid.isInitialized || !::scroll.isInitialized) return
        val target = IntArray(2)
        val viewport = IntArray(2)
        appGrid.getLocationOnScreen(target)
        scroll.getLocationOnScreen(viewport)
        scroll.smoothScrollTo(0, target[1] - viewport[1] - dp(8))
    }

    private fun refreshApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = packageManager.queryIntentActivities(intent, 0)
        installed = found.filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
            .toMutableList()
        renderApps(search.text.toString())
    }

    private fun filteredApps(query: String): List<ResolveInfo> {
        var apps = installed.filter { it.loadLabel(packageManager).toString().contains(query, true) }
        if (favoritesOnly) apps = apps.filter { favorites.contains(it.activityInfo.packageName) }
        return apps
    }

    private fun renderApps(query: String) {
        if (!::appGrid.isInitialized) return
        val apps = filteredApps(query)
        appGrid.removeAllViews()
        if (apps.isEmpty()) {
            val message = if (favoritesOnly) "В избранном пока пусто. Нажми ☆ на карточке игры." else "Игры не найдены. Нажми «Обновить» или добавь игру через Google Play."
            appGrid.addView(label(message, 11f, muted).apply { setPadding(dp(6), dp(18), dp(6), dp(18)) })
        } else {
            apps.chunked(3).forEach { group ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
                group.forEach { info -> row.addView(appCell(info), LinearLayout.LayoutParams(0, dp(118), 1f).apply { leftMargin = dp(3); rightMargin = dp(3); bottomMargin = dp(8) }) }
                repeat(3 - group.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(118), 1f).apply { leftMargin = dp(3); rightMargin = dp(3) }) }
                appGrid.addView(row)
            }
        }
        renderContinue()
    }

    private fun appCell(info: ResolveInfo): View {
        val pkg = info.activityInfo.packageName
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = softGlass(17)
            setPadding(dp(4), dp(7), dp(4), dp(6))
            setOnClickListener { launchApp(pkg) }
        }
        val top = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)) }
        val icon = ImageView(this).apply {
            try { setImageDrawable(info.loadIcon(packageManager)) } catch (_: Exception) { setImageResource(android.R.drawable.sym_def_app_icon) }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        top.addView(icon, FrameLayout.LayoutParams(-1, -1))
        val star = TextView(this).apply {
            text = if (favorites.contains(pkg)) "★" else "☆"
            textSize = 13f
            setTextColor(if (favorites.contains(pkg)) Color.rgb(255, 213, 104) else white)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.argb(205, 12, 20, 42)) }
            setOnClickListener { toggleFavorite(pkg); text = if (favorites.contains(pkg)) "★" else "☆"; setTextColor(if (favorites.contains(pkg)) Color.rgb(255, 213, 104) else white) }
        }
        top.addView(star, FrameLayout.LayoutParams(dp(23), dp(23), Gravity.TOP or Gravity.END))
        cell.addView(top)
        cell.addView(label(info.loadLabel(packageManager).toString(), 10f, white, true).apply {
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(6), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        cell.addView(label("ОТКРЫТЬ", 7f, cyan, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
        return cell
    }

    private fun renderContinue() {
        if (!::continueRow.isInitialized) return
        continueRow.removeAllViews()
        val byPackage = installed.associateBy { it.activityInfo.packageName }
        val recent = launched.mapNotNull { byPackage[it] }.distinctBy { it.activityInfo.packageName }
        val picks = (recent + installed.filterNot { item -> recent.any { it.activityInfo.packageName == item.activityInfo.packageName } }).take(8)
        if (picks.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glass(19, violet, 66)
                setPadding(dp(16), dp(14), dp(16), dp(14))
                addView(label("Твоя игровая библиотека ждёт", 13f, white, true))
                addView(label("Установленные игры появятся здесь автоматически.", 10f, muted).apply { setPadding(0, dp(5), 0, 0) })
            }
            continueRow.addView(empty, LinearLayout.LayoutParams(dp(260), dp(86)))
        } else {
            picks.forEach { info ->
                val pkg = info.activityInfo.packageName
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = glass(19, if (continueRow.childCount % 2 == 0) cyan else violet, 78)
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    setOnClickListener { launchApp(pkg) }
                }
                val appIcon = ImageView(this).apply {
                    try { setImageDrawable(info.loadIcon(packageManager)) } catch (_: Exception) { setImageResource(android.R.drawable.sym_def_app_icon) }
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                card.addView(appIcon, LinearLayout.LayoutParams(dp(58), dp(58)))
                card.addView(label(info.loadLabel(packageManager).toString(), 11f, white, true).apply {
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, dp(7), 0, dp(2))
                })
                card.addView(label("НАЖМИ, ЧТОБЫ ИГРАТЬ", 7f, cyan, true).apply { setPadding(0, dp(5), 0, 0) })
                continueRow.addView(card, LinearLayout.LayoutParams(dp(132), dp(150)).apply { rightMargin = dp(9) })
            }
        }
    }

    private fun launchApp(pkg: String) {
        try {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launched.remove(pkg)
                launched.add(0, pkg)
                while (launched.size > 12) launched.removeAt(launched.lastIndex)
                prefs.edit().putString("launched", launched.joinToString("|")).apply()
                startActivity(launch)
            } else showInfo("Не удалось открыть", "У этого приложения нет доступного экрана запуска.")
        } catch (_: Exception) {
            showInfo("Не удалось открыть", "Android не разрешил запустить это приложение.")
        }
    }

    private fun toggleFavorite(pkg: String) {
        if (!favorites.add(pkg)) favorites.remove(pkg)
        prefs.edit().putStringSet("favorites", favorites.toSet()).apply()
        if (favoritesOnly) renderApps(search.text.toString())
    }

    private fun showFilter() {
        val options = arrayOf("Все установленные игры", "Только избранное", "Сбросить поиск")
        AlertDialog.Builder(this).setTitle("Фильтр библиотеки").setItems(options) { _, which ->
            when (which) {
                0 -> favoritesOnly = false
                1 -> favoritesOnly = true
                2 -> { favoritesOnly = false; search.setText("") }
            }
            renderApps(search.text.toString())
        }.setNegativeButton("Закрыть", null).show()
    }

    private fun showSettings() {
        val options = arrayOf("Сменить фон и цвет свечения", "Настроить прозрачность стекла", "Обновить список приложений")
        AlertDialog.Builder(this).setTitle("Настройки PLAY·OS").setItems(options) { _, which ->
            when (which) {
                0 -> showBackgrounds()
                1 -> showOpacity()
                2 -> refreshApps()
            }
        }.setNegativeButton("Готово", null).show()
    }

    private fun showBackgrounds() {
        val options = arrayOf("1. Ледяной синий", "2. Космический фиолетовый", "3. Изумрудное сияние")
        AlertDialog.Builder(this).setTitle("Жидкое стекло · фон").setSingleChoiceItems(options, themeIndex) { dialog, which ->
            themeIndex = which
            prefs.edit().putInt("theme", themeIndex).apply()
            backgroundView.theme = themeIndex
            backgroundView.invalidate()
            dialog.dismiss()
        }.setNegativeButton("Отмена", null).show()
    }

    private fun showOpacity() {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(8), dp(22), 0) }
        content.addView(label("Прозрачность панелей", 13f, white, true))
        val amount = label("$panelOpacity%", 12f, cyan, true).apply { setPadding(0, dp(7), 0, 0) }
        val seek = SeekBar(this).apply { max = 100; progress = panelOpacity }
        content.addView(seek)
        content.addView(amount)
        val dialog = AlertDialog.Builder(this).setTitle("Настроить стекло").setView(content)
            .setPositiveButton("Применить", null).setNegativeButton("Отмена", null).create()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) { panelOpacity = value.coerceIn(45, 100); amount.text = "$panelOpacity%" }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                prefs.edit().putInt("opacity", panelOpacity).apply()
                buildScreen()
                refreshApps()
            }
        }
        dialog.show()
    }

    private fun showProfile() {
        showInfo("PLAYER · PLAY·OS", "Твой игровой профиль. Уровни, опыт и статистика будут подключены в следующих обновлениях.\n\nИзбранные игры: ${favorites.size}")
    }

    private fun showInfo(title: String, message: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("Понятно", null).show()
    }

    private fun openStore() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=games&c=apps")))
        } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=games&c=apps")))
        }
    }

    private inner class LiquidBackdrop(context: android.content.Context) : View(context) {
        var theme: Int = 0
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(2).toFloat() }
        private var phase = 0f
        private var shimmer: ValueAnimator? = null

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            shimmer = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 7200L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = LinearInterpolator()
                addUpdateListener { phase = it.animatedValue as Float; invalidate() }
                start()
            }
        }

        override fun onDetachedFromWindow() {
            shimmer?.cancel()
            shimmer = null
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(deep)
            val colors = when (theme) {
                1 -> intArrayOf(Color.rgb(65, 65, 255), Color.rgb(173, 61, 255), Color.rgb(16, 37, 102))
                2 -> intArrayOf(Color.rgb(32, 204, 171), Color.rgb(52, 101, 255), Color.rgb(11, 72, 91))
                else -> intArrayOf(Color.rgb(27, 126, 255), Color.rgb(127, 55, 255), Color.rgb(18, 65, 145))
            }
            val w = width.toFloat(); val h = height.toFloat()
            val drift = (kotlin.math.sin(phase * Math.PI * 2.0) * w * .035).toFloat()
            drawGlow(canvas, w * .08f + drift, h * .18f, w * .64f, colors[0], 76)
            drawGlow(canvas, w * .94f - drift, h * (.40f + phase * .035f), w * .58f, colors[1], 66)
            drawGlow(canvas, w * .42f, h * (.82f - phase * .025f), w * .50f, colors[2], 62)
            val path = Path().apply {
                moveTo(-w * .1f, h * .31f)
                cubicTo(w * .28f, h * (.21f + phase * .025f), w * .56f, h * (.48f - phase * .02f), w * 1.1f, h * .24f)
            }
            wavePaint.color = Color.argb(52, 89, 174, 255)
            wavePaint.setShadowLayer(dp(12).toFloat(), 0f, 0f, Color.argb(100, 74, 139, 255))
            canvas.drawPath(path, wavePaint)
            val second = Path().apply {
                moveTo(-w * .1f, h * .72f)
                cubicTo(w * .35f, h * .60f, w * .62f, h * .94f, w * 1.1f, h * .67f)
            }
            wavePaint.color = Color.argb(44, 171, 103, 255)
            canvas.drawPath(second, wavePaint)
            wavePaint.clearShadowLayer()
        }
        private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, strength: Int) {
            glowPaint.shader = RadialGradient(x, y, radius, intArrayOf(Color.argb(strength, Color.red(color), Color.green(color), Color.blue(color)), Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, radius, glowPaint)
            glowPaint.shader = null
        }
    }
}
