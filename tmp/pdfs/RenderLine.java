import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

public class RenderLine {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                StraightLine panel = new StraightLine();
                panel.setSize(panel.getPreferredSize());
                BufferedImage image = new BufferedImage(1040, 600, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                g.scale(2, 2);
                panel.printAll(g);
                g.dispose();
                if (image.getRGB(520, 300) != new Color(25, 90, 170).getRGB())
                    throw new AssertionError("Line midpoint was not rendered");
                if (image.getRGB(520, 100) != Color.WHITE.getRGB())
                    throw new AssertionError("Background is not white");
                ImageIO.write(image, "png", new File("output/pdf/straight_line_result.png"));
                System.out.println("PASS: Swing panel rendered; midpoint and background verified.");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
}
