package com.fiadofacil.respaldo.data.remote;

import com.fiadofacil.respaldo.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Cliente Retrofit único para toda la app. */
public final class RetrofitClient {

    private static FiadoApi api;

    private RetrofitClient() {
    }

    public static synchronized FiadoApi getApi() {
        if (api == null) {
            OkHttpClient http = new OkHttpClient.Builder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    // Open Food Facts pide identificar la app en cada consulta
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("User-Agent", "FiadoFacil/1.0 (Android; proyecto academico UPN Cajamarca)")
                            .build()))
                    .build();
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.API_URL)
                    .client(http)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            api = retrofit.create(FiadoApi.class);
        }
        return api;
    }
}
