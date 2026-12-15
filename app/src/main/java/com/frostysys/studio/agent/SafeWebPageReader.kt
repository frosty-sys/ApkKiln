package com.frostysys.studio.agent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * SSRF-guarded public webpage reader for the `<web_open url="..." start="1" end="300" />` XML tool.
 * - Restricts schemes to `http:` and `https:`
 * - Resolves DNS and blocks loopback, private RFC1918/ULA, link-local (169.254/fe80), multicast, and any-local IPs
 * - Manually validates every redirect hop against the same SSRF rules
 * - Extracts clean readable text lines clamped to 500 lines max per call
 */
object SafeWebPageReader {
    private const val MAX_LINES_PER_READ = 500
    private const val MAX_BODY_BYTES = 512 * 1024
    private const val MAX_REDIRECTS = 3

    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    suspend fun fetchPublicPageWindow(
        rawUrl: String,
        startLine: Int = 1,
        endLine: Int = 300
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            var currentUrl = rawUrl.trim()
            var htmlBody = ""

            for (hop in 0..MAX_REDIRECTS) {
                val uri = validatePublicUri(currentUrl)
                val req = Request.Builder()
                    .url(uri.toString())
                    .get()
                    .header("User-Agent", "ApkKilnStudio-Reader/1.0")
                    .header("Accept", "text/html,text/plain,application/xhtml+xml;q=0.9")
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (resp.code in listOf(301, 302, 303, 307, 308)) {
                        val loc = resp.header("Location")?.trim()
                            ?: throw IllegalStateException("Redirect missing Location header")
                        currentUrl = uri.resolve(loc).toString()
                        if (hop == MAX_REDIRECTS) {
                            throw IllegalStateException("Too many redirects")
                        }
                        return@use
                    }
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code} fetching $currentUrl")
                    }
                    val stream = resp.body?.byteStream()
                        ?: throw IllegalStateException("Empty response body")
                    val buffer = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        val toWrite = minOf(read, MAX_BODY_BYTES - total)
                        if (toWrite > 0) {
                            out.write(buffer, 0, toWrite)
                            total += toWrite
                        }
                        if (total >= MAX_BODY_BYTES) break
                    }
                    htmlBody = out.toString(Charsets.UTF_8.name())
                }
                if (htmlBody.isNotEmpty()) break
            }

            val cleanLines = htmlToReadableLines(htmlBody)
            if (cleanLines.isEmpty()) {
                return@runCatching "WEB: $currentUrl (no readable text content)"
            }
            val totalLines = cleanLines.size
            val safeStart = startLine.coerceIn(1, totalLines)
            val requestedSpan = (endLine - safeStart + 1).coerceIn(1, MAX_LINES_PER_READ)
            val safeEnd = (safeStart + requestedSpan - 1).coerceAtMost(totalLines)

            buildString {
                appendLine("WEB: $currentUrl (lines $safeStart-$safeEnd of $totalLines)")
                for (i in safeStart..safeEnd) {
                    appendLine("$i: ${cleanLines[i - 1]}")
                }
                if (safeEnd < totalLines) {
                    val nextStart = safeEnd + 1
                    val nextEnd = (safeEnd + MAX_LINES_PER_READ).coerceAtMost(totalLines)
                    appendLine("[NOTICE] ${totalLines - safeEnd} more lines remain. Read next with: <web_open url=\"$currentUrl\" start=\"$nextStart\" end=\"$nextEnd\" />")
                }
            }.trimEnd()
        }
    }

    internal fun validatePublicUri(rawUrl: String): URI {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrElse {
            throw IllegalArgumentException("Invalid URL: $rawUrl")
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            throw SecurityException("Blocked non-HTTP(S) scheme: $scheme")
        }
        val host = uri.host?.trim()?.lowercase(Locale.US)
            ?: throw IllegalArgumentException("URL missing host")
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            throw SecurityException("Blocked local hostname: $host")
        }

        val addresses = InetAddress.getAllByName(host)
        if (addresses.isEmpty()) throw IllegalArgumentException("Unresolvable host: $host")
        for (addr in addresses) {
            if (isBlockedAddress(addr)) {
                throw SecurityException("Blocked private/loopback/link-local address for host: $host")
            }
        }
        return uri
    }

    internal fun isBlockedAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress ||
            addr.isLoopbackAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
        ) {
            return true
        }
        val bytes = addr.address
        if (addr is Inet4Address && bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // 0.0.0.0/8, 10.0.0.0/8, 100.64.0.0/10 (CGNAT), 127.0.0.0/8, 169.254.0.0/16, 172.16.0.0/12, 192.168.0.0/16
            if (b0 == 0 || b0 == 10 || b0 == 127) return true
            if (b0 == 100 && b1 in 64..127) return true
            if (b0 == 169 && b1 == 254) return true
            if (b0 == 172 && b1 in 16..31) return true
            if (b0 == 192 && b1 == 168) return true
        }
        if (addr is Inet6Address && bytes.size == 16) {
            val first = bytes[0].toInt() and 0xFF
            // Unique Local Address fc00::/7 or Link-local fe80::/10
            if ((first and 0xFE) == 0xFC) return true
            if (first == 0xFE && ((bytes[1].toInt() and 0xC0) == 0x80)) return true
        }
        return false
    }

    private fun htmlToReadableLines(rawHtml: String): List<String> {
        var text = rawHtml
            .replace(Regex("(?is)<script\\b[^>]*>.*?</script>"), "\n")
            .replace(Regex("(?is)<style\\b[^>]*>.*?</style>"), "\n")
            .replace(Regex("(?is)<noscript\\b[^>]*>.*?</noscript>"), "\n")
            .replace(Regex("(?is)<!--.*?-->"), "")
            .replace(Regex("(?i)<(br|p|div|li|tr|h[1-6]|section|article|pre|blockquote)\\b[^>]*>"), "\n")
            .replace(Regex("(?i)</(p|div|li|tr|h[1-6]|section|article|pre|blockquote)>"), "\n")
            .replace(Regex("<[^>]+>"), " ")

        text = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")

        return text.replace("\r\n", "\n")
            .lines()
            .map { it.replace(Regex("[\\t ]+"), " ").trim() }
            .filter { it.isNotEmpty() }
    }
}
