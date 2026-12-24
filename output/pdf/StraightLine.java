import java.awt.*;
import javax.swing.*;

public class StraightLine extends JPanel {
    public StraightLine() {
        setPreferredSize(new Dimension(520, 300));
        setBackground(Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(new Color(25, 90, 170));
        g2.setStroke(new BasicStroke(3));
        g2.drawLine(60, 150, 460, 150);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("(60, 150)", 40, 185);
        g2.drawString("(460, 150)", 410, 185);
        g2.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Straight Line - Swing");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new StraightLine());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
