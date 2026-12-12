package com.wifiguardai

import java.net.InetSocketAddress
import java.net.Socket

/**
 * Non-destructive, owner-authorized TCP service exposure check.
 * It connects only to the currently connected Wi-Fi default gateway and
 * checks a small fixed set of common management/service ports.
 */
object RouterAudit {
    private data class PortCheck(val port: Int, val name: String, val risk: String, val note: String)

    private val checks = listOf(
        PortCheck(21, "FTP", "مرتفع", "تأكد من تعطيل FTP إذا ما كتحتاجوش."),
        PortCheck(22, "SSH", "معلوماتي", "خليه مفعّل غير إذا كتحتاج الإدارة عن بُعد، واستعمل مفاتيح قوية."),
        PortCheck(23, "Telnet", "مرتفع", "Telnet غير مشفر؛ عطّلو واستعمل HTTPS أو SSH عند الحاجة."),
        PortCheck(80, "HTTP للإدارة", "متوسط", "صفحة الإدارة عبر HTTP قد لا تشفر بيانات الدخول؛ فضّل HTTPS إذا كان مدعوماً."),
        PortCheck(443, "HTTPS", "معلوماتي", "وجود HTTPS مؤشر أفضل، لكنه لا يثبت سلامة الإعدادات."),
        PortCheck(8080, "HTTP بديل", "متوسط", "تحقق واش هاد المنفذ ضروري ومؤمّن."),
        PortCheck(8443, "HTTPS بديل", "معلوماتي", "تحقق من الخدمة واش كتحتاجها فعلاً.")
    )

    fun scan(host: String): String {
        val open = mutableListOf<PortCheck>()
        val closed = mutableListOf<Int>()
        for (check in checks) {
            val isOpen = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, check.port), 450)
                    true
                }
            } catch (_: Exception) {
                false
            }
            if (isOpen) open.add(check) else closed.add(check.port)
        }

        val result = StringBuilder()
        result.append("تقرير التدقيق الأمني المحلي\\n")
        result.append("الهدف: الراوتر المتصل به فقط ($host)\\n")
        result.append("نوع الفحص: اتصالات TCP محدودة وغير تخريبية\\n")
        result.append("المنافذ المفحوصة: ${checks.joinToString(", ") { it.port.toString() }}\\n\\n")

        if (open.isEmpty()) {
            result.append("ما تفتح حتى منفذ من اللائحة المفحوصة من داخل الشبكة. هاد النتيجة ما كتضمنش أن الراوتر خالٍ من الثغرات.\\n")
        } else {
            result.append("المنافذ اللي تجاوبات: ${open.size}\\n")
            open.forEach { item ->
                result.append("• ${item.port} / ${item.name} — مستوى الانتباه: ${item.risk}\\n")
                result.append("  ${item.note}\\n")
            }
        }
        result.append("\\nالمنافذ اللي ما تجاوباتش: ${closed.joinToString(", ")}\\n")
        result.append("\\nمهم: المنفذ المفتوح ماشي ثغرة مؤكدة؛ خاص مراجعة إعدادات الراوتر وتحديث Firmware. هاد الفحص ما كيختبرش WPS أو كلمات السر أو ثغرات Firmware، وما كيدير حتى محاولة دخول.")
        return result.toString()
    }
}
