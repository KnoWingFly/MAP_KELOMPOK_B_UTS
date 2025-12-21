package com.example.map_kelompok_b_uts.data.remote

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/*================================== Depression Detection API ==================================*/

/** Response from the ML depression detection API */
data class DepressionApiResponse(
    val prediction: String,           // Either "depression" or "neutral"
    val confidence: Float             // Confidence score between 0 and 1
)

/** Retrofit interface defining the depression detection endpoint */
interface DepressionApiService {
    @Multipart
    @POST("predict")
    suspend fun predictDepression(
        @Part file: MultipartBody.Part,
        @Query("threshold") threshold: Float = 0.5f
    ): Response<DepressionApiResponse>
}

/** Singleton Retrofit client for communicating with the HuggingFace-hosted API */
object DepressionApiClient {
    private const val BASE_URL = "https://knowingfly-depression-detection-api.hf.space/"

    // Logs all HTTP request/response details for debugging
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val service: DepressionApiService = retrofit.create(DepressionApiService::class.java)
}
