package corex.ui;

import java.awt.*;
import javax.swing.*;

final class SupplementalPerformancePanel extends LabPage {
    private final JTextField f=field("0.8",8),s=field("4",8),original=field("10",8);
    private final JTextArea result=Ui.explanation("");
    SupplementalPerformancePanel(){
        super("Amdahl's Law","SUPPLEMENTAL LAB  /  Performance improvement from accelerating a fraction of execution");
        addRow(Ui.muted("Improved fraction (0–1)"),f,Ui.muted("Local speedup"),s,Ui.muted("Original seconds"),original,Ui.primary("Calculate",this::calculate));
        JPanel card=Ui.card(new BorderLayout());result.setFont(new Font("Segoe UI",Font.PLAIN,20));card.add(result);
        content.add(card);calculate();
    }
    private void calculate(){double fraction=decimal(f),speed=decimal(s),time=decimal(original);if(fraction<0||fraction>1||speed<=0||time<=0)throw new IllegalArgumentException("Fraction 0–1, positive speedup and time required.");double newTime=time*((1-fraction)+fraction/speed);result.setText(String.format("Original time: %.3f s\nUnaffected time: %.3f s\nAccelerated time: %.3f s\n\nNew time = T × ((1 − f) + f/S)\nNew time = %.3f s\nOverall speedup = %.3f×\n\nMaximum speedup as S approaches infinity: %s",time,time*(1-fraction),time*fraction/speed,newTime,time/newTime,fraction==1?"unbounded":String.format("%.3f×",1/(1-fraction))));}
}
