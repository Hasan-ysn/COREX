package corex.ui;

import corex.simulation.Alu;
import corex.ui.visual.BitDiagram;
import java.awt.*;
import javax.swing.*;

final class AluPanel extends LabPage {
    private final JTextField a=field("45",10),b=field("1",10);
    private final JComboBox<Integer> width=new JComboBox<>(new Integer[]{4,8,16,32});
    private final JComboBox<Alu.Operation> operation=new JComboBox<>(Alu.Operation.values());
    private final JCheckBox signed=new JCheckBox("Signed two's complement");
    private final JTextArea trace=Ui.explanation("");
    private final JLabel bits=Ui.title("");
    private final BitDiagram diagram=new BitDiagram();
    private final JLabel flags=new JLabel();
    private final boolean supplemental;
    AluPanel(boolean supplemental){
        super(supplemental?"ALU flags and representation":"Arithmetic logic unit",supplemental?"SUPPLEMENTAL LAB  /  Fixed-width signed and unsigned flags":"CHAPTER 7   /   Arithmetic, Boolean logic, shifts and rotates");
        this.supplemental=supplemental;width.setSelectedItem(8);operation.setSelectedItem(Alu.Operation.SHIFT_LEFT);
        addRow(Ui.muted("Operation"),operation,Ui.muted("Width"),width,signed);
        addRow(Ui.muted("Operand A"),a,Ui.muted("Operand B / shift"),b);
        addRow(Ui.primary("Calculate",this::calculate),Ui.button("Lecture shift",()->{a.setText("45");b.setText("1");width.setSelectedItem(8);signed.setSelected(false);operation.setSelectedItem(Alu.Operation.SHIFT_LEFT);calculate();}),
                Ui.button("Arithmetic right",()->{a.setText("-103");b.setText("2");width.setSelectedItem(8);signed.setSelected(true);operation.setSelectedItem(Alu.Operation.ARITHMETIC_RIGHT);calculate();}));
        JPanel result=Ui.card(new BorderLayout(8,8));
        JPanel upper=new JPanel(new BorderLayout(4,8));upper.setOpaque(false);upper.add(bits,BorderLayout.NORTH);
        JScrollPane bitScroll=new JScrollPane(diagram,JScrollPane.VERTICAL_SCROLLBAR_NEVER,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bitScroll.getViewport().setOpaque(false);bitScroll.setOpaque(false);bitScroll.setBorder(BorderFactory.createEmptyBorder());
        upper.add(bitScroll,BorderLayout.CENTER);result.add(upper,BorderLayout.NORTH);
        JPanel explanation=new JPanel(new BorderLayout(4,5));explanation.setOpaque(false);
        explanation.add(Ui.title("How it works"),BorderLayout.NORTH);
        trace.setFont(new Font("Consolas",Font.PLAIN,15));explanation.add(new JScrollPane(trace),BorderLayout.CENTER);result.add(explanation);
        result.add(flags,BorderLayout.SOUTH);content.add(result);
        calculate();
    }
    private void calculate(){
        var selected=(Alu.Operation)operation.getSelectedItem();
        var r=Alu.compute(selected,(Integer)width.getSelectedItem(),Ui.parse(a.getText()),selected==Alu.Operation.NOT?0:Ui.parse(b.getText()),signed.isSelected());
        bits.setText("Bit-level result · "+selected.name().replace('_',' '));
        diagram.show(r,selected);
        trace.setText(r.trace());
        flags.setText(supplemental?String.format("C %d     Z %d     N %d     V %d",r.carry()?1:0,r.zero()?1:0,r.negative()?1:0,r.overflow()?1:0):"Result bits are limited to the selected width.");
        status.setText("Unsigned "+r.unsigned()+"   ·   Signed "+r.signed()+(supplemental?"   ·   SUB carry means no borrow; V is signed overflow.":""));
    }
}
