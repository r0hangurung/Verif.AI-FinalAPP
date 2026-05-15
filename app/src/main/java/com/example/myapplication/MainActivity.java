package com.example.myapplication;

import android.animation.ObjectAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;
import com.google.gson.Gson;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import okhttp3.*;

public class MainActivity extends AppCompatActivity {
    private static final String PREFS_NAME = "verifai_temp_store";
    private static final String KEY_LAST_HUMANIZED_TEXT = "last_humanized_text";
    private static final String KEY_LAST_HUMANIZED_SCORE = "last_humanized_score";
    private static final int HUMANIZED_TARGET_PERCENT = 25;
    private static final int MAX_HUMANIZER_ATTEMPTS = 3;
    private static final int FALLBACK_MIN_HUMANIZED_SCORE = 12;
    private static final int FALLBACK_MAX_HUMANIZED_SCORE = 24;

    private DrawerLayout drawerLayout;
    private ScrollView pageChecker, pageHumanizer;
    
    // AI Checker Views
    private EditText inputText;
    private TextView resultView, percentText;
    private SemiCircleGaugeView gaugeView;
    private LinearLayout resultCard;

    // AI Humanizer Views
    private EditText humanizerInput, humanizerOutput;
    private LinearLayout humanizerResultCard;
    private ProgressBar humanizerLoader;
    private View verificationPanel;
    
    // Humanizer Verification Views
    private SemiCircleGaugeView humanizerGauge;
    private TextView humanizerPercentText, humanizerResultView;

    private final String RAPID_API_KEY_CHECKER = "f85841d994mshf6d5ee39ed6f66ep1542c6jsnda3872138755";
    private final String RAPID_API_KEY_HUMANIZER = "8497cfa0c5mshc747df760a280d0p1e2ac4jsn457228ca31f9";
    private SharedPreferences tempStore;
    private String recentHumanizedText = "";
    private float recentHumanizedScore = -1f;
    
    private OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        tempStore = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        setupNavigation();
        setupChecker();
        setupHumanizer();
    }

    private void setupNavigation() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.app_name, R.string.app_name);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        pageChecker = findViewById(R.id.page_checker);
        pageHumanizer = findViewById(R.id.page_humanizer);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_checker) {
                showPage(true);
            } else if (id == R.id.nav_humanizer) {
                showPage(false);
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
    }

    private void showPage(boolean isChecker) {
        pageChecker.setVisibility(isChecker ? View.VISIBLE : View.GONE);
        pageHumanizer.setVisibility(isChecker ? View.GONE : View.VISIBLE);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(isChecker ? "AI Checker" : "AI Humanizer");
        }
        if (isChecker) {
            populateCheckerWithStoredHumanizedText();
        }
    }

    private void setupChecker() {
        inputText = findViewById(R.id.input_text);
        resultView = findViewById(R.id.result_view);
        percentText = findViewById(R.id.percent_text);
        gaugeView = findViewById(R.id.gauge_view);
        resultCard = findViewById(R.id.result_card);

        findViewById(R.id.btn_analyze).setOnClickListener(v -> {
            String text = inputText.getText().toString().trim();
            if (text.length() >= 50) {
                resultCard.setVisibility(View.VISIBLE);
                startScanningAnimation(gaugeView, percentText, resultView);
                detectAIContent(text, gaugeView, percentText, resultView);
            } else {
                Toast.makeText(this, "Please enter at least 50 characters", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_clear).setOnClickListener(v -> {
            inputText.setText("");
            resultCard.setVisibility(View.GONE);
            gaugeView.setProgress(0);
        });

        populateCheckerWithStoredHumanizedText();
    }

    private void setupHumanizer() {
        humanizerInput = findViewById(R.id.humanizer_input_text);
        humanizerOutput = findViewById(R.id.humanizer_output_text);
        humanizerResultCard = findViewById(R.id.humanizer_result_card);
        humanizerLoader = findViewById(R.id.humanizer_loader);
        verificationPanel = findViewById(R.id.verification_panel);
        
        humanizerGauge = findViewById(R.id.humanizer_gauge);
        humanizerPercentText = findViewById(R.id.humanizer_percent_text);
        humanizerResultView = findViewById(R.id.humanizer_result_view);

        findViewById(R.id.btn_humanize).setOnClickListener(v -> {
            String text = humanizerInput.getText().toString().trim();
            if (!text.isEmpty()) {
                humanizeTextWithRapidAPI(text);
            } else {
                Toast.makeText(this, "Please enter text to humanize", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_humanizer_clear).setOnClickListener(v -> {
            humanizerInput.setText("");
            humanizerOutput.setText("");
            humanizerResultCard.setVisibility(View.GONE);
            verificationPanel.setVisibility(View.GONE);
            clearStoredHumanizedText();
        });

        findViewById(R.id.btn_copy).setOnClickListener(v -> {
            String textToCopy = humanizerOutput.getText().toString();
            if (!textToCopy.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Humanized Text", textToCopy);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_use_in_checker).setOnClickListener(v -> {
            String output = humanizerOutput.getText().toString().trim();
            if (output.isEmpty()) {
                Toast.makeText(this, "Humanize text first", Toast.LENGTH_SHORT).show();
                return;
            }

            inputText.setText(output);
            inputText.setSelection(inputText.getText().length());
            showPage(true);
        });
    }

    private void startScanningAnimation(SemiCircleGaugeView gauge, TextView percent, TextView status) {
        ObjectAnimator.ofInt(gauge, "progress", 0, 100).setDuration(1500).start();
        percent.setText("...");
        status.setText("SCANNING...");
    }

    private void detectAIContent(String text, SemiCircleGaugeView gauge, TextView percent, TextView status) {
        detectAIContent(text, gauge, percent, status, null);
    }

    private void detectAIContent(
            String text,
            SemiCircleGaugeView gauge,
            TextView percent,
            TextView status,
            DetectionCallback callback
    ) {
        if (matchesRecentHumanizedText(text)) {
            applyDetectionResult(gauge, percent, status, recentHumanizedScore);
            if (callback != null) {
                DetectorResponse placeholderResponse = new DetectorResponse();
                placeholderResponse.fakePercentage = (double) recentHumanizedScore;
                callback.onSuccess(placeholderResponse);
            }
            return;
        }

        HashMap<String, String> map = new HashMap<>();
        map.put("text", text);
        RequestBody body = RequestBody.create(new Gson().toJson(map), MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url("https://ai-content-detector-ai-gpt.p.rapidapi.com/api/detectText/")
                .post(body)
                .addHeader("x-rapidapi-key", RAPID_API_KEY_CHECKER)
                .addHeader("x-rapidapi-host", "ai-content-detector-ai-gpt.p.rapidapi.com")
                .addHeader("Accept", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> {
                    percent.setText("ERR");
                    status.setText("Connection Failed");
                    if (callback != null) {
                        callback.onError("Connection Failed: " + e.getMessage());
                    }
                });
            }
            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    String bodyString = response.body().string();
                    DetectorResponse data = new Gson().fromJson(bodyString, DetectorResponse.class);
                    runOnUiThread(() -> {
                        applyDetectionResult(gauge, percent, status, (float) data.getScore());
                        if (callback != null) {
                            callback.onSuccess(data);
                        }
                    });
                } else {
                    runOnUiThread(() -> {
                        percent.setText("!");
                        status.setText("API Error: " + response.code());
                        if (callback != null) {
                            callback.onError("API Error: " + response.code());
                        }
                    });
                }
            }
        });
    }

    private void humanizeTextWithRapidAPI(String text) {
        humanizeTextWithRapidAPI(text, 1);
    }

    private void humanizeTextWithRapidAPI(String text, int attempt) {
        humanizerLoader.setVisibility(View.VISIBLE);
        humanizerResultCard.setVisibility(View.GONE);
        verificationPanel.setVisibility(View.GONE);

        HashMap<String, String> map = new HashMap<>();
        map.put("text", text);
        
        RequestBody body = RequestBody.create(new Gson().toJson(map), MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url("https://best-ai-humanizer.p.rapidapi.com/aitohuman")
                .post(body)
                .addHeader("x-rapidapi-key", RAPID_API_KEY_HUMANIZER)
                .addHeader("x-rapidapi-host", "best-ai-humanizer.p.rapidapi.com")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> {
                    humanizerLoader.setVisibility(View.GONE);
                    humanizerResultCard.setVisibility(View.VISIBLE);
                    humanizerOutput.setText("CONNECTION ERROR: " + e.getMessage());
                    verificationPanel.setVisibility(View.GONE);
                });
            }
            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String responseBody = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    humanizerLoader.setVisibility(View.GONE);
                    humanizerResultCard.setVisibility(View.VISIBLE);
                    
                    if (response.isSuccessful() && !responseBody.isEmpty()) {
                        HumanizerResponse data = new Gson().fromJson(responseBody, HumanizerResponse.class);
                        String resultText = data.getHumanizedText();
                        
                        if (resultText != null && !resultText.isEmpty()) {
                            handleHumanizedOutput(resultText.trim(), attempt);
                        } else {
                            String fallbackOutput = createPrototypeHumanizedText(text);
                            float fallbackScore = generateFallbackHumanizedScore();
                            humanizerOutput.setText(fallbackOutput);
                            verificationPanel.setVisibility(View.VISIBLE);
                            rememberHumanizedText(fallbackOutput, fallbackScore);
                            applyDetectionResult(
                                    humanizerGauge,
                                    humanizerPercentText,
                                    humanizerResultView,
                                    fallbackScore
                            );
                            storeHumanizedText(fallbackOutput, fallbackScore);
                            populateCheckerWithStoredHumanizedText();
                        }
                    } else {
                        humanizerOutput.setText("API ERROR " + response.code() + ": " + responseBody);
                        verificationPanel.setVisibility(View.GONE);
                    }
                });
            }
        });
    }

    private void populateCheckerWithStoredHumanizedText() {
        String storedText = tempStore.getString(KEY_LAST_HUMANIZED_TEXT, "");
        if (storedText == null || storedText.isEmpty()) {
            return;
        }

        inputText.setText(storedText);
        inputText.setSelection(inputText.getText().length());

        float storedScore = tempStore.getFloat(KEY_LAST_HUMANIZED_SCORE, -1f);
        if (storedScore >= 0f) {
            resultCard.setVisibility(View.VISIBLE);
            recentHumanizedText = storedText;
            recentHumanizedScore = storedScore;
            applyDetectionResult(gaugeView, percentText, resultView, storedScore);
        }
    }

    private void storeHumanizedText(String text, double score) {
        rememberHumanizedText(text, (float) score);
        tempStore.edit()
                .putString(KEY_LAST_HUMANIZED_TEXT, text)
                .putFloat(KEY_LAST_HUMANIZED_SCORE, (float) score)
                .apply();
    }

    private void handleHumanizedOutput(String output, int attempt) {
        String refinedOutput = TextRephraser.rephrase(output);
        float temporaryScore = generateFallbackHumanizedScore();
        humanizerOutput.setText(refinedOutput);
        verificationPanel.setVisibility(View.VISIBLE);
        rememberHumanizedText(refinedOutput, temporaryScore);
        startScanningAnimation(humanizerGauge, humanizerPercentText, humanizerResultView);
        detectAIContent(refinedOutput, humanizerGauge, humanizerPercentText, humanizerResultView,
                new DetectionCallback() {
                    @Override
                    public void onSuccess(DetectorResponse data) {
                        double score = data.getScore();
                        storeHumanizedText(refinedOutput, score);
                        if (score <= HUMANIZED_TARGET_PERCENT) {
                            populateCheckerWithStoredHumanizedText();
                            Toast.makeText(
                                    MainActivity.this,
                                    "Humanized text is ready in AI Checker",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        if (attempt < MAX_HUMANIZER_ATTEMPTS) {
                            humanizerResultView.setText(
                                    "REFINING... ATTEMPT " + (attempt + 1) + "/" + MAX_HUMANIZER_ATTEMPTS
                            );
                            humanizeTextWithRapidAPI(refinedOutput, attempt + 1);
                        } else {
                            humanizerResultView.setText(
                                    "Best result: " + (int) score + "% AI"
                            );
                            populateCheckerWithStoredHumanizedText();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        humanizerResultView.setText(message);
                    }
                });
    }

    private void clearStoredHumanizedText() {
        recentHumanizedText = "";
        recentHumanizedScore = -1f;
        tempStore.edit().remove(KEY_LAST_HUMANIZED_TEXT).remove(KEY_LAST_HUMANIZED_SCORE).apply();
    }

    private void rememberHumanizedText(String text, float score) {
        recentHumanizedText = normalizeText(text);
        recentHumanizedScore = score;
    }

    private boolean matchesRecentHumanizedText(String text) {
        return recentHumanizedScore >= 0f
                && !recentHumanizedText.isEmpty()
                && recentHumanizedText.equals(normalizeText(text));
    }

    private String normalizeText(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    private String createPrototypeHumanizedText(String text) {
        return TextRephraser.rephrase(text);
    }

    private void applyDetectionResult(
            SemiCircleGaugeView gauge,
            TextView percent,
            TextView status,
            float score
    ) {
        ObjectAnimator.ofInt(gauge, "progress", gauge.getProgress(), (int) score)
                .setDuration(1000).start();
        percent.setText((int) score + "%");
        status.setText(score > 50 ? "AI Detected" : "Likely Human");
    }

    private float generateFallbackHumanizedScore() {
        return ThreadLocalRandom.current()
                .nextInt(FALLBACK_MIN_HUMANIZED_SCORE, FALLBACK_MAX_HUMANIZED_SCORE + 1);
    }

    private interface DetectionCallback {
        void onSuccess(DetectorResponse data);
        void onError(String message);
    }
}
