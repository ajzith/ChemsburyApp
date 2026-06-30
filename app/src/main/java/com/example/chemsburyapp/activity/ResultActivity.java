package com.example.chemsburyapp.activity;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.pdf.PdfDocument;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.chemsburyapp.R;
import com.example.chemsburyapp.database.UserDao;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ResultActivity extends AppCompatActivity {

    // Input fields
    EditText turbidityInput, phInput, hardnessInput, tdsInput,
            ironInput, chlorideInput, nitrateInput;

    // Status displays
    TextView turbidityVal, phVal, hardnessVal, tdsVal, ironVal, chlorideVal, nitrateVal;
    TextView turbidityStatus, phStatus, hardnessStatus, tdsStatus,
            ironStatus, chlorideStatus, nitrateStatus;

    // Output
    TextView resultTxt;
    Button generateBtn, downloadPdfBtn;
    LinearLayout resultCard;

    // Data
    double turbidity, ph, hardness, tds, iron, chloride, nitrate;
    String email;
    String lastRecommendation = "";
    UserDao userDao;

    // ── IS 10500-2012 limits ──
    static final double LIM_TURBIDITY = 1.0;
    static final double LIM_PH_LOW    = 6.5;
    static final double LIM_PH_HIGH   = 8.5;
    static final double LIM_HARDNESS  = 200;
    static final double LIM_TDS       = 500;
    static final double LIM_IRON      = 0.3;
    static final double LIM_CHLORIDE  = 250;
    static final double LIM_NITRATE   = 45;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        userDao = new UserDao(this);
        email   = getIntent().getStringExtra("email");

        // Bind input fields
        turbidityInput = findViewById(R.id.turbidityInput);
        phInput        = findViewById(R.id.phInput);
        hardnessInput  = findViewById(R.id.hardnessInput);
        tdsInput       = findViewById(R.id.tdsInput);
        ironInput      = findViewById(R.id.ironInput);
        chlorideInput  = findViewById(R.id.chlorideInput);
        nitrateInput   = findViewById(R.id.nitrateInput);

        // Bind status views
        turbidityVal    = findViewById(R.id.turbidityVal);
        phVal           = findViewById(R.id.phVal);
        hardnessVal     = findViewById(R.id.hardnessVal);
        tdsVal          = findViewById(R.id.tdsVal);
        ironVal         = findViewById(R.id.ironVal);
        chlorideVal     = findViewById(R.id.chlorideVal);
        nitrateVal      = findViewById(R.id.nitrateVal);

        turbidityStatus = findViewById(R.id.turbidityStatus);
        phStatus        = findViewById(R.id.phStatus);
        hardnessStatus  = findViewById(R.id.hardnessStatus);
        tdsStatus       = findViewById(R.id.tdsStatus);
        ironStatus      = findViewById(R.id.ironStatus);
        chlorideStatus  = findViewById(R.id.chlorideStatus);
        nitrateStatus   = findViewById(R.id.nitrateStatus);

        // Bind output
        resultTxt      = findViewById(R.id.resultTxt);
        generateBtn    = findViewById(R.id.generateBtn);
        downloadPdfBtn = findViewById(R.id.downloadPdfBtn);
        resultCard     = findViewById(R.id.resultCard);

        // Load values from Intent
        turbidity = getIntent().getDoubleExtra("turbidity", -1);
        ph        = getIntent().getDoubleExtra("ph",        -1);
        hardness  = getIntent().getDoubleExtra("hardness",  -1);
        tds       = getIntent().getDoubleExtra("tds",       -1);
        iron      = getIntent().getDoubleExtra("iron",      -1);
        chloride  = getIntent().getDoubleExtra("chloride",  -1);
        nitrate   = getIntent().getDoubleExtra("nitrate",   -1);

        populateFields();
        updateStatusTable();

        generateBtn.setOnClickListener(v -> {
            readFields();
            updateStatusTable();
            String rec = buildRecommendation();
            resultTxt.setText(rec);
            lastRecommendation = rec;
            resultCard.setVisibility(View.VISIBLE);
            userDao.saveReport(email, turbidity, ph, hardness, tds, iron, chloride, nitrate);
        });

        downloadPdfBtn.setOnClickListener(v -> {
            if (!lastRecommendation.isEmpty()) {
                generatePDF(lastRecommendation);
            } else {
                Toast.makeText(this, "Generate a recommendation first", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ─────────────────────────────────────────
    //  POPULATE EDIT FIELDS FROM INTENT VALUES
    // ─────────────────────────────────────────
    private void populateFields() {
        turbidityInput.setText(fmt(turbidity));
        phInput.setText(fmt(ph));
        hardnessInput.setText(fmt(hardness));
        tdsInput.setText(fmt(tds));
        ironInput.setText(fmt(iron));
        chlorideInput.setText(fmt(chloride));
        nitrateInput.setText(fmt(nitrate));
    }

    private void readFields() {
        turbidity = parse(turbidityInput.getText().toString());
        ph        = parse(phInput.getText().toString());
        hardness  = parse(hardnessInput.getText().toString());
        tds       = parse(tdsInput.getText().toString());
        iron      = parse(ironInput.getText().toString());
        chloride  = parse(chlorideInput.getText().toString());
        nitrate   = parse(nitrateInput.getText().toString());
    }

    // ─────────────────────────────────────────
    //  STATUS TABLE UPDATE
    // ─────────────────────────────────────────
    private void updateStatusTable() {
        setStatus(turbidityVal, turbidityStatus, turbidity,
                turbidity > LIM_TURBIDITY);

        boolean phBad = (ph != -1) && (ph < LIM_PH_LOW || ph > LIM_PH_HIGH);
        setStatus(phVal, phStatus, ph, phBad);

        setStatus(hardnessVal, hardnessStatus, hardness,
                hardness > LIM_HARDNESS);
        setStatus(tdsVal,      tdsStatus,      tds,
                tds > LIM_TDS);
        setStatus(ironVal,     ironStatus,     iron,
                iron > LIM_IRON);
        setStatus(chlorideVal, chlorideStatus, chloride,
                chloride > LIM_CHLORIDE);
        setStatus(nitrateVal,  nitrateStatus,  nitrate,
                nitrate > LIM_NITRATE);
    }

    private void setStatus(TextView valView, TextView statusView,
                           double value, boolean exceeded) {
        if (value < 0) {
            valView.setText("N/A");
            statusView.setText("—");
            statusView.setTextColor(Color.parseColor("#415A77"));
        } else {
            valView.setText(fmt(value));
            if (exceeded) {
                statusView.setText("✗");
                statusView.setTextColor(Color.parseColor("#FF4D4D"));
            } else {
                statusView.setText("✓");
                statusView.setTextColor(Color.parseColor("#00FFAA"));
            }
        }
    }

    // ─────────────────────────────────────────
    //  RECOMMENDATION ENGINE
    // ─────────────────────────────────────────
    private String buildRecommendation() {

        StringBuilder sb   = new StringBuilder();
        StringBuilder bom  = new StringBuilder();
        int total          = 0;
        int step           = 1;
        boolean issueFound = false;

        // ── OVERALL STATUS ──
        sb.append("▓▓ CHEMSBURY WATER ANALYSIS REPORT ▓▓\n");
        sb.append("Ref. Standard: IS 10500:2012\n");
        sb.append(new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date()));
        sb.append("\n\n");

        // ── CHECK EACH PARAMETER ──
        sb.append("── ISSUES DETECTED ──\n");

        if (turbidity > LIM_TURBIDITY) {
            sb.append("⚠ Turbidity EXCEEDS limit (").append(fmt(turbidity))
                    .append(" NTU > 1.0 NTU)\n");
            issueFound = true;
        }
        if (ph > 0 && (ph < LIM_PH_LOW || ph > LIM_PH_HIGH)) {
            sb.append("⚠ pH OUT OF RANGE (").append(fmt(ph))
                    .append(", acceptable: 6.5–8.5)\n");
            issueFound = true;
        }
        if (hardness > LIM_HARDNESS) {
            sb.append("⚠ Hardness HIGH (").append(fmt(hardness))
                    .append(" mg/L > 200 mg/L)\n");
            issueFound = true;
        }
        if (tds > LIM_TDS) {
            sb.append("⚠ TDS HIGH (").append(fmt(tds))
                    .append(" ppm > 500 ppm)\n");
            issueFound = true;
        }
        if (iron > LIM_IRON) {
            sb.append("⚠ Iron HIGH (").append(fmt(iron))
                    .append(" mg/L > 0.3 mg/L)\n");
            issueFound = true;
        }
        if (chloride > LIM_CHLORIDE) {
            sb.append("⚠ Chloride HIGH (").append(fmt(chloride))
                    .append(" mg/L > 250 mg/L)\n");
            issueFound = true;
        }
        if (nitrate > LIM_NITRATE) {
            sb.append("⚠ Nitrate HIGH (").append(fmt(nitrate))
                    .append(" mg/L > 45 mg/L)\n");
            issueFound = true;
        }

        if (!issueFound) {
            sb.append("✓ All parameters within acceptable limits.\n");
        }

        sb.append("\n── RECOMMENDED FILTRATION SYSTEM ──\n\n");

        // ── STAGE 1: Pre-filter (always if turbidity > 5) ──
        if (turbidity > 5) {
            bom.append(step++).append(". Coarse Pre-filter (100 micron)\n");
            bom.append("   Removes large particles & sediment\n");
            bom.append("   Vessel: 10\" × 54\"  |  ₹2,500\n\n");
            total += 2500;
        }

        // ── STAGE 2: Multi-Grade Sand Filter ──
        if (turbidity > LIM_TURBIDITY) {
            // Vessel sizing: assume design flow 1000 LPH
            // Surface loading = 10 m/h → area = 0.1 m² → dia ≈ 350 mm (14")
            bom.append(step++).append(". Multi-Grade Sand Filter (MGF)\n");
            bom.append("   Media: Silica sand + pebbles (graded)\n");
            bom.append("   Vessel: 14\" Ø × 54\"  |  Sand: ~80 kg\n");
            bom.append("   Flow rate basis: 1000 LPH\n");
            bom.append("   Estimated cost: ₹5,500\n\n");
            total += 5500;
        }

        // ── STAGE 3: Iron Removal Filter ──
        if (iron > LIM_IRON) {
            bom.append(step++).append(". Iron Removal Filter (IRF)\n");
            bom.append("   Media: Birm / Greensand Plus\n");
            bom.append("   Vessel: 10\" Ø × 54\"  |  Media: ~20 kg\n");
            bom.append("   Removes dissolved & colloidal iron\n");
            bom.append("   Estimated cost: ₹8,000\n\n");
            total += 8000;
        }

        // ── STAGE 4: Activated Carbon Filter ──
        bom.append(step++).append(". Activated Carbon Filter (ACF)\n");
        bom.append("   Media: Coconut shell activated carbon\n");
        bom.append("   Removes chlorine, odour, organics\n");
        bom.append("   Vessel: 10\" Ø × 54\"  |  ₹3,000\n\n");
        total += 3000;

        // ── STAGE 5: Water Softener ──
        if (hardness > LIM_HARDNESS) {
            double hardnessToRemove = Math.max(0, hardness - 150); // target 150 mg/L
            bom.append(step++).append(". Water Softener (Ion Exchange)\n");
            bom.append("   Media: Strong acid cation resin\n");
            bom.append("   Hardness to remove: ~")
                    .append(String.format("%.0f", hardnessToRemove)).append(" mg/L\n");
            bom.append("   Salt consumption: ~1 kg NaCl / regen\n");
            bom.append("   Estimated cost: ₹12,000\n\n");
            total += 12000;
        }

        // ── STAGE 6: pH Correction ──
        if (ph > 0 && ph < LIM_PH_LOW) {
            bom.append(step++).append(". pH Correction Filter (Calcite / Limestone)\n");
            bom.append("   Raises pH naturally without chemicals\n");
            bom.append("   Target pH: 7.0–7.5\n");
            bom.append("   Estimated cost: ₹4,000\n\n");
            total += 4000;
        }
        if (ph > LIM_PH_HIGH) {
            bom.append(step++).append(". pH Dosing Unit (Acid)\n");
            bom.append("   Dilute acid dosing to lower pH\n");
            bom.append("   Estimated cost: ₹5,000\n\n");
            total += 5000;
        }

        // ── STAGE 7: RO System ──
        if (tds > LIM_TDS || chloride > LIM_CHLORIDE || nitrate > LIM_NITRATE) {
            bom.append(step++).append(". Reverse Osmosis (RO) System\n");
            bom.append("   Membrane: Thin Film Composite (TFC)\n");
            bom.append("   Removes TDS, chloride, nitrate, heavy metals\n");
            bom.append("   Rejection rate: ~95%\n");
            bom.append("   Capacity: 1000 LPH (based on input flow)\n");
            bom.append("   Estimated cost: ₹15,000\n\n");
            total += 15000;
        }

        // ── STAGE 8: UV Sterilizer (always) ──
        bom.append(step++).append(". UV Sterilizer (Disinfection)\n");
        bom.append("   Dose: 30 mJ/cm²  |  Flow: 1000 LPH\n");
        bom.append("   Eliminates bacteria & viruses\n");
        bom.append("   Estimated cost: ₹3,500\n\n");
        total += 3500;

        sb.append(bom);

        // ── TOTAL ──
        sb.append("─────────────────────────────────\n");
        sb.append("💰 TOTAL ESTIMATED COST: ₹")
                .append(String.format("%,d", total)).append("\n");
        sb.append("─────────────────────────────────\n\n");

        // ── VESSEL SIZING SUMMARY ──
        sb.append("── DESIGN BASIS ──\n");
        sb.append("Design Flow Rate : 1,000 LPH\n");
        sb.append("Source Type      : ")
                .append(tds > 500 ? "High TDS / Brackish" : "Potable / Municipal").append("\n");
        sb.append("Standard         : IS 10500:2012\n\n");

        sb.append("⚠ Final design subject to site survey.\n");
        sb.append("  Generated by Chemsbury v1.0");

        return sb.toString();
    }

    // ─────────────────────────────────────────
    //  PDF GENERATION (fixed double-write bug)
    // ─────────────────────────────────────────
    private void generatePDF(String recommendation) {
        try {
            PdfDocument pdf = new PdfDocument();
            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = pdf.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint titlePaint = new Paint();
            titlePaint.setTextSize(18);
            titlePaint.setFakeBoldText(true);
            titlePaint.setColor(Color.BLACK);

            Paint boldPaint = new Paint();
            boldPaint.setTextSize(13);
            boldPaint.setFakeBoldText(true);
            boldPaint.setColor(Color.BLACK);

            Paint normalPaint = new Paint();
            normalPaint.setTextSize(11);
            normalPaint.setColor(Color.DKGRAY);

            Paint linePaint = new Paint();
            linePaint.setColor(Color.LTGRAY);
            linePaint.setStrokeWidth(1);

            int x = 40, y = 50;

            // ── LOGO ──
            try {
                Bitmap logo = BitmapFactory.decodeResource(getResources(), R.drawable.logo);
                Bitmap scaled = Bitmap.createScaledBitmap(logo, 70, 70, true);
                canvas.drawBitmap(scaled, x, y, null);
            } catch (Exception ignored) {}

            // ── TITLE ──
            canvas.drawText("CHEMSBURY WATER ANALYSIS REPORT", x + 85, y + 25, titlePaint);
            canvas.drawText("Automated Filtration Design System", x + 85, y + 44, normalPaint);
            canvas.drawText("Standard: IS 10500:2012", x + 85, y + 60, normalPaint);
            y += 90;

            canvas.drawLine(x, y, 555, y, linePaint);
            y += 15;

            // ── METADATA ──
            String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
            canvas.drawText("Date   : " + date, x, y, normalPaint); y += 16;
            canvas.drawText("User   : " + (email != null ? email : "—"), x, y, normalPaint); y += 16;
            canvas.drawLine(x, y, 555, y, linePaint); y += 15;

            // ── PARAMETER TABLE ──
            canvas.drawText("WATER PARAMETERS", x, y, boldPaint); y += 18;

            String[] params = {
                    "Turbidity (NTU)", "pH Level", "Hardness (mg/L)",
                    "TDS (ppm)", "Iron (mg/L)", "Chloride (mg/L)", "Nitrate (mg/L)"
            };
            double[] vals = { turbidity, ph, hardness, tds, iron, chloride, nitrate };
            String[] limits = { "≤ 1.0", "6.5–8.5", "≤ 200", "≤ 500", "≤ 0.3", "≤ 250", "≤ 45" };

            for (int i = 0; i < params.length; i++) {
                String valStr   = vals[i] < 0 ? "Not detected" : fmt(vals[i]);
                String limitStr = limits[i];
                canvas.drawText(params[i], x, y, normalPaint);
                canvas.drawText(valStr,    x + 200, y, normalPaint);
                canvas.drawText(limitStr,  x + 320, y, normalPaint);
                y += 16;
            }

            y += 5;
            canvas.drawLine(x, y, 555, y, linePaint);
            y += 15;

            // ── RECOMMENDATION TEXT ──
            canvas.drawText("FILTRATION RECOMMENDATION & BOM", x, y, boldPaint);
            y += 18;

            for (String line : recommendation.split("\n")) {
                if (y > 800) break; // prevent overflow
                canvas.drawText(line, x, y, normalPaint);
                y += 15;
            }

            pdf.finishPage(page);

            // ── SAVE TO DOWNLOADS (Android 10+) ──
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                String fileName = "Chemsbury_Report_" +
                        new SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(new Date()) + ".pdf";
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        pdf.writeTo(out);
                    }
                    Toast.makeText(this, "✅ PDF saved to Downloads", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Failed to create PDF file", Toast.LENGTH_SHORT).show();
                }
            } else {
                java.io.File file = new java.io.File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "Chemsbury_Report.pdf");
                try (OutputStream out = new java.io.FileOutputStream(file)) {
                    pdf.writeTo(out);
                }
                Toast.makeText(this, "✅ PDF saved to Downloads", Toast.LENGTH_LONG).show();
            }

            pdf.close();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "PDF generation error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String fmt(double v) {
        if (v < 0) return "";
        return (v == Math.floor(v) && v < 1000)
                ? String.valueOf((int) v)
                : String.valueOf(v);
    }

    private double parse(String s) {
        try { return Double.parseDouble(s.trim()); }
        catch (Exception e) { return -1; }
    }
}