package ui;

import engine.ArcadeDifficulty;
import engine.GameMode;
import fighters.FighterRoster;
import fighters.FighterStats;
import util.AssetLoader;
import util.LeaderboardManager;
import util.ProfileManager;
import util.TutorialManager;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class MainMenuFrame extends JFrame {
    private final JComboBox<String> p1Box = new JComboBox<>();
    private final JComboBox<String> p2Box = new JComboBox<>();
    private final JComboBox<String> profileBox = new JComboBox<>();
    private final PortraitPreviewPanel p1Portrait = new PortraitPreviewPanel();
    private final PortraitPreviewPanel p2Portrait = new PortraitPreviewPanel();
    private final List<FighterStats> roster = FighterRoster.getRoster();
    private List<FighterStats> selectableRoster = new ArrayList<>();
    private final BufferedImage infoBackground = AssetLoader.loadImage("assets/ui/info_bg.png", 960, 600);

    public MainMenuFrame() {
        setTitle("Nightfall Tactics");
        util.SoundPlayer.playMenuHook();
        setSize(1366, 820);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setContentPane(new BackgroundPanel());
        setLayout(new BorderLayout(12, 12));

        JPanel titlePanel = new JPanel(new GridLayout(4, 1));
        titlePanel.setOpaque(false);
        titlePanel.setBorder(BorderFactory.createEmptyBorder(18, 12, 6, 12));
        JLabel title = new JLabel("", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Arial", Font.BOLD, 34));
        JLabel subtitle = new JLabel("", SwingConstants.CENTER);
        subtitle.setForeground(new Color(240, 210, 120));
        subtitle.setFont(new Font("Arial", Font.PLAIN, 18));
        JLabel hint = new JLabel("Choose a profile", SwingConstants.CENTER);
        hint.setForeground(new Color(210, 210, 210));
        JPanel profilePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        profilePanel.setOpaque(false);
        JLabel profileLabel = new JLabel("Active Profile:");
        profileLabel.setForeground(Color.WHITE);
        profileLabel.setFont(new Font("Arial", Font.BOLD, 15));
        refreshProfileLabels();
        profileBox.setSelectedIndex(ProfileManager.getActiveSlot() - 1);
        profileBox.addActionListener(e -> {
            ProfileManager.setActiveSlot(profileBox.getSelectedIndex() + 1);
            refreshRosterBoxes();
        });
        JButton renameProfile = createButton("RENAME PROFILE");
        renameProfile.addActionListener(e -> renameCurrentProfile());
        profilePanel.add(profileLabel);
        profilePanel.add(profileBox);
        profilePanel.add(renameProfile);

        titlePanel.add(title);
        titlePanel.add(subtitle);
        titlePanel.add(hint);
        titlePanel.add(profilePanel);
        add(titlePanel, BorderLayout.NORTH);

        JPanel menuPanel = new JPanel(new GridLayout(0, 1, 0, 10));
        menuPanel.setBackground(new Color(10, 14, 24, 220));
        menuPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(232, 188, 84, 180), 2),
                BorderFactory.createEmptyBorder(22, 18, 22, 18)
        ));

        JButton story = createButton("STORY MODE");
        JButton quickBattle = createButton("QUICK BATTLE VS AI");
        JButton tournament = createButton("TOURNAMENT MODE");
        JButton arcade = createButton("ARCADE MODE");
        JButton pvp = createButton("PLAYER VS PLAYER");
        JButton profile = createButton("PROFILE STATS");
        JButton unlocks = createButton("FIGHTER UNLOCKS");
        JButton upgrades = createButton("PROFILE UPGRADES");
        JButton codex = createButton("FIGHTER CODEX");
        JButton leaderboards = createButton("LEADERBOARDS");
        JButton tutorial = createButton("TUTORIAL");
        JButton about = createButton("ABOUT");
        JButton settings = createButton("SETTINGS");
        JButton exit = createButton("EXIT");

        story.addActionListener(e -> start(GameMode.STORY));
        quickBattle.addActionListener(e -> start(GameMode.PVAI));
        tournament.addActionListener(e -> start(GameMode.TOURNAMENT));
        arcade.addActionListener(e -> start(GameMode.ARCADE));
        pvp.addActionListener(e -> start(GameMode.PVP));
        profile.addActionListener(e -> showProfileStats());
        unlocks.addActionListener(e -> showUnlocks());
        upgrades.addActionListener(e -> showUpgrades());
        codex.addActionListener(e -> showCodex());
        leaderboards.addActionListener(e -> showLeaderboards());
        tutorial.addActionListener(e -> showTutorial(true));
        about.addActionListener(e -> showAbout());
        settings.addActionListener(e -> showSettings());
        exit.addActionListener(e -> System.exit(0));

        for (JButton b : new JButton[]{story, quickBattle, tournament, arcade, pvp, profile, unlocks, upgrades, codex, leaderboards, tutorial, about, settings, exit}) {
            menuPanel.add(b);
        }

        p1Box.addActionListener(e -> updatePortraits());
        p2Box.addActionListener(e -> updatePortraits());
        refreshRosterBoxes();

        JPanel selectors = new JPanel(new GridLayout(1, 2, 20, 20));
        selectors.setOpaque(false);
        selectors.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        selectors.add(buildSelectCard("Player 1 Fighter", p1Box, p1Portrait));
        selectors.add(buildSelectCard("Opponent / Rival", p2Box, p2Portrait));

        JPanel center = new JPanel(new BorderLayout(16, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(8, 22, 18, 22));
        JScrollPane menuScroll = new JScrollPane(menuPanel);
        menuScroll.setPreferredSize(new Dimension(320, 0));
        menuScroll.setBorder(BorderFactory.createEmptyBorder());
        menuScroll.getViewport().setOpaque(false);
        menuScroll.setOpaque(false);
        center.add(menuScroll, BorderLayout.WEST);
        center.add(selectors, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        if (TutorialManager.isFirstTimeUser()) SwingUtilities.invokeLater(() -> showTutorial(false));
    }

    private void refreshProfileLabels() {
        profileBox.removeAllItems();
        for (String label : ProfileManager.getSlotLabels()) profileBox.addItem(label);
    }

    private void refreshRosterBoxes() {
        int slot = profileBox.getSelectedIndex() + 1;
        selectableRoster = ProfileManager.filterUnlocked(roster, slot);
        if (selectableRoster.isEmpty()) selectableRoster = new ArrayList<>(roster);
        p1Box.removeAllItems();
        p2Box.removeAllItems();
        for (FighterStats stats : selectableRoster) {
            p1Box.addItem(stats.name);
            p2Box.addItem(stats.name);
        }
        if (p2Box.getItemCount() > 1) p2Box.setSelectedIndex(1);
        updatePortraits();
    }

    private void renameCurrentProfile() {
        int slot = profileBox.getSelectedIndex() + 1;
        String value = JOptionPane.showInputDialog(this, "Enter profile name:", ProfileManager.getProfileName(slot));
        if (value != null) {
            ProfileManager.renameProfile(slot, value);
            refreshProfileLabels();
            profileBox.setSelectedIndex(slot - 1);
        }
    }

    private JPanel buildSelectCard(String labelText, JComboBox<String> box, PortraitPreviewPanel preview) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(new Color(10, 14, 24, 220));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(232, 188, 84, 180), 2),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        JPanel top = new JPanel(new GridLayout(3, 1, 4, 4));
        top.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.BOLD, 18));
        label.setForeground(Color.WHITE);
        box.setFont(new Font("Arial", Font.BOLD, 16));
        JLabel helper = new JLabel("All fighters are unlocked in this build.");
        helper.setFont(new Font("Arial", Font.PLAIN, 12));
        helper.setForeground(new Color(220, 225, 240));
        top.add(label); top.add(box); top.add(helper);
        card.add(top, BorderLayout.NORTH);
        card.add(preview, BorderLayout.CENTER);
        return card;
    }

    private JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setFont(new Font("Arial", Font.BOLD, 15));
        button.setBackground(new Color(245, 190, 70));
        button.setForeground(Color.BLACK);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return button;
    }

    private void updatePortraits() {
        if (selectableRoster.isEmpty()) return;
        int left = Math.max(0, p1Box.getSelectedIndex());
        int right = Math.max(0, p2Box.getSelectedIndex());
        left = Math.min(left, selectableRoster.size() - 1);
        right = Math.min(right, selectableRoster.size() - 1);
        p1Portrait.setFighter(selectableRoster.get(left));
        p2Portrait.setFighter(selectableRoster.get(right));
    }

    private void showProfileStats() {
        int slot = profileBox.getSelectedIndex() + 1;
        JTextArea area = infoArea(ProfileManager.getProfileSummary(slot));
        JOptionPane.showMessageDialog(this, createInfoPanel("PROFILE STATS", area), "Profile Stats", JOptionPane.PLAIN_MESSAGE);
        refreshProfileLabels();
        profileBox.setSelectedIndex(slot - 1);
        refreshRosterBoxes();
    }

    private void showUnlocks() {
        int slot = profileBox.getSelectedIndex() + 1;
        JComboBox<String> box = new JComboBox<>();
        for (FighterStats stats : roster) box.addItem(stats.name);
        JTextArea notes = infoArea(ProfileManager.getUnlockedFightersText(slot));
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setOpaque(false);
        content.add(notes, BorderLayout.CENTER);
        content.add(box, BorderLayout.SOUTH);
        int result = JOptionPane.showConfirmDialog(this, createInfoPanel("FIGHTER UNLOCKS", content), "Fighter Unlocks", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION && box.getSelectedItem() != null) {
            String message = ProfileManager.purchaseUnlock(box.getSelectedItem().toString());
            JOptionPane.showMessageDialog(this, message, "Unlock Result", JOptionPane.INFORMATION_MESSAGE);
            refreshProfileLabels();
            profileBox.setSelectedIndex(slot - 1);
            refreshRosterBoxes();
        }
    }

    private void showUpgrades() {
        String[] options = {"health", "damage", "mana"};
        JComboBox<String> box = new JComboBox<>(new String[]{"Health Core", "Damage Drive", "Mana Battery"});
        JTextArea notes = infoArea(ProfileManager.getProfileSummary(ProfileManager.getActiveSlot()));
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setOpaque(false);
        content.add(notes, BorderLayout.CENTER);
        content.add(box, BorderLayout.SOUTH);
        int result = JOptionPane.showConfirmDialog(this, createInfoPanel("PROFILE UPGRADES", content), "Profile Upgrades", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            String message = ProfileManager.upgradeStat(options[box.getSelectedIndex()]);
            JOptionPane.showMessageDialog(this, message, "Upgrade Result", JOptionPane.INFORMATION_MESSAGE);
            refreshProfileLabels();
            refreshRosterBoxes();
        }
    }

    private void showCodex() {
        JComboBox<String> box = new JComboBox<>();
        for (FighterStats stats : roster) box.addItem(stats.name);
        JTextArea area = infoArea(ProfileManager.getCodexEntry(roster.get(0)));
        box.addActionListener(e -> {
            int idx = Math.max(0, box.getSelectedIndex());
            area.setText(ProfileManager.getCodexEntry(roster.get(idx)));
        });
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setOpaque(false);
        content.add(area, BorderLayout.CENTER);
        content.add(box, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, createInfoPanel("FIGHTER CODEX", content), "Fighter Codex", JOptionPane.PLAIN_MESSAGE);
    }

    private void showLeaderboards() {
        JTextArea area = infoArea(LeaderboardManager.getLeaderboardText() + "\n\n" + LeaderboardManager.getArcadeLeaderboardText());
        JOptionPane.showMessageDialog(this, createInfoPanel("LEADERBOARDS", area), "Leaderboards", JOptionPane.PLAIN_MESSAGE);
    }

    private void showTutorial(boolean fromMenu) {
        JTextArea area = infoArea(
                "WELCOME TO NIGHTFALL TACTICS\n" +
                        "=============================\n\n" +
                        "Modes included:\n" +
                        "• Quick Battle = one AI match for fast practice and rewards\n" +
                        "• Story Mode = a four-fight route with short narrative flavor\n" +
                        "• Tournament = three AI opponents in bracket order\n" +
                        "• Arcade = floor climb with boss floors\n" +
                        "• Player vs Player = local versus battle\n\n" +
                        "New menu systems:\n" +
                        "• Fighter Unlocks = spend coins to buy level-gated fighters\n" +
                        "• Profile Upgrades = buy HP, damage, and mana bonuses\n" +
                        "• Fighter Codex = read each fighter's move summary\n\n" +
                        "Player 1: A / D move, W jump, S crouch, B block, F/G/V attacks, R special, T ultimate\n" +
                        "Player 2: Left / Right move, Up jump, Down crouch, M block, J/K/N attacks, O special, P ultimate"
        );
        JOptionPane.showMessageDialog(this, createInfoPanel(fromMenu ? "TUTORIAL" : "WELCOME", area), "Tutorial", JOptionPane.PLAIN_MESSAGE);
    }

    private void showSettings() { new SettingsDialog(this).setVisible(true); }

    private void showAbout() {
        JTextArea area = infoArea(
                "Nightfall Tactics: Tekken Style Ultimate Expansion\n" +
                        "=============================================\n\n" +
                        "This Java Swing build expands the prototype with progression systems plus simple sprite-sheet animation, audio hooks, and cleaner story chapter cards.\n\n" +
                        "Included now:\n" +
                        "• Story Mode\n• Tournament Mode\n• Quick Battle vs AI\n• Arcade Mode\n• Profile slots with XP, levels, coins, unlocks, and upgrades\n• Fighter Codex\n• Local PvP\n• Specials, ultimates, stun, knockback, cooldowns, and AI opponents"
        );
        JOptionPane.showMessageDialog(this, createInfoPanel("ABOUT THE GAME", area), "About", JOptionPane.PLAIN_MESSAGE);
    }

    private JTextArea infoArea(String text) {
        JTextArea area = new JTextArea(text);
        area.setWrapStyleWord(true);
        area.setLineWrap(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setFont(new Font("Monospaced", Font.BOLD, 17));
        area.setForeground(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(25, 28, 25, 28));
        return area;
    }

    private JPanel createInfoPanel(String heading, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(infoBackground, 0, 0, getWidth(), getHeight(), null);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(8, 10, 18, 170));
                g2.fillRoundRect(20, 20, getWidth() - 40, getHeight() - 40, 30, 30);
                g2.setColor(new Color(245, 190, 70, 190));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(20, 20, getWidth() - 40, getHeight() - 40, 30, 30);
                g2.dispose();
            }
        };
        panel.setPreferredSize(new Dimension(820, 500));
        panel.setOpaque(false);
        JLabel label = new JLabel(heading, SwingConstants.CENTER);
        label.setForeground(new Color(255, 211, 108));
        label.setFont(new Font("Arial", Font.BOLD, 28));
        label.setBorder(BorderFactory.createEmptyBorder(18, 12, 0, 12));
        panel.add(label, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void start(GameMode mode) {
        if (selectableRoster.isEmpty()) return;
        FighterStats left = selectableRoster.get(Math.max(0, p1Box.getSelectedIndex()));
        FighterStats right = selectableRoster.get(Math.max(0, p2Box.getSelectedIndex()));
        ArcadeDifficulty difficulty = ArcadeDifficulty.NORMAL;
        if (mode == GameMode.ARCADE) {
            difficulty = chooseArcadeDifficulty();
            if (difficulty == null) return;
        }
        String title = switch (mode) {
            case PVP -> "Nightfall Tactics - Tekken Style PvP";
            case PVAI -> "Nightfall Tactics - Quick Battle";
            case STORY -> "Nightfall Tactics - Story Mode";
            case TOURNAMENT -> "Nightfall Tactics - Tournament Mode";
            default -> "Nightfall Tactics - Tekken Style Arcade";
        };
        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setUndecorated(true);
        frame.setContentPane(new engine.GamePanel(mode, left, right, difficulty));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        frame.setSize(screen);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (gd.isFullScreenSupported()) gd.setFullScreenWindow(frame);
        frame.setVisible(true);
        frame.toFront();
    }

    private ArcadeDifficulty chooseArcadeDifficulty() {
        JComboBox<ArcadeDifficulty> box = new JComboBox<>(ArcadeDifficulty.values());
        box.setSelectedItem(ArcadeDifficulty.BEGINNER);
        JTextArea notes = infoArea(
                "Choose an arcade run difficulty.\n\n" +
                        "Beginner: extra continue, gentler enemy scaling.\n" +
                        "Normal: balanced default challenge.\n" +
                        "Hard: stronger AI and tighter recovery.\n" +
                        "Nightmare: no continues and stronger bosses."
        );
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setOpaque(false);
        content.add(notes, BorderLayout.CENTER);
        content.add(box, BorderLayout.SOUTH);
        int result = JOptionPane.showConfirmDialog(this, createInfoPanel("ARCADE DIFFICULTY", content), "Arcade Difficulty", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? (ArcadeDifficulty) box.getSelectedItem() : null;
    }

    private class BackgroundPanel extends JPanel {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.drawImage(infoBackground, 0, 0, getWidth(), getHeight(), null);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(5, 8, 18, 120));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }
}
