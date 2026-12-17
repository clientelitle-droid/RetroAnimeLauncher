package com.glowteddy.retroanimelauncher

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var skin: Skin
    private var showingDrawer = false
    private var useSystemWallpaper = false
    private var iconSize = 46
    private var gridColumns = 4
    private var showLabels = true
    private var iconFrame = "Original"
    private var sortMode = "A-Z"
    private var allApps: List<ResolveInfo> = emptyList()
    private val prefs by lazy { getSharedPreferences("launcher_settings", MODE_PRIVATE) }
    private val widgetHost by lazy { AppWidgetHost(this, APPWIDGET_HOST_ID) }
    private val widgetManager by lazy { AppWidgetManager.getInstance(this) }
    private val widgetIds = mutableListOf<Int>()

    companion object {
        private const val APPWIDGET_HOST_ID = 0x4754
        private const val REQUEST_PICK_WIDGET = 410
        private const val REQUEST_CONFIGURE_WIDGET = 411
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        skin = Skin.current(this)
        useSystemWallpaper = prefs.getBoolean("system_wallpaper", false)
        iconSize = prefs.getInt("icon_size", 46).coerceIn(32, 72)
        gridColumns = prefs.getInt("grid_columns", 4).coerceIn(3, 6)
        showLabels = prefs.getBoolean("show_labels", true)
        iconFrame = prefs.getString("icon_frame", "Original") ?: "Original"
        sortMode = prefs.getString("sort_mode", "A-Z") ?: "A-Z"
        widgetIds.addAll(prefs.getString("widget_ids", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() })
        refreshApps()
        showHome()
    }

    private fun refreshApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = packageManager.queryIntentActivities(intent, 0).sortedBy {
            it.loadLabel(packageManager).toString().lowercase(Locale.getDefault())
        }
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            skin = Skin.current(this)
            refreshApps()
            if (!showingDrawer) showHome()
        }
        try { widgetHost.startListening() } catch (_: Exception) {}
    }

    override fun onPause() {
        try { widgetHost.stopListening() } catch (_: Exception) {}
        super.onPause()
    }

    private fun base(title: String, subtitle: String? = null) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            setBackgroundColor(if (useSystemWallpaper) Color.TRANSPARENT else skin.background)
        }
        val header = TextView(this).apply {
            text = title
            textSize = 25f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(skin.text)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, dp(5))
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        if (subtitle != null) root.addView(note(subtitle, 12))
        setContentView(root)
    }

    private fun showHome() {
        showingDrawer = false
        base("Retro Anime", skin.title + "  ✦  Tu espacio, tu estilo")
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val hero = TextView(this).apply {
            text = "✦  いつもの場所を、好きな世界に  ✦"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(skin.text)
            setPadding(dp(6), dp(18), dp(6), dp(18))
        }
        content.addView(hero)

        val favoritePkgs = favoritePackages()
        content.addView(sectionTitle("FAVORITOS"))
        if (favoritePkgs.isEmpty()) {
            content.addView(note("Mantén pulsada una aplicación en el cajón para añadirla aquí."))
        } else {
            val favoriteApps = favoritePkgs.mapNotNull { pkg -> allApps.firstOrNull { it.activityInfo.packageName == pkg } }
            addAppGrid(content, favoriteApps, true)
            val reorder = LinearLayout(this).apply { gravity = Gravity.CENTER }
            reorder.addView(actionButton("↑  Mover primero") { moveFavorite(-1) }, LinearLayout.LayoutParams(0, dp(42), 1f))
            reorder.addView(actionButton("↓  Mover último") { moveFavorite(1) }, LinearLayout.LayoutParams(0, dp(42), 1f))
            content.addView(reorder)
        }

        content.addView(sectionTitle("WIDGETS"))
        val widgets = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (widgetIds.isEmpty()) widgets.addView(note("Añade widgets del reloj, clima, calendario y otras apps compatibles."))
        widgetIds.toList().forEach { id ->
            val info = widgetManager.getAppWidgetInfo(id)
            if (info != null) {
                val hostView = widgetHost.createView(this, id, info)
                hostView.setAppWidget(id, info)
                widgets.addView(hostView, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
                hostView.setOnLongClickListener {
                    AlertDialog.Builder(this).setTitle("Quitar widget")
                        .setMessage("¿Quieres quitar este widget de la pantalla de inicio?")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Quitar") { _, _ -> removeWidget(id); showHome() }.show()
                    true
                }
            }
        }
        content.addView(widgets)

        val buttons = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        buttons.addView(actionButton("Apps") { showDrawer() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        buttons.addView(actionButton("Widgets +") { pickWidget() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        buttons.addView(actionButton("Ajustes") { showSettings() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(buttons)
    }

    private fun showDrawer(filter: String = "") {
        showingDrawer = true
        base("Aplicaciones", "${allApps.size} aplicaciones instaladas")
        val search = EditText(this).apply {
            hint = "Buscar aplicaciones"
            setSingleLine(true)
            textSize = 16f
            setTextColor(skin.text)
            setHintTextColor(skin.text)
            setBackgroundColor(skin.surface)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setText(filter)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        controls.addView(note("Orden:"), LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(actionButton(sortMode) {
            sortMode = if (sortMode == "A-Z") "Z-A" else "A-Z"
            prefs.edit().putString("sort_mode", sortMode).apply()
            showDrawer(search.text.toString())
        })
        root.addView(controls)
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(actionButton("Volver al inicio") { showHome() }, LinearLayout.LayoutParams(-1, dp(46)))

        fun populate(query: String) {
            list.removeAllViews()
            val filtered = allApps.filter { it.loadLabel(packageManager).toString().contains(query, true) }
            val ordered = if (sortMode == "Z-A") filtered.reversed() else filtered
            ordered.forEach { list.addView(appRow(it, false)) }
            if (ordered.isEmpty()) list.addView(note("No se encontraron aplicaciones."))
        }
        search.addTextChangedListener(SimpleWatcher { populate(it) })
        populate(filter)
    }

    private fun addAppGrid(parent: LinearLayout, apps: List<ResolveInfo>, favorite: Boolean) {
        var row: LinearLayout? = null
        apps.forEachIndexed { index, app ->
            if (index % gridColumns == 0) {
                row = LinearLayout(this).apply { gravity = Gravity.TOP; orientation = LinearLayout.HORIZONTAL }
                parent.addView(row, LinearLayout.LayoutParams(-1, -2))
            }
            row?.addView(appTile(app, favorite), LinearLayout.LayoutParams(0, dp(iconSize + if (showLabels) 48 else 18), 1f))
        }
    }

    private fun appTile(info: ResolveInfo, favorite: Boolean): View {
        val pkg = info.activityInfo.packageName
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(3), dp(5), dp(3), dp(5))
            setBackgroundColor(skin.surface)
        }
        val icon = ImageView(this).apply {
            setImageDrawable(info.loadIcon(packageManager))
            scaleType = ImageView.ScaleType.FIT_CENTER
            if (iconFrame != "Original") {
                val shape = android.graphics.drawable.GradientDrawable()
                shape.setColor(skin.surface)
                shape.setStroke(dp(1), skin.accent)
                shape.shape = if (iconFrame == "Circular") android.graphics.drawable.GradientDrawable.OVAL else android.graphics.drawable.GradientDrawable.RECTANGLE
                if (iconFrame == "Rounded") shape.cornerRadius = dp(13).toFloat()
                background = shape
                setPadding(dp(5), dp(5), dp(5), dp(5))
            }
        }
        tile.addView(icon, LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)))
        if (showLabels) tile.addView(TextView(this).apply {
            text = info.loadLabel(packageManager)
            textSize = 10.5f
            gravity = Gravity.CENTER
            maxLines = 2
            setTextColor(skin.text)
            setPadding(0, dp(3), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        tile.setOnClickListener {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
        }
        tile.setOnLongClickListener {
            toggleFavorite(pkg)
            Toast.makeText(this, if (favorite) "Quitada de favoritos" else "Añadida a favoritos", Toast.LENGTH_SHORT).show()
            if (favorite) showHome() else showDrawer()
            true
        }
        val lp = tile.layoutParams
        return tile
    }

    private fun appRow(info: ResolveInfo, favorite: Boolean): View {
        val pkg = info.activityInfo.packageName
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(6), dp(9), dp(6))
            setBackgroundColor(skin.surface)
        }
        val icon = ImageView(this).apply {
            setImageDrawable(info.loadIcon(packageManager))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)))
        row.addView(TextView(this).apply {
            text = info.loadLabel(packageManager)
            textSize = 16f
            setTextColor(skin.text)
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.setOnClickListener { packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } }
        row.setOnLongClickListener {
            toggleFavorite(pkg)
            Toast.makeText(this, if (favorite) "Quitada de favoritos" else "Añadida a favoritos", Toast.LENGTH_SHORT).show()
            showDrawer()
            true
        }
        row.layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(4) }
        return row
    }

    private fun showSettings() {
        showingDrawer = false
        base("Personalizar", "Ajusta la apariencia y el comportamiento del lanzador.")
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        body.addView(sectionTitle("TEMAS"))
        Skin.values().forEach { option ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(11), dp(14), dp(11))
                setBackgroundColor(option.surface)
                isClickable = true
                isFocusable = true
            }
            card.addView(TextView(this).apply {
                text = (if (option == skin) "✓  " else "") + option.title
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(option.text)
            })
            card.addView(TextView(this).apply { text = option.subtitle; textSize = 12f; setTextColor(option.text) })
            card.setOnClickListener {
                Skin.save(this, option)
                skin = option
                showSettings()
            }
            body.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }

        body.addView(sectionTitle("PANTALLA DE INICIO"))
        body.addView(actionButton(if (useSystemWallpaper) "✓ Usar colores del tema" else "Usar fondo de pantalla del sistema") {
            useSystemWallpaper = !useSystemWallpaper
            prefs.edit().putBoolean("system_wallpaper", useSystemWallpaper).apply()
            showSettings()
        }, LinearLayout.LayoutParams(-1, dp(46)))
        body.addView(actionButton("Elegir fondo de pantalla…") {
            try { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
            catch (_: Exception) { Toast.makeText(this, "No hay selector de fondos disponible.", Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(-1, dp(46)))
        body.addView(note("En modo fondo del sistema, el lanzador deja visible el wallpaper elegido en Android."))

        body.addView(sectionTitle("ICONOS Y DISTRIBUCIÓN"))
        body.addView(note("Tamaño de iconos: $iconSize dp"))
        body.addView(SeekBar(this).apply {
            max = 40
            progress = iconSize - 32
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    iconSize = progress + 32
                    prefs.edit().putInt("icon_size", iconSize).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) { showSettings() }
            })
        })
        body.addView(note("Columnas en inicio: $gridColumns"))
        body.addView(actionButton("Cambiar columnas (3–6)") {
            gridColumns = if (gridColumns >= 6) 3 else gridColumns + 1
            prefs.edit().putInt("grid_columns", gridColumns).apply()
            showSettings()
        }, LinearLayout.LayoutParams(-1, dp(44)))
        body.addView(actionButton(if (showLabels) "Ocultar nombres de iconos" else "Mostrar nombres de iconos") {
            showLabels = !showLabels
            prefs.edit().putBoolean("show_labels", showLabels).apply()
            showSettings()
        }, LinearLayout.LayoutParams(-1, dp(44)))
        body.addView(actionButton("Marco de iconos: $iconFrame") {
            iconFrame = when (iconFrame) {
                "Original" -> "Circular"
                "Circular" -> "Rounded"
                else -> "Original"
            }
            prefs.edit().putString("icon_frame", iconFrame).apply()
            showSettings()
        }, LinearLayout.LayoutParams(-1, dp(44)))

        body.addView(sectionTitle("DIAGNÓSTICO DEL DISPOSITIVO"))
        body.addView(note(deviceReport()))
        body.addView(actionButton("Actualizar diagnóstico") { showSettings() }, LinearLayout.LayoutParams(-1, dp(44)))
        root.addView(actionButton("Volver al inicio") { showHome() }, LinearLayout.LayoutParams(-1, dp(46)))
    }

    private fun deviceReport(): String {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val memory = android.app.ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val totalRam = if (Build.VERSION.SDK_INT >= 16) memory.totalMem / (1024L * 1024L) else -1L
        val freeRam = memory.availMem / (1024L * 1024L)
        val stat = StatFs(Environment.getDataDirectory().path)
        @Suppress("DEPRECATION")
        val block = stat.blockSize.toLong()
        @Suppress("DEPRECATION")
        val freeStorage = stat.availableBlocks.toLong() * block / (1024L * 1024L)
        @Suppress("DEPRECATION")
        val totalStorage = stat.blockCount.toLong() * block / (1024L * 1024L)
        val density = resources.displayMetrics.densityDpi
        val lowRam = Build.VERSION.SDK_INT >= 19 && activityManager.isLowRamDevice
        val advice = when {
            lowRam || (totalRam in 0L..2047L) -> "Recomendación: usa $gridColumns columnas, evita widgets pesados y mantén pocos accesos directos."
            freeStorage < 1024 -> "Recomendación: libera almacenamiento antes de instalar más aplicaciones."
            else -> "Recomendación: el equipo puede usar la distribución actual. Añade solo los widgets que realmente necesites."
        }
        val ramText = if (totalRam >= 0) "$totalRam MB total · $freeRam MB disponibles" else "total no disponible en esta versión · $freeRam MB disponibles"
        return "Modelo: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nRAM: $ramText\nAlmacenamiento: ${freeStorage} MB libres de ${totalStorage} MB\nDensidad: ${density} dpi\nModo de poca RAM: ${if (lowRam) "sí" else "no"}\n\n$advice"
    }

    private fun pickWidget() {
        val intent = Intent("android.appwidget.action.APPWIDGET_PICK")
        val id = widgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        try { startActivityForResult(intent, REQUEST_PICK_WIDGET) }
        catch (_: Exception) {
            widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = -1
            Toast.makeText(this, "El selector de widgets no está disponible en esta versión de Android.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_WIDGET) {
            val returnedId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            val id = if (returnedId >= 0) returnedId else pendingWidgetId
            if (resultCode == RESULT_OK && id >= 0) {
                val info = widgetManager.getAppWidgetInfo(id)
                if (info?.configure != null) {
                    val config = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    config.component = info.configure
                    config.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    startActivityForResult(config, REQUEST_CONFIGURE_WIDGET)
                    pendingWidgetId = id
                } else {
                    saveWidget(id)
                }
            } else {
                if (id >= 0) widgetHost.deleteAppWidgetId(id)
                pendingWidgetId = -1
            }
        } else if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            val id = pendingWidgetId
            if (resultCode == RESULT_OK && id >= 0) saveWidget(id) else if (id >= 0) widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = -1
        }
    }

    private var pendingWidgetId = -1

    private fun saveWidget(id: Int) {
        if (!widgetIds.contains(id)) widgetIds.add(id)
        prefs.edit().putString("widget_ids", widgetIds.joinToString(",")).apply()
        showHome()
    }

    private fun removeWidget(id: Int) {
        widgetIds.remove(id)
        prefs.edit().putString("widget_ids", widgetIds.joinToString(",")).apply()
        widgetHost.deleteAppWidgetId(id)
    }

    private fun favoritePackages(): MutableList<String> =
        prefs.getString("favorites", "").orEmpty().split("|").filter { it.isNotBlank() }.toMutableList()

    private fun toggleFavorite(pkg: String) {
        val list = favoritePackages()
        if (list.contains(pkg)) list.remove(pkg) else list.add(pkg)
        prefs.edit().putString("favorites", list.joinToString("|")).apply()
    }

    private fun moveFavorite(direction: Int) {
        val list = favoritePackages()
        if (list.size < 2) return
        val from = if (direction < 0) list.lastIndex else 0
        val to = (from + direction).coerceIn(0, list.lastIndex)
        val item = list.removeAt(from)
        list.add(to, item)
        prefs.edit().putString("favorites", list.joinToString("|")).apply()
        showHome()
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(skin.accent)
        setPadding(0, dp(14), 0, dp(7))
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 12.5f
        isAllCaps = false
        setTextColor(skin.text)
        setBackgroundColor(skin.surface)
        setOnClickListener { action() }
    }

    private fun note(message: String, size: Int = 13) = TextView(this).apply {
        text = message
        textSize = size.toFloat()
        setTextColor(skin.text)
        setPadding(dp(7), dp(8), dp(7), dp(8))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}

private class SimpleWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString() ?: "") }
    override fun afterTextChanged(s: android.text.Editable?) {}
}
