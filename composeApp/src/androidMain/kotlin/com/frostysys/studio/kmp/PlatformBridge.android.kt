package com.frostysys.studio.kmp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private val androidHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(55, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

private val memoryStore = ConcurrentHashMap<String, String>()

actual suspend fun kmpHttpRequest(
    url: String,
    method: String,
    headers: Map<String, String>,
    body: String?,
    wantBinary: Boolean
): KmpHttpResponse = withContext(Dispatchers.IO) {
    val builder = Request.Builder().url(url)
    headers.forEach { (k, v) -> builder.header(k, v) }
    val mediaType = (headers["Content-Type"] ?: "application/json; charset=utf-8").toMediaType()
    val reqBody = body?.toRequestBody(mediaType)
    when (method.uppercase()) {
        "GET" -> builder.get()
        "DELETE" -> builder.delete(reqBody)
        "POST" -> builder.post(reqBody ?: "".toRequestBody(mediaType))
        "PUT" -> builder.put(reqBody ?: "".toRequestBody(mediaType))
        "PATCH" -> builder.patch(reqBody ?: "".toRequestBody(mediaType))
        else -> builder.method(method.uppercase(), reqBody)
    }
    androidHttpClient.newCall(builder.build()).execute().use { resp ->
        if (wantBinary) {
            KmpHttpResponse(status = resp.code, bodyText = "", bodyBytes = resp.body?.bytes())
        } else {
            KmpHttpResponse(status = resp.code, bodyText = resp.body?.string().orEmpty(), bodyBytes = null)
        }
    }
}

actual fun kmpSaveStorage(key: String, value: String) {
    memoryStore[key] = value
}

actual fun kmpLoadStorage(key: String): String? = memoryStore[key]

actual fun kmpRemoveStorage(key: String) {
    memoryStore.remove(key)
}

actual fun kmpOpenExternalUrl(url: String) = Unit
actual fun kmpCopyToClipboard(text: String) = Unit
actual fun kmpTriggerFileDownload(fileName: String, bytes: ByteArray, mimeType: String) = Unit
actual fun kmpNowMillis(): Long = System.currentTimeMillis()
actual fun kmpRandomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }
