package com.e621.net.di

import com.e621.net.BuildConfig
import com.e621.net.data.api.E621Api
import com.e621.net.data.api.E621AuthInterceptor
import com.e621.net.data.api.RateLimiter
import com.e621.net.data.api.TrafficTracker
import com.e621.net.diagnostics.DiagnosticLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: E621AuthInterceptor,
        rateLimiter: RateLimiter,
        trafficTracker: TrafficTracker
    ): OkHttpClient {
        val rateLimitInterceptor = Interceptor { chain ->
            val host = chain.request().url.host
            if (host == "e621.net" || host == "e926.net") {
                rateLimiter.acquire()
            }
            chain.proceed(chain.request())
        }

        val diagnosticsInterceptor = Interceptor { chain ->
            val request = chain.request()
            val safeUrl = request.url.newBuilder().query(null).fragment(null).build()
            val startedAt = System.nanoTime()
            if (BuildConfig.DEBUG) {
                DiagnosticLogger.d("HTTP", "${request.method} $safeUrl")
            }
            try {
                chain.proceed(request).also { response ->
                    val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
                    val message = "${request.method} $safeUrl -> ${response.code} (${elapsedMs}ms)"
                    if (response.isSuccessful) {
                        if (BuildConfig.DEBUG) DiagnosticLogger.d("HTTP", message)
                    } else {
                        DiagnosticLogger.w("HTTP", message)
                    }
                }
            } catch (exception: Exception) {
                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
                DiagnosticLogger.w(
                    "HTTP",
                    "${request.method} $safeUrl failed after ${elapsedMs}ms: ${exception.javaClass.simpleName}"
                )
                throw exception
            }
        }

        return OkHttpClient.Builder()
            .addInterceptor(rateLimitInterceptor)
            .addInterceptor(trafficTracker.interceptor)
            .addInterceptor(diagnosticsInterceptor)
            .addInterceptor(authInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .connectionPool(okhttp3.ConnectionPool(5, 5, TimeUnit.MINUTES))
            .build()
    }

    @Provides
    @Singleton
    @MediaClient
    fun provideMediaOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(okhttp3.ConnectionPool(3, 5, TimeUnit.MINUTES))
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://e621.net/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideE621Api(retrofit: Retrofit): E621Api {
        return retrofit.create(E621Api::class.java)
    }
}
