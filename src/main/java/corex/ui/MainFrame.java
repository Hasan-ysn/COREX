package corex.ui;

import corex.persistence.Settings;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class MainFrame extends JFrame {
    private record Page(String title,String description,Supplier<JPanel> create) {}
    private final Settings settings;
    private final LinkedHashMap<String,Page> pages=new LinkedHashMap<>();
    private final Map<String,JPanel> panels=new LinkedHashMap<>();
    private final Map<String,NavButton> nav=new LinkedHashMap<>();
    private final CardLayout cards=new CardLayout();
    private final JPanel workspace=new JPanel(cards);
    private final JPanel sidebar=new JPanel();
    private ThemeSwitch themeSelector;
    private LmcWorkspace lmcWorkspace;
    private boolean verifyingTheme;
    private String selected="";
    public MainFrame(Settings settings){
        super("COREX — Interactive Computer Architecture Simulator");
        this.settings=settings;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setIconImage(Brand.image(64));
        setMinimumSize(new Dimension(1000,720));
        setSize(1420,900);setLocationRelativeTo(null);
        register("Dashboard","COE380 learning workspace",this::dashboard);
        register("Instruction lab","Explore individual LMC instructions and microinstructions",()->lmc().instructionPage());
        register("CPU timing","Calculate clock cycles, CPI and execution time",PerformancePanel::new);
        register("Measured benchmarking","Measure and graph actual arithmetic workloads",BenchmarkPanel::new);
        register("Settings","Appearance and preferences",this::settingsPage);
        JPanel root=new JPanel(new BorderLayout(0,0));
        sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.sidebar());sidebar.setBorder(new EmptyBorder(18,12,16,12));sidebar.setPreferredSize(new Dimension(236,800));
        JLabel logo=new JLabel("COREX",new Brand(44),SwingConstants.LEFT);logo.setFont(new Font("Segoe UI",Font.BOLD,27));logo.setAlignmentX(LEFT_ALIGNMENT);Ui.role(logo,"text");
        JLabel course=Ui.muted("COE380 · Learning workspace");course.setFont(course.getFont().deriveFont(12f));course.setBorder(new EmptyBorder(2,7,0,0));
        sidebar.add(logo);sidebar.add(course);
        sidebar.add(Box.createVerticalStrut(17));addNav("Dashboard");
        sidebar.add(Box.createVerticalStrut(10));section("LMC PROCESSOR");
        addNav("Instruction lab");
        sidebar.add(Box.createVerticalStrut(10));section("CPU PERFORMANCE");
        addNav("CPU timing");addNav("Measured benchmarking");
        sidebar.add(Box.createVerticalStrut(10));section("WORKSPACE");
        addNav("Settings");
        sidebar.add(Box.createVerticalGlue());JLabel footer=Ui.muted("COREX  •  V1.5");footer.setFont(footer.getFont().deriveFont(11f));footer.setBorder(new EmptyBorder(8,8,0,0));sidebar.add(footer);
        root.add(sidebar,BorderLayout.WEST);root.add(workspace,BorderLayout.CENTER);setContentPane(root);
        addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){if(lmcWorkspace!=null)lmcWorkspace.pause();save();}});
        open("Dashboard");
    }
    private LmcWorkspace lmc(){if(lmcWorkspace==null)lmcWorkspace=new LmcWorkspace(settings);return lmcWorkspace;}
    private void register(String id,String description,Supplier<JPanel> factory){pages.put(id,new Page(id,description,factory));}
    private void section(String name){JLabel label=Ui.muted(name);label.setFont(label.getFont().deriveFont(Font.BOLD,10.5f));label.setBorder(new EmptyBorder(6,10,6,0));label.setAlignmentX(LEFT_ALIGNMENT);label.setMaximumSize(new Dimension(Integer.MAX_VALUE,label.getPreferredSize().height));sidebar.add(label);}
    private void addNav(String id){
        NavButton button=new NavButton(id);
        button.setToolTipText(pages.get(id).description);
        button.addActionListener(e->open(id));nav.put(id,button);sidebar.add(button);sidebar.add(Box.createVerticalStrut(2));
    }
    private void open(String id){
        if(lmcWorkspace!=null&&!selected.equals(id))lmcWorkspace.pause();
        if(!panels.containsKey(id)){JPanel panel=pages.get(id).create.get();SwingUtilities.updateComponentTreeUI(panel);Ui.refreshTheme(panel);panels.put(id,panel);workspace.add(panel,id);}
        cards.show(workspace,id);selected=id;
        for(var entry:nav.entrySet()){
            boolean active=entry.getKey().equals(id);
            entry.getValue().setActive(active);
        }
    }
    private static final class NavButton extends JButton {
        private boolean active;
        NavButton(String id) {
            super(id,new ModuleIcon(id,20,false));
            setHorizontalAlignment(SwingConstants.LEFT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE,34));
            setPreferredSize(new Dimension(210,34));
            setAlignmentX(LEFT_ALIGNMENT);
            setBorder(new EmptyBorder(6,11,6,10));
            setContentAreaFilled(false);setBorderPainted(false);setOpaque(false);setRolloverEnabled(true);
            setIconTextGap(11);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setActive(false);
        }
        void setActive(boolean value) {
            active=value;
            setForeground(active?Theme.primaryText():Theme.text());
            setFont(getFont().deriveFont(active?Font.BOLD:Font.PLAIN,13.5f));
            repaint();
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            if(active||getModel().isRollover()||hasFocus()){
                g.setColor(active?Theme.selected():Theme.subtle());
                g.fillRoundRect(1,1,getWidth()-2,getHeight()-2,18,18);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }
    private JPanel dashboard(){
        JPanel page=Ui.padded(new BorderLayout(14,14));
        page.add(Ui.heading("Learning workspace"),BorderLayout.NORTH);
        JPanel grid=new ModuleGrid();
        grid.add(moduleCard("Instruction lab","Instruction lab","Select ADD, SUB, STO, LDA, branches and more to watch every microinstruction.",()->open("Instruction lab")));
        grid.add(moduleCard("CPU timing","CPU timing","Calculate instruction count, clock cycles, average CPI and CPU execution time.",()->open("CPU timing")));
        grid.add(moduleCard("Measured benchmarking","Measured benchmarking","Measure arithmetic workloads and compare real results on a chart.",()->open("Measured benchmarking")));
        page.add(moduleScroll(grid));
        return page;
    }
    private JPanel moduleCard(String id,String icon,String description,Runnable action){
        JPanel card=Ui.card(new BorderLayout(4,8));
        JPanel title=new JPanel(new BorderLayout(10,0));title.setOpaque(false);
        title.add(new JLabel(new ModuleIcon(icon,38,true)),BorderLayout.WEST);title.add(Ui.title(id));
        card.add(title,BorderLayout.NORTH);
        JTextArea d=Ui.explanation(description);d.setRows(2);card.add(d);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));footer.setOpaque(false);
        footer.add(Ui.button("Open  →",action));card.add(footer,BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(245,164));
        return card;
    }
    private JScrollPane moduleScroll(JPanel grid){
        JScrollPane scroll=new JScrollPane(grid);scroll.setBorder(new EmptyBorder(0,0,0,0));scroll.setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setOpaque(false);scroll.getVerticalScrollBar().setUnitIncrement(22);
        return scroll;
    }
    private static class WidthTrackingPanel extends JPanel implements Scrollable {
        WidthTrackingPanel(LayoutManager layout){super(layout);setOpaque(false);}
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 20;}
        @Override public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(20,visible.height-20);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private static final class ModuleGrid extends WidthTrackingPanel {
        ModuleGrid(){super(new GridLayout(0,3,12,12));}
        private int width(){return getParent() instanceof JViewport v&&v.getWidth()>0?v.getWidth():Math.max(800,getWidth());}
        private int columns(){return width()<900?2:3;}
        @Override public Dimension getPreferredSize(){
            int columns=columns(),rows=(getComponentCount()+columns-1)/columns;
            return new Dimension(width(),rows*164+Math.max(0,rows-1)*12);
        }
        @Override public void doLayout(){((GridLayout)getLayout()).setColumns(columns());super.doLayout();}
    }
    private JPanel settingsPage(){
        JPanel page=Ui.padded(new BorderLayout(4,14));
        JPanel head=new JPanel(new GridLayout(2,1,0,4));head.setOpaque(false);
        head.add(Ui.heading("Settings"));head.add(Ui.muted("Personalize your workspace and learn about the project."));page.add(head,BorderLayout.NORTH);
        JPanel body=new WidthTrackingPanel(new BorderLayout());body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        JPanel appearance=Ui.card(new BorderLayout(12,8));
        appearance.add(Ui.title("Appearance"),BorderLayout.NORTH);
        JPanel preference=new JPanel(new BorderLayout(12,0));preference.setOpaque(false);
        JTextArea detail=Ui.explanation("Choose the theme that is most comfortable for your study sessions.");detail.setRows(2);preference.add(detail,BorderLayout.CENTER);
        themeSelector=new ThemeSwitch();themeSelector.setSelected(settings.dark);
        themeSelector.addActionListener(e->switchTheme(themeSelector.isSelected(),!verifyingTheme));
        preference.add(themeSelector,BorderLayout.EAST);appearance.add(preference);
        appearance.setMaximumSize(new Dimension(Integer.MAX_VALUE,125));body.add(appearance);
        body.add(Box.createVerticalStrut(14));
        JPanel about=Ui.hero(new BorderLayout(14,8));
        JPanel aboutTitle=new JPanel(new BorderLayout(12,0));aboutTitle.setOpaque(false);aboutTitle.add(new JLabel(new Brand(52)),BorderLayout.WEST);
        JPanel aboutText=new JPanel(new GridLayout(2,1,0,3));aboutText.setOpaque(false);aboutText.add(Ui.heading("About COREX"));aboutText.add(Ui.muted("COE380 · Computer Organization · Spring 2026/2027"));
        aboutTitle.add(aboutText,BorderLayout.CENTER);about.add(aboutTitle,BorderLayout.NORTH);
        JTextArea mission=Ui.explanation("COREX was developed during Spring 2026/2027 to help students understand the COE380 Computer Organization course better through interactive simulations, visual explanations, and hands-on practice.");mission.setRows(3);about.add(mission);
        about.setMaximumSize(new Dimension(Integer.MAX_VALUE,190));body.add(about);body.add(Box.createVerticalStrut(14));
        JPanel credits=Ui.card(new BorderLayout(12,12));credits.add(Ui.title("Project credits"),BorderLayout.NORTH);
        JPanel people=new JPanel(new GridLayout(1,2,12,0));people.setOpaque(false);
        people.add(credit("Hasan Yassin","Project contributor","HY"));people.add(credit("Jawad Srour","Project contributor","JS"));
        credits.add(people);credits.add(Ui.muted("Developed by Computer Engineering students at Al Maaref University."),BorderLayout.SOUTH);
        credits.setMaximumSize(new Dimension(Integer.MAX_VALUE,165));body.add(credits);body.add(Box.createVerticalStrut(14));
        JPanel data=Ui.card(new BorderLayout(4,6));data.add(Ui.title("Local learning data"),BorderLayout.NORTH);
        JTextArea copy=Ui.explanation("Preferences are stored locally. Instruction demonstrations and performance tools are available offline.");copy.setRows(2);data.add(copy);
        data.setMaximumSize(new Dimension(Integer.MAX_VALUE,120));body.add(data);body.add(Box.createVerticalGlue());
        JScrollPane scroll=new JScrollPane(body);scroll.setBorder(new EmptyBorder(0,0,0,0));scroll.setOpaque(false);scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);scroll.getViewport().setOpaque(false);scroll.getVerticalScrollBar().setUnitIncrement(20);
        page.add(scroll);return page;
    }
    private JPanel credit(String name,String role,String initials){
        JPanel person=Ui.card(new BorderLayout(10,0));person.setBorder(new EmptyBorder(12,10,12,10));
        JLabel avatar=new JLabel(initials,SwingConstants.CENTER){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.selected());g.fillOval(1,1,getWidth()-2,getHeight()-2);g.dispose();super.paintComponent(graphics);
            }
        };
        avatar.setFont(new Font("Segoe UI",Font.BOLD,17));Ui.role(avatar,"text");avatar.setPreferredSize(new Dimension(48,48));
        JPanel identity=new JPanel(new GridLayout(2,1,0,3));identity.setOpaque(false);
        identity.add(Ui.title(name));identity.add(Ui.muted(role));
        person.add(avatar,BorderLayout.WEST);person.add(identity);
        return person;
    }
    private void switchTheme(boolean dark,boolean persist){
        if(Theme.dark==dark)return;
        settings.dark=dark;Theme.install(dark);SwingUtilities.updateComponentTreeUI(this);
        Ui.refreshTheme(getContentPane());
        sidebar.setBackground(Theme.sidebar());
        if(themeSelector!=null)themeSelector.setSelected(dark);
        open(selected);if(persist)save();revalidate();repaint();
    }
    public void verifyThemeSwitch(boolean dark){
        verifyingTheme=true;
        try{
            if(themeSelector!=null&&themeSelector.isSelected()!=dark)themeSelector.doClick(0);
            else switchTheme(dark,false);
        }finally{verifyingTheme=false;}
        if(Theme.dark!=dark||themeSelector!=null&&themeSelector.isSelected()!=dark)throw new IllegalStateException("Appearance switch did not update.");
        for(JPanel panel:panels.values())verifyButtonColors(panel);
    }
    private static void verifyButtonColors(Component component){
        if(component instanceof JButton button){
            Object role=button.getClientProperty("corex.role");
            if("primary".equals(role)&&(!button.getBackground().equals(Theme.primary())||!button.getForeground().equals(Theme.primaryOn())))throw new IllegalStateException("Primary button theme mismatch: "+button.getText());
            if("secondary".equals(role)&&(!button.getBackground().equals(Theme.buttonBackground())||!button.getForeground().equals(Theme.text())))throw new IllegalStateException("Secondary button theme mismatch: "+button.getText());
        }
        if(component instanceof Container container)for(Component child:container.getComponents())verifyButtonColors(child);
    }
    private void save(){try{settings.save();}catch(Exception e){Ui.error(this,"Could not save settings: "+e.getMessage());}}
    public void verifyPages(java.nio.file.Path screenshots) throws java.io.IOException {
        java.nio.file.Files.createDirectories(screenshots);
        for(String id:pages.keySet()){
            nav.get(id).doClick(0);validate();
            if(!selected.equals(id))throw new IllegalStateException("Sidebar navigation failed: "+id);
            if(id.equals("Instruction lab"))lmc().verifyPages();
            if(id.equals("CPU timing"))click(panels.get(id),"Calculate");
            if(panels.get(id) instanceof BenchmarkPanel benchmark)benchmark.verifyChart();
            capture(screenshots,id);
        }
        open("Dashboard");
    }
    private void capture(java.nio.file.Path screenshots,String id) throws java.io.IOException{
        validate();
        var image=new java.awt.image.BufferedImage(getContentPane().getWidth(),getContentPane().getHeight(),java.awt.image.BufferedImage.TYPE_INT_RGB);
        var graphics=image.createGraphics();getContentPane().printAll(graphics);graphics.dispose();
        javax.imageio.ImageIO.write(image,"png",screenshots.resolve(id.replaceAll("[^a-zA-Z0-9]+","-")+".png").toFile());
        System.out.println("Initialized "+id);
    }
    private static boolean click(Component component,String text){
        if(component instanceof JButton button&&button.getText().equals(text)){button.doClick(0);return true;}
        if(component instanceof Container container)for(Component child:container.getComponents())if(click(child,text))return true;
        return false;
    }
}
