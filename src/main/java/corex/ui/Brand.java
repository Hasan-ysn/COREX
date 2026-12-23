package corex.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.*;

public final class Brand implements Icon {
    private final int size;
    public Brand(int size) { this.size = size; }
    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }
    public static Image image(int size) {
        var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        new Brand(size).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }
    @Override public void paintIcon(Component c, Graphics original, int x, int y) {
        Graphics2D g = (Graphics2D) original.create();
        g.translate(x, y);
        g.scale(size / 64.0, size / 64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x142F40));
        g.fill(new RoundRectangle2D.Double(0, 0, 64, 64, 16, 16));
        g.setColor(Theme.ACCENT);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawRoundRect(15, 15, 34, 34, 8, 8);
        for (int n = 22; n <= 42; n += 10) {
            g.drawLine(n, 9, n, 15); g.drawLine(n, 49, n, 55);
            g.drawLine(9, n, 15, n); g.drawLine(49, n, 55, n);
        }
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(22, 22, 20, 20, 45, 270);
        g.setColor(Theme.BLUE);
        g.fillOval(37, 29, 6, 6);
        g.dispose();
    }
}
