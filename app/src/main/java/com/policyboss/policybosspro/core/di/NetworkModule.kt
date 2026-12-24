package com.policyboss.policybosspro.core.di

import android.content.Context
import android.util.Log
import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.core.network.ApiCallFileLogger
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.core.network.NetworkConnectivityObserver
import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.core.network.PospCallLogger
import com.policyboss.policybosspro.core.network.PospOnboardingInterceptor
import com.policyboss.policybosspro.core.network.PremiumInitiateFileLoggerInterceptor
import com.policyboss.policybosspro.core.network.QuoteRequestIdentityInterceptor
import com.policyboss.policybosspro.core.network.isPospOnboardingCall
import com.policyboss.policybosspro.feature.bikeInsurance.data.api.BikeInsuranceApi
import com.policyboss.policybosspro.feature.carInsurance.data.api.CarInsuranceApi
import com.policyboss.policybosspro.feature.cvInsurance.data.api.CvInsuranceApi
import com.policyboss.policybosspro.feature.login.data.api.LoginApi
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.register.data.api.RegisterApi
import com.policyboss.policybosspro.feature.syncContact.data.api.SyncContactApi
import com.policyboss.policybosspro.utils.DeviceIdProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        deviceIdProvider: DeviceIdProvider,
        json: Json,
        apiCallFileLogger: ApiCallFileLogger
    ): OkHttpClient {
        // Bodies carry OTPs, PII and contact uploads: log them only in debug builds.
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("token")
        }
        // source + device_id on every quote / vehicle API call (before logging, so logs show them)
        val quoteIdentityInterceptor = QuoteRequestIdentityInterceptor(
            resolveDeviceId = { deviceIdProvider.getDeviceId() },
            json = json
        )
        return OkHttpClient.Builder()
            .addInterceptor(quoteIdentityInterceptor)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        PremiumInitiateFileLoggerInterceptor(
                            apiCallFileLogger = apiCallFileLogger,
                            isDebug = true
                        )
                    )
                }
            }
            // POSP calls carry PAN, bank details, OTPs and photos: never log those bodies or URLs
            .addInterceptor(PospOnboardingInterceptor(bodyLogger = loggingInterceptor))
            .apply {
                if (BuildConfig.DEBUG) {
                    val pospLogger = PospCallLogger { Log.d("OkHttp", it) }
                    addInterceptor { chain ->
                        if (chain.request().url.isPospOnboardingCall()) pospLogger.intercept(chain)
                        else chain.proceed(chain.request())
                    }
                }
            }
            .connectTimeout(NetworkConstants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkConstants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConstants.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(NetworkConstants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideCarInsuranceApi(retrofit: Retrofit): CarInsuranceApi {
        return retrofit.create(CarInsuranceApi::class.java)
    }

    @Provides
    @Singleton
    fun provideBikeInsuranceApi(retrofit: Retrofit): BikeInsuranceApi {
        return retrofit.create(BikeInsuranceApi::class.java)
    }

    @Provides
    @Singleton
    fun provideCvInsuranceApi(retrofit: Retrofit): CvInsuranceApi {
        return retrofit.create(CvInsuranceApi::class.java)
    }

    @Provides
    @Singleton
    fun provideLoginApi(retrofit: Retrofit): LoginApi {
        return retrofit.create(LoginApi::class.java)
    }

    @Provides
    @Singleton
    fun provideRegisterApi(retrofit: Retrofit): RegisterApi {
        return retrofit.create(RegisterApi::class.java)
    }

    @Provides
    @Singleton
    fun providePospOnboardingApi(retrofit: Retrofit): PospOnboardingApi {
        return retrofit.create(PospOnboardingApi::class.java)
    }

    @Provides
    @Singleton
    fun provideSyncContactApi(retrofit: Retrofit): SyncContactApi {
        return retrofit.create(SyncContactApi::class.java)
    }

    @Provides
    @Singleton
    fun provideConnectivityObserver(
        @ApplicationContext context: Context
    ): ConnectivityObserver {
        return NetworkConnectivityObserver(context)
    }
}
