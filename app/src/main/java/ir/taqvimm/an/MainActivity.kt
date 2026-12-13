package ir.taqvimm.an

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.concurrent.thread
import kotlin.random.Random

class MainActivity : Activity() {

    private val emerald = Color.rgb(5, 55, 43)
    private val darkGreen = Color.rgb(3, 35, 28)
    private val gold = Color.rgb(225, 184, 92)
    private val lightGold = Color.rgb(248, 222, 160)
    private val white = Color.WHITE
    private val muted = Color.rgb(205, 213, 204)
    private val holidayRed = Color.rgb(255, 105, 105)

    private lateinit var root: LinearLayout
    private lateinit var content: FrameLayout

    private var currentLocation: Location? = null
    private var locationListener: LocationListener? = null

    private var prayerData: JSONObject? = null

    private var weatherText = "در حال دریافت اطلاعات هواشناسی..."
    private var weatherForecast: JSONObject? = null

    // اطلاعات جدید هواشناسی
    private var weatherLocationName = "در حال تشخیص موقعیت..."
    private var weatherLocationDetails = ""

    private var currentPage = "home"
    private var secretNumber = Random.nextInt(1, 101)

    private var adhanPlayer: MediaPlayer? = null
    private var adhanStatus = "برای پخش اذان دکمه پخش را بزنید"
    private var adhanStatusView: TextView? = null

    private var calendarYear = 0
    private var calendarMonth = 0
    private var selectedCalendarDate = ""

    private data class CalendarEvent(
        val title: String,
        val description: String,
        val holiday: Boolean
    )

    private val adhanUrl =
        "https://dl.namaz.ir/s/c/other/azan/rahim_moazenzadeh.mp3"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen

        createMainLayout()
        showHome()
        requestLocation()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun createBackground(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            typeface = Typeface.create(
                "sans-serif",
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
        }
    }

    private fun makeButton(
        value: String,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 14f
            setTextColor(darkGreen)
            typeface = Typeface.DEFAULT_BOLD
            background = createBackground(gold, 14)
            setOnClickListener { onClick() }
        }
    }

    private fun createMainLayout() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(darkGreen)
        }

        content = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }

        root.addView(content)

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = createBackground(emerald, 18, gold)
        }

        val items = listOf(
            "⌂\nخانه" to "home",
            "▦\nتقویم" to "calendar",
            "☪\nاوقات" to "prayer",
            "☀\nهواشناسی" to "weather",
            "🎮\nبازی" to "game"
        )

        items.forEach { item ->
            val button = TextView(this).apply {
                text = item.first
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(lightGold)
                setPadding(dp(4), dp(5), dp(4), dp(5))
                layoutParams = LinearLayout.LayoutParams(0, dp(55), 1f)

                setOnClickListener {
                    when (item.second) {
                        "home" -> showHome()
                        "calendar" -> showCalendar()
                        "prayer" -> showPrayer()
                        "weather" -> showWeather()
                        "game" -> showGame()
                    }
                }
            }

            navigation.addView(button)
        }

        root.addView(
            navigation,
            LinearLayout.LayoutParams(-1, dp(68)).apply {
                setMargins(dp(10), dp(4), dp(10), dp(8))
            }
        )

        setContentView(root)
    }

    private fun createScroll(): LinearLayout {
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(24))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(body, LinearLayout.LayoutParams(-1, -2))
        }

        content.removeAllViews()
        content.addView(scroll, FrameLayout.LayoutParams(-1, -1))

        return body
    }

    private fun addHeader(body: LinearLayout) {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(18))
            background = createBackground(emerald, 22, gold)
        }

        header.addView(
            MosqueHeaderView(this),
            LinearLayout.LayoutParams(-1, dp(145))
        )

        header.addView(makeText("تقویم من", 27f, lightGold, true))

        header.addView(
            makeText(
                "تقویم شمسی • اوقات شرعی • هواشناسی",
                12f,
                muted
            )
        )

        body.addView(
            header,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(18)
            }
        )
    }

    private fun addSectionTitle(
        body: LinearLayout,
        title: String
    ) {
        val text = makeText(title, 18f, lightGold, true)
        text.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL

        body.addView(
            text,
            LinearLayout.LayoutParams(-1, dp(48))
        )
    }

    private fun addCard(
        body: LinearLayout,
        title: String,
        description: String,
        icon: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(14), dp(10), dp(14))
            background = createBackground(emerald, 20, gold)
            setOnClickListener { action() }
        }

        card.addView(makeText(icon, 30f, gold, true))
        card.addView(makeText(title, 16f, lightGold, true))
        card.addView(makeText(description, 11f, muted))

        val params = LinearLayout.LayoutParams(0, dp(125), 1f)
        params.setMargins(dp(5), dp(5), dp(5), dp(5))

        body.addView(card, params)
    }
