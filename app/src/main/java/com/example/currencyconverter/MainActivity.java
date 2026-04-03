package com.example.currencyconverter;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import java.text.DecimalFormat;

public class MainActivity extends AppCompatActivity {

    private EditText amount;
    private TextView usdResult, inrResult, eurResult, jpyResult;
    private Spinner fromCurrency;
    private View converterPage, settingsPage;
    private LinearLayout btnConverterTab, btnSettingsTab;
    private ImageView ivConverter, ivSettings;
    private TextView tvConverter, tvSettings;
    private Switch darkModeSwitch;

    private DecimalFormat df = new DecimalFormat("#,###.00");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind Views
        amount = findViewById(R.id.amount);
        fromCurrency = findViewById(R.id.fromCurrency);
        usdResult = findViewById(R.id.usdResult);
        inrResult = findViewById(R.id.inrResult);
        eurResult = findViewById(R.id.eurResult);
        jpyResult = findViewById(R.id.jpyResult);
        
        converterPage = findViewById(R.id.converterPage);
        settingsPage = findViewById(R.id.settingsPage);
        
        btnConverterTab = findViewById(R.id.btnConverterTab);
        btnSettingsTab = findViewById(R.id.btnSettingsTab);
        
        ivConverter = findViewById(R.id.ivConverter);
        ivSettings = findViewById(R.id.ivSettings);
        tvConverter = findViewById(R.id.tvConverter);
        tvSettings = findViewById(R.id.tvSettings);
        
        darkModeSwitch = findViewById(R.id.darkModeSwitch);

        // Spinner setup
        String[] currencies = {"USD", "INR", "EUR", "JPY"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, currencies);
        fromCurrency.setAdapter(adapter);

        // Set initial state
        showPage(true);
        darkModeSwitch.setChecked(AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES);

        // Navigation
        btnConverterTab.setOnClickListener(v -> showPage(true));
        btnSettingsTab.setOnClickListener(v -> showPage(false));

        // Dark Mode
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
            recreate();
        });

        // Conversion
        amount.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                convertCurrency();
            }
            public void afterTextChanged(Editable s) {}
        });
        
        fromCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                convertCurrency();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private int getThemeColor(int attribute) {
        TypedValue typedValue = new TypedValue();
        getTheme().resolveAttribute(attribute, typedValue, true);
        return typedValue.data;
    }

    private void showPage(boolean isConverter) {
        int primaryColor = getThemeColor(androidx.appcompat.R.attr.colorPrimary);
        int secondaryTextColor = getThemeColor(android.R.attr.textColorSecondary);

        if (isConverter) {
            converterPage.setVisibility(View.VISIBLE);
            settingsPage.setVisibility(View.GONE);
            ivConverter.setColorFilter(primaryColor);
            tvConverter.setTextColor(primaryColor);
            ivSettings.setColorFilter(secondaryTextColor);
            tvSettings.setTextColor(secondaryTextColor);
        } else {
            converterPage.setVisibility(View.GONE);
            settingsPage.setVisibility(View.VISIBLE);
            ivConverter.setColorFilter(secondaryTextColor);
            tvConverter.setTextColor(secondaryTextColor);
            ivSettings.setColorFilter(primaryColor);
            tvSettings.setTextColor(primaryColor);
        }
    }

    private void convertCurrency() {
        String input = amount.getText().toString().replace(",", "");

        if (input.trim().isEmpty()) {
            usdResult.setText("$ 0.00");
            inrResult.setText("₹ 0.00");
            eurResult.setText("€ 0.00");
            jpyResult.setText("¥ 0.00");
            return;
        }

        try {
            double amt = Double.parseDouble(input);
            String selected = fromCurrency.getSelectedItem().toString();
            
            // Rates relative to INR (Provided by user)
            double inrPerUsd = 93.00;
            double inrPerEur = 107.00;
            double inrPerJpy = 0.58;

            // 1. Convert input amount to INR (our base)
            double inrAmount = 0;
            if (selected.equals("USD")) inrAmount = amt * inrPerUsd;
            else if (selected.equals("INR")) inrAmount = amt;
            else if (selected.equals("EUR")) inrAmount = amt * inrPerEur;
            else if (selected.equals("JPY")) inrAmount = amt * inrPerJpy;

            // 2. Convert from INR base to all other currencies
            usdResult.setText("$ " + df.format(inrAmount / inrPerUsd));
            inrResult.setText("₹ " + df.format(inrAmount));
            eurResult.setText("€ " + df.format(inrAmount / inrPerEur));
            jpyResult.setText("¥ " + df.format(inrAmount / inrPerJpy));

        } catch (Exception e) {
            usdResult.setText("$ 0.00");
            inrResult.setText("₹ 0.00");
            eurResult.setText("€ 0.00");
            jpyResult.setText("¥ 0.00");
        }
    }
}