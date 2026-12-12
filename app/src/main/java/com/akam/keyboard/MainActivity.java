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

    private KeyboardPrefs prefs;
    private SoundEngine soundEngine;
    private TextView statusText;
    private TextView summaryText;

    private static final int[] PALETTE_COLORS = {
        Color.parseColor("#EF233C"), // قرمز اختصاصی
        Color.parseColor("#00E5FF"), // آبی نئونی
        Color.parseColor("#00F5D4"), // فیروزه‌ای
        Color.parseColor("#FFBE0B"), // طلایی
        Color.parseColor("#A855F7"), // بنفش
        Color.parseColor("#FF2A55"), // صورتی/سرخابی
        Color.parseColor("#22C55E"), // سبز
        Color.parseColor("#F8FAFC"), // سفید
        Color.parseColor("#0A0A0D"), // مشکی عمیق
        Color.parseColor("#141418")  // خاکستری تیره
    };

    private static final String[] PALETTE_NAMES = {
        "قرمز", "آبی نئون", "فیروزه‌ای", "طلایی", "بنفش",
        "سرخابی", "سبز", "سفید", "مشکی", "تیره"
    };

    private int colorTargetIndex = 0; // 0=حروف اصلی، 1=حروف فرعی، 2=کلیدها، 3=پس‌زمینه، 4=تاکید

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new KeyboardPrefs(this);
        soundEngine = new SoundEngine(this, prefs);

        int bgDark = Color.parseColor("#08090E");
        int cardDark = Color.parseColor("#131622");
        int accent = prefs.getAccentColor();
        int textWhite = Color.parseColor("#F8FAFC");
        int textMuted = Color.parseColor("#94A3B8");

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(bgDark);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(28, 36, 28, 36);

        scrollView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars()
                    | WindowInsets.Type.ime()
                    | WindowInsets.Type.displayCutout()
                );
                v.setPadding(28 + bars.left, 36 + bars.top, 28 + bars.right, 36 + bars.bottom);
                return insets;
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("AKAM KEYBOARD");
        title.setTextColor(accent);
        title.setTextSize(26f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("پنل حرفه‌ای تنظیمات، تم، رنگ‌ها، ۳۰ صدا و افکت");
        subtitle.setTextColor(textMuted);
        subtitle.setTextSize(13f);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 18);
        root.addView(subtitle);

        // کارت وضعیت و فعال‌سازی
        LinearLayout statusCard = makeCard(cardDark, accent);
        statusText = new TextView(this);
        statusText.setTextColor(textWhite);
        statusText.setTextSize(14f);
        statusText.setLineSpacing(6f, 1.15f);
        statusCard.addView(statusText);

        Button enableBtn = makeBtn("فعال‌سازی کیبورد در تنظیمات", accent, textWhite);
        enableBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (Exception ignored) {
                }
            }
        });
        statusCard.addView(enableBtn);

        Button pickBtn = makeBtn("انتخاب AKAM KEYBOARD", cardDark, textWhite);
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
        statusCard.addView(pickBtn);
        root.addView(statusCard);

        // کارت خلاصه تنظیمات فعلی
        LinearLayout cfgCard = makeCard(cardDark, accent);
        summaryText = new TextView(this);
        summaryText.setTextColor(textWhite);
        summaryText.setTextSize(13.5f);
        summaryText.setLineSpacing(6f, 1.15f);
        cfgCard.addView(summaryText);

        // دکمه تغییر حالت تم (شیشه‌ای / تخت / سه‌بعدی)
        Button styleBtn = makeBtn("تغییر حالت تم (شیشه‌ای / تخت / ۳بعدی)", cardDark, textWhite);
        styleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = (prefs.getThemeStyle() + 1) % 3;
                prefs.setThemeStyle(next);
                refreshSummary();
            }
        });
        cfgCard.addView(styleBtn);

        // دکمه انتخاب بخش رنگ
        Button targetBtn = makeBtn("انتخاب بخش رنگ (حروف اصلی / فرعی / کلید / پس‌زمینه)", cardDark, textWhite);
        targetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                colorTargetIndex = (colorTargetIndex + 1) % 5;
                refreshSummary();
            }
        });
        cfgCard.addView(targetBtn);

        // ردیف پالت رنگ‌ها
        LinearLayout paletteRow1 = new LinearLayout(this);
        paletteRow1.setOrientation(LinearLayout.HORIZONTAL);
        paletteRow1.setPadding(0, 14, 0, 4);

        LinearLayout paletteRow2 = new LinearLayout(this);
        paletteRow2.setOrientation(LinearLayout.HORIZONTAL);
        paletteRow2.setPadding(0, 4, 0, 8);

        for (int i = 0; i < PALETTE_COLORS.length; i++) {
            final int c = PALETTE_COLORS[i];
            final String cname = PALETTE_NAMES[i];
            Button swatch = new Button(this);
            swatch.setText(cname);
            swatch.setTextSize(10f);
            swatch.setTextColor(c == Color.parseColor("#F8FAFC") || c == Color.parseColor("#FFBE0B") ? Color.BLACK : Color.WHITE);
            swatch.setBackgroundColor(c);
            swatch.setPadding(2, 14, 2, 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(2, 0, 2, 0);
            swatch.setLayoutParams(lp);
            swatch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    applySelectedColor(c);
                    refreshSummary();
                }
            });
            if (i < 5) paletteRow1.addView(swatch);
            else paletteRow2.addView(swatch);
        }
        cfgCard.addView(paletteRow1);
        cfgCard.addView(paletteRow2);

        // دکمه چرخه ۳۰ صدا
        Button soundBtn = makeBtn("تغییر سبک صدا (۳۰ صدا)", cardDark, textWhite);
        soundBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = (prefs.getSoundStyle() + 1) % SoundEngine.SOUND_NAMES.length;
                prefs.setSoundStyle(next);
                soundEngine.playKeyFeedback(false);
                refreshSummary();
            }
        });
        cfgCard.addView(soundBtn);

        // دکمه بلندی صدا
        Button volBtn = makeBtn("تنظیم بلندی صدا (۲۰٪ / ۵۰٪ / ۸۰٪ / ۱۰۰٪)", cardDark, textWhite);
        volBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int cur = prefs.getSoundVolume();
                int next = cur < 40 ? 50 : (cur < 70 ? 80 : (cur < 95 ? 100 : 20));
                prefs.setSoundVolume(next);
                soundEngine.playKeyFeedback(false);
                refreshSummary();
            }
        });
        cfgCard.addView(volBtn);

        // دکمه تغییر افکت لمسی
        Button fxBtn = makeBtn("تغییر افکت لمسی (ذرات / قلب / رنگین‌کمان)", cardDark, textWhite);
        fxBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = (prefs.getEffectStyle() + 1) % KeyboardData.EFFECT_NAMES.length;
                prefs.setEffectStyle(next);
                refreshSummary();
            }
        });
        cfgCard.addView(fxBtn);

        // دکمه تغییر اندازه کلید و فونت
        Button sizeBtn = makeBtn("تغییر اندازه کلیدها و سرعت پاک کردن", cardDark, textWhite);
        sizeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int h = prefs.getKeyHeightDp();
                int nextH = h < 50 ? 52 : (h < 58 ? 60 : 46);
                float nextS = nextH == 60 ? 22f : (nextH == 46 ? 18f : 20f);
                int nextDel = nextH == 60 ? 45 : (nextH == 46 ? 80 : 65);
                prefs.setKeyHeightDp(nextH);
                prefs.setTextSizeSp(nextS);
                prefs.setDeleteSpeedMs(nextDel);
                refreshSummary();
            }
        });
        cfgCard.addView(sizeBtn);

        root.addView(cfgCard);

        // کادر تست تایپ
        EditText testInput = new EditText(this);
        testInput.setHint("اینجا برای تست کیبورد و حروف فرعی ضربه بزن...");
        testInput.setHintTextColor(textMuted);
        testInput.setTextColor(textWhite);
        testInput.setTextSize(15f);
        testInput.setPadding(22, 22, 22, 22);

        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(cardDark);
        inputBg.setCornerRadius(20f);
        inputBg.setStroke(2, Color.parseColor("#334155"));
        testInput.setBackground(inputBg);

        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inputParams.topMargin = 18;
        testInput.setLayoutParams(inputParams);
        root.addView(testInput);

        setContentView(scrollView);
        refreshStatus();
        refreshSummary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        refreshSummary();
    }

    private void applySelectedColor(int color) {
        switch (colorTargetIndex) {
            case 0:
                prefs.setTextColor(color);
                break;
            case 1:
                prefs.setSubTextColor(color);
                break;
            case 2:
                prefs.setKeyColor(color);
                break;
            case 3:
                prefs.setBgColor(color);
                break;
            default:
                prefs.setAccentColor(color);
                break;
        }
    }

    private String getTargetLabel() {
        switch (colorTargetIndex) {
            case 0: return "رنگ حروف اصلی";
            case 1: return "رنگ حروف فرعی";
            case 2: return "رنگ کلیدها";
            case 3: return "رنگ پس‌زمینه";
            default: return "رنگ تاکیدی/حاشیه";
        }
    }

    private void refreshSummary() {
        String styleName = KeyboardData.THEME_STYLE_NAMES[Math.max(0, Math.min(2, prefs.getThemeStyle()))];
        String soundName = SoundEngine.SOUND_NAMES[Math.max(0, Math.min(SoundEngine.SOUND_NAMES.length - 1, prefs.getSoundStyle()))];
        String fxName = KeyboardData.EFFECT_NAMES[Math.max(0, Math.min(KeyboardData.EFFECT_NAMES.length - 1, prefs.getEffectStyle()))];

        String info = "تنظیمات فعلی:\n" +
            "• حالت تم: " + styleName + "\n" +
            "• بخش رنگ فعال: " + getTargetLabel() + "\n" +
            "• صدا: " + soundName + " (بلندی: " + prefs.getSoundVolume() + "٪)\n" +
            "• افکت لمسی: " + fxName + "\n" +
            "• ارتفاع کلید: " + prefs.getKeyHeightDp() + "dp | فونت: " + (int) prefs.getTextSizeSp() + "sp";
        summaryText.setText(info);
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
            "• فعال در سیستم: " + (isEnabled ? "بله" : "خیر") + "\n" +
            "• انتخاب‌شده به‌عنوان کیبورد فعلی: " + (isSelected ? "بله" : "خیر");
        statusText.setText(state);
    }

    private LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 20, 22, 20);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(24f);
        gd.setStroke(2, strokeColor);
        card.setBackground(gd);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = 18;
        card.setLayoutParams(lp);
        return card;
    }

    private Button makeBtn(String text, int bgColor, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(13.5f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setAllCaps(false);
        btn.setPadding(18, 20, 18, 20);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(18f);
        bg.setStroke(2, prefs.getAccentColor());
        btn.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = 12;
        btn.setLayoutParams(params);
        return btn;
    }
}
