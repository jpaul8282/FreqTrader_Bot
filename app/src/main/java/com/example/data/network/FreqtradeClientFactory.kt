package com.example.data.network

import com.example.data.model.PairCandlesResponseAdapter
import com.example.data.model.WhitelistResponseAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

object FreqtradeClientFactory {

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(WhitelistResponseAdapter())
            .add(PairCandlesResponseAdapter())
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty()) { "Server URL cannot be empty." }
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    fun buildBasicAuthHeader(username: String, password: String): String {
        return Credentials.basic(username, password)
    }

    fun createService(
        baseUrl: String,
        accessTokenRef: AtomicReference<String?>,
        enableLogging: Boolean = false,
    ): FreqtradeApiService {
        val normalized = normalizeBaseUrl(baseUrl)
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            // Preserve explicit Authorization header (e.g. Basic auth on /token/login or refresh token)
            if (original.header("Authorization") != null) {
                return@Interceptor chain.proceed(original)
            }
            val token = accessTokenRef.get()
            val request = if (!token.isNullOrBlank()) {
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                original
            }
            chain.proceed(request)
        }

        val clientBuilder = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)

        if (enableLogging) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            clientBuilder.addInterceptor(logging)
        }

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(clientBuilder.build())
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
            .create(FreqtradeApiService::class.java)
    }
}
