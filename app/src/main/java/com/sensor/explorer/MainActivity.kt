package com.sensor.explorer

import android.app.Activity
import android.os.Bundle
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity(), SensorEventListener {
    private lateinit var manager: SensorManager
    private lateinit var root: LinearLayout
    private val values = mutableMapOf<Int, TextView>()
    private val sensors = listOf(
        SensorInfo(Sensor.TYPE_ACCELEROMETER, "مستشعر التسارع", "يكشف حركة الهاتف واهتزازه وميله", "m/s²"),
        SensorInfo(Sensor.TYPE_GYROSCOPE, "الجيروسكوب", "يقيس سرعة دوران الهاتف", "rad/s"),
        SensorInfo(Sensor.TYPE_MAGNETIC_FIELD, "المجال المغناطيسي", "يساعد في معرفة اتجاه البوصلة", "µT"),
        SensorInfo(Sensor.TYPE_LIGHT, "مستشعر الإضاءة", "يقيس شدة الضوء حول الهاتف", "lux"),
        SensorInfo(Sensor.TYPE_PROXIMITY, "مستشعر التقارب", "يكشف اقتراب جسم من أعلى الشاشة", "cm"),
        SensorInfo(Sensor.TYPE_PRESSURE, "الضغط الجوي", "يقيس ضغط الهواء عند توفر المستشعر", "hPa"),
        SensorInfo(Sensor.TYPE_GRAVITY, "الجاذبية", "يعرض اتجاه الجاذبية", "m/s²"),
        SensorInfo(Sensor.TYPE_LINEAR_ACCELERATION, "التسارع الخطي", "الحركة بعد استبعاد الجاذبية", "m/s²"),
        SensorInfo(Sensor.TYPE_ROTATION_VECTOR, "متجه الدوران", "يحدد وضعية واتجاه الهاتف", "")
    )
    private data class SensorInfo(val type: Int, val title: String, val detail: String, val unit: String)
    private var latestAccel: FloatArray? = null
    private var latestMag: FloatArray? = null
    private lateinit var compassValue: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(SENSOR_SERVICE) as SensorManager
        window.statusBarColor = Color.rgb(10, 35, 62)
        window.navigationBarColor = Color.rgb(10, 35, 62)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(Color.rgb(241, 246, 252))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)
        setContentView(scroll)
        val header = TextView(this).apply {
            text = "🧭 مستكشف الحساسات\\nقراءات مباشرة من هاتفك"
            textSize = 23f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(24), dp(16), dp(24))
            setBackgroundColor(Color.rgb(10, 35, 62))
        }
        root.addView(header, match())
        val intro = TextView(this).apply {
            text = "قراءات مباشرة من حساسات جهازك. حرّك الهاتف أو غيّر الإضاءة لاختبار الحساسات."
            textSize = 14f
            setTextColor(Color.rgb(55, 70, 90))
            setPadding(dp(4), dp(16), dp(4), dp(12))
        }
        root.addView(intro)
        compassValue = addCard("اتجاه البوصلة", "حرّك الهاتف ببطء بشكل أفقي", "بانتظار قراءة الاتجاه…")
        sensors.forEach { info ->
            val sensor = manager.getDefaultSensor(info.type)
            val status = if (sensor == null) "هذا المستشعر غير موجود في الهاتف" else "المستشعر موجود • جارٍ تشغيله…"
            values[info.type] = addCard(info.title, info.detail, status)
        }
        val note = TextView(this).apply {
            text = "ملاحظة: مستشعر التقارب يكشف وجود جسم قريب أو بعيد ولا يقيس المسافة الدقيقة إلى الحائط. التطبيق لا يستخدم الكاميرا أو الإنترنت."
            textSize = 13f
            setTextColor(Color.rgb(75, 85, 100))
            setPadding(dp(8), dp(18), dp(8), dp(8))
        }
        root.addView(note)
    }

    private fun addCard(title: String, detail: String, initial: String): TextView {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(13), dp(16), dp(13))
            setBackgroundColor(Color.WHITE)
            elevation = dp(2).toFloat()
        }
        val heading = TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(Color.rgb(12, 55, 94))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val description = TextView(this).apply {
            text = detail
            textSize = 13f
            setTextColor(Color.rgb(100, 110, 125))
            setPadding(0, dp(4), 0, dp(8))
        }
        val reading = TextView(this).apply {
            text = initial
            textSize = 15f
            setTextColor(Color.rgb(18, 125, 95))
        }
        card.addView(heading)
        card.addView(description)
        card.addView(reading)
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10)
        root.addView(card, lp)
        return reading
    }

    override fun onResume() {
        super.onResume()
        sensors.forEach { info ->
            val output = values[info.type] ?: return@forEach
            val sensor = manager.getDefaultSensor(info.type)
            if (sensor == null) {
                output.text = "غير متوفر في هذا الهاتف"
                return@forEach
            }
            val registered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            output.text = if (registered) {
                "تم تفعيل المستشعر • في انتظار أول قراءة"
            } else {
                "تعذّر تشغيل المستشعر • أعد فتح التطبيق"
            }
        }
    }

    override fun onPause() {
        super.onPause()
        manager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val info = sensors.firstOrNull { it.type == event.sensor.type } ?: return
        val formatted = when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                val distance = event.values.firstOrNull() ?: return
                if (distance < event.sensor.maximumRange) "قريب • ${fmt(distance)} cm" else "بعيد • ${fmt(distance)} cm"
            }
            Sensor.TYPE_LIGHT -> "${fmt(event.values[0])} lux"
            Sensor.TYPE_PRESSURE -> "${fmt(event.values[0])} hPa"
            else -> event.values.take(3).joinToString("   ") { fmt(it) } +
                if (info.unit.isNotEmpty()) " ${info.unit}" else ""
        }
        values[event.sensor.type]?.text = formatted
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> latestAccel = event.values.clone()
            Sensor.TYPE_MAGNETIC_FIELD -> latestMag = event.values.clone()
        }
        updateCompass()
    }

    private fun updateCompass() {
        val a = latestAccel ?: return
        val m = latestMag ?: return
        val rotation = FloatArray(9)
        val inclination = FloatArray(9)
        if (SensorManager.getRotationMatrix(rotation, inclination, a, m)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(rotation, orientation)
            val degrees = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f
            val names = arrayOf("شمال", "شمال شرقي", "شرق", "جنوب شرقي", "جنوب", "جنوب غربي", "غرب", "شمال غربي")
            val direction = names[((degrees + 22.5f) / 45f).toInt() % 8]
            compassValue.text = "$direction • ${degrees.roundToInt()}°"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    private fun fmt(value: Float) = String.format(Locale.US, "%.2f", value)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()
    private fun match() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
}
