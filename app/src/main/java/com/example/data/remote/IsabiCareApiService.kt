package com.example.data.remote

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class FacilitySubmissionRequest(
    val name: String,
    val address: String,
    val type: String,
    val services: String,
    val phone: String,
    val openingHours: String,
    val submitterName: String,
    val submitterEmail: String
)

@JsonClass(generateAdapter = true)
data class AiChatRequest(
    val tool: String,
    val query: String
)

@JsonClass(generateAdapter = true)
data class AiChatResponse(
    val reply: String
)

@JsonClass(generateAdapter = true)
data class PinStatusResponse(
    val hasPin: Boolean
)

@JsonClass(generateAdapter = true)
data class PinRequest(
    val pin: String,
    val currentPin: String? = null
)

@JsonClass(generateAdapter = true)
data class WithdrawRequest(
    val bankCode: String,
    val accountNumber: String,
    val amountNgn: Double,
    val pin: String
)

@JsonClass(generateAdapter = true)
data class TransferRequest(
    val recipient: String,
    val amountNgn: Double,
    val note: String?,
    val pin: String
)

@JsonClass(generateAdapter = true)
data class DepositVerifyRequest(
    val reference: String
)

@JsonClass(generateAdapter = true)
data class GenericApiResponse(
    val success: Boolean = false,
    val message: String = ""
)

class FirebaseAuthInterceptor(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = try {
            val user = auth.currentUser
            if (user != null) {
                Tasks.await(user.getIdToken(false), 5, TimeUnit.SECONDS)?.token
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}

interface IsabiCareApiService {
    @POST("api/email/facility-submission")
    suspend fun submitFacility(@Body request: FacilitySubmissionRequest): GenericApiResponse

    @POST("api/ai/chat")
    suspend fun chat(@Body request: AiChatRequest): AiChatResponse

    @POST("api/email/welcome")
    suspend fun sendWelcomeEmail(): GenericApiResponse

    @POST("api/wallet/virtual-account")
    suspend fun provisionVirtualAccount(): GenericApiResponse

    @GET("api/wallet/pin")
    suspend fun getPinStatus(): PinStatusResponse

    @POST("api/wallet/pin")
    suspend fun setOrChangePin(@Body request: PinRequest): GenericApiResponse

    @POST("api/wallet/withdraw")
    suspend fun withdraw(@Body request: WithdrawRequest): GenericApiResponse

    @POST("api/wallet/transfer")
    suspend fun transfer(@Body request: TransferRequest): GenericApiResponse

    @POST("api/wallet/deposit-verify")
    suspend fun verifyDeposit(@Body request: DepositVerifyRequest): GenericApiResponse

    companion object {
        fun create(baseUrl: String): IsabiCareApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(FirebaseAuthInterceptor())
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            return Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(IsabiCareApiService::class.java)
        }
    }
}
