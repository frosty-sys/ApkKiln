package com.frostysys.studio.kmp

data class KmpHttpResponse(
    val status: Int,
    val bodyText: String,
    val bodyBytes: ByteArray? = null
) {
    val isSuccessful: Boolean get() = status in 200..299
}

expect suspend fun kmpHttpRequest(
    url: String,
    method: String = "GET",
    headers: Map<String, String> = emptyMap(),
    body: String? = null,
    wantBinary: Boolean = false
): KmpHttpResponse

expect fun kmpSaveStorage(key: String, value: String)
expect fun kmpLoadStorage(key: String): String?
expect fun kmpRemoveStorage(key: String)
expect fun kmpOpenExternalUrl(url: String)
expect fun kmpCopyToClipboard(text: String)
expect fun kmpTriggerFileDownload(fileName: String, bytes: ByteArray, mimeType: String = "application/octet-stream")
expect fun kmpNowMillis(): Long
expect fun kmpRandomBytes(size: Int): ByteArray
