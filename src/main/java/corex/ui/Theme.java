package corex.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;

public final class Theme {
    private Theme() {}
    public static boolean dark = true;
    public static final Color ACCENT = new Color(0x42D3BA);
    public static final Color BLUE = new Color(0x69A5FF);
    public static final Color AMBER = new Color(0xE5AB58);
    public static final Color RED = new Color(0xF17F88);

    public static void install(boolean darkMode) {
        dark = darkMode;
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Component.arc", 20);
        UIManager.put("Button.arc", 22);
        UIManager.put("TextComponent.arc", 18);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Button.default.boldText", false);
        color("Panel.background", background());
        color("Label.foreground", text());
        color("Table.background", surface());
        color("Table.foreground", text());
        color("TableHeader.background", subtle());
        color("TableHeader.foreground", muted());
        color("Table.selectionBackground", selected());
        color("Table.selectionForeground", primaryText());
        color("Table.gridColor", stroke());
        color("Button.background", buttonBackground());
        color("Button.foreground", text());
        color("Button.hoverBackground", selected());
        color("Button.pressedBackground", selected());
        color("Button.borderColor", stroke());
        color("Component.borderColor", stroke());
        color("Component.focusColor", primary());
        color("TextField.background", surface());
        color("TextField.foreground", text());
        color("ComboBox.background", surface());
        color("ComboBox.foreground", text());
        color("ComboBox.buttonBackground", subtle());
        color("Spinner.background", surface());
        color("Spinner.foreground", text());
        color("List.background", surface());
        color("List.foreground", text());
        color("List.selectionBackground", selected());
        color("List.selectionForeground", primaryText());
        color("TabbedPane.background", background());
        color("ScrollPane.background", background());
        color("Viewport.background", background());
        color("SplitPane.background", background());
        color("TabbedPane.selectedBackground", surface());
        color("TabbedPane.underlineColor", primary());
        color("TabbedPane.foreground", text());
        UIManager.put("Table.rowHeight", 32);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("ScrollPane.arc", 14);
        UIManager.put("Button.minimumWidth", 65);
        UIManager.put("Button.minimumHeight", 34);
        UIManager.put("ScrollBar.width", 9);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
    }
    private static void color(String key, Color value) {
        // UIResource values allow existing Swing components to obtain the new
        // theme defaults when updateComponentTreeUI is called.
        UIManager.put(key, new ColorUIResource(value));
    }
    public static Color background() { return dark ? new Color(0x181823) : new Color(0xF6F5FA); }
    public static Color surface() { return dark ? new Color(0x232330) : Color.WHITE; }
    public static Color sidebar() { return dark ? new Color(0x1E1E2A) : new Color(0xFCFBFE); }
    public static Color subtle() { return dark ? new Color(0x2A293A) : new Color(0xF2EFF8); }
    public static Color buttonBackground() { return dark ? new Color(0x343244) : new Color(0xF1EEF8); }
    public static Color text() { return dark ? new Color(0xF3F1FA) : new Color(0x27243A); }
    public static Color muted() { return dark ? new Color(0xB9B5CA) : new Color(0x666278); }
    public static Color stroke() { return dark ? new Color(0x414052) : new Color(0xE5E0ED); }
    public static Color primary() { return dark ? new Color(0xB8A1FF) : new Color(0x6848C9); }
    public static Color primaryOn() { return dark ? new Color(0x211737) : Color.WHITE; }
    public static Color selected() { return dark ? new Color(0x3D315D) : new Color(0xEAE3FC); }
    public static Color primaryText() { return dark ? new Color(0xD7C8FF) : new Color(0x5636B6); }
    public static Color warningText() { return dark ? AMBER : new Color(0x93620B); }
    public static Color heroStart() { return dark ? new Color(0x352852) : new Color(0xEEE7FF); }
    public static Color heroEnd() { return dark ? new Color(0x25464D) : new Color(0xE1F6F2); }
    public static Color accentText() { return dark ? ACCENT : new Color(0x087867); }
}
