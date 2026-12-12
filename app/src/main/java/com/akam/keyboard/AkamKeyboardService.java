package com.akam.keyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class AkamKeyboardService extends InputMethodService {

    private static final int BG_COLOR = Color.parseColor("#08090E");
    private static final int TOPBAR_BG = Color.parseColor("#121520");
    private static final int KEY_BG = Color.parseColor("#141724");
    private static final int SPECIAL_KEY_BG = Color.parseColor("#1D1117");
    private static final int SPACE_BG = Color.parseColor("#181C2B");
    private static final int RED_ACCENT = Color.parseColor("#EF233C");
    private static final int RED_SOFT = Color.parseColor("#FF6B7A");
    private static final int TEXT_PRIMARY = Color.parseColor("#F8FAFC");
    private static final int TEXT_SUB = Color.parseColor("#94A3B8");
    private static final int BORDER_COLOR = Color.parseColor("#2B3147");

    private static final String ZWNJ = "\u200C";

    private LinearLayout rootContainer;
    private LinearLayout topBar;
    private LinearLayout bodyContainer;
    private TextView spaceLabel;
    private TextView infoBanner;

    private int langIndex = 0;
    private final String[] langCodes = {"FA", "CKB", "EN", "RU"};
    private final String[] langNames = {"فارسی", "کوردی سورانی", "English", "Русский"};

    private boolean isShifted = false;
    private boolean symbolMode = false;
    private int symbolPage = 0;
    private String modePanel = "KEYS";

    private final List<String> clipHistory = new ArrayList<>();
    private Vibrator vibrator;

    private static final String[][] FA_ROWS = {
        {"۱","۲","۳","۴","۵","۶","۷","۸","۹","۰"},
        {"چ","ج","ح","خ","ه","ع","غ","ف","ق","ث","ص","ض"},
        {"پ","م","ن","ت","ا","ل","ب","ی","س","ش"},
        {"گ","ک","و","د","ز","ر","ذ","ط","ظ","ژ"}
    };

    private static final String[][] CKB_ROWS = {
        {"١","٢","٣","٤","٥","٦","٧","٨","٩","٠"},
        {"ق","و","ە","ر","ت","ی","ئ","ح","ۆ","پ"},
        {"ا","س","د","ف","گ","ه","ژ","ک","ل","ڵ"},
        {"ز","خ","ج","ڤ","ب","ن","م","ێ","ڕ","غ"}
    };

    private static final String[][] EN_ROWS = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"q","w","e","r","t","y","u","i","o","p"},
        {"a","s","d","f","g","h","j","k","l"},
        {"z","x","c","v","b","n","m"}
    };

    private static final String[][] RU_ROWS = {
        {"1","2","3","4","5","6","7","8","9","0"},
        {"й","ц","у","к","е","н","г","ш","щ","з","х","ъ"},
        {"ф","ы","в","а","п","р","о","л","д","ж","э"},
        {"я","ч","с","м","и","т","ь","б","ю","ё"}
    };

    private static final String[][][] SYMBOL_PAGES = {
        {
            {"♡","♥","❥","❣","○","●","◎","◇","◆","☆"},
            {"₩","$","€","£","¥","₽","%","#","@","&"},
            {"!","?","/","\\","|","~","^","*","+","="},
            {"(",")","[","]","{","}","<",">",":",";"}
        },
        {
            {"←","→","↑","↓","↔","↕","⇐","⇒","⇑","⇓"},
            {"±","×","÷","≠","≈","≤","≥","∞","√","∑"},
            {"«","»","„","“","”","‘","’","•","·","…"},
            {"§","¶","†","‡","©","®","™","°","‰","¤"}
        },
        {
            {"✦","✧","❖","◈","◉","◐","◑","◒","◓","■"},
            {"□","▪","▫","▲","▼","◀","▶","♠","♣","♦"},
            {"♪","♫","☀","☁","☂","☃","☄","★","☼","☾"},
            {"【","】","〔","〕","〈","〉","《","》","「","」"}
        },
        {
            {"😀","😂","😍","🥰","😎","🤩","🔥","❤️","🖤","💔"},
            {"👍","👏","🙏","💯","✨","⚡","🚀","🎉","👑","🌹"},
            {"🤔","😅","😭","😡","🥳","😴","🤝","💪","🎯","💎"},
            {"📱","💻","🎧","🎮","⚽","🌙","☀️","☕","🍕","🎁"}
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) {
                vibrator = vm.getDefaultVibrator();
            }
        } catch (Exception ignored) {
        }
        clipHistory.add("سلام! این متن آزمایشی کلیپ‌بورد AKAM KEYBOARD است.");
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public View onCreateInputView() {
        rootContainer = new LinearLayout(this);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(BG_COLOR);
        rootContainer.setPadding(8, 8, 8, 10);

        rootContainer.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets nav = insets.getInsets(WindowInsets.Type.navigationBars());
                v.setPadding(8 + nav.left, 8, 8 + nav.right, 10 + nav.bottom);
                return insets;
            }
        });

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(6, 6, 6, 8);
        GradientDrawable topBg = new GradientDrawable();
        topBg.setColor(TOPBAR_BG);
        topBg.setCornerRadius(20f);
        topBg.setStroke(2, BORDER_COLOR);
        topBar.setBackground(topBg);

        bodyContainer = new LinearLayout(this);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        bodyContainer.setPadding(0, 6, 0, 0);

        infoBanner = new TextView(this);
        infoBanner.setTextColor(RED_SOFT);
        infoBanner.setTextSize(12f);
        infoBanner.setGravity(Gravity.CENTER);
        infoBanner.setPadding(8, 2, 8, 6);
        infoBanner.setVisibility(View.GONE);

        rootContainer.addView(topBar);
        rootContainer.addView(infoBanner);
        rootContainer.addView(bodyContainer);

        rebuildAll();
        return rootContainer;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        captureClipboard();
        modePanel = "KEYS";
        rebuildAll();
    }

    private void captureClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null) {
                ClipData.Item item = cm.getPrimaryClip().getItemAt(0);
                if (item != null && item.getText() != null) {
                    String txt = item.getText().toString().trim();
                    if (!TextUtils.isEmpty(txt)) {
                        clipHistory.remove(txt);
                        clipHistory.add(0, txt);
                        if (clipHistory.size() > 15) {
                            clipHistory.remove(clipHistory.size() - 1);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void vibrateTap() {
        try {
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (Exception ignored) {
        }
    }

    private void rebuildAll() {
        buildTopBar();
        bodyContainer.removeAllViews();

        if ("EMOJI".equals(modePanel)) {
            buildSymbolAndEmojiPanel();
        } else if ("CLIPBOARD".equals(modePanel)) {
            buildClipboardPanel();
        } else if ("MORE".equals(modePanel)) {
            buildMoreToolsPanel();
        } else {
            buildKeysLayout();
        }
    }

    private void buildTopBar() {
        topBar.removeAllViews();

        String[] icons = {"...", "🌐", "⚙", "📋", "☺"};
        String[] tags = {"MORE", "LANG", "SETTINGS", "CLIP", "EMOJI"};

        for (int i = 0; i < icons.length; i++) {
            final String tag = tags[i];
            TextView btn = new TextView(this);
            btn.setText(icons[i]);
            btn.setTextColor(tag.equals(modePanel) ? RED_ACCENT : TEXT_PRIMARY);
            btn.setTextSize(16f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(10, 10, 10, 10);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(3, 0, 3, 0);
            btn.setLayoutParams(lp);

            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateTap();
                    if ("LANG".equals(tag)) {
                        symbolMode = false;
                        modePanel = "KEYS";
                        langIndex = (langIndex + 1) % langCodes.length;
                        showBanner("زبان تغییر کرد به: " + langNames[langIndex]);
                        rebuildAll();
                    } else if ("SETTINGS".equals(tag)) {
                        try {
                            Intent intent = new Intent(AkamKeyboardService.this, MainActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                        } catch (Exception ignored) {
                        }
                    } else if ("EMOJI".equals(tag)) {
                        modePanel = "EMOJI".equals(modePanel) ? "KEYS" : "EMOJI";
                        rebuildAll();
                    } else if ("CLIP".equals(tag)) {
                        captureClipboard();
                        modePanel = "CLIPBOARD".equals(modePanel) ? "KEYS" : "CLIPBOARD";
                        rebuildAll();
                    } else if ("MORE".equals(tag)) {
                        modePanel = "MORE".equals(modePanel) ? "KEYS" : "MORE";
                        rebuildAll();
                    }
                }
            });

            topBar.addView(btn);
        }
    }

    private void showBanner(String msg) {
        infoBanner.setText(msg);
        infoBanner.setVisibility(View.VISIBLE);
    }

    private void buildKeysLayout() {
        String[][] rows;
        if (symbolMode) {
            rows = SYMBOL_PAGES[symbolPage];
        } else {
            switch (langIndex) {
                case 1:
                    rows = CKB_ROWS;
                    break;
                case 2:
                    rows = EN_ROWS;
                    break;
                case 3:
                    rows = RU_ROWS;
                    break;
                default:
                    rows = FA_ROWS;
                    break;
            }
        }

        for (int r = 0; r < rows.length; r++) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            rowView.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, 3, 0, 3);
            rowView.setLayoutParams(rowLp);

            if (r == rows.length - 1 && !symbolMode) {
                TextView shiftKey = makeKeyView(isShifted ? "⇧" : "↑", SPECIAL_KEY_BG, RED_ACCENT, 1.3f, 18f);
                shiftKey.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        vibrateTap();
                        isShifted = !isShifted;
                        rebuildAll();
                    }
                });
                rowView.addView(shiftKey);
            }

            for (final String rawKey : rows[r]) {
                final String finalChar = formatChar(rawKey);
                TextView keyView = makeKeyView(finalChar, KEY_BG, TEXT_PRIMARY, 1f, r == 0 ? 15f : 19f);
                keyView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        vibrateTap();
                        commitText(finalChar);
                        if (isShifted && langIndex == 2) {
                            isShifted = false;
                            rebuildAll();
                        }
                    }
                });
                rowView.addView(keyView);
            }

            if (r == rows.length - 1) {
                TextView delKey = makeKeyView("⌫", SPECIAL_KEY_BG, RED_SOFT, 1.35f, 18f);
                delKey.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        vibrateTap();
                        deleteBack();
                    }
                });
                rowView.addView(delKey);
            }

            bodyContainer.addView(rowView);
        }

        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams botLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        botLp.setMargins(0, 4, 0, 0);
        bottomRow.setLayoutParams(botLp);

        TextView symBtn = makeKeyView(symbolMode ? "حروف" : "!#1", SPECIAL_KEY_BG, RED_ACCENT, 1.15f, 14f);
        symBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                symbolMode = !symbolMode;
                rebuildAll();
            }
        });
        bottomRow.addView(symBtn);

        TextView zwnjBtn = makeKeyView("نیم‌فاصله", SPECIAL_KEY_BG, TEXT_SUB, 1.1f, 12f);
        zwnjBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                commitText(ZWNJ);
                showBanner("نیم‌فاصله وارد شد");
            }
        });
        bottomRow.addView(zwnjBtn);

        spaceLabel = makeKeyView(
            symbolMode ? ("نماد صفحه " + (symbolPage + 1) + "/4") : (langNames[langIndex] + " • AKAM"),
            SPACE_BG,
            TEXT_PRIMARY,
            2.4f,
            14f
        );
        spaceLabel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                if (symbolMode) {
                    symbolPage = (symbolPage + 1) % SYMBOL_PAGES.length;
                    rebuildAll();
                } else {
                    commitText(" ");
                }
            }
        });
        bottomRow.addView(spaceLabel);

        TextView enterBtn = makeKeyView("↵", SPECIAL_KEY_BG, RED_ACCENT, 1.25f, 18f);
        enterBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                sendEnterOrAction();
            }
        });
        bottomRow.addView(enterBtn);

        bodyContainer.addView(bottomRow);
    }

    private void buildSymbolAndEmojiPanel() {
        LinearLayout pageTabs = new LinearLayout(this);
        pageTabs.setOrientation(LinearLayout.HORIZONTAL);
        pageTabs.setPadding(0, 0, 0, 6);

        String[] pageTitles = {"صفحه ۱: نماد و قلب", "صفحه ۲: ریاضی و فلش", "صفحه ۳: اشکال خاص", "صفحه ۴: ایموجی"};
        for (int p = 0; p < pageTitles.length; p++) {
            final int idx = p;
            TextView tab = new TextView(this);
            tab.setText(pageTitles[p]);
            tab.setTextSize(11f);
            tab.setTextColor(symbolPage == idx ? RED_ACCENT : TEXT_SUB);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(6, 10, 6, 10);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(2, 0, 2, 0);
            tab.setLayoutParams(lp);
            tab.setBackgroundColor(symbolPage == idx ? SPECIAL_KEY_BG : TOPBAR_BG);
            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateTap();
                    symbolPage = idx;
                    rebuildAll();
                }
            });
            pageTabs.addView(tab);
        }
        bodyContainer.addView(pageTabs);

        String[][] grid = SYMBOL_PAGES[symbolPage];
        for (String[] row : grid) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (final String item : row) {
                TextView kv = makeKeyView(item, KEY_BG, TEXT_PRIMARY, 1f, 18f);
                kv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        vibrateTap();
                        commitText(item);
                    }
                });
                rowView.addView(kv);
            }
            bodyContainer.addView(rowView);
        }

        TextView backBtn = makeKeyView("بازگشت به کیبورد", SPECIAL_KEY_BG, RED_ACCENT, 1f, 14f);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                modePanel = "KEYS";
                rebuildAll();
            }
        });
        bodyContainer.addView(backBtn);
    }

    private void buildClipboardPanel() {
        ScrollView sv = new ScrollView(this);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            520
        );
        sv.setLayoutParams(svLp);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);

        for (final String item : clipHistory) {
            TextView row = new TextView(this);
            row.setText("📋  " + item);
            row.setTextColor(TEXT_PRIMARY);
            row.setTextSize(14f);
            row.setMaxLines(2);
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setPadding(16, 18, 16, 18);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(KEY_BG);
            bg.setCornerRadius(16f);
            bg.setStroke(1, BORDER_COLOR);
            row.setBackground(bg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(2, 4, 2, 4);
            row.setLayoutParams(lp);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateTap();
                    commitText(item);
                    modePanel = "KEYS";
                    rebuildAll();
                }
            });
            list.addView(row);
        }

        bodyContainer.addView(sv);

        TextView backBtn = makeKeyView("بازگشت به کیبورد", SPECIAL_KEY_BG, RED_ACCENT, 1f, 14f);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                modePanel = "KEYS";
                rebuildAll();
            }
        });
        bodyContainer.addView(backBtn);
    }

    private void buildMoreToolsPanel() {
        String[][] tools = {
            {"متن آماده: سلام، وقت بخیر", "سلام، وقت بخیر"},
            {"متن آماده: شماره تماس / هماهنگی", "برای هماهنگی پیام بدهید."},
            {"فاصله / خط جدید", "\n"},
            {"پاک کردن همه متن تایپ‌شده", "__CLEAR_ALL__"}
        };

        for (final String[] t : tools) {
            TextView item = new TextView(this);
            item.setText("✦  " + t[0]);
            item.setTextColor(TEXT_PRIMARY);
            item.setTextSize(14f);
            item.setPadding(18, 20, 18, 20);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(KEY_BG);
            bg.setCornerRadius(18f);
            bg.setStroke(1, RED_ACCENT);
            item.setBackground(bg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(2, 5, 2, 5);
            item.setLayoutParams(lp);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrateTap();
                    if ("__CLEAR_ALL__".equals(t[1])) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            ic.deleteSurroundingText(10000, 10000);
                        }
                    } else {
                        commitText(t[1]);
                    }
                    modePanel = "KEYS";
                    rebuildAll();
                }
            });
            bodyContainer.addView(item);
        }

        TextView backBtn = makeKeyView("بازگشت به کیبورد", SPECIAL_KEY_BG, RED_ACCENT, 1f, 14f);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrateTap();
                modePanel = "KEYS";
                rebuildAll();
            }
        });
        bodyContainer.addView(backBtn);
    }

    private String formatChar(String c) {
        if (!isShifted) {
            return c;
        }
        if (langIndex == 2) {
            return c.toUpperCase();
        }
        return c;
    }

    private TextView makeKeyView(String label, int bgColor, int textColor, float weight, float textSize) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(textSize);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(2, 22, 2, 22);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(18f);
        gd.setStroke(2, BORDER_COLOR);
        tv.setBackground(gd);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(3, 0, 3, 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void commitText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
        }
    }

    private void deleteBack() {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.deleteSurroundingText(1, 0);
        }
    }

    private void sendEnterOrAction() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        EditorInfo ei = getCurrentInputEditorInfo();
        if (ei != null && (ei.imeOptions & EditorInfo.IME_MASK_ACTION) != EditorInfo.IME_ACTION_NONE) {
            ic.performEditorAction(ei.imeOptions & EditorInfo.IME_MASK_ACTION);
        } else {
            ic.commitText("\n", 1);
        }
    }
}
