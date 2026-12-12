package com.akam.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class KeyboardPrefs {

    private static final String PREF_NAME = "akam_keyboard_prefs";
    private final SharedPreferences prefs;

    public static final int STYLE_GLASS = 0;
    public static final int STYLE_FLAT = 1;
    public static final int STYLE_3D = 2;

    public KeyboardPrefs(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // حالت تم: 0=شیشه‌ای، 1=تخت، 2=سه‌بعدی
    public int getThemeStyle() {
        return prefs.getInt("theme_style", STYLE_GLASS);
    }
    public void setThemeStyle(int style) {
        prefs.edit().putInt("theme_style", style).apply();
    }

    // رنگ‌ها
    public int getBgColor() {
        return prefs.getInt("bg_color", Color.parseColor("#0A0A0D"));
    }
    public void setBgColor(int color) {
        prefs.edit().putInt("bg_color", color).apply();
    }

    public int getKeyColor() {
        return prefs.getInt("key_color", Color.parseColor("#141418"));
    }
    public void setKeyColor(int color) {
        prefs.edit().putInt("key_color", color).apply();
    }

    public int getTextColor() {
        return prefs.getInt("text_color", Color.parseColor("#EF233C"));
    }
    public void setTextColor(int color) {
        prefs.edit().putInt("text_color", color).apply();
    }

    public int getSubTextColor() {
        return prefs.getInt("sub_text_color", Color.parseColor("#FF6B7A"));
    }
    public void setSubTextColor(int color) {
        prefs.edit().putInt("sub_text_color", color).apply();
    }

    public int getAccentColor() {
        return prefs.getInt("accent_color", Color.parseColor("#EF233C"));
    }
    public void setAccentColor(int color) {
        prefs.edit().putInt("accent_color", color).apply();
    }

    // اندازه کلیدها و فونت
    public int getKeyHeightDp() {
        return prefs.getInt("key_height_dp", 52);
    }
    public void setKeyHeightDp(int dp) {
        prefs.edit().putInt("key_height_dp", dp).apply();
    }

    public float getTextSizeSp() {
        return prefs.getFloat("text_size_sp", 20f);
    }
    public void setTextSizeSp(float sp) {
        prefs.edit().putFloat("text_size_sp", sp).apply();
    }

    // صدا، ویبره و افکت
    public int getSoundStyle() {
        return prefs.getInt("sound_style", 0);
    }
    public void setSoundStyle(int style) {
        prefs.edit().putInt("sound_style", style).apply();
    }

    public int getSoundVolume() {
        return prefs.getInt("sound_volume", 70);
    }
    public void setSoundVolume(int vol) {
        prefs.edit().putInt("sound_volume", vol).apply();
    }

    public boolean isVibrateEnabled() {
        return prefs.getBoolean("vibrate_enabled", true);
    }
    public void setVibrateEnabled(boolean enabled) {
        prefs.edit().putBoolean("vibrate_enabled", enabled).apply();
    }

    public int getEffectStyle() {
        return prefs.getInt("effect_style", 1);
    }
    public void setEffectStyle(int style) {
        prefs.edit().putInt("effect_style", style).apply();
    }

    // حالت تک‌دست: 0=عادی، 1=راست، 2=چپ
    public int getOneHandMode() {
        return prefs.getInt("one_hand_mode", 0);
    }
    public void setOneHandMode(int mode) {
        prefs.edit().putInt("one_hand_mode", mode).apply();
    }

    // سرعت پاک کردن (میلی‌ثانیه)
    public int getDeleteSpeedMs() {
        return prefs.getInt("delete_speed_ms", 65);
    }
    public void setDeleteSpeedMs(int ms) {
        prefs.edit().putInt("delete_speed_ms", ms).apply();
    }
}
