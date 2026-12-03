package com.example.aterrizar_app.data.remote

import com.example.aterrizar_app.data.remote.weather.ClimaApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://6b11c364346a7b14ea74720a.mockapi.io/"
    private const val WEATHER_BASE_URL = "https://api.open-meteo.com/"

    val reservasApi: ReservasApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ReservasApiService::class.java)
    }

    val climaApi: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(WEATHER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }
}
