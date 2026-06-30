package com.example.chemsburyapp.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.chemsburyapp.R;
import com.example.chemsburyapp.database.UserDao;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    Button loginButton;
    UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email       = findViewById(R.id.loginEmail);
        password    = findViewById(R.id.loginPassword);
        loginButton = findViewById(R.id.loginButton);
        userDao     = new UserDao(this);

        loginButton.setOnClickListener(v -> {
            String emailText = email.getText().toString().trim();
            String passText  = password.getText().toString().trim();

            if (emailText.isEmpty() || passText.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!emailText.endsWith("@chemsbury.in")) {
                Toast.makeText(this, "Only @chemsbury.in accounts allowed", Toast.LENGTH_SHORT).show();
                return;
            }

            String result = userDao.loginUser(emailText, passText);
            Intent intent;

            switch (result) {
                case "ADMIN":
                    intent = new Intent(this, AdminDashboardActivity.class);
                    startActivity(intent);
                    break;
                case "ENGINEER":
                    intent = new Intent(this, DashboardActivity.class);
                    intent.putExtra("email", emailText);
                    startActivity(intent);
                    break;
                case "NOT_APPROVED":
                    Toast.makeText(this, "⏳ Waiting for admin approval", Toast.LENGTH_LONG).show();
                    return;
                default:
                    Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
                    return;
            }
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            finish();
        });
    }
}