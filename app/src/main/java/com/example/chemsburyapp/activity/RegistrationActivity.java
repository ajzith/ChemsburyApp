package com.example.chemsburyapp.activity;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chemsburyapp.R;
import com.example.chemsburyapp.network.ApiClient;
import com.example.chemsburyapp.network.ApiService;
import com.example.chemsburyapp.network.RegisterResponse;
import com.example.chemsburyapp.utils.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrationActivity extends AppCompatActivity {

    private EditText fullName;
    private EditText email;
    private EditText password;

    private Button registerButton;

    private ApiService apiService;

    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        fullName = findViewById(R.id.fullName);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);

        registerButton = findViewById(R.id.registerButton);

        apiService = ApiClient
                .getClient()
                .create(ApiService.class);

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);
        progressDialog.setMessage("Creating account...");

        registerButton.setOnClickListener(v -> {

            String nameText =
                    fullName.getText().toString().trim();

            String emailText =
                    email.getText().toString().trim();

            String passwordText =
                    password.getText().toString().trim();

            if (nameText.isEmpty()
                    || emailText.isEmpty()
                    || passwordText.isEmpty()) {

                Toast.makeText(
                        this,
                        "Please fill all fields",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (!emailText.endsWith(Constants.COMPANY_DOMAIN)) {

                email.setError(
                        "Use company email"
                );

                return;
            }

            if (passwordText.length() < 6) {

                password.setError(
                        "Minimum 6 characters"
                );

                return;
            }

            registerUser(
                    nameText,
                    emailText,
                    passwordText
            );

        });

    }
    private void registerUser(
            String fullNameText,
            String emailText,
            String passwordText
    ) {

        progressDialog.show();

        Call<RegisterResponse> call =
                apiService.register(
                        fullNameText,
                        emailText,
                        passwordText
                );

        call.enqueue(new Callback<RegisterResponse>() {

            @Override
            public void onResponse(
                    Call<RegisterResponse> call,
                    Response<RegisterResponse> response
            ) {

                progressDialog.dismiss();

                if (!response.isSuccessful()) {

                    Toast.makeText(
                            RegistrationActivity.this,
                            "Server Error : " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                RegisterResponse registerResponse =
                        response.body();

                if (registerResponse == null) {

                    Toast.makeText(
                            RegistrationActivity.this,
                            "Empty server response.",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                if (registerResponse.success) {

                    Toast.makeText(
                            RegistrationActivity.this,
                            registerResponse.message,
                            Toast.LENGTH_LONG
                    ).show();

                    finish();

                    overridePendingTransition(
                            R.anim.slide_in_left,
                            R.anim.slide_out_right
                    );

                } else {

                    Toast.makeText(
                            RegistrationActivity.this,
                            registerResponse.message,
                            Toast.LENGTH_LONG
                    ).show();

                }

            }

            @Override
            public void onFailure(
                    Call<RegisterResponse> call,
                    Throwable t
            ) {

                progressDialog.dismiss();

                t.printStackTrace();

                Toast.makeText(
                        RegistrationActivity.this,
                        "Connection Failed\n\n"
                                + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();

            }

        });

    }
    @Override
    protected void onResume() {
        super.onResume();

        if (progressDialog != null &&
                progressDialog.isShowing()) {

            progressDialog.dismiss();

        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (progressDialog != null &&
                progressDialog.isShowing()) {

            progressDialog.dismiss();

        }

    }}