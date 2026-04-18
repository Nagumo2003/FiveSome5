package util;

import engine.GameMode;

import javax.sound.sampled.*;
import java.awt.*;
import java.io.File;

public class SoundPlayer {
    private static boolean enabled = true;
    private static int masterVolume = 85;
    private static int sfxVolume = 90;
    private static String currentModeTrack = "menu";

    static {
        reloadSettings();
    }

    public static void reloadSettings() {
        enabled = SettingsManager.isAudioEnabled();
        masterVolume = SettingsManager.getMasterVolume();
        sfxVolume = SettingsManager.getSfxVolume();
    }

    public static void play(String path) {
        if (!enabled) return;
        try {
            File file = new File(path);
            if (!file.exists()) {
                beep();
                return;
            }
            AudioInputStream audio = AudioSystem.getAudioInputStream(file);
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            applyVolume(clip);
            clip.start();
        } catch (Exception ex) {
            beep();
        }
    }

    public static void playModeHook(GameMode mode) {
        if (!enabled) return;
        currentModeTrack = switch (mode) {
            case STORY -> "story";
            case TOURNAMENT -> "tournament";
            case ARCADE -> "arcade";
            case PVAI -> "quick_battle";
            case PVP -> "versus";
        };
        pulse(mode == GameMode.STORY ? 3 : mode == GameMode.ARCADE ? 2 : 1);
    }

    public static void playMenuHook() {
        if (!enabled) return;
        currentModeTrack = "menu";
        pulse(1);
    }

    public static void playRoundStart() {
        pulse(1);
    }

    public static void playImpact(boolean ultimate) {
        pulse(ultimate ? 3 : 1);
    }

    public static String getCurrentModeTrack() {
        return currentModeTrack;
    }

    private static void pulse(int count) {
        if (!enabled || masterVolume <= 0 || sfxVolume <= 0) return;
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        for (int i = 0; i < count; i++) {
            toolkit.beep();
            try { Thread.sleep(ultimateDelay(i, count)); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
    }

    private static int ultimateDelay(int i, int count) {
        return count >= 3 ? 55 : 35;
    }

    private static void applyVolume(Clip clip) {
        try {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            double fraction = Math.max(0.0001, (masterVolume / 100.0) * (sfxVolume / 100.0));
            float dB = (float) (20.0 * Math.log10(fraction));
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
        } catch (Exception ignored) {
        }
    }

    private static void beep() {
        if (enabled && masterVolume > 0 && sfxVolume > 0) {
            Toolkit.getDefaultToolkit().beep();
        }
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }
}
