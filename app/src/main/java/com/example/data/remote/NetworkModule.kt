package com.example.data.remote

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object NetworkModule {
  private const val BASE_URL = "https://a.4cdn.org/"

  fun createChanApi(context: Context): ChanApiService {
    val cacheSize = 20L * 1024L * 1024L // 20 MiB HTTP cache
    val cache = Cache(File(context.cacheDir, "chan_http_cache"), cacheSize)

    val userAgentInterceptor = Interceptor { chain ->
      val request =
        chain
          .request()
          .newBuilder()
          .header("User-Agent", "VoidBoard-Android/1.0")
          .build()
      chain.proceed(request)
    }

    val okHttpClient =
      OkHttpClient.Builder()
        .cache(cache)
        .addInterceptor(userAgentInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    return Retrofit.Builder()
      .baseUrl(BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(ChanApiService::class.java)
  }
}
