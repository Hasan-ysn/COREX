package corex.ui;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import javax.swing.JToggleButton;

/** LIBRIX-style sun/moon appearance switch using the COREX palette. */
final class ThemeSwitch extends JToggleButton {
    ThemeSwitch(){
        setContentAreaFilled(false);setBorderPainted(false);setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(92,42));
        getAccessibleContext().setAccessibleName("Dark appearance");
        setToolTipText("Switch between light and dark appearance");
        addChangeListener(e->repaint());
    }
    @Override protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int y=(getHeight()-34)/2,left=(getWidth()-84)/2,middle=y+17;
        g.setColor(Theme.subtle());g.fillRoundRect(left,y,84,34,34,34);
        g.setColor(hasFocus()?Theme.primary():Theme.stroke());g.drawRoundRect(left,y,83,33,34,34);
        g.setColor(Theme.primary());g.fillOval(left+(isSelected()?50:4),y+4,26,26);
        int sun=left+17,moon=left+63;
        g.setColor(isSelected()?Theme.text():Theme.primaryOn());
        g.setStroke(new BasicStroke(1.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.drawOval(sun-4,middle-4,8,8);
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4;g.drawLine(sun+(int)Math.round(6*Math.cos(a)),middle+(int)Math.round(6*Math.sin(a)),
                    sun+(int)Math.round(8*Math.cos(a)),middle+(int)Math.round(8*Math.sin(a)));
        }
        g.setColor(isSelected()?Theme.primaryOn():Theme.text());
        Area crescent=new Area(new Ellipse2D.Double(moon-7,middle-7,14,14));
        crescent.subtract(new Area(new Ellipse2D.Double(moon-2,middle-9,13,13)));g.fill(crescent);g.dispose();
    }
}
