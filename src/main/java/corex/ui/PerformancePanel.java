package corex.ui;

import corex.simulation.Performance;
import java.awt.*;
import javax.swing.*;

final class PerformancePanel extends LabPage {
    private final JTextField[] counts={field("800000",8),field("100000",8),field("100000",8)};
    private final JTextField[] cpiA={field("1",4),field("3",4),field("2",4)},cpiB={field("2",4),field("2",4),field("3",4)};
    private final JTextField clockA=field("2",5),clockB=field("2.5",5);
    private final JTextArea theory=Ui.explanation("");
    PerformancePanel(){
        super("CPU timing","Chapter 7 Plus  ·  Compare theoretical instruction-mix performance.");
        JPanel mix=new JPanel(new GridLayout(1,4,5,5));
        mix.add(Ui.muted("Instruction class"));mix.add(Ui.muted("Count"));mix.add(Ui.muted("CPU A CPI"));mix.add(Ui.muted("CPU B CPI"));
        JPanel grid=new JPanel(new GridLayout(3,4,5,5));String[] labels={"ALU","Load/store","Branch"};
        for(int i=0;i<3;i++){grid.add(Ui.muted(labels[i]));grid.add(counts[i]);grid.add(cpiA[i]);grid.add(cpiB[i]);}
        JPanel theoryPage=Ui.card(new BorderLayout(4,8));JPanel form=new JPanel(new BorderLayout());form.add(mix,BorderLayout.NORTH);form.add(grid,BorderLayout.CENTER);form.add(Ui.row(Ui.muted("A GHz"),clockA,Ui.muted("B GHz"),clockB,Ui.primary("Calculate",this::calculate)),BorderLayout.SOUTH);
        theoryPage.add(form,BorderLayout.NORTH);theory.setFont(new Font("Consolas",Font.PLAIN,16));theoryPage.add(theory);
        content.add(theoryPage);calculate();
    }
    private void calculate(){
        long[] n=new long[3];double[] a=new double[3],b=new double[3];for(int i=0;i<3;i++){n[i]=Ui.parse(counts[i].getText());a[i]=decimal(cpiA[i]);b[i]=decimal(cpiB[i]);}
        var r=Performance.calculate(n,a,decimal(clockA));var s=Performance.calculate(n,b,decimal(clockB));
        theory.setText(String.format("Clock cycles = Σ (Count × CPI)\nAverage CPI = cycles / instruction count\nCPU time = cycles / clock rate\n\nCPU A\n%,d instructions    %,.0f cycles\nCPI %.3f               %.6f ms\n\nCPU B\n%,d instructions    %,.0f cycles\nCPI %.3f               %.6f ms\n\nCPU A / B performance ratio = %.3f×\nCPU B frequency for equal runtime = %.3f GHz",r.instructions(),r.cycles(),r.cpi(),r.seconds()*1000,s.instructions(),s.cycles(),s.cpi(),s.seconds()*1000,s.seconds()/r.seconds(),s.cycles()/r.seconds()/1e9));
        status.setText("Calculated from the entered instruction counts, CPI values and clock rates.");
    }
}
