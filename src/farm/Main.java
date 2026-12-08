package farm;

import farm.core.Game;

import javax.swing.*;
 
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Vườn Thu - Autumn Farm (Java OOP)");
            Game game = new Game();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(game);
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosing(java.awt.event.WindowEvent e) { game.saveGame(false); }
            });
            frame.pack();
            frame.setMinimumSize(new java.awt.Dimension(640, 400));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            game.requestFocusInWindow();
            game.start();
        });
    }
}
