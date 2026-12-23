package corex.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

/** Small, consistent line icons for the course navigation and module cards. */
final class ModuleIcon implements Icon {
    private final String module;
    private final int size;
    private final boolean badge;

    ModuleIcon(String module, int size, boolean badge) {
        this.module = module;
        this.size = size;
        this.badge = badge;
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x, y);
        if (badge) {
            g.setColor(Theme.selected());
            g.fill(new RoundRectangle2D.Float(0,0,size,size,16,16));
        }
        double inset = badge ? 9 : 1;
        g.translate(inset,inset);
        g.scale((size-inset*2)/24.0,(size-inset*2)/24.0);
        g.setColor(badge ? Theme.primaryText() : component.getForeground());
        g.setStroke(new BasicStroke(1.65f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        switch (module) {
            case "Dashboard" -> {
                g.drawRoundRect(3,3,7,7,3,3); g.drawRoundRect(14,3,7,7,3,3);
                g.drawRoundRect(3,14,7,7,3,3); g.drawRoundRect(14,14,7,7,3,3);
            }
            case "CPU registers", "LMC processor", "Instruction lab" -> {
                g.drawRoundRect(6,6,12,12,4,4); g.drawRoundRect(9,9,6,6,2,2);
                for (int i=8;i<=16;i+=4) {g.drawLine(i,3,i,6);g.drawLine(i,18,i,21);g.drawLine(3,i,6,i);g.drawLine(18,i,21,i);}
            }
            case "Instruction cycle", "Program simulation" -> {
                g.drawArc(4,4,16,16,30,145);g.drawArc(4,4,16,16,210,145);
                g.drawPolyline(new int[]{16,20,20},new int[]{4,4,8},3);
                g.drawPolyline(new int[]{8,4,4},new int[]{20,20,16},3);
                g.drawLine(12,8,12,12);g.drawLine(12,12,15,13);
            }
            case "Program builder" -> {
                for(int i=0;i<3;i++)g.drawRoundRect(4+i*2,3+i*6,13,5,2,2);
            }
            case "Pipelining", "Five-stage pipeline" -> {
                for(int i=0;i<3;i++)g.drawRoundRect(3+i*4,4+i*6,11,4,2,2);
                g.drawLine(17,4,21,4);g.drawLine(19,2,21,4);g.drawLine(19,6,21,4);
            }
            case "Cache memory", "Cache mapping" -> {
                g.drawRoundRect(3,4,18,16,4,4);
                for(int i=8;i<=16;i+=4){g.drawLine(6,i,18,i);}
                g.drawLine(11,5,11,19);
            }
            case "ALU", "ALU flags" -> {
                g.drawRoundRect(3,3,18,18,4,4);
                g.drawLine(6,8,10,8);g.drawLine(8,6,8,10);
                g.drawLine(14,8,18,8);
                g.drawLine(6,14,10,18);g.drawLine(10,14,6,18);
                g.drawLine(14,15,18,15);g.drawLine(14,18,18,18);
            }
            case "Addressing modes", "Extended addressing" -> {
                g.drawOval(3,3,18,18);g.drawOval(7,7,10,10);g.drawOval(11,11,2,2);
                g.drawLine(12,12,20,4);g.drawLine(16,4,20,4);g.drawLine(20,4,20,8);
            }
            case "Memory hierarchy" -> {
                g.drawPolyline(new int[]{3,12,21,12,3},new int[]{8,3,8,13,8},5);
                g.drawPolyline(new int[]{3,12,21},new int[]{13,18,13},3);
                g.drawPolyline(new int[]{3,12,21},new int[]{17,22,17},3);
            }
            case "Control unit", "Control organization" -> {
                for(int i=5;i<=19;i+=7)g.drawLine(3,i,21,i);
                g.drawOval(6,2,6,6);g.drawOval(13,9,6,6);g.drawOval(8,16,6,6);
            }
            case "CPU performance", "CPU timing", "Amdahl's Law" -> {
                g.drawLine(4,20,4,4);g.drawLine(4,20,21,20);
                g.drawPolyline(new int[]{7,11,15,20},new int[]{15,12,14,6},4);
                g.drawLine(15,6,20,6);g.drawLine(20,6,20,11);
            }
            case "Measured benchmarking" -> {
                g.drawLine(3,20,21,20);g.drawRoundRect(5,12,3,6,2,2);
                g.drawRoundRect(10,7,3,11,2,2);g.drawRoundRect(15,3,3,15,2,2);
            }
            case "Number systems", "Data representation" -> {
                g.drawRoundRect(3,3,18,18,4,4);
                g.setFont(new Font("Segoe UI",Font.BOLD,12));
                g.drawString("01",5,15);
            }
            case "Practice" -> {
                g.drawRoundRect(5,3,14,18,4,4);g.drawRoundRect(9,2,6,4,2,2);
                g.drawPolyline(new int[]{8,11,16},new int[]{12,15,9},3);
            }
            case "Supplemental labs" -> {
                g.drawLine(9,3,9,10);g.drawLine(15,3,15,10);g.drawLine(8,3,16,3);
                g.drawPolyline(new int[]{9,4,4,6,18,20,20,15},new int[]{10,17,19,21,21,19,17,10},8);
                g.drawLine(7,16,17,16);
            }
            case "Settings" -> {
                g.drawOval(5,5,14,14);g.drawOval(9,9,6,6);
                for(int i=0;i<8;i++){double a=i*Math.PI/4;g.drawLine((int)(12+7*Math.cos(a)),(int)(12+7*Math.sin(a)),(int)(12+10*Math.cos(a)),(int)(12+10*Math.sin(a)));}
            }
            default -> g.drawRoundRect(4,4,16,16,5,5);
        }
        g.dispose();
    }
}
