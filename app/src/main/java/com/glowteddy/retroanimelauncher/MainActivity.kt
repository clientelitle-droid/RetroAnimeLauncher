package com.glowteddy.retroanimelauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var skin: Skin
    private var showingDrawer = false
    private var allApps: List<ResolveInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        skin = Skin.current(this)
        allApps = loadApps()
        showHome()
    }

    private fun loadApps(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0).sortedBy {
            it.loadLabel(packageManager).toString().lowercase()
        }
    }

    private fun base(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(14))
            setBackgroundColor(skin.background)
        }
        val header = TextView(this).apply {
            text = title
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(skin.text)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(14))
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun showHome() {
        showingDrawer = false
        base("Retro Anime")
        val subtitle = TextView(this).apply {
            text = skin.title + "  ✦  Mantén pulsado un acceso para organizar"
            textSize = 13f
            setTextColor(skin.text)
        }
        root.addView(subtitle)
        val clock = TextView(this).apply {
            text = "✦  Tu espacio, tu estilo  ✦"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(skin.text)
            setPadding(0, dp(28), 0, dp(28))
        }
        root.addView(clock, LinearLayout.LayoutParams(-1, -2))
        val favorites = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val saved = getSharedPreferences("launcher_settings", MODE_PRIVATE).getString("favorites", "")!!
            .split("|").filter { it.isNotBlank() }
        if (saved.isEmpty()) {
            favorites.addView(note("Tus favoritos aparecerán aquí. Abre el cajón y mantén pulsada una app para añadirla."))
        } else {
            saved.forEach { pkg ->
                val info = allApps.firstOrNull { it.activityInfo.packageName == pkg }
                if (info != null) favorites.addView(appRow(info, true))
            }
        }
        root.addView(favorites, LinearLayout.LayoutParams(-1, 0, 1f))
        val buttons = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        buttons.addView(actionButton("Aplicaciones") { showDrawer() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        buttons.addView(actionButton("Personalizar") { showSettings() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        root.addView(buttons)
    }

    private fun showDrawer(filter: String = "") {
        showingDrawer = true
        base("Aplicaciones")
        val search = EditText(this).apply {
            hint = "Buscar aplicaciones"
            setSingleLine(true)
            textSize = 16f
            setTextColor(skin.text)
            setHintTextColor(skin.text)
            setBackgroundColor(skin.surface)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setText(filter)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = actionButton("Volver al inicio") { showHome() }
        root.addView(back, LinearLayout.LayoutParams(-1, dp(48)))
        fun populate(query: String) {
            list.removeAllViews()
            allApps.filter { it.loadLabel(packageManager).toString().contains(query, true) }
                .forEach { list.addView(appRow(it, false)) }
        }
        search.addTextChangedListener(SimpleWatcher { populate(it) })
        populate(filter)
    }

    private fun appRow(info: ResolveInfo, favorite: Boolean): View {
        val pkg = info.activityInfo.packageName
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(skin.surface)
        }
        val icon = ImageView(this).apply {
            setImageDrawable(info.loadIcon(packageManager))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
        val label = TextView(this).apply {
            text = info.loadLabel(packageManager)
            textSize = 16f
            setTextColor(skin.text)
            setPadding(dp(12), 0, 0, 0)
        }
        row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        row.setOnClickListener {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) startActivity(launch)
        }
        row.setOnLongClickListener {
            val prefs = getSharedPreferences("launcher_settings", MODE_PRIVATE)
            val current = prefs.getString("favorites", "")!!.split("|").filter { it.isNotBlank() }.toMutableSet()
            if (current.contains(pkg)) current.remove(pkg) else current.add(pkg)
            prefs.edit().putString("favorites", current.joinToString("|")).apply()
            Toast.makeText(this, if (current.contains(pkg)) "Añadida a favoritos" else "Quitada de favoritos", Toast.LENGTH_SHORT).show()
            if (showingDrawer) showDrawer() else showHome()
            true
        }
        val lp = LinearLayout.LayoutParams(-1, dp(58))
        lp.bottomMargin = dp(5)
        row.layoutParams = lp
        return row
    }

    private fun showSettings() {
        base("Personalizar")
        root.addView(note("Elige una identidad visual. El cambio se aplica al instante y queda guardado."))
        Skin.values().forEach { option ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(option.surface)
            }
            val name = TextView(this).apply {
                text = (if (option == skin) "✓  " else "") + option.title
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(option.text)
            }
            card.addView(name)
            card.addView(TextView(this).apply {
                text = option.subtitle
                textSize = 13f
                setTextColor(option.text)
            })
            card.setOnClickListener {
                Skin.save(this, option)
                skin = option
                showSettings()
            }
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(8)
            root.addView(card, lp)
        }
        root.addView(actionButton("Volver al inicio") { showHome() })
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 14f
        setTextColor(skin.text)
        setBackgroundColor(skin.surface)
        setOnClickListener { action() }
    }

    private fun note(message: String) = TextView(this).apply {
        text = message
        textSize = 14f
        setTextColor(skin.text)
        setPadding(dp(8), dp(12), dp(8), dp(12))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            skin = Skin.current(this)
            allApps = loadApps()
        }
    }
}

private class SimpleWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString() ?: "") }
    override fun afterTextChanged(s: android.text.Editable?) {}
}
