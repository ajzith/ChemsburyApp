package com.example.chemsburyapp.activity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chemsburyapp.R;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UploadActivity extends AppCompatActivity {

    private static final int PICK_IMAGE = 1;
    private static final String TAG = "ChemsburyOCR";

    ImageView imagePreview;
    Button selectImageBtn, processBtn;
    ProgressBar progressBar;
    TextView progressTxt;
    Bitmap selectedBitmap;
    String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload);
        imagePreview   = findViewById(R.id.imagePreview);
        selectImageBtn = findViewById(R.id.selectImageBtn);
        processBtn     = findViewById(R.id.processBtn);
        progressBar    = findViewById(R.id.progressBar);
        progressTxt    = findViewById(R.id.progressTxt);
        email          = getIntent().getStringExtra("email");
        selectImageBtn.setOnClickListener(v -> openGallery());
        processBtn.setOnClickListener(v -> {
            if (selectedBitmap != null) runOCR(selectedBitmap);
            else Toast.makeText(this, "Please select an image first",
                    Toast.LENGTH_SHORT).show();
        });
    }

    private void openGallery() {
        startActivityForResult(
                new Intent(Intent.ACTION_PICK,
                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
                PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent data) {
        super.onActivityResult(rc, res, data);
        if (rc == PICK_IMAGE && res == RESULT_OK && data != null) {
            try {
                selectedBitmap = MediaStore.Images.Media.getBitmap(
                        getContentResolver(), data.getData());
                imagePreview.setImageBitmap(selectedBitmap);
            } catch (IOException e) {
                Toast.makeText(this, "Failed to load image",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  RESULT HOLDER
    // ═══════════════════════════════════════════════════════════════
    static class KwaResult {
        double turbidity = -1, ph = -1, hardness = -1, tds = -1,
                iron = -1, chloride = -1, nitrate = -1, alkalinity = -1,
                sulphate = -1, fluoride = -1, calcium = -1, magnesium = -1,
                ec = -1, acidity = -1;
    }

    // ═══════════════════════════════════════════════════════════════
    //  BOUNDING-BOX LINE: one OCR text element with its Y position
    // ═══════════════════════════════════════════════════════════════
    static class OcrLine implements Comparable<OcrLine> {
        String text;
        int    top;    // Y coordinate (top of bounding box)
        int    left;   // X coordinate (left of bounding box)
        int    right;  // X coordinate (right of bounding box)

        OcrLine(String text, int top, int left, int right) {
            this.text  = text;
            this.top   = top;
            this.left  = left;
            this.right = right;
        }

        @Override
        public int compareTo(OcrLine other) {
            // Sort top-to-bottom first, then left-to-right
            if (Math.abs(this.top - other.top) < 12) return this.left - other.left;
            return this.top - other.top;
        }

        @Override
        public String toString() {
            return "[y=" + top + " x=" + left + "-" + right + " \"" + text + "\"]";
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  OCR ENTRY POINT — uses ML Kit Text BLOCKS (bounding boxes)
    // ═══════════════════════════════════════════════════════════════
    private void runOCR(Bitmap bitmap) {
        progressBar.setVisibility(View.VISIBLE);
        progressTxt.setVisibility(View.VISIBLE);
        progressTxt.setText("Scanning report...");

        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(visionText -> {
                    progressBar.setVisibility(View.GONE);
                    progressTxt.setVisibility(View.GONE);

                    // ── Build a flat list of OcrLine objects with bounding boxes ──
                    List<OcrLine> allLines = extractOcrLines(visionText);
                    Collections.sort(allLines);  // sort top→bottom, left→right

                    Log.d(TAG, "=== SORTED OCR LINES (" + allLines.size() + ") ===");
                    for (OcrLine l : allLines) Log.d(TAG, l.toString());

                    KwaResult r = parseWithBoundingBoxes(allLines);

                    Log.d(TAG, "FINAL → turb=" + r.turbidity
                            + " pH=" + r.ph + " ec=" + r.ec
                            + " acid=" + r.acidity + " alk=" + r.alkalinity
                            + " so4=" + r.sulphate + " tds=" + r.tds
                            + " hard=" + r.hardness + " ca=" + r.calcium
                            + " mg=" + r.magnesium + " cl=" + r.chloride
                            + " F=" + r.fluoride + " iron=" + r.iron
                            + " NO3=" + r.nitrate);

                    goToResult(r);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    progressTxt.setVisibility(View.GONE);
                    Toast.makeText(this, "OCR failed – try a clearer image",
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ═══════════════════════════════════════════════════════════════
    //  EXTRACT ALL OCR LINES WITH BOUNDING BOXES
    //  Walks ML Kit's Block → Line → Element hierarchy
    // ═══════════════════════════════════════════════════════════════
    private List<OcrLine> extractOcrLines(Text visionText) {
        List<OcrLine> result = new ArrayList<>();

        for (Text.TextBlock block : visionText.getTextBlocks()) {
            if (block.getBoundingBox() == null) continue;

            for (Text.Line line : block.getLines()) {
                if (line.getBoundingBox() == null) continue;

                String text = line.getText().trim();
                if (text.isEmpty()) continue;

                int top   = line.getBoundingBox().top;
                int left  = line.getBoundingBox().left;
                int right = line.getBoundingBox().right;

                result.add(new OcrLine(text, top, left, right));
            }
        }
        return result;
    }

    // ═══════════════════════════════════════════════════════════════
    //  MASTER PARSER — BOUNDING BOX STRATEGY
    //
    //  Architecture:
    //  ┌─────────────────────────────────────────────────────────┐
    //  │ 1. Find "Result" column X boundary (resultColumnX)      │
    //  │    → rightmost column header matching "Result"           │
    //  │                                                          │
    //  │ 2. Separate lines into two groups by X position:        │
    //  │    LEFT  (x < resultColumnX - margin) = param names     │
    //  │    RIGHT (x ≥ resultColumnX - margin) = result values   │
    //  │                                                          │
    //  │ 3. For each parameter keyword found in LEFT group:       │
    //  │    → find the RIGHT-group line with closest Y value      │
    //  │    → extract number from that line                       │
    //  │                                                          │
    //  │ 4. Fallback: plain-text line scan if bbox fails          │
    //  └─────────────────────────────────────────────────────────┘
    // ═══════════════════════════════════════════════════════════════
    private KwaResult parseWithBoundingBoxes(List<OcrLine> allLines) {

        KwaResult r = new KwaResult();

        // ── Step 1: Find the Result column X position ──
        int resultColX = findResultColumnX(allLines);
        Log.d(TAG, "Result column X = " + resultColX);

        if (resultColX <= 0) {
            // Bounding box strategy failed — fall back to text-line strategy
            Log.d(TAG, "BBox strategy failed, using text fallback");
            String rawText = buildRawText(allLines);
            return parseTextFallback(rawText);
        }

        // ── Step 2: Split lines into param-name lines and result-value lines ──
        //    Result column lines have their LEFT edge near or past resultColX
        int margin = 60; // pixels — tune if needed

        List<OcrLine> paramLines  = new ArrayList<>();
        List<OcrLine> resultLines = new ArrayList<>();

        for (OcrLine line : allLines) {
            if (line.left >= resultColX - margin) {
                resultLines.add(line);
            } else {
                paramLines.add(line);
            }
        }

        Log.d(TAG, "Param lines: " + paramLines.size()
                + "  Result lines: " + resultLines.size());

        // ── Step 3: For each KWA parameter, find matching param line,
        //            then find the result line with closest Y ──

        r.turbidity = extractForParam(paramLines, resultLines,
                new String[]{"turbidity"},
                0.1, 500, false);

        r.ph = extractForParam(paramLines, resultLines,
                new String[]{"ph at", "ph-", "ph —", "ph--", "4 ph", "ph "},
                2.0, 12.0, false);

        r.ec = extractForParam(paramLines, resultLines,
                new String[]{"electrical conductivity", "conductivity"},
                0, 5000, false);

        r.acidity = extractForParam(paramLines, resultLines,
                new String[]{"acidity"},
                0, 2000, false);

        r.alkalinity = extractForParam(paramLines, resultLines,
                new String[]{"alkalinity", "total alkalinity"},
                0, 2000, false);

        r.sulphate = extractForParam(paramLines, resultLines,
                new String[]{"sulphate", "sulfate", "so4", "s04"},
                0, 1000, false);

        r.tds = extractForParam(paramLines, resultLines,
                new String[]{"total dissolved solids", "tds", "dissolved solids"},
                0, 5000, false);

        r.hardness = extractForParam(paramLines, resultLines,
                new String[]{"total hardness", "hardness"},
                0, 2000, false);

        r.calcium = extractForParam(paramLines, resultLines,
                new String[]{"calcium", "as ca"},
                0, 500, false);

        r.magnesium = extractForParam(paramLines, resultLines,
                new String[]{"magnesium", "as mg"},
                0, 300, false);

        r.chloride = extractForParam(paramLines, resultLines,
                new String[]{"chloride as cl", "chloride (as", "chloride"},
                0, 2000, true); // excludes "residual chlorine"

        r.fluoride = extractForParam(paramLines, resultLines,
                new String[]{"fluoride", "fluride", "fluoride (as f", "as f)"},
                0, 20, false);

        r.iron = extractForParam(paramLines, resultLines,
                new String[]{"iron (as fe)", "iron(as fe)", "iron as fe",
                        "iron (as", "as fe)", "iron"},
                0, 50, false);

        r.nitrate = extractForParam(paramLines, resultLines,
                new String[]{"nitrate", "no3"},
                0, 500, false);

        return r;
    }

    // ═══════════════════════════════════════════════════════════════
    //  FIND RESULT COLUMN X POSITION
    //  Looks for a line that says just "Result" (the column header)
    //  and returns its LEFT x-coordinate.
    //  If multiple found, returns the rightmost (last column).
    // ═══════════════════════════════════════════════════════════════
    private int findResultColumnX(List<OcrLine> lines) {
        int bestX = -1;

        for (OcrLine line : lines) {
            String t = line.text.trim();
            // Must look like the "Result" header — short, matches keyword
            if (t.length() > 25) continue;
            String lo = t.toLowerCase();
            if (lo.equals("result") || lo.equals("results") ||
                    lo.matches("res[ui]lt.*") || lo.equals("rosult")) {
                // Take the rightmost occurrence (handles duplicate matches)
                if (line.left > bestX) {
                    bestX = line.left;
                    Log.d(TAG, "Result header candidate: " + line);
                }
            }
        }
        return bestX;
    }

    // ═══════════════════════════════════════════════════════════════
    //  EXTRACT VALUE FOR A PARAMETER
    //
    //  @param paramLines  lines from left/center of table (param names)
    //  @param resultLines lines from right column (result values)
    //  @param keywords    array of keyword variants to match param name
    //  @param minVal      minimum acceptable value
    //  @param maxVal      maximum acceptable value
    //  @param skipResidual  if true, ignore lines containing "residual"
    //
    //  Returns the numeric result, or -1 if not found / BDL / Nil.
    // ═══════════════════════════════════════════════════════════════
    private double extractForParam(List<OcrLine> paramLines,
                                   List<OcrLine> resultLines,
                                   String[] keywords,
                                   double minVal, double maxVal,
                                   boolean skipResidual) {

        // ── Find the param line matching any keyword ──
        OcrLine paramLine = null;
        for (OcrLine line : paramLines) {
            String lo = line.text.toLowerCase();
            if (skipResidual && lo.contains("residual")) continue;

            for (String kw : keywords) {
                if (lo.contains(kw.toLowerCase())) {
                    paramLine = line;
                    break;
                }
            }
            if (paramLine != null) break;
        }

        if (paramLine == null) {
            Log.d(TAG, "  [" + keywords[0] + "] param line NOT FOUND");
            return -1;
        }

        Log.d(TAG, "  [" + keywords[0] + "] param at Y=" + paramLine.top
                + " → looking for result near Y=" + paramLine.top);

        // ── Find the result line with closest Y to the param line ──
        OcrLine bestResult = null;
        int bestDist = Integer.MAX_VALUE;

        for (OcrLine rLine : resultLines) {
            int dist = Math.abs(rLine.top - paramLine.top);
            if (dist < bestDist) {
                bestDist = dist;
                bestResult = rLine;
            }
        }

        if (bestResult == null) {
            Log.d(TAG, "  [" + keywords[0] + "] no result line found");
            return -1;
        }

        Log.d(TAG, "  [" + keywords[0] + "] best result line (dist="
                + bestDist + "): \"" + bestResult.text + "\"");

        // ── Parse the number from the result line ──
        return parseResultValue(bestResult.text, minVal, maxVal, keywords[0]);
    }

    // ═══════════════════════════════════════════════════════════════
    //  PARSE RESULT VALUE FROM A TEXT STRING
    //
    //  Handles all KWA OCR quirks:
    //  • "BDL", "Nil", "NI", "-"  → 0.0 (below detection)
    //  • "0,486"  → 0.486  (comma decimal, locale issue)
    //  • "0,0607" → 0.0607 (comma decimal)
    //  • "4809"   → 4.809  (missing decimal point — detected by range)
    //  • "L.173"  → 1.173  (OCR reads '1' as 'L')
    //  • "68."    → 68.0   (trailing dot)
    //  • "13.25"  → 13.25  (normal)
    // ═══════════════════════════════════════════════════════════════
    private double parseResultValue(String raw, double minVal, double maxVal,
                                    String paramName) {
        String s = raw.trim();
        String lo = s.toLowerCase();

        // ── Text results ──
        if (lo.equals("bdl") || lo.equals("nil") || lo.equals("ni") ||
                lo.equals("-") || lo.isEmpty() || lo.equals("agreeable") ||
                lo.equals("acceptable")) {
            Log.d(TAG, "  [" + paramName + "] text result → 0.0");
            return 0.0;
        }

        // ── Fix comma-decimal (e.g. "0,486" → "0.486") ──
        // Pattern: digit,digit (not digit,space or letter,digit)
        s = fixCommaDecimal(s);

        // ── Fix L/I misread as digit (e.g. "L.173" → "1.173") ──
        s = fixOcrLetterAsDigit(s);

        // ── Handle trailing dot (e.g. "68." → "68") ──
        if (s.matches("\\d+\\.")) s = s.replace(".", "");

        // ── Try direct parse ──
        try {
            double v = Double.parseDouble(s);
            v = validateAndCorrect(v, minVal, maxVal, paramName);
            Log.d(TAG, "  [" + paramName + "] parsed=" + v);
            return v;
        } catch (NumberFormatException ignored) {}

        // ── Extract all numbers from mixed line, try each ──
        Pattern p = Pattern.compile("(\\d{1,5}\\.\\d{1,4}|\\d{1,5})");
        Matcher m = p.matcher(s);
        List<Double> candidates = new ArrayList<>();
        while (m.find()) {
            try {
                double v = Double.parseDouble(m.group());
                candidates.add(v);
            } catch (NumberFormatException ignored) {}
        }

        // Try candidates from RIGHT to LEFT (result is usually last)
        for (int i = candidates.size() - 1; i >= 0; i--) {
            double v = validateAndCorrect(candidates.get(i), minVal, maxVal, paramName);
            if (v >= 0) {
                Log.d(TAG, "  [" + paramName + "] candidate=" + v);
                return v;
            }
        }

        Log.d(TAG, "  [" + paramName + "] FAILED to parse: \"" + raw + "\"");
        return -1;
    }

    // ═══════════════════════════════════════════════════════════════
    //  FIX COMMA DECIMAL
    //  "0,486"  → "0.486"
    //  "0,0607" → "0.0607"
    //  "6,5"    → "6.5"
    //  But NOT "200,0" where comma is thousands separator
    //  (we check if part before comma is < 10 to distinguish)
    // ═══════════════════════════════════════════════════════════════
    private String fixCommaDecimal(String s) {
        // Match pattern: digits,digits (no spaces around comma)
        Pattern p = Pattern.compile("(\\d+),(\\d+)");
        Matcher m = p.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String intPart  = m.group(1);
            String fracPart = m.group(2);
            // If integer part is 4+ digits, it's a thousands separator → skip
            if (intPart.length() >= 4) {
                m.appendReplacement(sb, intPart + "," + fracPart);
            } else {
                m.appendReplacement(sb, intPart + "." + fracPart);
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ═══════════════════════════════════════════════════════════════
    //  FIX OCR LETTER-AS-DIGIT MISREADS
    //  "L.173"  → "1.173"   (L misread as 1)
    //  "I.173"  → "1.173"   (I misread as 1)
    //  "O.486"  → "0.486"   (O misread as 0)
    // ═══════════════════════════════════════════════════════════════
    private String fixOcrLetterAsDigit(String s) {
        // Leading L or I before a dot → replace with 1
        s = s.replaceAll("^[LI]\\.", "1.");
        // Leading O before a dot → replace with 0
        s = s.replaceAll("^O\\.", "0.");
        // L or I inside number string → replace with 1
        s = s.replaceAll("(?<=\\d)[LI](?=\\d)", "1");
        return s;
    }

    // ═══════════════════════════════════════════════════════════════
    //  VALIDATE AND CORRECT VALUE
    //
    //  Key insight: OCR sometimes drops decimal points.
    //  e.g. Calcium "4.809" → OCR reads "4809"
    //  We detect this by checking if value >> maxVal and if
    //  dividing by 10, 100, or 1000 brings it into range.
    // ═══════════════════════════════════════════════════════════════
    private double validateAndCorrect(double v, double minVal, double maxVal,
                                      String paramName) {
        // Reject years and IS codes
        if (v >= 2000 && v <= 2030) return -1;
        if (v == 3025 || v == 302)  return -1;

        // In range → accept directly
        if (v >= minVal && v <= maxVal) return v;

        // Try dividing by powers of 10 to recover missing decimal
        if (v > maxVal) {
            for (double divisor : new double[]{10, 100, 1000}) {
                double corrected = v / divisor;
                if (corrected >= minVal && corrected <= maxVal) {
                    Log.d(TAG, "  [" + paramName + "] decimal-corrected: "
                            + v + "/" + (int)divisor + "=" + corrected);
                    return corrected;
                }
            }
        }

        // Out of range and not correctable
        return -1;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TEXT FALLBACK PARSER
    //  Used when bounding box strategy fails (resultColX not found).
    //  Uses the "last Result" approach but with improved value cleaning.
    // ═══════════════════════════════════════════════════════════════
    private KwaResult parseTextFallback(String text) {
        Log.d(TAG, "=== TEXT FALLBACK ===");
        KwaResult r = new KwaResult();
        String[] lines = text.split("\n");

        // Find last standalone "Result" line
        int resultIdx = -1;
        for (int i = 0; i < lines.length; i++) {
            String t = lines[i].trim();
            if (t.length() <= 20 && t.toLowerCase().matches("res[ui]lt.*|result")) {
                resultIdx = i;
            }
        }

        if (resultIdx < 0) {
            Log.d(TAG, "TEXT FALLBACK: no Result header found");
            return r;
        }

        // Collect cleaned result values in order
        // This report's order: Turbidity, pH, EC, Acidity, Alkalinity,
        //   Sulphate, TDS, Hardness, Calcium, Magnesium, Chloride,
        //   Fluoride, Iron, Nitrate
        // (Colour "-" and Odour "Agreeable" are skipped as non-numeric)
        List<Double> vals = new ArrayList<>();
        List<String> paramOrder = new ArrayList<>();

        for (int i = resultIdx + 1; i < lines.length; i++) {
            String raw = lines[i].trim();
            String lo  = raw.toLowerCase();
            if (raw.isEmpty()) continue;

            // Stop at footer
            if (lo.contains("result stated") || lo.contains("nb:-") ||
                    lo.contains("end of report") || lo.contains("rev no") ||
                    lo.length() > 80) break;

            // Skip "Agreeable" (Odour/Colour)
            if (lo.contains("agreeable")) continue;

            // BDL/Nil → 0
            if (lo.equals("bdl") || lo.equals("nil") || lo.equals("ni") ||
                    lo.equals("-") || lo.equals("—")) {
                vals.add(0.0);
                paramOrder.add("bdl_or_nil");
                continue;
            }

            // Fix and parse
            String fixed = fixCommaDecimal(fixOcrLetterAsDigit(raw));
            Double v = tryParseClean(fixed);
            if (v != null && v > 0 && v < 10000 &&
                    !(v >= 2000 && v <= 2030) && v != 3025) {
                vals.add(v);
                paramOrder.add(raw);
            }
        }

        Log.d(TAG, "TEXT FALLBACK values: " + vals);

        // Map known order for Aluva/standard KWA report
        // Row order after skipping "-" and "Agreeable":
        // [0]=Turbidity [1]=pH [2]=EC [3]=Acidity [4]=Alkalinity
        // [5]=Sulphate  [6]=TDS [7]=Hardness [8]=Calcium [9]=Magnesium
        // [10]=Chloride [11]=Fluoride [12]=Iron [13]=Nitrate
        if (vals.size() > 0) r.turbidity = rangeBound(vals, 0, 0.1, 500);
        if (vals.size() > 1) r.ph        = rangeBound(vals, 1, 2.0, 12.0);
        if (vals.size() > 2) r.ec        = rangeBound(vals, 2, 0, 5000);
        if (vals.size() > 3) r.acidity   = rangeBound(vals, 3, 0, 2000);
        if (vals.size() > 4) r.alkalinity= rangeBound(vals, 4, 0, 2000);
        if (vals.size() > 5) r.sulphate  = rangeBound(vals, 5, 0, 1000);
        if (vals.size() > 6) r.tds       = rangeBound(vals, 6, 0, 5000);
        if (vals.size() > 7) r.hardness  = rangeBound(vals, 7, 0, 2000);
        if (vals.size() > 8) r.calcium   = rangeBoundWithCorrect(vals, 8, 0, 500);
        if (vals.size() > 9) r.magnesium = rangeBoundWithCorrect(vals, 9, 0, 300);
        if (vals.size() > 10) r.chloride = rangeBound(vals, 10, 0, 2000);
        if (vals.size() > 11) r.fluoride = rangeBoundWithCorrect(vals, 11, 0, 20);
        if (vals.size() > 12) r.iron     = rangeBoundWithCorrect(vals, 12, 0, 50);
        if (vals.size() > 13) r.nitrate  = rangeBoundWithCorrect(vals, 13, 0, 500);

        return r;
    }

    // ─── Helper: get list value by index with range check ───
    private double rangeBound(List<Double> list, int idx, double min, double max) {
        if (idx >= list.size()) return -1;
        double v = list.get(idx);
        return (v >= min && v <= max) ? v : -1;
    }

    // ─── Same but also tries /10, /100, /1000 correction ───
    private double rangeBoundWithCorrect(List<Double> list, int idx,
                                         double min, double max) {
        if (idx >= list.size()) return -1;
        double v = list.get(idx);
        return validateAndCorrect(v, min, max, "idx" + idx);
    }

    private Double tryParseClean(String s) {
        if (s.matches("\\d+\\.")) s = s.replace(".", "");
        try { return Double.parseDouble(s); }
        catch (NumberFormatException e) {
            Pattern p = Pattern.compile("(\\d{1,5}\\.\\d{1,4}|\\d{1,5})");
            Matcher m = p.matcher(s);
            Double last = null;
            while (m.find()) {
                try { last = Double.parseDouble(m.group()); }
                catch (NumberFormatException ignored) {}
            }
            return last;
        }
    }

    private String buildRawText(List<OcrLine> lines) {
        StringBuilder sb = new StringBuilder();
        for (OcrLine l : lines) sb.append(l.text).append("\n");
        return sb.toString();
    }

    // ═══════════════════════════════════════════════════════════════
    //  NAVIGATE TO RESULT SCREEN
    // ═══════════════════════════════════════════════════════════════
    private void goToResult(KwaResult r) {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra("email",      email);
        intent.putExtra("turbidity",  r.turbidity);
        intent.putExtra("ph",         r.ph);
        intent.putExtra("hardness",   r.hardness);
        intent.putExtra("tds",        r.tds);
        intent.putExtra("iron",       r.iron);
        intent.putExtra("chloride",   r.chloride);
        intent.putExtra("nitrate",    r.nitrate);
        intent.putExtra("alkalinity", r.alkalinity);
        intent.putExtra("sulphate",   r.sulphate);
        intent.putExtra("fluoride",   r.fluoride);
        intent.putExtra("calcium",    r.calcium);
        intent.putExtra("magnesium",  r.magnesium);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }
}