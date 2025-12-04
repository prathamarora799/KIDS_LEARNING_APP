package com.pratham.final_prj;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

public class GameUtils {

    private static final String TAG = "GameUtils";
    private static MediaPlayer player;

    /**
     * Plays a sound stored in res/raw using only the resource name (no extension).
     * Example call: playSound(context, "lion_roar")
     */
    public static void playSound(Context ctx, String rawName) {
        if (ctx == null || rawName == null || rawName.trim().isEmpty()) {
            Log.e(TAG, "Invalid sound request");
            return;
        }

        rawName = rawName.trim().toLowerCase(); // ensure lowercase
        int resId = ctx.getResources().getIdentifier(rawName, "raw", ctx.getPackageName());

        if (resId == 0) {
            Log.e(TAG, "RAW not found: " + rawName);
            return;
        }

        try {
            release(); // release old player safely

            player = MediaPlayer.create(ctx, resId);
            if (player == null) {
                Log.e(TAG, "MediaPlayer.create returned null");
                return;
            }

            player.setOnCompletionListener(mp -> release());
            player.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error: what=" + what + " extra=" + extra);
                release();
                return true;
            });

            player.start();

        } catch (Exception e) {
            Log.e(TAG, "playSound exception", e);
            release();
        }
    }

    /** Safely release MediaPlayer */
    public static void release() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.reset();
                player.release();
            }
        } catch (Exception ignored) {}
        finally { player = null; }
    }
}
