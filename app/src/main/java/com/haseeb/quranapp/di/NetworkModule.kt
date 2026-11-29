package com.haseeb.quranapp.di

import com.haseeb.quranapp.data.remote.api.GitHubReleaseApiService
import com.haseeb.quranapp.data.remote.api.HadithReferenceApiService
import com.haseeb.quranapp.data.remote.api.HadeethEncApiService
import com.haseeb.quranapp.data.remote.api.QuranApiService
import com.haseeb.quranapp.data.remote.api.QuranEncApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.quran.com/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideQuranApiService(retrofit: Retrofit): QuranApiService {
        return retrofit.create(QuranApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("quranenc")
    fun provideQuranEncRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://quranenc.com/api/v1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideQuranEncApiService(@Named("quranenc") retrofit: Retrofit): QuranEncApiService {
        return retrofit.create(QuranEncApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("hadeethenc")
    fun provideHadeethEncRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://hadeethenc.com/api/v1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideHadeethEncApiService(@Named("hadeethenc") retrofit: Retrofit): HadeethEncApiService {
        return retrofit.create(HadeethEncApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("hadithref")
    fun provideHadithReferenceRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideHadithReferenceApiService(@Named("hadithref") retrofit: Retrofit): HadithReferenceApiService {
        return retrofit.create(HadithReferenceApiService::class.java)
    }

    @Provides
    @Singleton
    @Named("github")
    fun provideGitHubRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideGitHubReleaseApiService(@Named("github") retrofit: Retrofit): GitHubReleaseApiService {
        return retrofit.create(GitHubReleaseApiService::class.java)
    }
}
