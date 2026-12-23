package corex.ui;

import corex.simulation.Cache;
import corex.ui.visual.CacheFlow;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class CachePanel extends LabPage {
    private Cache cache;
    private final boolean supplemental;
    private final JTextField memory=field("2048",6),size=field("320",5),block=field("64",4),ways=field("1",3),hit=field("1",4),penalty=field("50",4),stride=field("1",3),sequence=field("0, 64, 128, 0, W:64:99, 320, 64",34);
    private final JComboBox<Cache.Replacement> replacement=new JComboBox<>(Cache.Replacement.values());
    private final JComboBox<Cache.WritePolicy> writePolicy=new JComboBox<>(Cache.WritePolicy.values());
    private final JComboBox<String> mapping=new JComboBox<>(new String[]{"Direct","Fully associative","Set associative"});
    private final DefaultTableModel lines=model("Set","Way","Valid","Dirty","Tag","Block","Bytes");
    private final DefaultTableModel ram=model("Byte address","Content");
    private final DefaultTableModel trace=model("Address","Block","Set","Tag","Offset","Way","Hit?","Value","Operation");
    private final JLabel latest=Ui.title("Ready");
    private final CacheFlow flow=new CacheFlow();
    private final JTable lineTable=new JTable(lines),ramTable=new JTable(ram);
    private final JLabel stats=new JLabel();
    private List<String> commands=List.of();
    private int next;
    CachePanel(boolean supplemental){
        super(supplemental?"Cache mapping and policies":"Cache memory",supplemental?"SUPPLEMENTAL LAB  /  Mapping, replacement, write allocation and access timing":"CHAPTER 8   /   Mini-project 6 · 5 lines × 64 bytes · 100 16-bit elements");
        this.supplemental=supplemental;
        if(supplemental){
            addRow(Ui.muted("Memory bytes"),memory,Ui.muted("Cache bytes"),size,Ui.muted("Block bytes"),block,mapping,Ui.muted("Ways"),ways);
            addRow(replacement,writePolicy,Ui.muted("Hit ns"),hit,Ui.muted("Miss transfer ns"),penalty,Ui.button("Apply",this::reset));
            addRow(Ui.muted("Byte addresses / W:address:value"),sequence);
        }else addRow(Ui.muted("Element stride"),stride,Ui.button("Prepare traversal",this::reset),Ui.muted("Starts at element zero; two bytes per element"));
        addRow(Ui.primary("Next access",this::step),Ui.button("Run sequence",()->{while(next<commands.size())access(false);refresh(cache.history().getLast().block());}),Ui.button("Reset",this::reset));
        JPanel top=Ui.card(new BorderLayout(4,8));JPanel flowHead=new JPanel(new BorderLayout());flowHead.setOpaque(false);flowHead.add(latest,BorderLayout.NORTH);flowHead.add(flow);top.add(flowHead,BorderLayout.NORTH);
        JPanel grids=new JPanel(new GridLayout(1,2,8,0));
        JPanel a=new JPanel(new BorderLayout());a.add(Ui.title("Main memory · selected block"),BorderLayout.NORTH);a.add(new JScrollPane(ramTable));
        JPanel b=new JPanel(new BorderLayout());b.add(Ui.title("Cache lines"),BorderLayout.NORTH);b.add(new JScrollPane(lineTable));
        grids.add(a);grids.add(b);top.add(grids);
        top.add(stats,BorderLayout.SOUTH);
        JPanel bottom=Ui.card(new BorderLayout());bottom.add(Ui.title("Access history"),BorderLayout.NORTH);bottom.add(scroll(trace));
        bottom.setPreferredSize(new Dimension(620,136));content.add(top,BorderLayout.CENTER);content.add(bottom,BorderLayout.SOUTH);
        reset();
    }
    private void reset(){
        int m=supplemental?integer(memory):2048,c=supplemental?integer(size):320,b=supplemental?integer(block):64;
        if(b<1)throw new IllegalArgumentException("Block size must be positive.");
        int n=supplemental?switch(mapping.getSelectedIndex()){case 0->1;case 1->c/b;default->integer(ways);}:1;
        var config=new Cache.Config(m,c,b,n,(Cache.Replacement)replacement.getSelectedItem(),(Cache.WritePolicy)writePolicy.getSelectedItem(),decimal(hit),decimal(penalty));
        var list=new ArrayList<String>();
        if(supplemental){for(String command:sequence.getText().split(","))if(!command.isBlank())list.add(command.trim());}
        else{int s=integer(stride);if(s<1||99L*s>=1000)throw new IllegalArgumentException("Stride 1–10 keeps 100 accesses within the array.");for(int i=0;i<100;i++)list.add(""+(i*s*2));}
        if(list.isEmpty()||list.size()>500)throw new IllegalArgumentException("Enter 1–500 addresses.");
        cache=new Cache(config);commands=List.copyOf(list);next=0;trace.setRowCount(0);latest.setText("Cold cache · all lines invalid");flow.reset();refresh(0);
    }
    private void step(){access(true);}
    private void access(boolean redraw){
        if(next>=commands.size()){status.setText("Sequence complete.");return;}
        String[] command=commands.get(next).split(":");
        Cache.Access result;
        if(command.length==3&&command[0].equalsIgnoreCase("W"))result=cache.access(Math.toIntExact(Ui.parse(command[1])),Math.toIntExact(Ui.parse(command[2])));
        else if(command.length==1)result=cache.access(Math.toIntExact(Ui.parse(command[0])),null);
        else throw new IllegalArgumentException("Use address or W:address:byte.");
        next++;
        latest.setText((result.hit()?"HIT  ·  ":"MISS  ·  ")+result.explanation());
        Ui.role(latest,result.hit()?"success":"warning");
        trace.addRow(new Object[]{result.address(),result.block(),result.set(),result.tag(),result.offset(),result.way(),result.hit(),result.value(),result.write()?"Write":"Read"});
        if(redraw)refresh(result.block());
    }
    private void refresh(int selected){
        lines.setRowCount(0);int firstSet=cache.config().sets()<=128?0:selected%cache.config().sets();int lastSet=cache.config().sets()<=128?cache.config().sets():firstSet+1;
        for(var l:cache.lines(firstSet,lastSet))lines.addRow(new Object[]{l.set(),l.way(),l.valid(),l.dirty(),l.valid()?l.tag():"—",l.valid()?l.block():"—",l.valid()?l.data():"—"});
        ram.setRowCount(0);int first=selected*cache.config().blockSize();for(int i=first;i<first+Math.min(256,cache.config().blockSize());i++)ram.addRow(new Object[]{i,cache.memoryByte(i)});
        int a=cache.hits()+cache.misses();
        if(a>0){
            var recent=cache.history().getLast();int row=(recent.set()-firstSet)*cache.config().ways()+recent.way();
            if(row>=0&&row<lineTable.getRowCount()){lineTable.setRowSelectionInterval(row,row);lineTable.scrollRectToVisible(lineTable.getCellRect(row,0,true));}
            if(recent.offset()<ramTable.getRowCount())ramTable.setRowSelectionInterval(recent.offset(),recent.offset());
            flow.showAccess(recent);
        }
        stats.setText(String.format("Accesses %d/%d   ·   Hits %d   ·   Misses %d   ·   Hit ratio %.1f%%   ·   Miss ratio %.1f%%   ·   Average %.2f ns",a,commands.size(),cache.hits(),cache.misses(),a==0?0:100.0*cache.hits()/a,a==0?0:100.0*cache.misses()/a,cache.averageNs()));
        boolean bitFields=(cache.config().sets()&(cache.config().sets()-1))==0&&(cache.config().blockSize()&(cache.config().blockSize()-1))==0;
        status.setText((bitFields?"Offset = address mod block size; index = block mod sets; tag = block / sets.":"Course geometry uses modulo placement; non-power-of-two set counts have no fixed bit-index field.")+(firstSet!=0||lastSet<cache.config().sets()?" Showing selected set.":"")+(cache.config().blockSize()>256?" Showing first 256 bytes.":""));
    }
}
