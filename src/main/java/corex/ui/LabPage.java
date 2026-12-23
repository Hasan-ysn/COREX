package corex.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

abstract class LabPage extends JPanel {
    protected final JPanel tools = new JPanel();
    protected final JPanel content = new JPanel(new BorderLayout(8,8));
    protected final JLabel status = Ui.muted("Ready");
    LabPage(String name,String subtitle) {
        super(new BorderLayout(10,10));
        setBorder(new EmptyBorder(18,20,18,20));
        JPanel head=new JPanel();head.setOpaque(false);
        head.setLayout(new BoxLayout(head,BoxLayout.Y_AXIS));
        head.add(Ui.heading(name));head.add(Box.createVerticalStrut(5));head.add(Ui.muted(subtitle));
        tools.setOpaque(false);tools.setLayout(new BoxLayout(tools,BoxLayout.Y_AXIS));tools.setAlignmentX(LEFT_ALIGNMENT);
        head.add(Box.createVerticalStrut(8));head.add(tools);
        content.setOpaque(false);status.setBorder(new EmptyBorder(2,5,0,5));
        add(head,BorderLayout.NORTH);add(content,BorderLayout.CENTER);add(status,BorderLayout.SOUTH);
    }
    protected static JTextField field(String value,int width){return new JTextField(value,width);}
    protected static int integer(JTextField f){return Math.toIntExact(Ui.parse(f.getText()));}
    protected static double decimal(JTextField f){double d=Double.parseDouble(f.getText());if(!Double.isFinite(d))throw new IllegalArgumentException("Enter a finite number.");return d;}
    protected static DefaultTableModel model(String... headers) {
        return new DefaultTableModel(headers,0){@Override public boolean isCellEditable(int row,int col){return false;}};
    }
    protected static JScrollPane scroll(DefaultTableModel model){JTable table=new JTable(model);table.setRowHeight(28);table.setAutoCreateRowSorter(false);return new JScrollPane(table);}
    protected static JScrollPane textScroll(JTextArea text){return new JScrollPane(text);}
    protected void addRow(Component... components){tools.add(Ui.row(components));}
}
