package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class QuranApiVersesResponse(
    @Json(name = "verses") val verses: List<QuranApiVerse> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranApiVerse(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "verse_key") val verseKey: String = "",
    @Json(name = "text_uthmani") val textUthmani: String? = null,
    @Json(name = "text_uthmani_tajweed") val textUthmaniTajweed: String? = null,
    @Json(name = "juz_number") val juzNumber: Int = 1,
    @Json(name = "hizb_number") val hizbNumber: Int = 1,
    @Json(name = "page_number") val pageNumber: Int = 1
)

@JsonClass(generateAdapter = true)
data class QuranApiTafsirResponse(
    @Json(name = "tafsir") val tafsir: QuranApiTafsirBody? = null
)

@JsonClass(generateAdapter = true)
data class QuranApiTafsirBody(
    @Json(name = "text") val text: String? = null,
    @Json(name = "resource_name") val resourceName: String? = null
)

@JsonClass(generateAdapter = true)
data class GroqTranscriptionResponse(
    @Json(name = "text") val text: String = ""
)

interface QuranComApiService {
    @GET("verses/by_page/{page}")
    suspend fun getVersesByPage(
        @Path("page") page: Int,
        @Query("fields") fields: String = "text_uthmani,text_uthmani_tajweed,juz_number,hizb_number,page_number",
        @Query("per_page") perPage: Int = 50
    ): QuranApiVersesResponse

    @GET("verses/by_chapter/{chapter}")
    suspend fun getVersesByChapter(
        @Path("chapter") chapter: Int,
        @Query("fields") fields: String = "text_uthmani,text_uthmani_tajweed,juz_number,hizb_number,page_number",
        @Query("per_page") perPage: Int = 300
    ): QuranApiVersesResponse

    @GET("tafsirs/{tafsir_id}/by_ayah/{verse_key}")
    suspend fun getTafsirByAyah(
        @Path("tafsir_id") tafsirId: Int,
        @Path("verse_key") verseKey: String
    ): QuranApiTafsirResponse
}

object QuranNetworkClient {
    private const val BASE_URL = "https://api.quran.com/api/v4/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    val apiService: QuranComApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(QuranComApiService::class.java)

    fun buildEveryAyahUrl(folder: String, surahNumber: Int, ayahNumber: Int): String {
        val surahStr = surahNumber.toString().padStart(3, '0')
        val ayahStr = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$folder/${surahStr}${ayahStr}.mp3"
    }

    /**
     * Optional Groq Whisper large-v3 cloud transcription when the user configures their own API key.
     */
    fun transcribeWithGroqWhisper(audioFile: File, apiKey: String): String {
        if (apiKey.isBlank()) throw IllegalStateException("مفتاح Groq API غير مضاف")
        val mediaType = "audio/m4a".toMediaType()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", "whisper-large-v3")
            .addFormDataPart("language", "ar")
            .addFormDataPart("file", audioFile.name, audioFile.asRequestBody(mediaType))
            .build()

        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/audio/transcriptions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(body)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("تعذر الاتصال بخدمة Groq Whisper (${response.code})")
            }
            val adapter = moshi.adapter(GroqTranscriptionResponse::class.java)
            return adapter.fromJson(raw)?.text.orEmpty()
        }
    }
}
