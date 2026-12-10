package com.wifiguardai

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.InetAddress

class MainActivity : Activity() {
    private lateinit var report: TextView
    private lateinit var passwordInput: EditText
    private val permissionRequest = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), permissionRequest)
        } else {
            refreshNetworkInfo()
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 24)
            setBackgroundColor(0xFFF2F5FA.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "WiFi Guard AI"
            textSize = 28f
            setTextColor(0xFF102A43.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "فحص أمان شبكة Wi‑Fi — لجميع الشركات"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 20)
        }
        report = TextView(this).apply {
            text = "اضغط على تحديث معلومات الشبكة."
            textSize = 15f
            setTextColor(0xFF243B53.toInt())
            setPadding(16, 18, 16, 18)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        val refresh = Button(this).apply {
            text = "تحديث معلومات الشبكة"
            setOnClickListener { refreshNetworkInfo() }
        }
        val router = Button(this).apply {
            text = "فتح صفحة الراوتر"
            setOnClickListener { openRouterPage() }
        }
        val passwordTitle = TextView(this).apply {
            text = "فحص قوة كلمة سر Wi‑Fi"
            textSize = 19f
            setTextColor(0xFF102A43.toInt())
            setPadding(0, 22, 0, 8)
        }
        passwordInput = EditText(this).apply {
            hint = "اكتب كلمة السر للفحص المحلي فقط"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val check = Button(this).apply {
            text = "فحص القوة وقاعدة الكلمات الضعيفة"
            setOnClickListener { checkPasswordStrength() }
        }
        val privacy = TextView(this).apply {
            text = "الخصوصية: الفحص يتم داخل الهاتف فقط باستعمال قاموس محلي لكلمات السر الضعيفة. لا يتم إرسال كلمة السر أو تجربتها على الراوتر."
            textSize = 13f
            setPadding(4, 14, 4, 10)
        }
        content.addView(title)
        content.addView(subtitle)
        content.addView(report)
        content.addView(refresh)
        content.addView(router)
        content.addView(passwordTitle)
        content.addView(passwordInput)
        content.addView(check)
        content.addView(privacy)
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun refreshNetworkInfo() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            report.text = "خاصك تسمح بصلاحية الموقع باش أندرويد يعرض معلومات Wi‑Fi. فعّل كذلك Location من إعدادات الهاتف."
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), permissionRequest)
            return
        }
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val info = wm.connectionInfo
            @Suppress("DEPRECATION")
            val dhcp = wm.dhcpInfo
            val ssid = info.ssid?.removeSurrounding("\"") ?: "غير متاح"
            val bssid = info.bssid ?: "غير متاح"
            val gateway = if (dhcp.gateway != 0) intToIp(dhcp.gateway) else "غير متاح"
            val signal = info.rssi
            val quality = when {
                signal >= -55 -> "قوي جداً"
                signal >= -67 -> "جيد"
                signal >= -75 -> "متوسط"
                else -> "ضعيف"
            }
            report.text = "الشبكة: $ssid\nBSSID: $bssid\nعنوان الراوتر: $gateway\nقوة الإشارة: $signal dBm ($quality)\nسرعة الربط: ${info.linkSpeed} Mbps\n\nملاحظة: نوع التشفير وإعدادات الإدارة تختلف حسب الراوتر، وقد تحتاج فحصاً من صفحة الإدارة."
        } catch (e: Exception) {
            report.text = "تعذر قراءة معلومات Wi‑Fi. تأكد من تشغيل Wi‑Fi ومنح الصلاحية. التفاصيل: ${e.javaClass.simpleName}"
        }
    }

    private fun intToIp(value: Int): String = try {
        InetAddress.getByAddress(byteArrayOf(
            (value and 0xff).toByte(),
            (value shr 8 and 0xff).toByte(),
            (value shr 16 and 0xff).toByte(),
            (value shr 24 and 0xff).toByte()
        )).hostAddress ?: "غير متاح"
    } catch (_: Exception) { "غير متاح" }

    private fun openRouterPage() {
        val gateway = try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            intToIp(wm.dhcpInfo.gateway)
        } catch (_: Exception) { "" }
        if (gateway.isBlank() || gateway == "0.0.0.0") {
            Toast.makeText(this, "ما قدرناش نحددو عنوان الراوتر. حدّث معلومات الشبكة أولاً.", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("http://$gateway"))
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "ما قدرناش نفتح صفحة الراوتر.", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadWeakPasswords(): Set<String> = try {
        assets.open("weak_wifi_passwords.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        }
    } catch (_: Exception) {
        emptySet()
    }

    private fun checkPasswordStrength() {
        val value = passwordInput.text?.toString().orEmpty()
        if (value.isEmpty()) {
            Toast.makeText(this, "دخل كلمة السر باش نفحصوها.", Toast.LENGTH_SHORT).show()
            return
        }

        val normalized = value.trim().lowercase()
        val weakList = loadWeakPasswords()
        val dictionaryMatch = normalized in weakList
        val repeated = value.length >= 6 && value.all { it == value.first() }
        val simpleSequence = listOf("123456", "abcdef", "qwerty", "azerty", "987654")
            .any { normalized.contains(it) }
        val containsCommonWord = listOf("password", "admin", "qwerty", "welcome", "123456")
            .any { normalized.contains(it) }

        var score = 0
        if (value.length >= 12) score++
        if (value.length >= 16) score++
        if (value.any { it.isLowerCase() } && value.any { it.isUpperCase() }) score++
        if (value.any { it.isDigit() }) score++
        if (value.any { !it.isLetterOrDigit() }) score++

        val weak = dictionaryMatch || repeated || simpleSequence || containsCommonWord
        val level = when {
            weak -> "ضعيفة جداً — تشبه كلمة سر شائعة أو سهلة التخمين"
            score <= 1 -> "ضعيفة"
            score <= 3 -> "متوسطة"
            else -> "قوية"
        }

        val advice = buildList {
            if (dictionaryMatch) add("وجدناها في القاموس المحلي للكلمات الضعيفة.")
            if (repeated) add("تجنب تكرار نفس الحرف أو الرقم.")
            if (simpleSequence || containsCommonWord) add("تجنب التسلسلات والكلمات المعروفة مثل password وadmin.")
            if (value.length < 12) add("استعمل 12 حرفاً على الأقل.")
            if (!value.any { it.isUpperCase() } || !value.any { it.isLowerCase() }) add("خلط بين الحروف الكبيرة والصغيرة.")
            if (!value.any { it.isDigit() }) add("أضف أرقاماً.")
            if (!value.any { !it.isLetterOrDigit() }) add("أضف رموزاً خاصة.")
            if (!weak && score >= 4) add("النتيجة جيدة، لكن لا يوجد فحص يضمن أن كلمة السر لم تتسرب سابقاً.")
        }

        Toast.makeText(this, "نتيجة الفحص: $level", Toast.LENGTH_LONG).show()
        report.text = "نتيجة فحص كلمة السر: $level\nنقاط التنوع: $score/5\nعدد الكلمات الضعيفة في القاموس المحلي: ${weakList.size}\n" + advice.joinToString("\n")
        passwordInput.text?.clear()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) refreshNetworkInfo()
        else report.text = "الصلاحية مرفوضة. تقدر تستعمل فحص قوة كلمة السر، لكن معلومات Wi‑Fi قد لا تظهر."
    }
}
