package corex.ui;

import corex.simulation.Pipeline;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class PipelinePanel extends LabPage {
    private Pipeline engine;
    private final boolean supplemental;
    private final JTextField count=field("8",5);
    private final JTextField clock=field("2.0",5);
    private final JTextArea code=new JTextArea("LD R1,R2\nADD R3,R1,R4\nSUB R5,R3,R6\nST R5,R2\nBR T\nADD R7,R8,R9",6,28);
    private final JCheckBox forwarding=new JCheckBox("Forwarding",true), shared=new JCheckBox("Shared memory port");
    private final DefaultTableModel cycles;
    private final DefaultTableModel timing=model("Instruction");
    private final JLabel metrics=new JLabel();
    private final JTextField branches=field("T T N T",20);
    private final DefaultTableModel predictor=model("Branch","Actual","Always T","Correct","Previous","Correct");
    PipelinePanel(boolean supplemental){
        super(supplemental?"Five-stage pipeline":"Instruction pipelining",
                supplemental?"SUPPLEMENTAL LAB  /  IF · ID · EX · MEM · WB, timing and dependency model":"CHAPTER 8   /   Course mini-project · four one-cycle stages");
        this.supplemental=supplemental;
        cycles=supplemental?model("Clock","IF","ID","EX","MEM","WB","Event"):model("Clock","Fetch","Decode","Execute","Write back","Event");
        if(supplemental){
            addRow(Ui.muted("Register instruction trace"),forwarding,shared);
            addRow(Ui.muted("Clock (GHz)"),clock,Ui.button("Apply sequence",this::reset));
        }else addRow(Ui.muted("Independent instructions"),count,Ui.muted("Clock (GHz)"),clock,Ui.button("Set workload",this::reset));
        addRow(Ui.primary("Next clock",this::step),Ui.button("Run to end",()->{while(engine.step()){}refresh();}),Ui.button("Reset",this::reset));
        JPanel main=Ui.card(new BorderLayout(4,8));main.add(metrics,BorderLayout.NORTH);
        JTabbedPane views=new JTabbedPane();
        views.addTab("Clock stages",scroll(cycles));
        JTable timingTable=new JTable(timing);timingTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);timingTable.setRowHeight(28);
        timingTable.setDefaultRenderer(Object.class,new javax.swing.table.DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focused,int row,int column){
                Component c=super.getTableCellRendererComponent(table,value,selected,focused,row,column);
                if(!selected){c.setBackground(column>0&&value!=null&&!value.toString().isBlank()?Theme.sidebar():table.getBackground());c.setForeground(column>0&&value!=null&&!value.toString().isBlank()?Theme.accentText():table.getForeground());}
                return c;
            }
        });
        views.addTab("Timing diagram",new JScrollPane(timingTable));main.add(views,BorderLayout.CENTER);
        if(supplemental){
            JPanel input=Ui.card(new BorderLayout());input.add(Ui.title("Instruction sequence"),BorderLayout.NORTH);input.add(new JScrollPane(code),BorderLayout.CENTER);
            var note=Ui.explanation("BR T/N declares the actual outcome. Predict not taken; a taken branch resolves in EX and flushes both younger slots. The next trace entry is reissued.");note.setRows(5);input.add(new JScrollPane(note),BorderLayout.SOUTH);
            JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,input,main);split.setResizeWeight(.25);content.add(split);
        }else{
            JPanel b=Ui.card(new BorderLayout(0,4));b.add(Ui.row(Ui.title("Branch predictors"),branches,Ui.button("Compare",this::predict)),BorderLayout.NORTH);
            b.add(scroll(predictor),BorderLayout.CENTER);b.setPreferredSize(new Dimension(800,210));
            JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,main,b);split.setResizeWeight(.65);content.add(split);predict();
        }
        reset();
    }
    private void reset(){
        if(decimal(clock)<=0)throw new IllegalArgumentException("Clock rate must be positive.");
        engine=new Pipeline(supplemental?Pipeline.parse(code.getText()):Pipeline.independent(integer(count)),!supplemental,forwarding.isSelected(),shared.isSelected());refresh();
    }
    private void step(){engine.step();refresh();}
    private void refresh(){
        double ghz=decimal(clock);if(ghz<=0)throw new IllegalArgumentException("Clock rate must be positive.");
        cycles.setRowCount(0);
        var headers=new java.util.Vector<String>();headers.add("Instruction");
        for(int i=1;i<=engine.cycles();i++)headers.add(""+i);
        timing.setDataVector(new java.util.Vector<>(),headers);
        int instructionCount=engine.instructionCount();
        for(int i=0;i<instructionCount;i++){Object[] row=new Object[engine.cycles()+1];row[0]="I"+(i+1);timing.addRow(row);}
        for(var c:engine.history()){
            var row=new Object[c.stages().size()+2];row[0]=c.number();for(int i=0;i<c.stages().size();i++)row[i+1]=c.stages().get(i);row[row.length-1]=c.event();cycles.addRow(row);
            for(int i=0;i<c.stages().size();i++){
                String label=c.stages().get(i);
                if(label.startsWith("I")){
                    int end=label.indexOf(' '),idx=Integer.parseInt(label.substring(1,end))-1;
                    if(idx<timing.getRowCount())timing.setValueAt((supplemental?new String[]{"IF","ID","EX","MEM","WB"}:new String[]{"F","D","E","WB"})[i]+(label.contains("[flush]")?" ×":""),idx,c.number());
                }
            }
        }
        int n=engine.retired(),c=engine.cycles();
        metrics.setText(String.format("Clock %d  ·  Retired %d  ·  CPI %s  ·  Elapsed %.3f ns",c,n,n==0?"—":String.format("%.2f",c/(double)n),c/ghz));
        status.setText(engine.finished()?String.format("Complete · Sequential %d cycles · Pipeline %d cycles · Speedup %.2f× · Throughput %.3f Ginst/s",engine.nonPipelinedCycles(),c,(double)engine.nonPipelinedCycles()/c,n*ghz/c):"Advance one clock cycle to observe actual stage occupancy.");
    }
    private void predict(){predictor.setRowCount(0);var predictions=Pipeline.predict(branches.getText());int a=0,p=0;for(var x:predictions){a+=x.alwaysCorrect()?1:0;p+=x.previousCorrect()?1:0;predictor.addRow(new Object[]{x.index(),x.actual(),x.always(),x.alwaysCorrect(),x.previous(),x.previousCorrect()});}status.setText(String.format("Always taken: %d/%d · Previous: %d/%d",a,predictions.size(),p,predictions.size()));}
}
