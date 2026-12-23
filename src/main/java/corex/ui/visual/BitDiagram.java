package corex.ui.visual;

import corex.simulation.Alu;
import corex.ui.Theme;
import java.awt.*;
import javax.swing.JComponent;

/** A bit-vector visualization of the actual ALU operands and result. */
public final class BitDiagram extends JComponent {
    private Alu.Result result;
    private Alu.Operation operation;

    public void show(Alu.Result result, Alu.Operation operation) {
        this.result=result;
        this.operation=operation;
        boolean unary=operation==Alu.Operation.NOT;
        setPreferredSize(new Dimension(Math.max(560,105+result.bits().length()*28),unary?104:142));
        revalidate();repaint();
    }

    @Override protected void paintComponent(Graphics original) {
        if(result==null)return;
        Graphics2D g=(Graphics2D)original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int n=result.bits().length(),left=105,cell=Math.min(38,Math.max(22,(getWidth()-left-10)/n-4)),pitch=cell+4;
        g.setFont(new Font("Segoe UI",Font.PLAIN,10));g.setColor(Theme.muted());
        for(int i=0;i<n;i++)center(g,""+(n-1-i),left+i*pitch,4,cell,13);
        row(g,"Operand A",result.a(),left,pitch,cell,21,false);
        int y=58;
        if(operation!=Alu.Operation.NOT){row(g,"Operand B",result.b(),left,pitch,cell,y,false);y+=37;}
        row(g,"Result",result.bits(),left,pitch,cell,y,true);
        g.dispose();
    }
    private static void row(Graphics2D g,String label,String bits,int left,int pitch,int cell,int y,boolean output){
        g.setFont(new Font("Segoe UI",output?Font.BOLD:Font.PLAIN,13));g.setColor(output?Theme.primaryText():Theme.text());g.drawString(label,8,y+20);
        for(int i=0;i<bits.length();i++){
            int x=left+i*pitch;
            boolean one=bits.charAt(i)=='1';
            g.setColor(output?Theme.selected():one?Theme.subtle():Theme.surface());g.fillRoundRect(x,y,cell,30,11,11);
            g.setColor(output?Theme.primary():Theme.stroke());g.drawRoundRect(x,y,cell,30,11,11);
            g.setFont(new Font("Consolas",Font.BOLD,16));g.setColor(output?Theme.primaryText():Theme.text());
            center(g,String.valueOf(bits.charAt(i)),x,y,cell,30);
        }
    }
    private static void center(Graphics2D g,String text,int x,int y,int width,int height){
        FontMetrics fm=g.getFontMetrics();g.drawString(text,x+(width-fm.stringWidth(text))/2,y+(height-fm.getHeight())/2+fm.getAscent());
    }
}
