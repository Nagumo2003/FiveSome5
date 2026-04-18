package ui;

import javax.swing.*;
import java.awt.*;

public class ResultFrame extends JFrame {
    public ResultFrame(String message) {
        setTitle("Match Result");
        setSize(760, 420);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(14, 16, 28));
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(245, 190, 70), 2),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JLabel title = new JLabel("BATTLE RESULTS", SwingConstants.CENTER);
        title.setForeground(new Color(255, 211, 108));
        title.setFont(new Font("Arial", Font.BOLD, 28));
        root.add(title, BorderLayout.NORTH);

        JTextArea area = new JTextArea(message);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Monospaced", Font.BOLD, 20));
        area.setBackground(new Color(14, 16, 28));
        area.setForeground(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        root.add(area, BorderLayout.CENTER);

        JButton ok = new JButton("Return");
        ok.setFont(new Font("Arial", Font.BOLD, 16));
        ok.addActionListener(e -> dispose());
        JPanel p = new JPanel();
        p.setBackground(new Color(14, 16, 28));
        p.add(ok);
        root.add(p, BorderLayout.SOUTH);
        add(root, BorderLayout.CENTER);
        setVisible(true);
    }
}
