package corex.ui;

import corex.simulation.Hierarchy;
import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class HierarchyPanel extends LabPage {
    private final String[] names={"Registers","L1 cache","L2 cache","L3 cache","Main memory","Secondary storage"};
    private final JTextField[] capacities=new JTextField[names.length],times=new JTextField[names.length];
    private final JTextField sequence=field("0,1,2,0,3,0,1,9,0,2",35);
    private final DefaultTableModel accesses=model("Block","Found in","Lookup path","Time (ns)");
    private final JPanel diagram=new JPanel(new GridLayout(6,1,4,4));
    private Hierarchy hierarchy;
    private int next;
    private int[] addresses;
    HierarchyPanel(){
        super("Memory hierarchy","CHAPTER 7–8   /   Locality and level-by-level retrieval · illustrative configurable latency values");
        String[] defaults={"2","4","8","16","64","256"},ns={"0.3","1","4","12","60","100000"};
        JPanel config=new JPanel(new GridLayout(3,2,4,4));
        for(int i=0;i<names.length;i++){capacities[i]=field(defaults[i],4);times[i]=field(ns[i],7);config.add(Ui.row(Ui.muted(names[i]),capacities[i],times[i]));}
        addRow(Ui.muted("Per level: block capacity, lookup latency (ns)"));tools.add(config);
        addRow(Ui.muted("Block sequence"),sequence);
        addRow(Ui.button("Apply",this::reset),Ui.primary("Next access",this::step),Ui.button("Run",()->{while(next<addresses.length)step();}));
        JPanel box=Ui.card(new BorderLayout(4,8));box.add(Ui.title("Memory levels · recently used blocks"),BorderLayout.NORTH);diagram.setOpaque(false);diagram.setPreferredSize(new Dimension(300,360));box.add(new JScrollPane(diagram));
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,box,scroll(accesses));split.setResizeWeight(.48);content.add(split);reset();
    }
    private void reset(){
        var levels=new ArrayList<Hierarchy.Level>();for(int i=0;i<names.length;i++)levels.add(new Hierarchy.Level(names[i],integer(capacities[i]),decimal(times[i])));
        addresses=Arrays.stream(sequence.getText().split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
        if(addresses.length<1||addresses.length>300)throw new IllegalArgumentException("Enter 1–300 block numbers.");
        hierarchy=new Hierarchy(levels);next=0;accesses.setRowCount(0);refresh(null);
    }
    private void step(){
        if(next>=addresses.length)return;
        var a=hierarchy.access(addresses[next]);next++;accesses.addRow(new Object[]{a.block(),a.source(),String.join(" → ",a.path()),a.elapsedNs()});refresh(a);
    }
    private void refresh(Hierarchy.Access a){
        diagram.removeAll();
        for(int i=0;i<names.length;i++){var l=hierarchy.levels().get(i);var card=Ui.card(new BorderLayout());card.setBorder(new javax.swing.border.EmptyBorder(5,8,5,8));card.add(Ui.title(l.name()+"  ·  "+l.blocks()+" blocks"),BorderLayout.NORTH);card.add(Ui.muted((i==5?"Backing store":hierarchy.content(i).toString())+"  ·  "+l.ns()+" ns"));if(a!=null&&a.source().equals(l.name()))card.setBorder(BorderFactory.createLineBorder(Theme.ACCENT,2,true));diagram.add(card);}
        diagram.revalidate();diagram.repaint();
        status.setText(a==null?"Empty upper levels. Select Next access.":"Block "+a.block()+" found in "+a.source()+" · fill faster levels · "+a.elapsedNs()+" ns");
    }
}
