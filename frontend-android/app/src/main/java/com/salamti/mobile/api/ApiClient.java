package com.salamti.mobile.api;

import android.content.Context;

import com.salamti.mobile.util.SessionManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    /** 10.0.2.2 = le PC vu depuis l'émulateur Android. Port du serveur Spring Boot : 8081. */
    public static final String BASE_URL = "http://localhost:8081/";

    private static ApiService service;

    private ApiClient() {}

    public static ApiService get(Context contexte) {
        if (service == null) {
            final SessionManager session = new SessionManager(contexte);

            Interceptor ajoutJeton = new Interceptor() {
                @Override
                public Response intercept(Chain chain) throws IOException {
                    Request requete = chain.request();
                    String token = session.getToken();
                    boolean routePublique = requete.url().encodedPath().startsWith("/api/auth");
                    if (token != null && !routePublique) {
                        requete = requete.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                    }
                    return chain.proceed(requete);
                }
            };

            HttpLoggingInterceptor journal = new HttpLoggingInterceptor();
            journal.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(ajoutJeton)
                    .addInterceptor(journal)
                    .build();

            service = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
        }
        return service;
    }
}