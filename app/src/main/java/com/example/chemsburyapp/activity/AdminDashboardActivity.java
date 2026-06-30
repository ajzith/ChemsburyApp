package com.example.chemsburyapp.activity;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.chemsburyapp.R;
import com.example.chemsburyapp.database.UserDao;

public class AdminDashboardActivity extends AppCompatActivity {

    LinearLayout userContainer, reportContainer;
    TextView summaryTxt;
    EditText searchInput;
    UserDao userDao;
    Button logoutBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        userContainer   = findViewById(R.id.userContainer);
        reportContainer = findViewById(R.id.reportContainer);
        summaryTxt      = findViewById(R.id.summaryTxt);
        searchInput     = findViewById(R.id.searchInput);
        logoutBtn       = findViewById(R.id.logoutBtn);
        userDao         = new UserDao(this);

        loadSummary();
        loadPendingUsers();
        loadReports(null);

        logoutBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finishAffinity();
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadReports(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadSummary() {
        Cursor c = userDao.getAllReports();
        int reportCount = c.getCount();
        c.close();

        Cursor u = userDao.getPendingUsers();
        int pendingCount = u.getCount();
        u.close();

        summaryTxt.setText(
                "📊 Total Reports: " + reportCount + "   |   " +
                        "⏳ Pending Approvals: " + pendingCount
        );
    }

    private void loadPendingUsers() {
        userContainer.removeAllViews();
        Cursor cursor = userDao.getPendingUsers();
        LayoutInflater inflater = LayoutInflater.from(this);

        if (!cursor.moveToFirst()) {
            TextView empty = new TextView(this);
            empty.setText("No pending approvals");
            empty.setTextColor(0xFF415A77);
            empty.setPadding(0, 8, 0, 16);
            userContainer.addView(empty);
            cursor.close();
            return;
        }

        do {
            int id      = cursor.getInt(0);
            String mail = cursor.getString(1);

            View card        = inflater.inflate(R.layout.item_user, null);
            TextView emailTxt = card.findViewById(R.id.emailTxt);
            Button approveBtn = card.findViewById(R.id.approveBtn);
            Button rejectBtn  = card.findViewById(R.id.rejectBtn);

            emailTxt.setText(mail);

            approveBtn.setOnClickListener(v -> {
                userDao.approveUser(id);
                Toast.makeText(this, "✅ Approved: " + mail, Toast.LENGTH_SHORT).show();
                loadPendingUsers();
                loadSummary();
            });

            rejectBtn.setOnClickListener(v -> {
                userDao.rejectUser(id);
                Toast.makeText(this, "Rejected: " + mail, Toast.LENGTH_SHORT).show();
                loadPendingUsers();
                loadSummary();
            });

            userContainer.addView(card);

        } while (cursor.moveToNext());
        cursor.close();
    }

    private void loadReports(String filter) {
        reportContainer.removeAllViews();
        Cursor cursor = userDao.getAllReports();
        LayoutInflater inflater = LayoutInflater.from(this);

        while (cursor.moveToNext()) {
            int    id         = cursor.getInt(0);
            String mail       = cursor.getString(1);
            double turbidity  = cursor.getDouble(2);
            double ph         = cursor.getDouble(3);
            double hard       = cursor.getDouble(4);
            double tds        = cursor.getDouble(5);
            double ironV      = cursor.getDouble(6);

            if (filter != null && !filter.isEmpty() &&
                    !mail.toLowerCase().contains(filter.toLowerCase())) continue;

            View card               = inflater.inflate(R.layout.item_report, null);
            TextView emailTxt       = card.findViewById(R.id.emailTxt);
            TextView valuesTxt      = card.findViewById(R.id.valuesTxt);
            TextView recTxt         = card.findViewById(R.id.recommendationTxt);
            Button deleteBtn        = card.findViewById(R.id.deleteBtn);

            emailTxt.setText(mail);
            valuesTxt.setText(
                    "Turbidity: " + turbidity + " NTU   |   pH: " + ph +
                            "\nHardness: " + hard + " mg/L   |   TDS: " + tds + " ppm" +
                            "\nIron: " + ironV + " mg/L"
            );
            recTxt.setText("→ " + quickRec(turbidity, ph, hard, tds, ironV));

            deleteBtn.setOnClickListener(v -> {
                userDao.deleteReport(id);
                loadReports(filter);
                loadSummary();
            });

            reportContainer.addView(card);
        }
        cursor.close();
    }

    private String quickRec(double turb, double ph, double hard, double tds, double iron) {
        StringBuilder sb = new StringBuilder();
        if (turb > 1)    sb.append("Sand Filter, ");
        if (iron > 0.3)  sb.append("Iron Filter, ");
        if (hard > 200)  sb.append("Softener, ");
        if (tds  > 500)  sb.append("RO, ");
        if (ph < 6.5 || ph > 8.5) sb.append("pH Correction, ");
        return sb.length() == 0 ? "✓ Water acceptable" : sb.toString().replaceAll(", $", "");
    }
}