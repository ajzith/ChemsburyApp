package com.example.chemsburyapp.activity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chemsburyapp.R;
import com.example.chemsburyapp.network.ApiClient;
import com.example.chemsburyapp.network.ApiService;
import com.example.chemsburyapp.network.LoginResponse;
import com.example.chemsburyapp.session.SessionManager;
import com.example.chemsburyapp.utils.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText email;
    private EditText password;
    private Button loginButton;

    private ApiService apiService;
    private SessionManager sessionManager;

    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.loginEmail);
        password = findViewById(R.id.loginPassword);
        loginButton = findViewById(R.id.loginButton);

        sessionManager = new SessionManager(this);

        apiService = ApiClient
                .getClient()
                .create(ApiService.class);

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);
        progressDialog.setMessage("Logging in...");

        // Auto Login
        if (sessionManager.isLoggedIn()) {

            if (Constants.ROLE_ADMIN.equals(sessionManager.getRole())) {

                Intent intent = new Intent(
                        LoginActivity.this,
                        AdminDashboardActivity.class
                );

                startActivity(intent);
                finish();

                return;

            }

            if (Constants.ROLE_ENGINEER.equals(sessionManager.getRole())) {

                Intent intent = new Intent(
                        LoginActivity.this,
                        DashboardActivity.class
                );

                intent.putExtra(
                        "email",
                        sessionManager.getEmail()
                );

                startActivity(intent);
                finish();

                return;

            }

        }

        loginButton.setOnClickListener(v -> {

            String emailText =
                    email.getText().toString().trim();

            String passwordText =
                    password.getText().toString().trim();

            if (emailText.isEmpty() ||
                    passwordText.isEmpty()) {

                Toast.makeText(
                        this,
                        "Please fill all fields",
                        Toast.LENGTH_SHORT
                ).show();

                return;

            }

            if (!emailText.endsWith(
                    Constants.COMPANY_DOMAIN)) {

                Toast.makeText(
                        this,
                        "Only company email allowed",
                        Toast.LENGTH_SHORT
                ).show();

                return;

            }

            loginUser(emailText, passwordText);

        });

    }
    private void loginUser(String emailText, String passwordText) {

        progressDialog.show();

        Call<LoginResponse> call =
                apiService.login(emailText, passwordText);

        call.enqueue(new Callback<LoginResponse>() {

            @Override
            public void onResponse(
                    Call<LoginResponse> call,
                    Response<LoginResponse> response) {

                progressDialog.dismiss();

                if (!response.isSuccessful()) {

                    Toast.makeText(
                            LoginActivity.this,
                            "Server Error : " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                LoginResponse loginResponse = response.body();

                if (loginResponse == null) {

                    Toast.makeText(
                            LoginActivity.this,
                            "Empty server response",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                if (!loginResponse.success) {

                    Toast.makeText(
                            LoginActivity.this,
                            loginResponse.message,
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                if (loginResponse.user == null) {

                    Toast.makeText(
                            LoginActivity.this,
                            "User information missing.",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                sessionManager.saveUser(

                        loginResponse.user.id,

                        loginResponse.user.name,

                        loginResponse.user.email,

                        loginResponse.user.role,

                        loginResponse.token

                );

                openDashboard(loginResponse);

            }

            @Override
            public void onFailure(
                    Call<LoginResponse> call,
                    Throwable t) {

                progressDialog.dismiss();

                t.printStackTrace();

                android.util.Log.e("LOGIN_ERROR", "Error", t);

                Toast.makeText(
                        LoginActivity.this,
                        t.toString(),
                        Toast.LENGTH_LONG
                ).show();

            }

        });

    }
    private void openDashboard(LoginResponse loginResponse) {

        Intent intent;

        if (Constants.ROLE_ADMIN.equals(loginResponse.user.role)) {

            intent = new Intent(
                    LoginActivity.this,
                    AdminDashboardActivity.class
            );

        } else {

            intent = new Intent(
                    LoginActivity.this,
                    DashboardActivity.class
            );

            intent.putExtra(
                    "email",
                    loginResponse.user.email
            );

        }

        startActivity(intent);

        overridePendingTransition(
                R.anim.slide_in_right,
                R.anim.slide_out_left
        );

        finish();

    }

    @Override
    protected void onResume() {
        super.onResume();

        progressDialog.dismiss();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (progressDialog != null &&
                progressDialog.isShowing()) {

            progressDialog.dismiss();

        }

    }}