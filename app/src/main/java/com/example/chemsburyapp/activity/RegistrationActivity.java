package com.example.chemsburyapp.activity;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.chemsburyapp.R;
import com.example.chemsburyapp.database.UserDao;

public class RegistrationActivity extends AppCompatActivity {

    EditText email, password;
    EditText fullName;
    Button registerButton;
    UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);
        fullName       = findViewById(R.id.fullName);
        email          = findViewById(R.id.email);
        password       = findViewById(R.id.password);
        registerButton = findViewById(R.id.registerButton);
        userDao        = new UserDao(this);

        registerButton.setOnClickListener(v -> {

            String nameText  = fullName.getText().toString().trim();
            String emailText = email.getText().toString().trim();
            String passText  = password.getText().toString().trim();

            if (nameText.isEmpty() || emailText.isEmpty() || passText.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!emailText.endsWith("@chemsbury.in")) {
                email.setError("Use company email (@chemsbury.in)");
                return;
            }
            if (passText.length() < 6) {
                password.setError("Password must be at least 6 characters");
                return;
            }

            boolean success = userDao.registerUser(emailText, passText);

            if (success) {
                if (emailText.equalsIgnoreCase("admin@chemsbury.in")) {
                    Toast.makeText(this, "Admin account created", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "✅ Registered! Waiting for admin approval.", Toast.LENGTH_LONG).show();
                }
                finish();
                overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
            } else {
                Toast.makeText(this, "Email already registered", Toast.LENGTH_SHORT).show();
            }
        });
    }
}