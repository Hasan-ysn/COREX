package corex.ui;

import corex.simulation.Alu;
import corex.simulation.NumberConversion;
import java.awt.*;
import javax.swing.*;

final class NumberPanel extends LabPage {
    private final JTextField number=field("5735",20);
    private final JComboBox<Integer> base=new JComboBox<>(new Integer[]{2,8,10,16});
    private final JComboBox<Integer> width=new JComboBox<>(new Integer[]{8,16,32});
    private final JTextArea explanation=Ui.explanation("");
    private final JLabel values=Ui.title("");
    private final boolean supplemental;
    NumberPanel(boolean supplemental){
        super(supplemental?"Signed and floating-point data":"Number systems",supplemental?"SUPPLEMENTAL LAB  /  One's complement, two's complement, fixed-width arithmetic and IEEE 754":"INTRODUCTION   /   Binary, octal, decimal and hexadecimal conversion");
        this.supplemental=supplemental;base.setSelectedItem(10);
        addRow(Ui.muted("Number"),number,Ui.muted("Input radix"),base,Ui.primary("Convert",this::convert));
        if(supplemental)addRow(Ui.muted("Word width"),width,Ui.button("Complements",this::complement),Ui.button("Float32",this::floating),Ui.button("Binary addition",()->{
            String text=JOptionPane.showInputDialog(this,"Second operand in decimal","1");if(text==null)return;
            var r=Alu.compute(Alu.Operation.ADD,(Integer)width.getSelectedItem(),Long.parseLong(number.getText().trim(),(Integer)base.getSelectedItem()),Ui.parse(text),true);
            values.setText(r.a()+" + "+r.b()+" = "+r.bits());explanation.setText(r.trace()+"\nSigned result "+r.signed()+" · overflow "+r.overflow()+" · carry "+r.carry());
        }));
        JPanel result=Ui.card(new BorderLayout(4,8));result.add(values,BorderLayout.NORTH);explanation.setFont(new Font("Consolas",Font.PLAIN,16));result.add(new JScrollPane(explanation));content.add(result);convert();
    }
    private void convert(){var r=NumberConversion.convert(number.getText(),(Integer)base.getSelectedItem());values.setText("BIN "+r.binary()+"   ·   OCT "+r.octal()+"   ·   DEC "+r.decimal()+"   ·   HEX "+r.hexadecimal());explanation.setText(r.steps());}
    private void complement(){
        long n=Long.parseLong(number.getText().trim(),(Integer)base.getSelectedItem());int w=(Integer)width.getSelectedItem();long max=(1L<<(w-1))-1;if(n < -max || n>max)throw new IllegalArgumentException("Choose magnitude within ±"+max+" for both complement systems.");
        long magnitude=Math.abs(n);String positive=Alu.bits(magnitude,w),ones=Alu.bits(~magnitude,w),twos=Alu.bits(-magnitude,w);
        values.setText("Magnitude "+magnitude+"   ·   "+w+" bits");
        explanation.setText("Positive magnitude: "+positive+"\nInvert every bit: "+ones+"\nAdd one: "+twos+"\n\nRepresent "+n+"\nOne's complement: "+(n<0?ones:positive)+"\nTwo's complement: "+(n<0?twos:positive));
    }
    private void floating(){
        float f=Float.parseFloat(number.getText());int raw=Float.floatToRawIntBits(f);String bits=Alu.bits(Integer.toUnsignedLong(raw),32);int exp=(raw>>>23)&255;
        values.setText("IEEE 754 single precision   "+bits);
        explanation.setText("Sign: "+bits.substring(0,1)+"\nExponent: "+bits.substring(1,9)+" = "+exp+"\nFraction: "+bits.substring(9)+"\n"+(exp==255?"Special encoding: infinity or NaN":exp==0?"Zero/subnormal; effective exponent −126":"Unbiased exponent = "+exp+" − 127 = "+(exp-127))+"\nDecoded Java float = "+f);
    }
}
