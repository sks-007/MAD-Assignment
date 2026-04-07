package com.example.currencyconverter;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import org.json.JSONObject;
import java.text.DecimalFormat;

public class MainActivity extends AppCompatActivity {

    private TextView amountText, currencyPill, lastUpdatedText;
    private TextView inrResult, eurResult, jpyResult, usdResultBottom;
    private TextView inrRateText, eurRateText, jpyRateText, usdRateBottom;
    private View converterPage, settingsPage;

    private final DecimalFormat df = new DecimalFormat("#,###.00");
    private double currentAmount = 1000.0;
    private String currentBaseCurrency = "USD";
    private final String[] currencies = {"USD", "INR", "EUR", "JPY"};
    
    private double inrPerBase = 83.0, eurPerBase = 0.94, jpyPerBase = 150.0, usdPerBase = 1.0;
    private final String API_KEY = "fd0f659213e753f2a45a9ff9";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Set light theme as default before super.onCreate
        if (AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_UNSPECIFIED) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind Views
        amountText = findViewById(R.id.amountText);
        currencyPill = findViewById(R.id.currencyPill);
        lastUpdatedText = findViewById(R.id.lastUpdatedText);
        inrResult = findViewById(R.id.inrResult);
        eurResult = findViewById(R.id.eurResult);
        jpyResult = findViewById(R.id.jpyResult);
        usdResultBottom = findViewById(R.id.usdResult_bottom);
        inrRateText = findViewById(R.id.inrRate);
        eurRateText = findViewById(R.id.eurRate);
        jpyRateText = findViewById(R.id.jpyRate);
        usdRateBottom = findViewById(R.id.usdRate_bottom);
        converterPage = findViewById(R.id.converterPage);
        settingsPage = findViewById(R.id.settingsPage);

        currencyPill.setOnClickListener(v -> showCurrencySelectionDialog());
        amountText.setOnClickListener(v -> showEditAmountDialog());
        
        Button btnSettingsTab = findViewById(R.id.btnSettingsTab);
        btnSettingsTab.setOnClickListener(v -> {
            if (settingsPage.getVisibility() == View.VISIBLE) {
                settingsPage.setVisibility(View.GONE);
                converterPage.setVisibility(View.VISIBLE);
                btnSettingsTab.setText(R.string.settings);
            } else {
                settingsPage.setVisibility(View.VISIBLE);
                converterPage.setVisibility(View.GONE);
                btnSettingsTab.setText(R.string.converter);
            }
        });

        MaterialSwitch darkModeSwitch = findViewById(R.id.darkModeSwitch);
        darkModeSwitch.setChecked(AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES);
        darkModeSwitch.setOnCheckedChangeListener((b, checked) -> 
            AppCompatDelegate.setDefaultNightMode(checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO)
        );

        fetchRates(); 
    }

    private void fetchRates() {
        String url = "https://v6.exchangerate-api.com/v6/" + API_KEY + "/latest/" + currentBaseCurrency;
        Volley.newRequestQueue(this).add(new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        JSONObject rates = response.getJSONObject("conversion_rates");
                        inrPerBase = rates.getDouble("INR");
                        eurPerBase = rates.getDouble("EUR");
                        jpyPerBase = rates.getDouble("JPY");
                        usdPerBase = rates.getDouble("USD");
                        if (response.has("time_last_update_utc")) {
                            lastUpdatedText.setText("Last updated: " + response.getString("time_last_update_utc").substring(0, 16));
                        }
                        updateUI();
                    } catch (Exception e) { updateUI(); }
                }, error -> updateUI()));
    }

    private void showCurrencySelectionDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle("Select Currency")
            .setItems(currencies, (d, w) -> {
                currentBaseCurrency = currencies[w];
                currencyPill.setText(currentBaseCurrency);
                fetchRates(); 
            }).show();
    }

    private void showEditAmountDialog() {
        final EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(currentAmount));
        
        FrameLayout container = new FrameLayout(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = params.rightMargin = (int) (16 * getResources().getDisplayMetrics().density);
        input.setLayoutParams(params);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
            .setTitle("Enter Amount")
            .setView(container)
            .setPositiveButton("OK", (d, w) -> {
                try {
                    currentAmount = Double.parseDouble(input.getText().toString());
                    updateUI();
                } catch (Exception ignored) {}
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void updateUI() {
        amountText.setText(df.format(currentAmount));
        inrResult.setText("₹ " + df.format(currentAmount * inrPerBase));
        eurResult.setText("€ " + df.format(currentAmount * eurPerBase));
        jpyResult.setText("¥ " + df.format(currentAmount * jpyPerBase));
        usdResultBottom.setText("$ " + df.format(currentAmount * usdPerBase));

        inrRateText.setText(String.format("1 %s = ₹ %.4f", currentBaseCurrency, inrPerBase));
        eurRateText.setText(String.format("1 %s = %.4f EUR", currentBaseCurrency, eurPerBase));
        jpyRateText.setText(String.format("1 %s = %.4f JPY", currentBaseCurrency, jpyPerBase));
        usdRateBottom.setText(String.format("1 %s = %.4f USD", currentBaseCurrency, usdPerBase));
    }
}
