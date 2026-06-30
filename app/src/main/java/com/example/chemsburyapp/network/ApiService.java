package com.example.chemsburyapp.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.POST;

public interface ApiService {

    @FormUrlEncoded
    @POST("auth/login.php")
    Call<LoginResponse> login(

            @Field("email") String email,
            @Field("password") String password

    );

    @FormUrlEncoded
    @POST("auth/register.php")
    Call<RegisterResponse> register(

            @Field("full_name") String fullName,
            @Field("email") String email,
            @Field("password") String password

    );

}