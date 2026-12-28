package com.theshinning.market.data.cloud

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Transport only. It never assumes that Android UI roles authorize a server action. */
data class ApiResponse(val ok: Boolean, val json: JSONObject, val detail: String, val code: Int)

class CloudTransport(baseUrl: String) {
    val base = baseUrl.trimEnd('/')
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun request(method: String, path: String, token: String? = null, data: JSONObject? = null): ApiResponse = try {
        val builder = Request.Builder().url("$base/api/v1$path")
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        val body = data?.toString()?.toRequestBody(jsonType)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(body ?: "{}".toRequestBody(jsonType))
            "PUT" -> builder.put(body ?: "{}".toRequestBody(jsonType))
            "PATCH" -> builder.patch(body ?: "{}".toRequestBody(jsonType))
            "DELETE" -> builder.delete()
            else -> error("Unsupported HTTP method")
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            ApiResponse(response.isSuccessful, json, json.optString("detail", json.optString("message", "HTTP ${response.code}")), response.code)
        }
    } catch (e: IOException) {
        ApiResponse(false, JSONObject(), "Server unreachable: ${e.localizedMessage ?: "network error"}", 0)
    } catch (e: IllegalArgumentException) {
        ApiResponse(false, JSONObject(), "Invalid server address", 0)
    }

    fun upload(token: String, file: File): ApiResponse = try {
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "product.webp", file.readBytes().toRequestBody("image/*".toMediaType())).build()
        val request = Request.Builder().url("$base/api/v1/media/upload")
            .header("Authorization", "Bearer $token").post(multipart).build()
        client.newCall(request).execute().use { response ->
            val json = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrElse { JSONObject() }
            ApiResponse(response.isSuccessful, json, json.optString("detail", json.optString("message", "HTTP ${response.code}")), response.code)
        }
    } catch (e: IOException) {
        ApiResponse(false, JSONObject(), "Image upload failed: ${e.localizedMessage}", 0)
    }
}
