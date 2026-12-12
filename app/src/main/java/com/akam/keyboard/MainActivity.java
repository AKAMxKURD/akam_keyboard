package com.akam.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class MainActivity extends Activity {

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int bgDark = Color.parseColor("#090A0F");
        int cardDark = Color.parseColor("#141722");
        int accentRed = Color.parseColor("#EF233C");
        int textWhite = Color.parseColor("#F8FAFC");
        int textMuted = Color.parseColor("#94A3B8");

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(bgDark);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(36, 48, 36, 48);

        scrollView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars()
                    | WindowInsets.Type.ime()
                    | WindowInsets.Type.displayCutout()
                );
                v.setPadding(36 + bars.left, 48 + bars.top, 36 + bars.right, 48 + bars.bottom);
                return insets;
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("AKAM KEYBOARD");
        title.setTextColor(accentRed);
        title.setTextSize(28f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("پنل مدیریت و فعال‌سازی کیبورد اختصاصی");
        subtitle.setTextColor(textMuted);
        subtitle.setTextSize(14f);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 12, 0, 28);
        root.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(28, 28, 28, 28);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(cardDark);
        cardBg.setCornerRadius(28f);
        cardBg.setStroke(2, accentRed);
        card.setBackground(cardBg);

        statusText = new TextView(this);
        statusText.setTextSize(15f);
        statusText.setTextColor(textWhite);
        statusText.setLineSpacing(8f, 1.2f);
        card.addView(statusText);

        TextView steps = new TextView(this);
        steps.setText(
            "\nمراحل استفاده:\n" +
            "۱. دکمه «فعال‌سازی کیبورد» را بزن و AKAM KEYBOARD را روشن کن.\n" +
            "۲. دکمه «انتخاب کیبورد» را بزن و AKAM KEYBOARD را انتخاب کن.\n" +
            "۳. در کادر تست پایین، کیبورد را امتحان کن."
        );
        steps.setTextColor(textMuted);
        steps.setTextSize(14f);
        steps.setLineSpacing(6f, 1.15f);
        card.addView(steps);

        root.addView(card);

        Button enableBtn = createActionButton("فعال‌سازی کیبورد در تنظیمات", accentRed, textWhite);
        enableBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (Exception ignored) {
                }
            }
        });
        root.addView(enableBtn);

        Button pickBtn = createActionButton("انتخاب AKAM KEYBOARD", cardDark, textWhite);
        pickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showInputMethodPicker();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        root.addView(pickBtn);

        EditText testInput = new EditText(this);
        testInput.setHint("اینجا برای تست کیبورد ضربه بزن...");
        testInput.setHintTextColor(textMuted);
        testInput.setTextColor(textWhite);
        testInput.setTextSize(16f);
        testInput.setPadding(24, 24, 24, 24);

        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(cardDark);
        inputBg.setCornerRadius(22f);
        inputBg.setStroke(2, Color.parseColor("#334155"));
        testInput.setBackground(inputBg);

        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inputParams.topMargin = 28;
        testInput.setLayoutParams(inputParams);
        root.addView(testInput);

        setContentView(scrollView);
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        boolean isEnabled = false;
        boolean isSelected = false;

        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                List<InputMethodInfo> list = imm.getEnabledInputMethodList();
                if (list != null) {
                    for (InputMethodInfo info : list) {
                        if (info != null && getPackageName().equals(info.getPackageName())) {
                            isEnabled = true;
                            break;
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= 34) {
                    InputMethodInfo currentInfo = imm.getCurrentInputMethodInfo();
                    if (currentInfo != null && getPackageName().equals(currentInfo.getPackageName())) {
                        isSelected = true;
                    }
                } else {
                    String current = Settings.Secure.getString(
                        getContentResolver(),
                        Settings.Secure.DEFAULT_INPUT_METHOD
                    );
                    isSelected = current != null && current.contains(getPackageName());
                }
            }
        } catch (Exception ignored) {
        }

        String state = "وضعیت کیبورد:\n" +
            "• فعال بودن در سیستم: " + (isEnabled ? "بله (فعال)" : "خیر (غیرفعال)") + "\n" +
            "• انتخاب‌شده به‌عنوان کیبورد فعلی: " + (isSelected ? "بله" : "خیر");
        statusText.setText(state);
    }

    private Button createActionButton(String text, int bgColor, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(15f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setAllCaps(false);
        btn.setPadding(24, 26, 24, 26);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(24f);
        bg.setStroke(2, Color.parseColor("#EF233C"));
        btn.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = 22;
        btn.setLayoutParams(params);
        return btn;
    }
}
