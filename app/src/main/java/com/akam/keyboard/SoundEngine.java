package com.akam.keyboard;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

public class SoundEngine {

    public static final String[] SOUND_NAMES = {
        "۱. اندروید کلاسیک",
        "۲. آیفون لمسی (Taptic)",
        "۳. سامسونگ مدرن",
        "۴. شیائومی نرم",
        "۵. مکانیکی آبی (Clicky)",
        "۶. مکانیکی قرمز (Linear)",
        "۷. مکانیکی قهوه‌ای (Tactile)",
        "۸. ماشین‌تحریر قدیمی",
        "۹. حباب آب",
        "۱۰. ضربه چوبی",
        "۱۱. ضربه شیشه‌ای",
        "۱۲. تپ نرم (Soft Tap)",
        "۱۳. نبض نئون",
        "۱۴. کلیک تیز (Crisp)",
        "۱۵. بیس عمیق (Bass)",
        "۱۶. قطره شفاف",
        "۱۷. کلید سرامیکی",
        "۱۸. زنگ ملایم",
        "۱۹. ضربه فلزی سبک",
        "۲۰. دکمه بازی (Retro)",
        "۲۱. کلیک کاغذی",
        "۲۲. نبض دیجیتال",
        "۲۳. ضربه خنثی",
        "۲۴. صدای ظریف (Whisper)",
        "۲۵. کلیک استودیویی",
        "۲۶. تپ گرم",
        "۲۷. ضربه کوتاه",
        "۲۸. کلیک شفاف",
        "۲۹. نبض سریع",
        "۳۰. بی‌صدا / مینیمال"
    };

    private static final int SAMPLE_RATE = 22050;
    private final Context context;
    private final KeyboardPrefs prefs;
    private Vibrator vibrator;

    public SoundEngine(Context context, KeyboardPrefs prefs) {
        this.context = context.getApplicationContext();
        this.prefs = prefs;
        try {
            VibratorManager vm = (VibratorManager) this.context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) {
                vibrator = vm.getDefaultVibrator();
            }
        } catch (Exception ignored) {
        }
    }

    public void playKeyFeedback(boolean isSpecialKey) {
        if (prefs.isVibrateEnabled()) {
            try {
                if (vibrator != null && vibrator.hasVibrator()) {
                    int ms = isSpecialKey ? 22 : 15;
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } catch (Exception ignored) {
            }
        }

        int style = prefs.getSoundStyle();
        int volPercent = prefs.getSoundVolume();
        if (volPercent <= 0 || style == 29) {
            return;
        }

        final float gain = Math.max(0.02f, Math.min(1.0f, volPercent / 100f));
        final int safeStyle = Math.max(0, Math.min(28, style));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    playSynthesizedSound(safeStyle, gain);
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void playSynthesizedSound(int style, float gain) {
        int durationMs = 24;
        double baseFreq = 520.0;
        double endFreq = 260.0;
        boolean clickyNoise = false;

        switch (style) {
            case 0: durationMs = 20; baseFreq = 620; endFreq = 320; break; // اندروید کلاسیک
            case 1: durationMs = 16; baseFreq = 920; endFreq = 480; clickyNoise = true; break; // آیفون لمسی
            case 2: durationMs = 22; baseFreq = 740; endFreq = 390; break; // سامسونگ مدرن
            case 3: durationMs = 26; baseFreq = 460; endFreq = 240; break; // شیائومی نرم
            case 4: durationMs = 28; baseFreq = 1450; endFreq = 720; clickyNoise = true; break; // مکانیکی آبی
            case 5: durationMs = 22; baseFreq = 580; endFreq = 300; break; // مکانیکی قرمز
            case 6: durationMs = 24; baseFreq = 860; endFreq = 410; clickyNoise = true; break; // مکانیکی قهوه‌ای
            case 7: durationMs = 34; baseFreq = 1150; endFreq = 350; clickyNoise = true; break; // ماشین‌تحریر
            case 8: durationMs = 36; baseFreq = 380; endFreq = 980; break; // حباب آب
            case 9: durationMs = 25; baseFreq = 430; endFreq = 290; break; // ضربه چوبی
            case 10: durationMs = 22; baseFreq = 1680; endFreq = 1120; break; // ضربه شیشه‌ای
            case 11: durationMs = 24; baseFreq = 360; endFreq = 210; break; // تپ نرم
            case 12: durationMs = 30; baseFreq = 880; endFreq = 1320; break; // نبض نئون
            case 13: durationMs = 18; baseFreq = 1340; endFreq = 640; clickyNoise = true; break; // کلیک تیز
            case 14: durationMs = 35; baseFreq = 190; endFreq = 95; break; // بیس عمیق
            case 15: durationMs = 28; baseFreq = 790; endFreq = 1240; break; // قطره شفاف
            case 16: durationMs = 24; baseFreq = 690; endFreq = 340; clickyNoise = true; break; // کلید سرامیکی
            case 17: durationMs = 32; baseFreq = 1040; endFreq = 780; break; // زنگ ملایم
            case 18: durationMs = 20; baseFreq = 1520; endFreq = 960; clickyNoise = true; break; // ضربه فلزی سبک
            case 19: durationMs = 26; baseFreq = 540; endFreq = 820; break; // دکمه بازی
            case 20: durationMs = 22; baseFreq = 980; endFreq = 420; clickyNoise = true; break; // کلیک کاغذی
            case 21: durationMs = 24; baseFreq = 760; endFreq = 1140; break; // نبض دیجیتال
            case 22: durationMs = 22; baseFreq = 490; endFreq = 270; break; // ضربه خنثی
            case 23: durationMs = 18; baseFreq = 510; endFreq = 310; break; // صدای ظریف
            case 24: durationMs = 24; baseFreq = 820; endFreq = 410; clickyNoise = true; break; // کلیک استودیویی
            case 25: durationMs = 28; baseFreq = 410; endFreq = 230; break; // تپ گرم
            case 26: durationMs = 16; baseFreq = 660; endFreq = 330; break; // ضربه کوتاه
            case 27: durationMs = 22; baseFreq = 1220; endFreq = 680; break; // کلیک شفاف
            case 28: durationMs = 18; baseFreq = 910; endFreq = 520; break; // نبض سریع
            default: break;
        }

        int numSamples = Math.max(200, (SAMPLE_RATE * durationMs) / 1000);
        short[] buffer = new short[numSamples];
        double phase = 0.0;
        long seed = 1337L;

        for (int i = 0; i < numSamples; i++) {
            double progress = (double) i / numSamples;
            double env = Math.sin(Math.PI * progress);
            double freq = baseFreq + (endFreq - baseFreq) * progress;
            phase += (2.0 * Math.PI * freq) / SAMPLE_RATE;

            double tone = Math.sin(phase);
            double sampleVal = tone * env;

            if (clickyNoise && progress < 0.35) {
                seed = (seed * 1664525L + 1013904223L) & 0xffffffffL;
                double noise = ((seed / (double) 0xffffffffL) * 2.0 - 1.0) * (1.0 - (progress / 0.35));
                sampleVal = 0.65 * sampleVal + 0.35 * noise;
            }

            double finalAmp = sampleVal * gain * 0.45;
            buffer[i] = (short) (Math.max(-1.0, Math.min(1.0, finalAmp)) * Short.MAX_VALUE);
        }

        AudioTrack track = new AudioTrack.Builder()
            .setAudioAttributes(
                new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.length * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build();

        track.write(buffer, 0, buffer.length);
        track.play();
        try {
            Thread.sleep(durationMs + 15);
        } catch (InterruptedException ignored) {
        }
        track.release();
    }
}
