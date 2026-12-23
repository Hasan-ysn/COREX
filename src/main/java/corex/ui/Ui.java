package corex.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class Ui {
    private Ui() {}
    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 28f));
        role(label, "text");
        return label;
    }
    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 16f));
        role(label, "text");
        return label;
    }
    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        role(label, "muted");
        return label;
    }
    public static JPanel padded(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));
        return panel;
    }
    public static JPanel card(LayoutManager layout) {
        JPanel panel = new RoundedPanel(layout, false);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));
        return panel;
    }
    public static JPanel hero(LayoutManager layout) {
        JPanel panel = new RoundedPanel(layout, true);
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));
        return panel;
    }
    private static final class RoundedPanel extends JPanel {
        private final boolean hero;
        RoundedPanel(LayoutManager layout, boolean hero) {
            super(layout);
            this.hero = hero;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            var shape = new RoundRectangle2D.Float(1, 1, Math.max(0,getWidth()-3), Math.max(0,getHeight()-4), 28, 28);
            if (hero && getWidth()>0 && getHeight()>0) {
                g.setPaint(new GradientPaint(0,0,Theme.heroStart(),getWidth(),getHeight(),Theme.heroEnd()));
            } else g.setColor(Theme.surface());
            g.fill(shape);
            g.setColor(Theme.stroke());
            g.setStroke(new BasicStroke(1f));
            g.draw(shape);
            g.dispose();
        }
    }
    public static JButton button(String label, Runnable action) {
        JButton button = new RoundedButton(label);
        role(button, "secondary");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> {
            try { action.run(); }
            catch (RuntimeException ex) { error(button, ex.getMessage()); }
        });
        return button;
    }
    private static final class RoundedButton extends JButton {
        RoundedButton(String label) {
            super(label);
            setBorder(new EmptyBorder(7,13,7,13));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(getFont().deriveFont(Font.BOLD,13f));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            boolean primary="primary".equals(getClientProperty("corex.role"));
            Color fill=primary?Theme.primary():Theme.buttonBackground();
            if (getModel().isPressed()) fill=primary?(Theme.dark?new Color(0x9C85EC):new Color(0x4D2FA8)):Theme.selected();
            else if(getModel().isRollover())fill=primary?(Theme.dark?new Color(0xC8B6FF):new Color(0x5839BA)):Theme.selected();
            if(!isEnabled())fill=Theme.subtle();
            g.setColor(fill);g.fillRoundRect(1,1,Math.max(0,getWidth()-2),Math.max(0,getHeight()-2),18,18);
            if(!primary){g.setColor(Theme.stroke());g.drawRoundRect(1,1,Math.max(0,getWidth()-3),Math.max(0,getHeight()-3),18,18);}
            if(hasFocus()){g.setStroke(new BasicStroke(1.8f));g.setColor(Theme.accentText());g.drawRoundRect(2,2,Math.max(0,getWidth()-5),Math.max(0,getHeight()-5),16,16);}
            g.dispose();
            super.paintComponent(graphics);
        }
    }
    public static JButton primary(String label, Runnable action) {
        JButton button = button(label, action);
        role(button, "primary");
        return button;
    }
    public static void role(JComponent component, String role) {
        component.putClientProperty("corex.role", role);
        applyRole(component);
    }
    private static void applyRole(JComponent c) {
        if (!(c.getClientProperty("corex.role") instanceof String role)) return;
        switch (role) {
            case "primary" -> { c.setBackground(Theme.primary()); c.setForeground(Theme.primaryOn()); }
            case "secondary" -> { c.setBackground(Theme.buttonBackground()); c.setForeground(Theme.text()); }
            case "text" -> c.setForeground(Theme.text());
            case "muted" -> c.setForeground(Theme.muted());
            case "success" -> c.setForeground(Theme.accentText());
            case "warning" -> c.setForeground(Theme.warningText());
        }
    }
    public static void refreshTheme(Component component) {
        if (component instanceof JComponent c) applyRole(c);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) refreshTheme(child);
        }
    }
    public static JPanel row(Component... components) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4){
            @Override public Dimension preferredLayoutSize(Container target) {
                synchronized(target.getTreeLock()){
                    int available=target.getWidth();
                    if(available<=0 && target.getParent()!=null)available=target.getParent().getWidth();
                    if(available<=0)return super.preferredLayoutSize(target);
                    available=Math.max(100,available-16);
                    int rowW=0,rowH=0,height=8,maxW=0;
                    for(Component c:target.getComponents()){
                        if(!c.isVisible())continue;
                        Dimension d=c.getPreferredSize();
                        if(rowW>0&&rowW+8+d.width>available){height+=rowH+4;maxW=Math.max(maxW,rowW);rowW=0;rowH=0;}
                        rowW+=(rowW==0?0:8)+d.width;rowH=Math.max(rowH,d.height);
                    }
                    return new Dimension(Math.min(available+16,Math.max(maxW,rowW)+16),height+rowH);
                }
            }
        });
        p.setOpaque(false);
        for (Component c : components) p.add(c);
        return p;
    }
    public static JTextArea explanation(String text) {
        JTextArea area = new JTextArea(text);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        role(area, "text");
        area.setBorder(new EmptyBorder(4, 2, 4, 2));
        return area;
    }
    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message == null ? "Invalid input." : message,
                "COREX", JOptionPane.ERROR_MESSAGE);
    }
    public static long parse(String value) {
        String text = value.trim().replace("_", "");
        boolean negative = text.startsWith("-");
        if (negative) text = text.substring(1);
        int radix = 10;
        if (text.startsWith("0x") || text.startsWith("0X")) { radix = 16; text = text.substring(2); }
        if (text.startsWith("0b") || text.startsWith("0B")) { radix = 2; text = text.substring(2); }
        long number = Long.parseLong(text, radix);
        return negative ? -number : number;
    }
    public static String format(int value, int radix) {
        return switch (radix) {
            case 2 -> Integer.toString(value, 2);
            case 16 -> Integer.toString(value, 16).toUpperCase();
            default -> Integer.toString(value);
        };
    }
}
