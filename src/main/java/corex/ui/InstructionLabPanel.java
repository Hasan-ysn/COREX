package corex.ui;

import corex.persistence.Settings;
import corex.simulation.LmcProgram;
import java.awt.*;
import java.util.EnumMap;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Runs each authentic LMC instruction in isolation using editable starting values. */
final class InstructionLabPanel extends JPanel {
    private final CpuPanel execution;
    private final JSpinner accumulator=new JSpinner(new SpinnerNumberModel(20,-999,999,1));
    private final JSpinner address=new JSpinner(new SpinnerNumberModel(90,1,99,1));
    private final JSpinner data=new JSpinner(new SpinnerNumberModel(7,0,999,1));
    private final JSpinner input=new JSpinner(new SpinnerNumberModel(42,0,999,1));
    private final EnumMap<LmcProgram.Op,JButton> choices=new EnumMap<>(LmcProgram.Op.class);
    private final JLabel description=Ui.muted("");
    private LmcProgram.Op selected=LmcProgram.Op.ADD;

    InstructionLabPanel(Settings settings){
        super(new BorderLayout(0,8));setOpaque(false);
        execution=new CpuPanel(settings,true);
        JPanel chooser=Ui.card(new BorderLayout(4,5));chooser.setBorder(new EmptyBorder(7,10,7,10));
        JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);
        heading.add(Ui.title("Choose an instruction"),BorderLayout.WEST);
        heading.add(Ui.muted("Select a button to animate one instruction."),BorderLayout.EAST);
        chooser.add(heading,BorderLayout.NORTH);
        JPanel buttons=new JPanel(new GridLayout(1,10,5,0));buttons.setOpaque(false);
        for(var op:LmcProgram.Op.values()){
            if(op==LmcProgram.Op.DAT)continue;
            String label=op.name();
            JButton button=Ui.button(label,()->select(op,true));button.setToolTipText(op.description());
            choices.put(op,button);buttons.add(button);
        }
        chooser.add(buttons);
        JPanel options=new JPanel(new BorderLayout(4,3));options.setOpaque(false);
        for(JSpinner spinner:new JSpinner[]{accumulator,address,data,input})spinner.setPreferredSize(new Dimension(68,29));
        JPanel values=Ui.row(Ui.muted("ACC"),accumulator,Ui.muted("Mailbox"),address,Ui.muted("Data"),data,Ui.muted("Input"),input,
                Ui.button("Replay",()->select(selected,true)));
        options.add(values,BorderLayout.NORTH);options.add(description,BorderLayout.SOUTH);
        chooser.add(options,BorderLayout.SOUTH);add(chooser,BorderLayout.NORTH);add(execution);
        select(selected,false);
    }
    private int value(JSpinner spinner){
        try{spinner.commitEdit();return ((Number)spinner.getValue()).intValue();}
        catch(java.text.ParseException ex){throw new IllegalArgumentException("Enter a valid numeric starting value.");}
    }
    void select(LmcProgram.Op op,boolean animate){
        var demo=LmcProgram.demonstration(op,value(accumulator),value(address),value(data),value(input));
        selected=op;
        for(var item:choices.entrySet())Ui.role(item.getValue(),item.getKey()==op?"primary":"secondary");
        accumulator.setEnabled(op!=LmcProgram.Op.INP&&op!=LmcProgram.Op.LDA&&op!=LmcProgram.Op.BR&&op!=LmcProgram.Op.COB);
        address.setEnabled(op.hasAddress());
        data.setEnabled(op.group()==LmcProgram.Group.MEMORY||op.group()==LmcProgram.Group.ARITHMETIC);
        input.setEnabled(op==LmcProgram.Op.INP);
        description.setText(op.description()+"   ·   Instruction starts at mailbox 00.");
        execution.loadDemo(demo,animate);
    }
    CpuPanel execution(){return execution;}
    void pause(){execution.pause();}
}
