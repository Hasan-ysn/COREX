package corex.ui;

import corex.simulation.ControlSequencer;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class ControlPanel extends LabPage {
    private final JComboBox<ControlSequencer.Instruction> instruction=new JComboBox<>(ControlSequencer.Instruction.values());
    private final JComboBox<ControlSequencer.Method> method=new JComboBox<>(ControlSequencer.Method.values());
    private final DefaultTableModel program=model("Control address","Signal word","Next state");
    private final DefaultTableModel history=model("Clock","State","Asserted signals","Next");
    private final JLabel current=Ui.title("Ready");
    private ControlSequencer sequencer;
    ControlPanel(){
        super("Control organization","SUPPLEMENTAL LAB  /  Hardwired state transitions and microprogrammed control store");
        addRow(Ui.muted("Instruction"),instruction,Ui.muted("Control method"),method,Ui.button("Reset",this::reset),Ui.primary("Clock step",this::step));
        JPanel left=Ui.card(new BorderLayout());left.add(Ui.title("Control store"),BorderLayout.NORTH);left.add(scroll(program));
        JPanel right=Ui.card(new BorderLayout());right.add(current,BorderLayout.NORTH);right.add(scroll(history));
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,right);split.setResizeWeight(.45);content.add(split);reset();
    }
    private void reset(){
        sequencer=new ControlSequencer((ControlSequencer.Instruction)instruction.getSelectedItem(),(ControlSequencer.Method)method.getSelectedItem());
        program.setRowCount(0);history.setRowCount(0);
        if(method.getSelectedItem()==ControlSequencer.Method.MICROPROGRAMMED)for(var w:sequencer.controlStore())program.addRow(new Object[]{w.label(),w.signal(),w.next()});
        current.setText("Next control state "+sequencer.state());status.setText(method.getSelectedItem()==ControlSequencer.Method.HARDWIRED?"Combinational state logic chooses the next transfer.":"A control word is read from the teaching control store.");
    }
    private void step(){var w=sequencer.step();if(w==null)return;history.addRow(new Object[]{sequencer.clock(),w.label(),w.signal(),w.next()});current.setText(w.signal());status.setText("Clock "+sequencer.clock()+" → "+sequencer.state());}
}
