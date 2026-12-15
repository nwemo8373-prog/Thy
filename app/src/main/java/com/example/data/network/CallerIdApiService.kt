package com.example.data.network

import com.example.data.DeviceTelecomHelper
import com.example.domain.model.CallerIdLookupResult
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class CallerIdApiResponse(
    @Json(name = "phone_number") val phoneNumber: String = "",
    @Json(name = "best_known_name") val bestKnownName: String = "",
    @Json(name = "spam_score") val spamScore: Int = 0,
    @Json(name = "community_reports") val communityReports: Int = 0,
    @Json(name = "category") val category: String = "Caller",
    @Json(name = "verified_business") val verifiedBusiness: Boolean = false,
    @Json(name = "tags") val tags: List<String> = emptyList(),
    @Json(name = "country") val country: String? = null,
    @Json(name = "carrier") val carrier: String? = null,
)

data class SpamReportPayload(
    @Json(name = "phone_number") val phoneNumber: String,
    @Json(name = "reported_name") val reportedName: String,
    @Json(name = "category") val category: String,
    @Json(name = "spam_score") val spamScore: Int,
    @Json(name = "comment") val comment: String,
)

interface CallerIdApiService {
    @GET("v1/lookup/{phone}")
    suspend fun lookupNumber(@Path("phone") normalizedPhone: String): Response<CallerIdApiResponse>

    @POST("v1/spam/report")
    suspend fun reportSpam(@Body payload: SpamReportPayload): Response<Unit>
}

class CallerIdLookupRepository(
    baseUrl: String = DEFAULT_CALLER_ID_BASE_URL,
) {
    private val cache = ConcurrentHashMap<String, CallerIdLookupResult>()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        )
        .build()

    private val api: CallerIdApiService = Retrofit.Builder()
        .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(CallerIdApiService::class.java)

    suspend fun lookupRemote(rawPhone: String): CallerIdLookupResult? = withContext(Dispatchers.IO) {
        val clean = rawPhone.filter { it.isDigit() }
        if (clean.length < 7) return@withContext null
        cache[clean]?.let { return@withContext it }

        val geo = DeviceTelecomHelper.resolveCountryAndCarrier(rawPhone)
        runCatching {
            val response = api.lookupNumber(clean)
            if (response.isSuccessful) {
                val body = response.body() ?: return@runCatching null
                if (body.bestKnownName.isBlank()) return@runCatching null
                val mapped = CallerIdLookupResult(
                    phoneNumber = body.phoneNumber.ifBlank { rawPhone },
                    bestKnownName = body.bestKnownName,
                    spamScore = body.spamScore,
                    communityReports = body.communityReports,
                    category = body.category,
                    verifiedBusiness = body.verifiedBusiness,
                    savedByOthersTags = body.tags,
                    country = body.country ?: geo.country,
                    carrier = body.carrier ?: geo.carrier,
                )
                cache[clean] = mapped
                mapped
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun submitRemoteSpamReport(
        phoneNumber: String,
        reportedName: String,
        category: String,
        score: Int,
        comment: String,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.reportSpam(
                SpamReportPayload(
                    phoneNumber = phoneNumber,
                    reportedName = reportedName,
                    category = category,
                    spamScore = score,
                    comment = comment,
                )
            )
            res.isSuccessful
        }.getOrDefault(false)
    }

    companion object {
        // Point to your production Caller ID microservice; falls back cleanly to local DB when unreachable.
        const val DEFAULT_CALLER_ID_BASE_URL = "https://callerid.callix.internal/"
    }
}
