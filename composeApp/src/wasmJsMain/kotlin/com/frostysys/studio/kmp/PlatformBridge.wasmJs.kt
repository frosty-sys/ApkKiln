@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.frostysys.studio.kmp

import kotlinx.browser.document
import kotlinx.browser.window
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.js.JsAny
import kotlin.js.Promise

private fun jsNowMs(): Double = js("Date.now()")

private fun jsRandomFill(arr: Uint8Array): Unit = js(
    "(function(a) { if (typeof crypto !== 'undefined' && crypto.getRandomValues) { crypto.getRandomValues(a); } else { for (var i = 0; i < a.length; i++) a[i] = Math.floor(Math.random() * 256); } })(arr)"
)

private fun jsFetchHeadersNew(): JsAny = js("new Headers()")
private fun jsFetchHeadersAppend(h: JsAny, k: String, v: String): Unit = js("h.append(k, v)")
private fun jsBuildFetchInit(method: String, headers: JsAny, body: String?): JsAny = js(
    "body !== null ? { method: method, headers: headers, body: body } : { method: method, headers: headers }"
)
private fun jsFetch(url: String, init: JsAny): Promise<JsAny> = js("fetch(url, init)")
private fun jsRespStatus(resp: JsAny): Int = js("resp.status")
private fun jsRespText(resp: JsAny): Promise<JsAny> = js("resp.text()")
private fun jsRespArrayBuffer(resp: JsAny): Promise<JsAny> = js("resp.arrayBuffer()")
private fun jsBufToUint8(buf: JsAny): Uint8Array = js("new Uint8Array(buf)")
private fun jsStringValue(v: JsAny?): String = js("String(v ?? '')")
private fun jsCopyClipboard(text: String): Unit = js(
    "(function(t) { if (navigator && navigator.clipboard && navigator.clipboard.writeText) { navigator.clipboard.writeText(t).catch(function(){}); } })(text)"
)
private fun jsHideSplash(): Unit = js(
    "(function() { var s = document.getElementById('apkkiln-splash'); if (s) { s.style.opacity = '0'; setTimeout(function(){ if (s && s.parentNode) s.parentNode.removeChild(s); }, 250); } })()"
)
private fun jsNewArrayWithUint8(arr: Uint8Array): JsAny = js("[arr]")

fun hideWasmSplashOverlay() {
    runCatching { jsHideSplash() }
}

private suspend fun <T : JsAny?> awaitPromise(promise: Promise<T>): T = suspendCoroutine { cont ->
    promise.then(
        onFulfilled = { value ->
            cont.resume(value)
            null
        },
        onRejected = { err ->
            cont.resumeWithException(RuntimeException(jsStringValue(err)))
            null
        }
    )
}

actual suspend fun kmpHttpRequest(
    url: String,
    method: String,
    headers: Map<String, String>,
    body: String?,
    wantBinary: Boolean
): KmpHttpResponse {
    val jsHeaders = jsFetchHeadersNew()
    headers.forEach { (k, v) -> jsFetchHeadersAppend(jsHeaders, k, v) }
    val init = jsBuildFetchInit(method.uppercase(), jsHeaders, body)
    val resp = awaitPromise(jsFetch(url, init))
    val status = jsRespStatus(resp)
    return if (wantBinary) {
        val buf = awaitPromise(jsRespArrayBuffer(resp))
        val u8 = jsBufToUint8(buf)
        val out = ByteArray(u8.length)
        for (i in 0 until u8.length) {
            out[i] = u8[i]
        }
        KmpHttpResponse(status = status, bodyText = "", bodyBytes = out)
    } else {
        val txtJs = awaitPromise(jsRespText(resp))
        KmpHttpResponse(status = status, bodyText = jsStringValue(txtJs), bodyBytes = null)
    }
}

actual fun kmpSaveStorage(key: String, value: String) {
    runCatching { window.localStorage.setItem(key, value) }
}

actual fun kmpLoadStorage(key: String): String? =
    runCatching { window.localStorage.getItem(key) }.getOrNull()

actual fun kmpRemoveStorage(key: String) {
    runCatching { window.localStorage.removeItem(key) }
}

actual fun kmpOpenExternalUrl(url: String) {
    runCatching { window.open(url, "_blank", "noopener,noreferrer") }
}

actual fun kmpCopyToClipboard(text: String) {
    runCatching { jsCopyClipboard(text) }
}

actual fun kmpTriggerFileDownload(fileName: String, bytes: ByteArray, mimeType: String) {
    runCatching {
        val u8 = Uint8Array(bytes.size)
        for (i in bytes.indices) {
            u8[i] = bytes[i]
        }
        val blob = Blob(jsNewArrayWithUint8(u8).unsafeCast<kotlin.js.JsArray<JsAny?>>(), BlobPropertyBag(type = mimeType))
        val url = URL.createObjectURL(blob)
        val anchor = document.createElement("a") as HTMLAnchorElement
        anchor.href = url
        anchor.download = fileName
        document.body?.appendChild(anchor)
        anchor.click()
        document.body?.removeChild(anchor)
        URL.revokeObjectURL(url)
    }
}

actual fun kmpNowMillis(): Long = jsNowMs().toLong()

actual fun kmpRandomBytes(size: Int): ByteArray {
    val u8 = Uint8Array(size)
    jsRandomFill(u8)
    return ByteArray(size) { i -> u8[i] }
}
