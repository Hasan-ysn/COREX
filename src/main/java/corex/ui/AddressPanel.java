package corex.ui;

import corex.simulation.Addressing;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class AddressPanel extends LabPage {
    private final JComboBox<Addressing.Mode> mode;
    private final JTextField field=field("12",5),register=field("20",5),pc=field("30",5),memoryEdit=field("12",4),value=field("20",5);
    private final int[] memory=new int[100];
    private final JTextArea calculation=Ui.explanation("");
    private final DefaultTableModel table=model("Address","Value");
    private final JTable memoryTable=new JTable(table);
    AddressPanel(boolean supplemental){
        super(supplemental?"Extended addressing modes":"Addressing modes",supplemental?"SUPPLEMENTAL LAB  /  Register and PC-relative addressing":"CHAPTER 7   /   Instruction fields and effective addresses");
        mode=new JComboBox<>(supplemental?new Addressing.Mode[]{Addressing.Mode.REGISTER,Addressing.Mode.RELATIVE}:new Addressing.Mode[]{Addressing.Mode.IMMEDIATE,Addressing.Mode.DIRECT,Addressing.Mode.INDIRECT,Addressing.Mode.REGISTER_INDIRECT,Addressing.Mode.INDEXED,Addressing.Mode.IMPLIED});
        for(int i=0;i<memory.length;i++)memory[i]=i*2;memory[12]=20;
        addRow(Ui.muted("Mode"),mode,Ui.muted("Field / offset"),field,Ui.muted("Register"),register,Ui.muted("Next PC"),pc,Ui.primary("Resolve",this::resolve));
        addRow(Ui.muted("Memory address"),memoryEdit,Ui.muted("Value"),value,Ui.button("Edit memory",()->{int i=integer(memoryEdit);if(i<0||i>=memory.length)throw new IllegalArgumentException("Address 0–99 required.");memory[i]=integer(value);resolve();}));
        JPanel left=Ui.card(new BorderLayout());left.add(Ui.title("Effective address calculation"),BorderLayout.NORTH);calculation.setFont(new Font("Segoe UI",Font.PLAIN,19));left.add(calculation);
        JPanel right=Ui.card(new BorderLayout());right.add(Ui.title("Main memory"),BorderLayout.NORTH);memoryTable.setRowHeight(30);right.add(new JScrollPane(memoryTable));
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,right);split.setResizeWeight(.55);content.add(split);resolve();
    }
    private void resolve(){
        var r=Addressing.resolve((Addressing.Mode)mode.getSelectedItem(),integer(field),integer(register),integer(pc),memory);
        calculation.setText(r.calculation()+"\n\nOperand value  "+r.operand());
        table.setRowCount(0);for(int i=0;i<memory.length;i++)table.addRow(new Object[]{i,memory[i]});
        memoryTable.clearSelection();
        if(r.effectiveAddress()!=null){int address=r.effectiveAddress();memoryTable.setRowSelectionInterval(address,address);memoryTable.scrollRectToVisible(memoryTable.getCellRect(address,0,true));}
        status.setText(r.effectiveAddress()==null?"The operand is available without a data-memory access.":"Effective address "+r.effectiveAddress()+" · operand "+r.operand());
    }
}
