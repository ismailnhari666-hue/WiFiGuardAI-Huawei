package com.wifiguardai

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Build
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
    private var scanReceiver: BroadcastReceiver? = null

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
        val nearby = Button(this).apply {
            text = "البحث عن شبكات Wi‑Fi القريبة"
            setOnClickListener { scanNearbyNetworks() }
        }
        val share = Button(this).apply {
            text = "مشاركة تقرير الفحص"
            setOnClickListener {
                val textToShare = report.text?.toString().orEmpty()
                if (textToShare.isBlank()) {
                    Toast.makeText(this@MainActivity, "حدّث معلومات الشبكة أو ابحث عن الشبكات أولاً.", Toast.LENGTH_SHORT).show()
                } else {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "تقرير WiFi Guard AI")
                        putExtra(Intent.EXTRA_TEXT, textToShare)
                    }
                    startActivity(Intent.createChooser(send, "مشاركة التقرير"))
                }
            }
        }
        val router = Button(this).apply {
            text = "فتح صفحة الراوتر"
            setOnClickListener { openRouterPage() }
        }
        val savedWifi = Button(this).apply {
            text = "استرجاع كلمة سر شبكة محفوظة"
            setOnClickListener { showSavedWifiHelp() }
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
        content.addView(nearby)
        content.addView(share)
        content.addView(router)
        content.addView(savedWifi)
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


    private fun scanNearbyNetworks() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            report.text = "خاص صلاحية الموقع لمسح شبكات Wi-Fi حسب قيود أندرويد. وافق على الصلاحية ثم عاود البحث."
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), permissionRequest)
            return
        }
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (!wm.isWifiEnabled) {
                report.text = "فعّل Wi-Fi من الهاتف ثم اضغط على البحث من جديد."
                return
            }
            scanReceiver?.let { try { unregisterReceiver(it) } catch (_: Exception) {} }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val success = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
                    try {
                        showNearbyNetworks(wm.scanResults, if (success) "تم تحديث نتائج البحث." else "أندرويد استعمل نتائج محفوظة أو لم يحدّثها.")
                    } catch (_: SecurityException) {
                        report.text = "أندرويد منع قراءة نتائج المسح. تأكد من صلاحية الموقع وتشغيل Location."
                    } finally {
                        try { unregisterReceiver(this) } catch (_: Exception) {}
                        if (scanReceiver === this) scanReceiver = null
                    }
                }
            }
            scanReceiver = receiver
            val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else {
                @Suppress("DEPRECATION")
                registerReceiver(receiver, filter)
            }
            if (!wm.startScan()) {
                showNearbyNetworks(wm.scanResults, "أندرويد حدّ من تكرار المسح؛ هذه آخر نتائج محفوظة.")
                try { unregisterReceiver(receiver) } catch (_: Exception) {}
                scanReceiver = null
            } else report.text = "كنقلبو على شبكات Wi-Fi القريبة… تسنى شوية."
        } catch (e: SecurityException) {
            report.text = "الصلاحيات غير كافية. فعّل Location واسمح للتطبيق بالوصول للموقع."
        } catch (e: Exception) {
            report.text = "وقع مشكل أثناء البحث عن الشبكات: " + e.javaClass.simpleName
        }
    }

    private fun showNearbyNetworks(results: List<android.net.wifi.ScanResult>, status: String) {
        if (results.isEmpty()) {
            report.text = status + "\nما بان حتى شبكة. تأكد من تشغيل Location وWi-Fi، وعاود المحاولة لاحقاً."
            return
        }
        val sorted = results.sortedByDescending { it.level }
        val openCount = sorted.count { !it.capabilities.contains("WPA") && !it.capabilities.contains("WEP") }
        val wepCount = sorted.count { it.capabilities.contains("WEP") }
        val wpa2Count = sorted.count { it.capabilities.contains("WPA2") }
        val wpa3Count = sorted.count { it.capabilities.contains("WPA3") || it.capabilities.contains("SAE") }
        val otherProtectedCount = sorted.count {
            it.capabilities.contains("WPA") && !it.capabilities.contains("WPA2") &&
                !it.capabilities.contains("WPA3") && !it.capabilities.contains("SAE")
        }
        val output = StringBuilder(status + "\nعدد الشبكات: " + sorted.size +
            "\n\nملخص الحماية المكتشفة:" +
            "\n• مفتوحة أو غير معلنة: " + openCount +
            "\n• WEP قديم وضعيف: " + wepCount +
            "\n• WPA2: " + wpa2Count +
            "\n• WPA3: " + wpa3Count +
            "\n• WPA/WPA-PSK: " + otherProtectedCount + "\n\nتفاصيل الشبكات:\n\n")
        sorted.forEachIndexed { index, network ->
            val name = network.SSID?.takeIf { it.isNotBlank() } ?: "شبكة مخفية"
            val security = when {
                network.capabilities.contains("WPA3") || network.capabilities.contains("SAE") -> "WPA3"
                network.capabilities.contains("WPA2") -> "WPA2"
                network.capabilities.contains("WPA") -> "WPA/WPA-PSK"
                network.capabilities.contains("WEP") -> "WEP (قديم وضعيف)"
                else -> "مفتوحة أو غير معلنة"
            }
            val band = when {
                network.frequency in 2400..2500 -> "2.4 GHz"
                network.frequency in 4900..5900 -> "5 GHz"
                network.frequency in 5925..7125 -> "6 GHz"
                else -> "غير معروف"
            }
            val quality = when {
                network.level >= -55 -> "قوية جداً"
                network.level >= -67 -> "جيدة"
                network.level >= -75 -> "متوسطة"
                else -> "ضعيفة"
            }
            output.append((index + 1).toString() + ". " + name + "\n")
            output.append("   الإشارة: " + network.level + " dBm (" + quality + ")\n")
            output.append("   الحماية: " + security + "\n")
            output.append("   التردد: " + band + " — " + network.frequency + " MHz\n")
            output.append("   القناة: " + wifiChannel(network.frequency) + "\n")
            output.append("   BSSID: " + (network.BSSID ?: "غير متاح") + "\n\n")
        }
        output.append("ملاحظة: المسح كيعرض الشبكات اللي كيبثّها الراوتر فقط. ما كيتصلش بها وما كيجرب حتى كلمة سر. أندرويد يقدر يقيّد عدد مرات المسح.")
        report.text = output.toString()
    }

    private fun wifiChannel(frequency: Int): String {
        val channel = when {
            frequency == 2484 -> 14
            frequency in 2412..2472 && (frequency - 2407) % 5 == 0 -> (frequency - 2407) / 5
            frequency in 5000..5895 && (frequency - 5000) % 5 == 0 -> (frequency - 5000) / 5
            frequency == 5935 -> 2
            frequency in 5955..7115 && (frequency - 5950) % 5 == 0 -> (frequency - 5950) / 5
            else -> return "غير معروفة"
        }
        return channel.toString()
    }

    override fun onDestroy() {
        scanReceiver?.let { try { unregisterReceiver(it) } catch (_: Exception) {} }
        scanReceiver = null
        super.onDestroy()
    }

    private fun intToIp(value: Int): String = try {
        InetAddress.getByAddress(byteArrayOf(
            (value and 0xff).toByte(),
            (value shr 8 and 0xff).toByte(),
            (value shr 16 and 0xff).toByte(),
            (value shr 24 and 0xff).toByte()
        )).hostAddress ?: "غير متاح"
    } catch (_: Exception) { "غير متاح" }

    private fun showSavedWifiHelp() {
        AlertDialog.Builder(this)
            .setTitle("كلمة سر شبكة محفوظة")
            .setMessage(
                "أندرويد وواجهة EMUI ما كيسمحوش للتطبيقات العادية تقرا كلمات سر جميع الشبكات المحفوظة تلقائياً. " +
                "تقدر تشوف أو تشارك كلمة سر شبكة محفوظة من إعدادات الهاتف بعد التحقق من هويتك.\n\n" +
                "الخطوات: افتح Wi‑Fi، اختار الشبكة اللي متصل بها، اضغط على مشاركة أو QR Code، " +
                "ومن بعد أكد بالبصمة أو PIN. إذا ظهر QR، يمكن للهاتف الآخر يمسحو للاتصال.\n\n" +
                "هاد الميزة للشبكات اللي عندك الحق تستعملها فقط؛ التطبيق ما كيستخرجش كلمات سر الشبكات القريبة."
            )
            .setNegativeButton("إغلاق", null)
            .setPositiveButton("فتح إعدادات Wi‑Fi") { _, _ ->
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "ما قدرناش نفتحو إعدادات Wi‑Fi.", Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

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
