package cat.oscar.plantyourday.network

import android.content.Context
import cat.oscar.plantyourday.network.ApiConfig
import cat.oscar.plantyourday.data.TokenDataStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = ApiConfig.BASE_URL

    private lateinit var tokenDataStore: TokenDataStore
    private lateinit var apiService: MyApiService
    private lateinit var okHttpClient: OkHttpClient

    fun init(context: Context) {
        tokenDataStore = TokenDataStore(context)
        initOkHttpClient()
    }

    private fun initOkHttpClient() {
        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor())  // Logging antes de auth para ver detalles
            .addInterceptor(AuthInterceptor(tokenDataStore))
            .authenticator(AuthAuthenticator(tokenDataStore) { getApiService() })
            .build()
    }

    private fun getApiService(): MyApiService {
        if (!::apiService.isInitialized) {
            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            apiService = retrofit.create(MyApiService::class.java)
        }
        return apiService
    }

    val instance: MyApiService by lazy {
        getApiService()
    }
}

