package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;

/**
 * keep_awake_while_playing: keeps the screensaver away while any app is playing sound. Some streaming apps
 * (SonyLIV, Hotstar on the Acer/MOKA Google TV) play video without keeping the screen on, so the screensaver
 * comes up over the video after screen_off_timeout. Google's Ambient mode avoided that by itself; other
 * screensavers do not. Every {@link #CHECK_MS} this asks whether music is active and, if so, holds a screen
 * wake lock a little longer than the next check. Nothing is held while the screen is off or nothing plays.
 */
final class PlaybackAwake {
    private static final long CHECK_MS = 20_000;
    private static final long HOLD_MS = 45_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AudioManager audio;
    private final PowerManager power;
    private final PowerManager.WakeLock lock;
    private final Runnable check = this::check;

    PlaybackAwake(Context ctx) {
        audio = ctx.getSystemService(AudioManager.class);
        power = ctx.getSystemService(PowerManager.class);
        // SCREEN_DIM is deprecated for apps in favour of FLAG_KEEP_SCREEN_ON, but this helper has no window of its own.
        @SuppressWarnings("deprecation")
        PowerManager.WakeLock wl = power.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE, "tvhome:playback");
        wl.setReferenceCounted(false);
        lock = wl;
    }

    void start() {
        handler.removeCallbacks(check);
        handler.post(check);
    }

    void stop() {
        handler.removeCallbacks(check);
        if (lock.isHeld()) lock.release();
    }

    private void check() {
        if (power.isInteractive() && audio.isMusicActive()) {
            lock.acquire(HOLD_MS);
        } else if (lock.isHeld()) {
            lock.release();
        }
        handler.postDelayed(check, CHECK_MS);
    }
}
