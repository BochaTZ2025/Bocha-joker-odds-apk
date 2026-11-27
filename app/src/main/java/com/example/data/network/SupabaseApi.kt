package com.example.data.network

import com.example.data.model.SureCodeDto
import com.example.data.model.SureCodeInsertPayload
import com.example.data.model.SupabaseAuthResponse
import com.example.data.model.SupabaseRefreshRequest
import com.example.data.model.SupabaseSignInRequest
import com.example.data.model.SupabaseSignUpRequest
import com.example.data.model.TabMetadataDto
import com.example.data.model.TipDto
import com.example.data.model.TipInsertPayload
import com.example.data.model.TipStatusUpdatePayload
import com.example.data.model.TipUpdatePayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object SupabaseConfig {
  const val BASE_URL = "https://umeojwaahrhpuadwepyw.supabase.co/"
  const val ANON_KEY = "sb_publishable_0xTZSelruCt_7e7CmvR3iw_-AOl5zaw"
  const val ADMIN_EMAIL = "boazchapile2004@gmail.com"
  const val FALLBACK_BG_URL =
    "https://user25140.na.imgto.link/public/20260825/1001098082.avif"
}

interface SupabaseApi {
  // Auth
  @POST("auth/v1/signup")
  suspend fun signUp(
    @Body body: SupabaseSignUpRequest
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/token?grant_type=password")
  suspend fun signInWithPassword(
    @Body body: SupabaseSignInRequest
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/token?grant_type=refresh_token")
  suspend fun refreshToken(
    @Body body: SupabaseRefreshRequest
  ): Response<SupabaseAuthResponse>

  @POST("auth/v1/logout")
  suspend fun signOut(
    @Header("Authorization") bearer: String
  ): Response<Unit>

  // Tab Metadata
  @GET("rest/v1/tab_metadata")
  suspend fun getTabMetadataIn(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("tab_id") tabIdFilter: String
  ): Response<List<TabMetadataDto>>

  @GET("rest/v1/tab_metadata")
  suspend fun getTabMetadataSingle(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("tab_id") tabIdEq: String
  ): Response<List<TabMetadataDto>>

  @Headers("Prefer: resolution=merge-duplicates,return=representation")
  @POST("rest/v1/tab_metadata?on_conflict=tab_id")
  suspend fun upsertTabMetadata(
    @Header("Authorization") bearer: String,
    @Body payload: TabMetadataDto
  ): Response<List<TabMetadataDto>>

  // Tips
  @GET("rest/v1/tips")
  suspend fun getTipsByTab(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("tab_id") tabIdEq: String,
    @Query("order") order: String = "id.asc"
  ): Response<List<TipDto>>

  @Headers("Prefer: return=representation")
  @POST("rest/v1/tips")
  suspend fun insertTips(
    @Header("Authorization") bearer: String,
    @Body tips: List<TipInsertPayload>
  ): Response<List<TipDto>>

  @Headers("Prefer: return=representation")
  @PATCH("rest/v1/tips")
  suspend fun updateTipStatus(
    @Header("Authorization") bearer: String,
    @Query("id") idEq: String,
    @Body payload: TipStatusUpdatePayload
  ): Response<List<TipDto>>

  @Headers("Prefer: return=representation")
  @PATCH("rest/v1/tips")
  suspend fun updateTip(
    @Header("Authorization") bearer: String,
    @Query("id") idEq: String,
    @Body payload: TipUpdatePayload
  ): Response<List<TipDto>>

  @DELETE("rest/v1/tips")
  suspend fun deleteTips(
    @Header("Authorization") bearer: String,
    @Query("id") idEq: String? = null,
    @Query("tab_id") tabIdEq: String? = null
  ): Response<Unit>

  @GET("rest/v1/tips")
  suspend fun getLatestTips(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "id.desc",
    @Query("limit") limit: Int = 5
  ): Response<List<TipDto>>

  // Sure Codes
  @GET("rest/v1/sure_codes")
  suspend fun getSureCodes(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "id.asc"
  ): Response<List<SureCodeDto>>

  @GET("rest/v1/sure_codes")
  suspend fun getLatestSureCodes(
    @Header("Authorization") bearer: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "id.desc",
    @Query("limit") limit: Int = 3
  ): Response<List<SureCodeDto>>

  @Headers("Prefer: return=representation")
  @POST("rest/v1/sure_codes")
  suspend fun insertSureCodes(
    @Header("Authorization") bearer: String,
    @Body codes: List<SureCodeInsertPayload>
  ): Response<List<SureCodeDto>>

  @DELETE("rest/v1/sure_codes")
  suspend fun deleteSureCode(
    @Header("Authorization") bearer: String,
    @Query("id") idEq: String
  ): Response<Unit>

  companion object {
    val moshi: Moshi by lazy {
      Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    }

    fun create(): SupabaseApi {
      val logger = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
      val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .addInterceptor { chain ->
          val req = chain.request().newBuilder()
            .header("apikey", SupabaseConfig.ANON_KEY)
            .header("Content-Type", "application/json")
            .build()
          chain.proceed(req)
        }
        .addInterceptor(logger)
        .build()

      return Retrofit.Builder()
        .baseUrl(SupabaseConfig.BASE_URL)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(SupabaseApi::class.java)
    }
  }
}
