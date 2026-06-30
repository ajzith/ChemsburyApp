package com.example.chemsburyapp.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.example.chemsburyapp.R;
import com.example.chemsburyapp.database.UserDao;

public class MainActivity extends AppCompatActivity {

    Button registerBtn, loginBtn;
    UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        userDao = new UserDao(this);
        userDao.createAdminIfNotExists();

        registerBtn = findViewById(R.id.registerBtn);
        loginBtn    = findViewById(R.id.loginBtn);

        loginBtn.setOnClickListener(v -> {
            animBtn(v);
            startActivity(new Intent(this, LoginActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        registerBtn.setOnClickListener(v -> {
            animBtn(v);
            startActivity(new Intent(this, RegistrationActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { finish(); }
        });
    }

    private void animBtn(android.view.View v) {
        v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80));
    }
}