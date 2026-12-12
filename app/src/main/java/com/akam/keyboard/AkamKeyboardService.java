package com.akam.keyboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class AkamKeyboardService extends InputMethodService {

    private interface OnKeyTapListener {
        void onTap(boolean isLongPress);
        void onRelease();
    }

    private KeyboardPrefs prefs;
    private SoundEngine soundEngine;

    private LinearLayout rootContainer;
    private LinearLayout topBar;
    private LinearLayout bodyContainer;
    private TextView infoBanner;

    private int langIndex = 0;
    private boolean isShifted = false;
    private boolean symbolMode = false;
    private int symbolPage = 0;
    private String modePanel = "KEYS";

    private String calcExpr = "";
    private final List<String> clipHistory = new ArrayList<>();
    private final Handler repeatHandler = new Handler(Looper.getMainLooper());
    private Runnable deleteRepeatRunnable;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new KeyboardPrefs(this);
        soundEngine = new SoundEngine(this, prefs);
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

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        infoBanner = new TextView(this);
        infoBanner.setTextSize(12f);
        infoBanner.setGravity(Gravity.CENTER);
        infoBanner.setPadding(8, 2, 8, 6);
        infoBanner.setVisibility(View.GONE);

        bodyContainer = new LinearLayout(this);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);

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

    private void applyOneHandAndPadding() {
        int bg = prefs.getBgColor();
        rootContainer.setBackgroundColor(bg);

        int mode = prefs.getOneHandMode();
        float density = getResources().getDisplayMetrics().density;
        int sideInset = (int) (54f * density);

        int leftPad = 6 + (mode == 1 ? sideInset : 0);
        int rightPad = 6 + (mode == 2 ? sideInset : 0);
        rootContainer.setPadding(leftPad, 6, rightPad, 12);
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

    private void showBanner(String msg) {
        infoBanner.setTextColor(prefs.getSubTextColor());
        infoBanner.setText(msg);
        infoBanner.setVisibility(View.VISIBLE);
    }

    private void rebuildAll() {
        applyOneHandAndPadding();
        buildTopBar();
        bodyContainer.removeAllViews();

        if ("EMOJI".equals(modePanel)) {
            buildSymbolAndEmojiPanel();
        } else if ("CLIPBOARD".equals(modePanel)) {
            buildClipboardPanel();
        } else if ("MORE".equals(modePanel)) {
            buildMoreMenuPanel();
        } else if ("CALC".equals(modePanel)) {
            buildCalculatorPanel();
        } else if ("EDITOR".equals(modePanel)) {
            buildTextEditorPanel();
        } else {
            buildKeysLayout();
        }
    }

    private void buildTopBar() {
        topBar.removeAllViews();
        int accent = prefs.getAccentColor();
        int textMain = prefs.getTextColor();

        GradientDrawable topBg = new GradientDrawable();
        topBg.setColor(darken(prefs.getKeyColor(), 0.85f));
        topBg.setCornerRadius(18f);
        topBg.setStroke(2, withAlpha(accent, 110));
        topBar.setBackground(topBg);
        topBar.setPadding(6, 4, 6, 6);

        String[] icons = {"...", "🌐", "⚙", "📋", "☺"};
        String[] tags = {"MORE", "LANG", "SETTINGS", "CLIP", "EMOJI"};

        for (int i = 0; i < icons.length; i++) {
            final String tag = tags[i];
            TextView btn = new TextView(this);
            btn.setText(icons[i]);
            boolean active = tag.equals(modePanel)
                || ("MORE".equals(tag) && ("CALC".equals(modePanel) || "EDITOR".equals(modePanel)));
            btn.setTextColor(active ? accent : textMain);
            btn.setTextSize(16f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(8, 8, 8, 8);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(2, 0, 2, 0);
            btn.setLayoutParams(lp);

            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    soundEngine.playKeyFeedback(true);
                    if ("LANG".equals(tag)) {
                        symbolMode = false;
                        modePanel = "KEYS";
                        langIndex = (langIndex + 1) % KeyboardData.LANG_CODES.length;
                        showBanner("زبان: " + KeyboardData.LANG_NAMES[langIndex]);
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

    private void buildKeysLayout() {
        String[][][] layoutGrid = symbolMode
            ? toSymbolLayout(KeyboardData.SYMBOL_PAGES[symbolPage])
            : KeyboardData.LANG_LAYOUTS[langIndex];

        for (int r = 0; r < layoutGrid.length; r++) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            rowView.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, 2, 0, 2);
            rowView.setLayoutParams(rowLp);

            if (r == layoutGrid.length - 1 && !symbolMode) {
                TextView shiftKey = makeStyledKey(isShifted ? "⇧" : "↑", "حروف", true, 1.3f, new OnKeyTapListener() {
                    @Override
                    public void onTap(boolean isLongPress) {
                        if (!isLongPress) {
                            soundEngine.playKeyFeedback(true);
                            isShifted = !isShifted;
                            rebuildAll();
                        }
                    }

                    @Override
                    public void onRelease() {
                    }
                });
                rowView.addView(shiftKey);
            }

            String[][] rowKeys = layoutGrid[r];
            for (String[] pair : rowKeys) {
                final String pRaw = pair[0];
                final String sRaw = pair.length > 1 ? pair[1] : "";
                final String pDisp = formatKeyLabel(pRaw);
                final String sDisp = formatKeyLabel(sRaw);

                TextView kv = makeStyledKey(pDisp, sDisp, false, 1f, new OnKeyTapListener() {
                    @Override
                    public void onTap(boolean isLongPress) {
                        soundEngine.playKeyFeedback(false);
                        String chosen = isLongPress && !TextUtils.isEmpty(sDisp) ? sDisp : pDisp;
                        commitText(chosen);
                        if (!isLongPress && isShifted && langIndex == 2) {
                            isShifted = false;
                            rebuildAll();
                        }
                    }

                    @Override
                    public void onRelease() {
                    }
                });
                rowView.addView(kv);
            }

            if (r == layoutGrid.length - 1) {
                TextView delKey = makeStyledKey("⌫", "پاک", true, 1.35f, new OnKeyTapListener() {
                    @Override
                    public void onTap(boolean isLongPress) {
                        soundEngine.playKeyFeedback(true);
                        deleteBack();
                        startRepeatDelete();
                    }

                    @Override
                    public void onRelease() {
                        stopRepeatDelete();
                    }
                });
                rowView.addView(delKey);
            }

            bodyContainer.addView(rowView);
        }

        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        bLp.setMargins(0, 3, 0, 0);
        bottomRow.setLayoutParams(bLp);

        TextView symKey = makeStyledKey(symbolMode ? "حروف" : "!#1", "۴صفحه", true, 1.15f, new OnKeyTapListener() {
            @Override
            public void onTap(boolean isLongPress) {
                soundEngine.playKeyFeedback(true);
                if (isLongPress) {
                    modePanel = "EMOJI";
                } else {
                    symbolMode = !symbolMode;
                }
                rebuildAll();
            }

            @Override
            public void onRelease() {
            }
        });
        bottomRow.addView(symKey);

        TextView zwnjKey = makeStyledKey("نیم‌فاصله", "ZWNJ", true, 1.1f, new OnKeyTapListener() {
            @Override
            public void onTap(boolean isLongPress) {
                soundEngine.playKeyFeedback(true);
                commitText(KeyboardData.ZWNJ);
                showBanner("نیم‌فاصله وارد شد");
            }

            @Override
            public void onRelease() {
            }
        });
        bottomRow.addView(zwnjKey);

        String spaceText = symbolMode
            ? ("صفحه " + (symbolPage + 1) + "/4")
            : (KeyboardData.LANG_NAMES[langIndex] + " • AKAM");
        TextView spaceKey = makeStyledKey(spaceText, "زبان", false, 2.4f, new OnKeyTapListener() {
            @Override
            public void onTap(boolean isLongPress) {
                soundEngine.playKeyFeedback(false);
                if (isLongPress) {
                    symbolMode = false;
                    langIndex = (langIndex + 1) % KeyboardData.LANG_CODES.length;
                    showBanner("زبان: " + KeyboardData.LANG_NAMES[langIndex]);
                    rebuildAll();
                } else if (symbolMode) {
                    symbolPage = (symbolPage + 1) % KeyboardData.SYMBOL_PAGES.length;
                    rebuildAll();
                } else {
                    commitText(" ");
                }
            }

            @Override
            public void onRelease() {
            }
        });
        bottomRow.addView(spaceKey);

        TextView enterKey = makeStyledKey("↵", "ارسال", true, 1.25f, new OnKeyTapListener() {
            @Override
            public void onTap(boolean isLongPress) {
                soundEngine.playKeyFeedback(true);
                sendEnterOrAction();
            }

            @Override
            public void onRelease() {
            }
        });
        bottomRow.addView(enterKey);

        bodyContainer.addView(bottomRow);
    }

    private TextView makeStyledKey(
        String primary,
        String secondary,
        boolean isSpecial,
        float weight,
        final OnKeyTapListener listener
    ) {
        final TextView tv = new TextView(this);
        String display = TextUtils.isEmpty(secondary) ? primary : (secondary + "  " + primary);
        tv.setText(display);
        tv.setTextColor(isSpecial ? prefs.getAccentColor() : prefs.getTextColor());
        float sp = isSpecial ? Math.min(prefs.getTextSizeSp(), 15f) : prefs.getTextSizeSp();
        tv.setTextSize(sp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);

        float density = getResources().getDisplayMetrics().density;
        int vPad = Math.max(12, (int) ((prefs.getKeyHeightDp() - 24) * density / 2f));
        tv.setPadding(4, vPad, 4, vPad);

        int style = prefs.getThemeStyle();
        int baseColor = isSpecial ? darken(prefs.getKeyColor(), 0.78f) : prefs.getKeyColor();
        int accent = prefs.getAccentColor();

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(style == KeyboardPrefs.STYLE_GLASS ? withAlpha(baseColor, 205) : baseColor);
        gd.setCornerRadius(style == KeyboardPrefs.STYLE_FLAT ? 6f * density : 12f * density);
        gd.setStroke(style == KeyboardPrefs.STYLE_GLASS ? 2 : 1, withAlpha(accent, style == KeyboardPrefs.STYLE_GLASS ? 130 : 70));
        tv.setBackground(gd);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(2, 0, 2, 0);
        tv.setLayoutParams(lp);

        final Handler lpHandler = new Handler(Looper.getMainLooper());
        final boolean[] lpFired = {false};
        final Runnable lpRunnable = new Runnable() {
            @Override
            public void run() {
                lpFired[0] = true;
                if (listener != null) {
                    listener.onTap(true);
                }
            }
        };

        tv.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int act = event.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    lpFired[0] = false;
                    tv.setTextColor(accent);
                    lpHandler.postDelayed(lpRunnable, 420);
                    return true;
                } else if (act == MotionEvent.ACTION_UP) {
                    lpHandler.removeCallbacks(lpRunnable);
                    tv.setTextColor(isSpecial ? accent : prefs.getTextColor());
                    if (!lpFired[0] && listener != null) {
                        listener.onTap(false);
                    }
                    if (listener != null) {
                        listener.onRelease();
                    }
                    return true;
                } else if (act == MotionEvent.ACTION_CANCEL) {
                    lpHandler.removeCallbacks(lpRunnable);
                    tv.setTextColor(isSpecial ? accent : prefs.getTextColor());
                    if (listener != null) {
                        listener.onRelease();
                    }
                    return true;
                }
                return false;
            }
        });

        return tv;
    }

    private void buildSymbolAndEmojiPanel() {
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, 0, 0, 6);

        for (int i = 0; i < KeyboardData.SYMBOL_PAGE_TITLES.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(KeyboardData.SYMBOL_PAGE_TITLES[i]);
            tab.setTextSize(10.5f);
            tab.setTypeface(Typeface.DEFAULT_BOLD);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(4, 10, 4, 10);
            tab.setTextColor(symbolPage == idx ? prefs.getAccentColor() : prefs.getSubTextColor());
            tab.setBackgroundColor(symbolPage == idx ? prefs.getKeyColor() : darken(prefs.getKeyColor(), 0.75f));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(2, 0, 2, 0);
            tab.setLayoutParams(lp);
            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    soundEngine.playKeyFeedback(true);
                    symbolPage = idx;
                    rebuildAll();
                }
            });
            tabs.addView(tab);
        }
        bodyContainer.addView(tabs);

        String[][] pageGrid = KeyboardData.SYMBOL_PAGES[symbolPage];
        for (String[] row : pageGrid) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (final String sym : row) {
                TextView kv = makeStyledKey(sym, "", false, 1f, new OnKeyTapListener() {
                    @Override
                    public void onTap(boolean isLongPress) {
                        soundEngine.playKeyFeedback(false);
                        commitText(sym);
                    }

                    @Override
                    public void onRelease() {
                    }
                });
                rowView.addView(kv);
            }
            bodyContainer.addView(rowView);
        }

        addBackToKeysButton();
    }

    private void buildMoreMenuPanel() {
        String[][] items = {
            {"🧮 ماشین‌حساب سریع", "CALC"},
            {"✏️ ویرایشگر متن و مکان‌نما", "EDITOR"},
            {"✋ حالت تک‌دست (عادی / راست / چپ)", "ONE_HAND"},
            {"📐 تغییر اندازه کلیدها و فونت", "SIZE"},
            {"🎨 تم، رنگ و ۳۰ صدا در تنظیمات", "SETTINGS"}
        };

        for (final String[] it : items) {
            TextView row = makeToolRow(it[0]);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    soundEngine.playKeyFeedback(true);
                    String act = it[1];
                    if ("CALC".equals(act)) {
                        modePanel = "CALC";
                        rebuildAll();
                    } else if ("EDITOR".equals(act)) {
                        modePanel = "EDITOR";
                        rebuildAll();
                    } else if ("ONE_HAND".equals(act)) {
                        int next = (prefs.getOneHandMode() + 1) % 3;
                        prefs.setOneHandMode(next);
                        String label = next == 0 ? "عادی" : (next == 1 ? "تک‌دست راست" : "تک‌دست چپ");
                        showBanner("حالت: " + label);
                        rebuildAll();
                    } else if ("SIZE".equals(act)) {
                        int nextH = prefs.getKeyHeightDp() == 52 ? 60 : (prefs.getKeyHeightDp() == 60 ? 46 : 52);
                        float nextS = nextH == 60 ? 22f : (nextH == 46 ? 18f : 20f);
                        prefs.setKeyHeightDp(nextH);
                        prefs.setTextSizeSp(nextS);
                        showBanner("ارتفاع کلید: " + nextH + "dp");
                        rebuildAll();
                    } else if ("SETTINGS".equals(act)) {
                        try {
                            Intent intent = new Intent(AkamKeyboardService.this, MainActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                        } catch (Exception ignored) {
                        }
                    }
                }
            });
            bodyContainer.addView(row);
        }

        addBackToKeysButton();
    }

    private void buildCalculatorPanel() {
        TextView screen = new TextView(this);
        screen.setText(TextUtils.isEmpty(calcExpr) ? "0" : calcExpr);
        screen.setTextColor(prefs.getTextColor());
        screen.setTextSize(20f);
        screen.setTypeface(Typeface.DEFAULT_BOLD);
        screen.setGravity(Gravity.END);
        screen.setPadding(16, 12, 16, 12);
        screen.setBackgroundColor(prefs.getKeyColor());
        bodyContainer.addView(screen);

        String[][] calcRows = {
            {"7", "8", "9", "+"},
            {"4", "5", "6", "-"},
            {"1", "2", "3", "*"},
            {"C", "0", "=", "/"}
        };

        for (String[] r : calcRows) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (final String token : r) {
                TextView kv = makeStyledKey(token, "", "=".equals(token) || "C".equals(token), 1f, new OnKeyTapListener() {
                    @Override
                    public void onTap(boolean isLongPress) {
                        soundEngine.playKeyFeedback(false);
                        if ("C".equals(token)) {
                            calcExpr = "";
                            rebuildAll();
                        } else if ("=".equals(token)) {
                            String res = evalSimpleCalc(calcExpr);
                            commitText(res);
                            calcExpr = res;
                            rebuildAll();
                        } else {
                            calcExpr += token;
                            rebuildAll();
                        }
                    }

                    @Override
                    public void onRelease() {
                    }
                });
                rowView.addView(kv);
            }
            bodyContainer.addView(rowView);
        }

        addBackToKeysButton();
    }

    private void buildTextEditorPanel() {
        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);

        String[][] navBtns = {
            {"◀ چپ", "LEFT"},
            {"راست ▶", "RIGHT"},
            {"انتخاب همه", "SELECT_ALL"},
            {"پاک کل متن", "CLEAR_ALL"}
        };

        for (final String[] nb : navBtns) {
            TextView kv = makeStyledKey(nb[0], "", true, 1f, new OnKeyTapListener() {
                @Override
                public void onTap(boolean isLongPress) {
                    soundEngine.playKeyFeedback(true);
                    InputConnection ic = getCurrentInputConnection();
                    if (ic == null) return;
                    if ("LEFT".equals(nb[1])) {
                        int p = Math.max(0, getCursorPos(ic) - 1);
                        ic.setSelection(p, p);
                    } else if ("RIGHT".equals(nb[1])) {
                        int p = getCursorPos(ic) + 1;
                        ic.setSelection(p, p);
                    } else if ("SELECT_ALL".equals(nb[1])) {
                        ic.performContextMenuAction(android.R.id.selectAll);
                    } else if ("CLEAR_ALL".equals(nb[1])) {
                        ic.deleteSurroundingText(10000, 10000);
                    }
                }

                @Override
                public void onRelease() {
                }
            });
            navRow.addView(kv);
        }
        bodyContainer.addView(navRow);

        String[] presets = {
            "سلام، وقت بخیر",
            "سپاسگزارم، پیامتان دریافت شد.",
            "الان در حال بررسی هستم، کمی صبر کنید."
        };
        for (final String p : presets) {
            TextView row = makeToolRow("💬 " + p);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    soundEngine.playKeyFeedback(false);
                    commitText(p);
                    modePanel = "KEYS";
                    rebuildAll();
                }
            });
            bodyContainer.addView(row);
        }

        addBackToKeysButton();
    }

    private void buildClipboardPanel() {
        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 460));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);

        for (final String item : clipHistory) {
            TextView row = makeToolRow("📋 " + item);
            row.setMaxLines(2);
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    soundEngine.playKeyFeedback(false);
                    commitText(item);
                    modePanel = "KEYS";
                    rebuildAll();
                }
            });
            list.addView(row);
        }

        bodyContainer.addView(sv);
        addBackToKeysButton();
    }

    private void addBackToKeysButton() {
        TextView back = makeToolRow("↩ بازگشت به کیبورد");
        back.setGravity(Gravity.CENTER);
        back.setTextColor(prefs.getAccentColor());
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                soundEngine.playKeyFeedback(true);
                modePanel = "KEYS";
                rebuildAll();
            }
        });
        bodyContainer.addView(back);
    }

    private TextView makeToolRow(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(prefs.getTextColor());
        tv.setTextSize(14f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(16, 16, 16, 16);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(prefs.getKeyColor());
        gd.setCornerRadius(14f);
        gd.setStroke(2, withAlpha(prefs.getAccentColor(), 100));
        tv.setBackground(gd);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(2, 4, 2, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private String[][][] toSymbolLayout(String[][] page) {
        String[][][] out = new String[page.length][][];
        for (int r = 0; r < page.length; r++) {
            out[r] = new String[page[r].length][2];
            for (int c = 0; c < page[r].length; c++) {
                out[r][c][0] = page[r][c];
                out[r][c][1] = "";
            }
        }
        return out;
    }

    private String formatKeyLabel(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        if (isShifted && langIndex == 2) {
            return raw.toUpperCase();
        }
        return raw;
    }

    private void startRepeatDelete() {
        stopRepeatDelete();
        deleteRepeatRunnable = new Runnable() {
            @Override
            public void run() {
                deleteBack();
                repeatHandler.postDelayed(this, Math.max(30, prefs.getDeleteSpeedMs()));
            }
        };
        repeatHandler.postDelayed(deleteRepeatRunnable, 380);
    }

    private void stopRepeatDelete() {
        if (deleteRepeatRunnable != null) {
            repeatHandler.removeCallbacks(deleteRepeatRunnable);
            deleteRepeatRunnable = null;
        }
    }

    private int getCursorPos(InputConnection ic) {
        try {
            CharSequence before = ic.getTextBeforeCursor(5000, 0);
            return before != null ? before.length() : 0;
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String evalSimpleCalc(String expr) {
        try {
            String clean = expr.replaceAll("\\s+", "");
            if (TextUtils.isEmpty(clean)) return "0";
            List<Double> nums = new ArrayList<>();
            List<Character> ops = new ArrayList<>();
            StringBuilder numBuf = new StringBuilder();
            for (int i = 0; i < clean.length(); i++) {
                char ch = clean.charAt(i);
                if ((ch >= '0' && ch <= '9') || ch == '.') {
                    numBuf.append(ch);
                } else if (ch == '+' || ch == '-' || ch == '*' || ch == '/') {
                    if (numBuf.length() > 0) {
                        nums.add(Double.parseDouble(numBuf.toString()));
                        numBuf.setLength(0);
                        ops.add(ch);
                    }
                }
            }
            if (numBuf.length() > 0) {
                nums.add(Double.parseDouble(numBuf.toString()));
            }
            if (nums.isEmpty()) return "0";
            double acc = nums.get(0);
            for (int i = 0; i < ops.size() && i + 1 < nums.size(); i++) {
                char op = ops.get(i);
                double next = nums.get(i + 1);
                if (op == '+') acc += next;
                else if (op == '-') acc -= next;
                else if (op == '*') acc *= next;
                else if (op == '/' && next != 0) acc /= next;
            }
            if (acc == (long) acc) {
                return String.valueOf((long) acc);
            }
            return String.valueOf(acc);
        } catch (Exception ignored) {
            return "0";
        }
    }

    private void commitText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && text != null) {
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
        if (ic == null) return;
        EditorInfo ei = getCurrentInputEditorInfo();
        if (ei != null && (ei.imeOptions & EditorInfo.IME_MASK_ACTION) != EditorInfo.IME_ACTION_NONE) {
            ic.performEditorAction(ei.imeOptions & EditorInfo.IME_MASK_ACTION);
        } else {
            ic.commitText("\n", 1);
        }
    }

    private int darken(int color, float factor) {
        return Color.argb(
            Color.alpha(color),
            Math.max(0, Math.min(255, Math.round(Color.red(color) * factor))),
            Math.max(0, Math.min(255, Math.round(Color.green(color) * factor))),
            Math.max(0, Math.min(255, Math.round(Color.blue(color) * factor)))
        );
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}
