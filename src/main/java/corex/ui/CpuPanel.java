package corex.ui;

import corex.persistence.Settings;
import corex.simulation.LmcMachine;
import corex.simulation.LmcProgram;
import corex.ui.visual.ProcessorDiagram;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;

/** Shared execution view for one-instruction demonstrations and assembled programs. */
public final class CpuPanel extends JPanel {
    private final LmcMachine machine;
    private final ProcessorDiagram diagram;
    private final Timer timer;
    private final Timer animation;
    private final boolean singleInstruction;
    private final JLabel name=Ui.title("Program");
    private final JLabel phase=Ui.muted("");
    private final JLabel operation=Ui.title("Ready");
    private final JTextArea explanation=Ui.explanation("");
    private final JLabel status=Ui.muted("");
    private final JLabel inputQueue=Ui.muted("");
    private final JLabel output=Ui.title("");
    private final Map<Integer,LmcProgram.Listing> listing=new HashMap<>();
    private final MemoryModel memory=new MemoryModel();
    private final RegisterModel registers=new RegisterModel();
    private final DefaultTableModel history=new DefaultTableModel(
            new Object[]{"Step","Mailbox","Instruction","Microinstruction","Control signal"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable memoryTable=new JTable(memory);
    private final JTable historyTable=new JTable(history);
    private final JTabbedPane details=new JTabbedPane();
    private final ExecutionScroll center=new ExecutionScroll();
    private JButton detailsButton;
    private int initialAccumulator;
    private boolean loaded;

    public CpuPanel(Settings settings, boolean singleInstruction){
        super(new BorderLayout(10,10));
        this.singleInstruction=singleInstruction;
        machine=new LmcMachine(new LmcMachine.Example("Ready",0,new int[100],List.of()));
        diagram=new ProcessorDiagram(machine);
        diagram.setMinimumSize(new Dimension(530,150));
        timer=new Timer(settings.speed,e->advance(false));
        animation=new Timer(30,e->diagram.repaint());
        animation.setRepeats(true);

        JPanel drawing=Ui.card(new BorderLayout(4,3));
        drawing.setBorder(new EmptyBorder(9,12,8,12));
        JPanel heading=new JPanel(new BorderLayout(4,2));heading.setOpaque(false);
        JPanel identity=new JPanel(new BorderLayout(8,0));identity.setOpaque(false);
        identity.add(name,BorderLayout.WEST);identity.add(phase,BorderLayout.EAST);
        heading.add(identity,BorderLayout.NORTH);
        JPanel detail=new JPanel(new BorderLayout(4,1));detail.setOpaque(false);
        operation.setFont(operation.getFont().deriveFont(Font.BOLD,23f));
        detail.add(operation,BorderLayout.NORTH);
        explanation.setRows(1);detail.add(explanation,BorderLayout.CENTER);
        heading.add(detail,BorderLayout.CENTER);drawing.add(heading,BorderLayout.NORTH);
        drawing.add(diagram,BorderLayout.CENTER);
        JPanel baskets=new JPanel(new BorderLayout(6,0));baskets.setOpaque(false);
        baskets.add(inputQueue,BorderLayout.WEST);baskets.add(output,BorderLayout.CENTER);
        drawing.add(baskets,BorderLayout.SOUTH);

        JTable registerTable=new JTable(registers);registerTable.setRowHeight(28);
        memoryTable.setRowHeight(25);memoryTable.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focused,int row,int column){
                Component c=super.getTableCellRendererComponent(table,value,selected,focused,row,column);
                if(!selected){
                    c.setBackground(row==machine.register(LmcMachine.Register.MAR)?Theme.selected():table.getBackground());
                    c.setForeground(row==machine.register(LmcMachine.Register.PC)?Theme.accentText():table.getForeground());
                }
                return c;
            }
        });
        historyTable.setRowHeight(25);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(42);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        historyTable.getColumnModel().getColumn(4).setPreferredWidth(150);
        JPanel state=new JPanel(new GridLayout(1,2,8,0));state.setOpaque(false);
        JPanel reg=Ui.card(new BorderLayout(3,5));reg.setBorder(new EmptyBorder(7,8,7,8));
        reg.add(Ui.title("Registers"),BorderLayout.NORTH);reg.add(new JScrollPane(registerTable));
        JPanel mem=Ui.card(new BorderLayout(3,5));mem.setBorder(new EmptyBorder(7,8,7,8));
        mem.add(Ui.title("Memory mailboxes"),BorderLayout.NORTH);mem.add(new JScrollPane(memoryTable));
        state.add(reg);state.add(mem);
        details.addTab("Registers and memory",state);
        details.addTab("Microinstruction history",new JScrollPane(historyTable));
        details.setPreferredSize(new Dimension(700,220));
        details.setVisible(false);
        center.setOpaque(false);
        center.setPreferredSize(new Dimension(700,300));
        center.add(drawing);center.add(details,BorderLayout.SOUTH);
        JScrollPane contentScroll=new JScrollPane(center);contentScroll.setBorder(new EmptyBorder(0,0,0,0));
        contentScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        contentScroll.getViewport().setOpaque(false);contentScroll.setOpaque(false);contentScroll.getVerticalScrollBar().setUnitIncrement(20);
        add(contentScroll);

        JSlider speed=new JSlider(100,2000,settings.speed);speed.setPreferredSize(new Dimension(120,26));
        speed.setToolTipText("Delay between microinstructions in milliseconds.");
        speed.addChangeListener(e->{timer.setDelay(speed.getValue());settings.speed=speed.getValue();});
        JPanel controls=Ui.card(new BorderLayout(4,3));controls.setBorder(new EmptyBorder(5,9,5,9));
        detailsButton=Ui.button("Show details",this::toggleDetails);
        detailsButton.setToolTipText("Expand the live register, memory and microinstruction history tables below the processor.");
        controls.add(Ui.row(Ui.primary("Run",this::start),Ui.button("Pause",this::pause),
                Ui.button("Microstep",()->{pause();advance(false);}),Ui.button("Instruction",()->{pause();advance(true);}),
                Ui.button("Previous",()->{pause();machine.previousStep();refresh(true);}),
                Ui.button("Reset",this::reset),detailsButton,Ui.muted("Delay"),speed),BorderLayout.NORTH);
        if(!singleInstruction){
            JSpinner nextInput=new JSpinner(new SpinnerNumberModel(0,0,999,1));nextInput.setPreferredSize(new Dimension(70,30));
            controls.add(Ui.row(Ui.muted("Input value"),nextInput,Ui.button("Queue input",()->{
                try{nextInput.commitEdit();}catch(java.text.ParseException ex){throw new IllegalArgumentException("Enter an input from 0 to 999.");}
                machine.enqueueInput((Integer)nextInput.getValue());refresh(false);
            }),status),BorderLayout.SOUTH);
        }else controls.add(status,BorderLayout.SOUTH);
        add(controls,BorderLayout.SOUTH);refresh(true);
    }

    public void loadDemo(LmcProgram.Demo demo,boolean autoplay){
        pause();listing.clear();history.setRowCount(0);initialAccumulator=demo.initialAccumulator();machine.load(demo.example());loaded=true;
        if(demo.dataAddress()!=null){int address=demo.dataAddress();listing.put(address,new LmcProgram.Listing(address,"Operand","DAT",machine.readMemory(address)));}
        machine.editRegister(LmcMachine.Register.ACC,initialAccumulator);
        refresh(true);if(autoplay)start();
    }
    public void loadProgram(LmcProgram.Compiled program){
        pause();listing.clear();history.setRowCount(0);
        for(var item:program.listing())listing.put(item.address(),item);
        initialAccumulator=0;machine.load(program.example());loaded=true;refresh(true);
    }
    public void loadExample(LmcMachine.Example example){
        pause();listing.clear();history.setRowCount(0);initialAccumulator=0;machine.load(example);loaded=true;refresh(true);
    }
    public LmcMachine machine(){return machine;}
    public void start(){
        if(!loaded)return;
        if(singleInstruction&&finished())reset();
        if(finished()||machine.waitingForInput())return;
        timer.start();animation.start();refresh(false);
    }
    public void pause(){timer.stop();animation.stop();refresh(false);}
    private void reset(){
        pause();history.setRowCount(0);machine.reset();machine.editRegister(LmcMachine.Register.ACC,initialAccumulator);refresh(true);
    }
    void stepInstruction(){pause();advance(true);}
    void stepMicro(){pause();advance(false);}
    private boolean finished(){return machine.halted()||!machine.fault().isEmpty()||
            (singleInstruction&&machine.completedInstructions()>0)||machine.history().size()>=10000;}
    private void advance(boolean complete){
        if(!loaded||finished())return;
        boolean moved=complete?machine.instructionStep():machine.step();
        if(!moved||finished()||machine.waitingForInput()){timer.stop();animation.stop();}
        refresh(true);
        if(moved){
            diagram.pulse(timer.isRunning()?Math.min(550,Math.max(100,timer.getDelay()-20)):450);
            if(!timer.isRunning()){
                animation.start();Timer stop=new Timer(480,e->{if(!timer.isRunning())animation.stop();});
                stop.setRepeats(false);stop.start();
            }
        }
    }
    void toggleDetails(){
        boolean show=!details.isVisible();
        details.setVisible(show);
        detailsButton.setText(show?"Hide details":"Show details");
        center.setPreferredSize(new Dimension(700,show?550:300));
        center.revalidate();center.repaint();
        SwingUtilities.invokeLater(()->{
            if(details.isVisible())center.scrollRectToVisible(details.getBounds());
            else center.scrollRectToVisible(new Rectangle(0,0,1,1));
        });
    }
    boolean detailsVisible(){return details.isVisible();}
    private void refresh(boolean rebuildHistory){
        var transfer=machine.transfer();
        name.setText(loaded?machine.example().name():"Load a program in the Program builder tab");
        phase.setText("PC "+String.format("%02d",machine.register(LmcMachine.Register.PC))+"   ·   "+
                (singleInstruction&&machine.completedInstructions()>0?"Instruction complete":machine.currentInstruction())+
                "   ·   "+transfer.phase()+"   ·   "+machine.completedInstructions()+" completed");
        operation.setText(transfer.operation());
        explanation.setText(transfer.explanation()+(transfer.signal().isEmpty()?"":"   |   Signal: "+transfer.signal()));
        inputQueue.setText("Input "+machine.inputs()+"    ");
        output.setText("Output "+machine.outputs());
        if(!loaded)status.setText("Load a program to begin.");
        else if(!machine.fault().isEmpty())status.setText("Fault: "+machine.fault());
        else if(singleInstruction&&machine.completedInstructions()>0)status.setText("Instruction complete · "+machine.history().size()+" microsteps");
        else if(machine.halted())status.setText("Program halted · "+machine.history().size()+" microsteps");
        else if(machine.waitingForInput())status.setText("Waiting for input. Queue a value, then continue.");
        else if(machine.history().size()>=10000)status.setText("Step limit reached. Reset to replay.");
        else status.setText(timer.isRunning()?"Running · "+machine.history().size()+" microsteps":"Paused · "+machine.history().size()+" microsteps");
        memory.fireTableDataChanged();registers.fireTableDataChanged();diagram.repaint();
        if(rebuildHistory){
            var steps=machine.history();
            if(history.getRowCount()>steps.size())history.setRowCount(steps.size());
            for(int i=history.getRowCount();i<steps.size();i++){
                var step=steps.get(i);history.addRow(new Object[]{step.number(),String.format("%02d",step.instructionAddress()),step.instruction(),step.transfer().operation(),step.transfer().signal()});
            }
            if(!steps.isEmpty())historyTable.scrollRectToVisible(historyTable.getCellRect(steps.size()-1,0,true));
            int address=steps.isEmpty()?machine.register(LmcMachine.Register.PC):machine.register(LmcMachine.Register.MAR);
            if(address>=0&&address<100)memoryTable.scrollRectToVisible(memoryTable.getCellRect(address,0,true));
        }
    }

    private final class MemoryModel extends AbstractTableModel {
        public int getRowCount(){return 100;}
        public int getColumnCount(){return 3;}
        public String getColumnName(int c){return new String[]{"Address","Word","Meaning"}[c];}
        public Object getValueAt(int row,int column){
            int word=machine==null?0:machine.readMemory(row);
            var source=listing.get(row);
            String meaning=source!=null&&source.instruction().startsWith("DAT")?"DAT"+(source.label().isEmpty()?"":" "+source.label()):
                    source==null?(word==0?"—":LmcMachine.disassemble(word)):((source.label().isEmpty()?"":source.label()+": ")+LmcMachine.disassemble(word));
            if(source==null&&machine!=null&&row==machine.register(LmcMachine.Register.PC))meaning=LmcMachine.disassemble(word);
            return switch(column){case 0->String.format("%02d",row);case 1->String.format("%03d",word);default->meaning;};
        }
    }
    private final class RegisterModel extends AbstractTableModel {
        public int getRowCount(){return LmcMachine.Register.values().length;}
        public int getColumnCount(){return 2;}
        public String getColumnName(int c){return c==0?"Register":"Value";}
        public Object getValueAt(int row,int column){
            var register=LmcMachine.Register.values()[row];
            int value=machine==null?0:machine.register(register);
            return column==0?register.name():String.valueOf(value);
        }
    }
    private static final class ExecutionScroll extends JPanel implements Scrollable {
        ExecutionScroll(){super(new BorderLayout(0,7));}
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 20;}
        @Override public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(20,visible.height-20);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return getParent() instanceof JViewport viewport&&viewport.getHeight()>=getPreferredSize().height;}
    }
}
