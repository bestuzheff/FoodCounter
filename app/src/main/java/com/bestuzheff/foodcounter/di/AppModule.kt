package com.bestuzheff.foodcounter.di

import android.content.Context
import androidx.room.Room
import com.bestuzheff.foodcounter.BuildConfig
import com.bestuzheff.foodcounter.data.local.DiaryDao
import com.bestuzheff.foodcounter.data.local.FoodCounterDatabase
import com.bestuzheff.foodcounter.data.local.ProductDao
import com.bestuzheff.foodcounter.data.remote.deepseek.DeepSeekApi
import com.bestuzheff.foodcounter.data.remote.off.OffApi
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
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FoodCounterDatabase =
        Room.databaseBuilder(context, FoodCounterDatabase::class.java, "foodcounter.db")
            .addMigrations(FoodCounterDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideProductDao(database: FoodCounterDatabase): ProductDao = database.productDao()

    @Provides
    fun provideDiaryDao(database: FoodCounterDatabase): DiaryDao = database.diaryDao()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "FoodCounter/1.0 (Android)")
                    .build()
            )
        }
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactHeader("Authorization")
                    }
                )
            }
        }
        .build()

    @Provides
    @Singleton
    fun provideOffApi(client: OkHttpClient, json: Json): OffApi =
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OffApi::class.java)

    @Provides
    @Singleton
    fun provideDeepSeekApi(client: OkHttpClient, json: Json): DeepSeekApi =
        Retrofit.Builder()
            .baseUrl("https://api.deepseek.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DeepSeekApi::class.java)
}
