package util;

import fighters.FighterStats;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ProfileManager {
    private static final String FILE_NAME = "profiles.properties";
    private static final int SLOT_COUNT = 3;
    private static final Properties props = new Properties();
    private static int activeSlot = 1;

    static { load(); }

    public static void load() {
        try (FileInputStream in = new FileInputStream(FILE_NAME)) { props.load(in); } catch (IOException ignored) {}
        for (int i = 1; i <= SLOT_COUNT; i++) {
            props.putIfAbsent(key(i, "name"), "Profile " + i);
            props.putIfAbsent(key(i, "xp"), "0");
            props.putIfAbsent(key(i, "level"), "1");
            props.putIfAbsent(key(i, "coins"), "0");
            props.putIfAbsent(key(i, "storyWins"), "0");
            props.putIfAbsent(key(i, "tournamentWins"), "0");
            props.putIfAbsent(key(i, "arcadeBest"), "0");
            props.putIfAbsent(key(i, "quickWins"), "0");
            props.putIfAbsent(key(i, "healthUpgrade"), "0");
            props.putIfAbsent(key(i, "damageUpgrade"), "0");
            props.putIfAbsent(key(i, "manaUpgrade"), "0");
        }
        props.putIfAbsent("activeSlot", "1");
        activeSlot = clampSlot(parseInt(props.getProperty("activeSlot"), 1));
        ensureDefaultUnlocks();
        save();
    }

    private static void ensureDefaultUnlocks() {
        String[] allFighters = {"Christopher","Punch","Jason Tulfo","Wilson","Earl","Sana","Papi Robinhood","Lixcia","Manny Bangay","Marytes"};
        for (int i = 1; i <= SLOT_COUNT; i++) {
            for (String fighter : allFighters) unlockByName(i, fighter);
        }
    }

    public static void save() {
        props.setProperty("activeSlot", String.valueOf(activeSlot));
        try (FileOutputStream out = new FileOutputStream(FILE_NAME)) { props.store(out, "Nightfall Tactics Profiles"); } catch (IOException ignored) {}
    }

    public static String[] getSlotLabels() {
        String[] labels = new String[SLOT_COUNT];
        for (int i = 1; i <= SLOT_COUNT; i++) labels[i - 1] = "Slot " + i + " - " + getProfileName(i) + " (Lv " + getLevel(i) + ")";
        return labels;
    }

    public static void setActiveSlot(int slot) { activeSlot = clampSlot(slot); save(); }
    public static int getActiveSlot() { return activeSlot; }
    public static String getProfileName(int slot) { return props.getProperty(key(slot, "name"), "Profile " + clampSlot(slot)); }
    public static void renameProfile(int slot, String name) {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty()) cleaned = "Profile " + clampSlot(slot);
        props.setProperty(key(slot, "name"), cleaned);
        save();
    }

    public static int getLevel(int slot) { return parseInt(props.getProperty(key(slot, "level")), 1); }
    public static int getXp(int slot) { return parseInt(props.getProperty(key(slot, "xp")), 0); }
    public static int getCoins(int slot) { return parseInt(props.getProperty(key(slot, "coins")), 0); }
    public static int getStoryWins(int slot) { return parseInt(props.getProperty(key(slot, "storyWins")), 0); }
    public static int getTournamentWins(int slot) { return parseInt(props.getProperty(key(slot, "tournamentWins")), 0); }
    public static int getArcadeBest(int slot) { return parseInt(props.getProperty(key(slot, "arcadeBest")), 0); }
    public static int getQuickWins(int slot) { return parseInt(props.getProperty(key(slot, "quickWins")), 0); }
    public static int getHealthUpgradeLevel(int slot) { return parseInt(props.getProperty(key(slot, "healthUpgrade")), 0); }
    public static int getDamageUpgradeLevel(int slot) { return parseInt(props.getProperty(key(slot, "damageUpgrade")), 0); }
    public static int getManaUpgradeLevel(int slot) { return parseInt(props.getProperty(key(slot, "manaUpgrade")), 0); }
    public static int getHealthBonus(int slot) { return getHealthUpgradeLevel(slot) * 12; }
    public static int getDamageBonus(int slot) { return getDamageUpgradeLevel(slot) * 2; }
    public static int getManaBonus(int slot) { return getManaUpgradeLevel(slot) * 6; }

    public static String awardForQuickWin() { increment("quickWins", 1); return awardXpAndCoins(70, 30, "Quick Battle victory"); }
    public static String awardForTournamentRun(boolean champion) { if (champion) increment("tournamentWins", 1); return awardXpAndCoins(champion ? 180 : 90, champion ? 120 : 45, champion ? "Tournament Champion" : "Tournament progress"); }
    public static String awardForStoryRun(boolean cleared) { if (cleared) increment("storyWins", 1); return awardXpAndCoins(cleared ? 220 : 100, cleared ? 140 : 50, cleared ? "Story route cleared" : "Story route progress"); }
    public static String awardForArcadeFloorClear(int floors) { setMax("arcadeBest", floors); return awardXpAndCoins(Math.max(80, floors * 28), Math.max(35, floors * 14), "Arcade run reward"); }

    private static String awardXpAndCoins(int xpGain, int coinGain, String label) {
        int slot = activeSlot, oldLevel = getLevel(slot), xp = getXp(slot) + xpGain, coins = getCoins(slot) + coinGain, level = 1 + xp / 200;
        props.setProperty(key(slot, "xp"), String.valueOf(xp));
        props.setProperty(key(slot, "coins"), String.valueOf(coins));
        props.setProperty(key(slot, "level"), String.valueOf(level));
        save();
        String autoUnlocks = getNowAvailableText(slot);
        StringBuilder sb = new StringBuilder();
        sb.append(getProfileName(slot)).append("\n").append(label).append("\nXP +").append(xpGain).append("   Coins +").append(coinGain).append("\nLevel ").append(level);
        if (level > oldLevel) sb.append("  (LEVEL UP! +").append(level - oldLevel).append(")");
        sb.append("\nTotal XP: ").append(xp).append("   Total Coins: ").append(coins);
        if (!autoUnlocks.isBlank()) sb.append("\n\nNew unlocks:\n").append(autoUnlocks);
        return sb.toString();
    }

    public static List<FighterStats> filterUnlocked(List<FighterStats> roster, int slot) {
        List<FighterStats> available = new ArrayList<>();
        for (FighterStats stats : roster) if (isUnlocked(slot, stats.name)) available.add(stats);
        if (available.isEmpty()) available.addAll(roster);
        return available;
    }

    public static boolean isUnlocked(int slot, String fighterName) {
        return Boolean.parseBoolean(props.getProperty(key(slot, unlockKey(fighterName)), "false"));
    }

    public static String getUnlockRequirementText(String fighterName) {
        return "Playable from the start";
    }

    public static String purchaseUnlock(String fighterName) {
        int slot = activeSlot;
        if (isUnlocked(slot, fighterName)) return fighterName + " is already unlocked.";
        int needLevel = requiredLevel(fighterName);
        int cost = unlockCost(fighterName);
        if (needLevel == 0) {
            unlockByName(slot, fighterName);
            save();
            return fighterName + " unlocked.";
        }
        if (getLevel(slot) < needLevel) return "Need level " + needLevel + " to unlock " + fighterName + ".";
        if (getCoins(slot) < cost) return "Need " + cost + " coins to unlock " + fighterName + ".";
        props.setProperty(key(slot, "coins"), String.valueOf(getCoins(slot) - cost));
        unlockByName(slot, fighterName);
        save();
        return fighterName + " unlocked for " + cost + " coins.";
    }

    public static String upgradeStat(String stat) {
        int slot = activeSlot;
        String suffix;
        String label;
        int cap;
        switch (stat) {
            case "health" -> { suffix = "healthUpgrade"; label = "Health Core"; cap = 5; }
            case "damage" -> { suffix = "damageUpgrade"; label = "Damage Drive"; cap = 5; }
            case "mana" -> { suffix = "manaUpgrade"; label = "Mana Battery"; cap = 5; }
            default -> { return "Unknown upgrade."; }
        }
        int level = parseInt(props.getProperty(key(slot, suffix)), 0);
        if (level >= cap) return label + " is already maxed.";
        int cost = (level + 1) * 90;
        if (getCoins(slot) < cost) return "Need " + cost + " coins for " + label + " Lv." + (level + 1) + ".";
        props.setProperty(key(slot, "coins"), String.valueOf(getCoins(slot) - cost));
        props.setProperty(key(slot, suffix), String.valueOf(level + 1));
        save();
        return label + " upgraded to Lv." + (level + 1) + " for " + cost + " coins.";
    }

    public static String getProfileSummary(int slot) {
        return "Name: " + getProfileName(slot) +
                "\nLevel: " + getLevel(slot) +
                "\nXP: " + getXp(slot) +
                "\nCoins: " + getCoins(slot) +
                "\nQuick Wins: " + getQuickWins(slot) +
                "\nTournament Titles: " + getTournamentWins(slot) +
                "\nStory Clears: " + getStoryWins(slot) +
                "\nBest Arcade Floors: " + getArcadeBest(slot) +
                "\n\nPROFILE UPGRADES" +
                "\nHealth Core Lv." + getHealthUpgradeLevel(slot) + "  (+" + getHealthBonus(slot) + " HP)" +
                "\nDamage Drive Lv." + getDamageUpgradeLevel(slot) + "  (+" + getDamageBonus(slot) + " dmg to attacks)" +
                "\nMana Battery Lv." + getManaUpgradeLevel(slot) + "  (+" + getManaBonus(slot) + " mana)" +
                "\n\nUNLOCKED FIGHTERS" +
                "\n" + getUnlockedFightersText(slot);
    }

    public static String getUnlockedFightersText(int slot) {
        StringBuilder sb = new StringBuilder();
        String[] names = {"Christopher","Punch","Jason Tulfo","Wilson","Earl","Sana","Papi Robinhood","Lixcia","Manny Bangay","Marytes"};
        for (String name : names) {
            sb.append(isUnlocked(slot, name) ? "[Unlocked] " : "[Locked] ").append(name);
            if (!isUnlocked(slot, name)) sb.append(" — ").append(getUnlockRequirementText(name));
            sb.append('\n');
        }
        return sb.toString().trim();
    }

    public static String getCodexEntry(FighterStats stats) {
        return stats.name + "\n" +
                "HP: " + stats.maxHealth + "  Speed: " + stats.speed + "  Mana: " + stats.maxMana + "\n" +
                "Light/Heavy/Kick: " + stats.lightDamage + "/" + stats.heavyDamage + "/" + stats.kickDamage + "\n" +
                "Special: " + stats.specialName + " (" + stats.specialTag + ") dmg " + stats.specialDamage + "\n" +
                "Ultimate: " + stats.ultimateName + " (" + stats.ultimateTag + ") dmg " + stats.ultimateDamage + "\n" +
                "Requirement: Playable from the start";
    }

    private static String getNowAvailableText(int slot) {
        StringBuilder sb = new StringBuilder();
        for (String name : new String[]{"Earl","Sana","Papi Robinhood","Lixcia","Manny Bangay","Marytes"}) {
            if (!isUnlocked(slot, name) && getLevel(slot) >= requiredLevel(name)) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(name).append(" can now be purchased in Fighter Unlocks.");
            }
        }
        return sb.toString();
    }

    private static void increment(String suffix, int amount) { int slot = activeSlot; props.setProperty(key(slot, suffix), String.valueOf(parseInt(props.getProperty(key(slot, suffix)), 0) + amount)); save(); }
    private static void setMax(String suffix, int value) { int slot = activeSlot, current = parseInt(props.getProperty(key(slot, suffix)), 0); props.setProperty(key(slot, suffix), String.valueOf(Math.max(current, value))); save(); }
    private static void unlockByName(int slot, String fighterName) { props.setProperty(key(slot, unlockKey(fighterName)), "true"); }
    private static String unlockKey(String fighterName) { return "unlocked." + fighterName.toLowerCase().replace(' ', '_'); }
    private static int requiredLevel(String fighterName) { return 0; }
    private static int unlockCost(String fighterName) { return 0; }
    private static String key(int slot, String suffix) { return "slot" + clampSlot(slot) + "." + suffix; }
    private static int clampSlot(int slot) { return Math.max(1, Math.min(SLOT_COUNT, slot)); }
    private static int parseInt(String value, int fallback) { try { return Integer.parseInt(value); } catch (Exception ignored) { return fallback; } }
}
