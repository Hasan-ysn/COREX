package corex.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import corex.simulation.LmcProgram;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Block-program workspace. Drag or click instructions, edit parameters, then assemble. */
final class ProgramBuilderPanel extends JPanel {
    private final DefaultListModel<LmcProgram.Block> blocks=new DefaultListModel<>();
    private final DefaultListModel<Integer> inputs=new DefaultListModel<>();
    private final JList<LmcProgram.Block> stack=new JList<>(blocks);
    private final JList<LmcProgram.Op> palette=new JList<>(LmcProgram.Op.values());
    private final JList<Integer> queue=new JList<>(inputs);
    private final JTextField name=new JTextField("Untitled LMC program",17);
    private final JTextField label=new JTextField(12);
    private final JComboBox<String> operand=new JComboBox<>();
    private final JSpinner dataValue=new JSpinner(new SpinnerNumberModel(0,0,999,1));
    private final JSpinner inputValue=new JSpinner(new SpinnerNumberModel(0,0,999,1));
    private final JLabel selectedTitle=Ui.title("Select a block");
    private final JPanel operandEditor=new JPanel(new CardLayout());
    private final JLabel status=Ui.muted("");
    private final Consumer<LmcProgram.Compiled> simulate;
    private int editing=-1;
    private boolean updating;
    private LmcProgram.Compiled compiled;

    ProgramBuilderPanel(Consumer<LmcProgram.Compiled> simulate){
        super(new BorderLayout(8,8));setOpaque(false);
        this.simulate=simulate;
        JComboBox<String> examples=new JComboBox<>(new String[]{"Add two inputs","Positive difference","Counting loop","Blank program"});
        JPanel toolbar=Ui.card(new BorderLayout(3,4));toolbar.setBorder(new EmptyBorder(5,10,5,10));
        toolbar.add(Ui.row(Ui.muted("Program"),name,Ui.muted("Examples"),examples,
                Ui.button("Load example",()->loadExample(examples.getSelectedIndex()))),BorderLayout.NORTH);
        toolbar.add(Ui.row(Ui.button("Save",this::save),Ui.button("Open",this::open),
                Ui.primary("Simulate program  →",()->simulate.accept(compile()))),BorderLayout.SOUTH);add(toolbar,BorderLayout.NORTH);

        palette.setCellRenderer(new PaletteRenderer());palette.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);palette.setFixedCellHeight(43);
        palette.setDragEnabled(true);palette.setSelectedIndex(0);
        palette.setTransferHandler(new TransferHandler(){
            @Override protected Transferable createTransferable(JComponent c){
                var op=palette.getSelectedValue();return op==null?null:new StringSelection("PALETTE:"+op.name());
            }
            @Override public int getSourceActions(JComponent c){return COPY;}
        });
        palette.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&palette.getSelectedValue()!=null)addBlock(palette.getSelectedValue(),blocks.size());}
        });
        JPanel left=Ui.card(new BorderLayout(4,6));left.setBorder(new EmptyBorder(10,8,8,8));left.setPreferredSize(new Dimension(171,400));
        left.add(Ui.title("Instruction blocks"),BorderLayout.NORTH);left.add(scroll(palette));
        left.add(Ui.button("Add block",()->{if(palette.getSelectedValue()!=null)addBlock(palette.getSelectedValue(),blocks.size());}),BorderLayout.SOUTH);

        stack.setCellRenderer(new StackRenderer());stack.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);stack.setFixedCellHeight(58);
        stack.setDragEnabled(true);stack.setDropMode(DropMode.INSERT);
        stack.setTransferHandler(new StackTransfer());
        stack.addListSelectionListener(e->{
            if(e.getValueIsAdjusting()||updating)return;
            int next=stack.getSelectedIndex();
            try{commitInspector();inspect(next);refreshPreview();}
            catch(IllegalArgumentException ex){updating=true;stack.setSelectedIndex(editing);updating=false;Ui.error(this,ex.getMessage());}
        });
        JPanel center=Ui.card(new BorderLayout(4,5));center.setBorder(new EmptyBorder(10,10,8,10));
        JPanel stackHeader=new JPanel(new BorderLayout(2,4));stackHeader.setOpaque(false);
        stackHeader.add(Ui.title("Program stack"),BorderLayout.NORTH);
        stackHeader.add(Ui.muted("Drag blocks here, then drag to reorder."),BorderLayout.SOUTH);
        center.add(stackHeader,BorderLayout.NORTH);center.add(scroll(stack));
        center.add(Ui.row(Ui.button("↑ Up",()->moveSelected(-1)),Ui.button("↓ Down",()->moveSelected(1)),Ui.button("Remove",this::removeSelected)),BorderLayout.SOUTH);

        JPanel inspector=Ui.card(new BorderLayout(5,8));inspector.setBorder(new EmptyBorder(10,10,8,10));inspector.setPreferredSize(new Dimension(250,400));
        JPanel details=new JPanel();details.setOpaque(false);details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));
        selectedTitle.setAlignmentX(LEFT_ALIGNMENT);
        details.add(selectedTitle);details.add(Box.createVerticalStrut(4));
        JTextArea explanation=Ui.explanation("Select a block to change its address, label or data value.");explanation.setRows(2);
        details.add(explanation);
        details.add(Box.createVerticalStrut(4));details.add(Ui.muted("Optional label"));details.add(label);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE,31));
        JPanel addressEditor=new JPanel(new BorderLayout(2,4));addressEditor.setOpaque(false);
        addressEditor.add(Ui.muted("Mailbox address or label"),BorderLayout.NORTH);operand.setEditable(true);addressEditor.add(operand);
        JPanel numericEditor=new JPanel(new BorderLayout(2,4));numericEditor.setOpaque(false);
        numericEditor.add(Ui.muted("Data value (0–999)"),BorderLayout.NORTH);numericEditor.add(dataValue);
        JPanel emptyEditor=new JPanel(new BorderLayout());emptyEditor.setOpaque(false);emptyEditor.add(Ui.muted("No operand is required."));
        operandEditor.setOpaque(false);operandEditor.add(addressEditor,"address");operandEditor.add(numericEditor,"data");operandEditor.add(emptyEditor,"none");
        operandEditor.setMaximumSize(new Dimension(Integer.MAX_VALUE,57));details.add(Box.createVerticalStrut(7));details.add(operandEditor);
        JButton apply=Ui.button("Apply block",()->{commitInspector();refreshPreview();});apply.setAlignmentX(LEFT_ALIGNMENT);
        details.add(Box.createVerticalStrut(7));details.add(apply);inspector.add(details,BorderLayout.NORTH);
        stack.addListSelectionListener(e->{if(!e.getValueIsAdjusting()){var block=stack.getSelectedValue();explanation.setText(block==null?"Select a block to edit its parameters.":block.op().description());}});

        JPanel queueBox=new JPanel(new BorderLayout(3,5));queueBox.setOpaque(false);queueBox.add(Ui.title("Input queue"),BorderLayout.NORTH);
        queue.setVisibleRowCount(3);queue.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane queueScroll=scroll(queue);queueScroll.setPreferredSize(new Dimension(160,80));queueBox.add(queueScroll);
        JPanel queueControls=new JPanel(new BorderLayout(3,3));queueControls.setOpaque(false);
        queueControls.add(inputValue,BorderLayout.WEST);queueControls.add(Ui.button("Add",this::addInput),BorderLayout.CENTER);
        queueControls.add(Ui.button("Remove",()->{int index=queue.getSelectedIndex();if(index>=0){inputs.remove(index);refreshPreview();}}),BorderLayout.SOUTH);
        queueBox.add(queueControls,BorderLayout.SOUTH);inspector.add(queueBox,BorderLayout.CENTER);
        JPanel work=new JPanel(new BorderLayout(8,0));work.setOpaque(false);work.add(left,BorderLayout.WEST);work.add(center);work.add(inspector,BorderLayout.EAST);
        add(work);add(status,BorderLayout.SOUTH);
        load(LmcProgram.addTwoInputs());
    }

    private static JScrollPane scroll(JList<?> list){
        JScrollPane pane=new JScrollPane(list);pane.setBorder(new EmptyBorder(0,0,0,0));
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUnitIncrement(20);return pane;
    }
    private void loadExample(int index){
        LmcProgram.Project project=switch(index){case 0->LmcProgram.addTwoInputs();case 1->LmcProgram.positiveDifference();case 2->LmcProgram.countingLoop();default->new LmcProgram.Project("Untitled LMC program",List.of(),List.of());};
        load(project);
    }
    private void load(LmcProgram.Project project){
        if(project.blocks().size()>100||project.inputs().size()>100)throw new IllegalArgumentException("A project supports up to 100 blocks and 100 inputs.");
        for(int value:project.inputs())if(value<0||value>999)throw new IllegalArgumentException("Input values must be 0–999.");
        updating=true;editing=-1;stack.clearSelection();blocks.clear();inputs.clear();name.setText(project.name());
        for(var block:project.blocks())blocks.addElement(block);
        for(int value:project.inputs())inputs.addElement(value);
        if(!blocks.isEmpty())stack.setSelectedIndex(0);
        updating=false;inspect(stack.getSelectedIndex());refreshPreview();
    }
    private void inspect(int index){
        updating=true;editing=index;
        try{
            if(index<0||index>=blocks.size()){
                editing=-1;selectedTitle.setText("Select a block");label.setText("");label.setEnabled(false);
                ((CardLayout)operandEditor.getLayout()).show(operandEditor,"none");return;
            }
            var block=blocks.get(index);
            selectedTitle.setText(String.format("%02d  ·  %s",index,block.op().name()));label.setEnabled(true);label.setText(block.label());
            operand.removeAllItems();
            for(int i=0;i<blocks.size();i++)if(!blocks.get(i).label().isEmpty())operand.addItem(blocks.get(i).label());
            for(int i=0;i<100;i++)operand.addItem(String.format("%02d",i));
            operand.setSelectedItem(block.operand());
            if(block.op()==LmcProgram.Op.DAT){
                int value;
                try{value=Integer.parseInt(block.operand());}catch(NumberFormatException ex){value=0;}
                dataValue.setValue(Math.max(0,Math.min(999,value)));
            }
            ((CardLayout)operandEditor.getLayout()).show(operandEditor,block.op().hasAddress()?"address":block.op()==LmcProgram.Op.DAT?"data":"none");
        }finally{updating=false;}
    }
    private void commitInspector(){
        if(updating||editing<0||editing>=blocks.size())return;
        LmcProgram.Block old=blocks.get(editing);
        String value="";
        if(old.op().hasAddress())value=String.valueOf(operand.getEditor().getItem()).trim();
        else if(old.op()==LmcProgram.Op.DAT){
            try{dataValue.commitEdit();}catch(java.text.ParseException ex){throw new IllegalArgumentException("DAT value must be 0–999.");}
            value=dataValue.getValue().toString();
        }
        var revised=new LmcProgram.Block(label.getText(),old.op(),value);
        if(!old.equals(revised)){
            updating=true;blocks.set(editing,revised);updating=false;
        }
    }
    private void addBlock(LmcProgram.Op op,int index){
        if(blocks.size()>=100)throw new IllegalArgumentException("Memory contains only 100 mailboxes.");
        commitInspector();var block=LmcProgram.Block.of(op);
        if(op.hasAddress()){
            for(int i=0;i<blocks.size();i++)if(!blocks.get(i).label().isEmpty()){block=new LmcProgram.Block("",op,blocks.get(i).label());break;}
        }
        updating=true;editing=-1;blocks.add(index,block);stack.setSelectedIndex(index);updating=false;
        inspect(index);stack.ensureIndexIsVisible(index);refreshPreview();
    }
    private void removeSelected(){
        int index=stack.getSelectedIndex();if(index<0)return;
        commitInspector();updating=true;editing=-1;blocks.remove(index);
        int next=Math.min(index,blocks.size()-1);stack.setSelectedIndex(next);updating=false;inspect(next);refreshPreview();
    }
    private void moveSelected(int offset){
        int index=stack.getSelectedIndex(),next=index+offset;
        if(index<0||next<0||next>=blocks.size())return;
        moveBlock(index,next);
    }
    private void moveBlock(int source,int destination){
        commitInspector();
        if(source<0||source>=blocks.size()||destination<0||destination>=blocks.size())throw new IllegalArgumentException("Invalid block position.");
        if(source==destination)return;
        updating=true;editing=-1;var block=blocks.remove(source);blocks.add(destination,block);
        stack.setSelectedIndex(destination);updating=false;inspect(destination);stack.ensureIndexIsVisible(destination);refreshPreview();
    }
    private void addInput(){
        if(inputs.size()>=100)throw new IllegalArgumentException("Input queue supports 100 values.");
        try{inputValue.commitEdit();}catch(java.text.ParseException ex){throw new IllegalArgumentException("Enter 0–999.");}
        inputs.addElement((Integer)inputValue.getValue());queue.setSelectedIndex(inputs.size()-1);refreshPreview();
    }
    private LmcProgram.Project project(){
        var program=new ArrayList<LmcProgram.Block>();var values=new ArrayList<Integer>();
        for(int i=0;i<blocks.size();i++)program.add(blocks.get(i));
        for(int i=0;i<inputs.size();i++)values.add(inputs.get(i));
        return new LmcProgram.Project(name.getText(),program,values);
    }
    LmcProgram.Compiled compile(){commitInspector();compiled=LmcProgram.compile(project());refreshPreview();return compiled;}
    private void refreshPreview(){
        try{
            compiled=LmcProgram.compile(project());
            Ui.role(status,"success");status.setText("Ready to simulate · "+blocks.size()+"/100 mailboxes · "+inputs.size()+" queued inputs");
        }catch(IllegalArgumentException ex){
            compiled=null;Ui.role(status,"warning");status.setText(ex.getMessage());
        }
        stack.repaint();
    }
    private void save(){
        commitInspector();JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("lmc-program.json"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        var path=chooser.getSelectedFile().toPath();
        if(Files.exists(path)&&JOptionPane.showConfirmDialog(this,"Replace the selected project file?","COREX",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{Files.writeString(path,new GsonBuilder().setPrettyPrinting().create().toJson(project()));}
        catch(Exception ex){Ui.error(this,ex.getMessage());}
    }
    private void open(){
        JFileChooser chooser=new JFileChooser();
        if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try{var path=chooser.getSelectedFile().toPath();if(Files.size(path)>150000)throw new IllegalArgumentException("Project file is too large.");
            load(new Gson().fromJson(Files.readString(path),LmcProgram.Project.class));
        }catch(Exception ex){Ui.error(this,ex.getMessage());}
    }

    void verifyEditing(){
        load(LmcProgram.addTwoInputs());acceptDrop("PALETTE:DAT",blocks.size());
        acceptDrop("STACK:7",6);acceptDrop("STACK:6",8);removeSelected();
        if(blocks.size()!=7||compile().listing().get(3).word()!=106)throw new IllegalStateException("Block editing failed.");
    }
    private boolean acceptDrop(String payload,int target){
        if(target<0||target>blocks.size())return false;
        if(payload.startsWith("PALETTE:"))addBlock(LmcProgram.Op.valueOf(payload.substring(8)),target);
        else if(payload.startsWith("STACK:")){
            int source=Integer.parseInt(payload.substring(6));
            moveBlock(source,target>source?target-1:target);
        }else return false;
        return true;
    }

    private final class StackTransfer extends TransferHandler{
        @Override protected Transferable createTransferable(JComponent c){return stack.getSelectedIndex()<0?null:new StringSelection("STACK:"+stack.getSelectedIndex());}
        @Override public int getSourceActions(JComponent c){return MOVE;}
        @Override public boolean canImport(TransferSupport support){return support.isDrop()&&support.isDataFlavorSupported(DataFlavor.stringFlavor);}
        @Override public boolean importData(TransferSupport support){
            if(!canImport(support))return false;
            try{
                String payload=(String)support.getTransferable().getTransferData(DataFlavor.stringFlavor);
                int target=((JList.DropLocation)support.getDropLocation()).getIndex();
                if(target<0)target=blocks.size();
                return acceptDrop(payload,target);
            }catch(Exception ex){Ui.error(ProgramBuilderPanel.this,ex.getMessage());return false;}
        }
    }
    private static Color blockColor(LmcProgram.Group group){
        return switch(group){
            case ARITHMETIC->Theme.dark?new Color(0x483B70):new Color(0xE8DFFF);
            case MEMORY->Theme.dark?new Color(0x214F53):new Color(0xD8F2EF);
            case BRANCH->Theme.dark?new Color(0x60482D):new Color(0xFFECCC);
            case IO->Theme.dark?new Color(0x623D54):new Color(0xFBE2EF);
            case CONTROL->Theme.dark?new Color(0x454558):new Color(0xE8E6F0);
            case DATA->Theme.dark?new Color(0x35533C):new Color(0xE2F3D9);
        };
    }
    private static final class Tile extends JComponent {
        private LmcProgram.Op op;
        private String title="",subtitle="",word="";
        private boolean selected,stackTile;
        void update(LmcProgram.Op op,String title,String subtitle,String word,boolean selected,boolean stackTile){
            this.op=op;this.title=title;this.subtitle=subtitle;this.word=word;this.selected=selected;this.stackTile=stackTile;
        }
        @Override protected void paintComponent(Graphics graphics){
            if(op==null)return;
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            float x=3,y=3,w=getWidth()-6,h=getHeight()-9;
            Path2D.Float p=new Path2D.Float();
            p.moveTo(x+9,y);p.lineTo(x+25,y);p.lineTo(x+30,y+5);p.lineTo(x+48,y+5);p.lineTo(x+53,y);p.lineTo(x+w-9,y);
            p.quadTo(x+w,y,x+w,y+9);p.lineTo(x+w,y+h-9);p.quadTo(x+w,y+h,x+w-9,y+h);
            if(op!=LmcProgram.Op.COB){p.lineTo(x+53,y+h);p.lineTo(x+48,y+h+5);p.lineTo(x+30,y+h+5);p.lineTo(x+25,y+h);}
            p.lineTo(x+9,y+h);p.quadTo(x,y+h,x,y+h-9);p.lineTo(x,y+9);p.quadTo(x,y,x+9,y);p.closePath();
            g.setColor(blockColor(op.group()));g.fill(p);
            if(selected){g.setColor(Theme.primary());g.setStroke(new BasicStroke(2));g.draw(p);}
            g.setColor(Theme.text());g.setFont(new Font("Segoe UI",Font.BOLD,stackTile?14:13));
            g.drawString(title,12,stackTile?24:23);
            if(stackTile&&!word.isEmpty()){
                g.setColor(Theme.primaryText());int tw=g.getFontMetrics().stringWidth(word);g.drawString(word,Math.max(12,getWidth()-tw-13),24);
            }
            if(stackTile&&!subtitle.isEmpty()){g.setFont(new Font("Segoe UI",Font.PLAIN,11));g.setColor(Theme.muted());g.drawString(subtitle,12,42);}
            g.dispose();
        }
    }
    private static final class PaletteRenderer implements ListCellRenderer<LmcProgram.Op> {
        private final Tile tile=new Tile();
        @Override public Component getListCellRendererComponent(JList<? extends LmcProgram.Op> list,LmcProgram.Op value,int index,boolean selected,boolean focus){
            String title=switch(value){case BRZ->"BRZ  If zero";case BRP->"BRP  If ≥ 0";case BR->"BR  Branch";default->value.name()+"  "+value.title();};
            tile.update(value,title,"","",selected,false);return tile;
        }
    }
    private final class StackRenderer implements ListCellRenderer<LmcProgram.Block>{
        private final Tile tile=new Tile();
        @Override public Component getListCellRendererComponent(JList<? extends LmcProgram.Block> list,LmcProgram.Block value,int index,boolean selected,boolean focus){
            String title=String.format("%02d   %s%s",index,value.op().name(),value.operand().isEmpty()?"":"  "+value.operand());
            String subtitle=(value.label().isEmpty()?"":value.label()+":  ")+value.op().title();
            String word=compiled!=null&&index<compiled.listing().size()?String.format("%03d",compiled.listing().get(index).word()):"—";
            tile.update(value.op(),title,subtitle,word,selected,true);return tile;
        }
    }
}
