package corex.ui;

import corex.persistence.Settings;
import corex.simulation.LmcProgram;
import java.awt.*;
import javax.swing.*;

/** Hosts the isolated instruction demonstrations and their processor diagram. */
final class LmcWorkspace {
    private final InstructionLabPanel instructionLab;
    private final JPanel instructionPage;

    LmcWorkspace(Settings settings){
        instructionLab=new InstructionLabPanel(settings);
        instructionPage=new JPanel(new BorderLayout(0,9));instructionPage.setBorder(BorderFactory.createEmptyBorder(15,18,15,18));
        JPanel head=new JPanel(new BorderLayout(0,3));head.setOpaque(false);
        head.add(Ui.heading("Instruction lab"),BorderLayout.NORTH);
        head.add(Ui.muted("Chapters 6–7  ·  Explore each LMC instruction and its register transfers."),BorderLayout.SOUTH);
        instructionPage.add(head,BorderLayout.NORTH);instructionPage.add(instructionLab);
    }
    JPanel instructionPage(){return instructionPage;}
    void pause(){instructionLab.pause();}
    void verifyPages() {
        // Each button uses the same path as an interactive instruction selection.
        for(var op:LmcProgram.Op.values()){
            if(op==LmcProgram.Op.DAT)continue;
            instructionLab.select(op,false);
            var cpu=instructionLab.execution().machine();
            instructionLab.execution().stepInstruction();
            if(cpu.completedInstructions()!=1||!cpu.fault().isEmpty())throw new IllegalStateException("Instruction demo failed: "+op);
        }
        instructionLab.select(LmcProgram.Op.ADD,false);
        for(int step=0;step<6;step++)instructionLab.execution().stepMicro();
        instructionLab.execution().toggleDetails();
        if(!instructionLab.execution().detailsVisible())throw new IllegalStateException("Instruction detail panel did not expand.");
        instructionLab.execution().toggleDetails();
        if(instructionLab.execution().detailsVisible())throw new IllegalStateException("Detail panel did not collapse.");
    }
}
