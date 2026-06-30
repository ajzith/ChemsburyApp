package com.example.chemsburyapp.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import com.example.chemsburyapp.R;

public class DashboardActivity extends AppCompatActivity {

    LinearLayout uploadBtn;
    Button logoutBtn;
    TextView userEmailTxt;
    String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        uploadBtn    = findViewById(R.id.uploadBtn);
        logoutBtn    = findViewById(R.id.logoutBtn);
        userEmailTxt = findViewById(R.id.userEmailTxt);

        email = getIntent().getStringExtra("email");
        if (email != null) userEmailTxt.setText(email);

        uploadBtn.setOnClickListener(v -> {
            v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80));
            Intent intent = new Intent(this, UploadActivity.class);
            intent.putExtra("email", email);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        logoutBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finishAffinity();
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                finish();
                overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
            }
        });
    }
}