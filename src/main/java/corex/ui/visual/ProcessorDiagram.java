package corex.ui.visual;

import corex.simulation.LmcMachine;
import corex.ui.Theme;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JComponent;

/** A large, live CPU datapath driven by the current register-transfer step. */
public final class ProcessorDiagram extends JComponent {
    private static final int WIDTH=1100,HEIGHT=280;
    private static final int ADDRESS=114,CONTROL=140,DATA=166;
    private final LmcMachine machine;
    private final Map<String,Rectangle> nodes=new LinkedHashMap<>();
    private long animationStart;
    private long animationDuration=450_000_000L;

    public ProcessorDiagram(LmcMachine machine){
        this.machine=machine;
        setPreferredSize(new Dimension(1000,280));
        setMinimumSize(new Dimension(530,150));
        setToolTipText("Follow the active arrows and moving values through the address, control and data buses.");
        String[] registers={"PC","MAR","MDR","IR","ACC","IOR"};
        String[] components={"CU","ALU","MEM","IN","OUT"};
        for(int i=0;i<registers.length;i++)nodes.put(registers[i],new Rectangle(12+i*160,10,146,80));
        for(int i=0;i<components.length;i++)nodes.put(components[i],new Rectangle(12+i*193,190,181,80));
    }
    public void pulse(int milliseconds){
        animationStart=System.nanoTime();
        animationDuration=Math.max(100,milliseconds)*1_000_000L;
        repaint();
    }

    @Override protected void paintComponent(Graphics original){
        super.paintComponent(original);
        Graphics2D g=(Graphics2D)original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double scale=Math.min(getWidth()/(double)WIDTH,getHeight()/(double)HEIGHT);
        if(scale<=0){g.dispose();return;}
        g.translate((getWidth()-WIDTH*scale)/2,(getHeight()-HEIGHT*scale)/2);
        g.scale(scale,scale);
        var t=machine.transfer();
        Color addressColor=Theme.dark?Theme.BLUE:new Color(0x2765B3);
        Color controlColor=Theme.warningText();
        Color dataColor=Theme.dark?Theme.ACCENT:Theme.accentText();
        boolean memory=t.active().contains("MEM");
        boolean addressTransfer="MAR".equals(t.to());
        boolean dataTransfer=!t.from().isEmpty()&&!t.to().isEmpty()&&!addressTransfer;
        boolean control=!t.signal().isEmpty();
        bus(g,ADDRESS,"ADDRESS BUS",addressColor,memory||addressTransfer);
        bus(g,CONTROL,"CONTROL BUS",controlColor,control);
        bus(g,DATA,"DATA BUS",dataColor,dataTransfer);

        g.setStroke(new BasicStroke(1.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(Theme.stroke());
        for(Rectangle box:nodes.values()){
            int x=(int)box.getCenterX();
            if(box.y<100)g.drawLine(x,box.y+box.height,x,ADDRESS);
            else g.drawLine(x,DATA,x,box.y);
        }
        double progress=Math.min(1,Math.max(0,(System.nanoTime()-animationStart)/(double)animationDuration));
        if(control){
            String destination=memory?"MEM":nodes.containsKey(t.to())?t.to():null;
            if(destination!=null&&!destination.equals("CU")){
                g.setStroke(new BasicStroke(2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,10f,new float[]{5f,5f},0));
                route(g,nodes.get("CU"),nodes.get(destination),CONTROL,controlColor,null,false,progress);
            }
        }
        g.setStroke(new BasicStroke(3.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        if(memory){
            route(g,nodes.get("MAR"),nodes.get("MEM"),ADDRESS,addressColor,
                    String.format("%02d",machine.register(LmcMachine.Register.MAR)),false,progress);
        }
        if(t.active().contains("ALU")){
            route(g,nodes.get("MDR"),nodes.get("ALU"),DATA,dataColor,
                    word(machine.register(LmcMachine.Register.MDR)),progress<.5,Math.min(1,progress*2));
            route(g,nodes.get("ALU"),nodes.get("ACC"),DATA,dataColor,
                    String.valueOf(machine.register(LmcMachine.Register.ACC)),progress>=.5,Math.max(0,progress*2-1));
        }else if(nodes.containsKey(t.from())&&nodes.containsKey(t.to())){
            route(g,nodes.get(t.from()),nodes.get(t.to()),addressTransfer?ADDRESS:DATA,
                    addressTransfer?addressColor:dataColor,transferValue(t),true,progress);
        }
        for(var entry:nodes.entrySet())drawNode(g,entry.getKey(),entry.getValue(),t);
        g.dispose();
    }
    private void drawNode(Graphics2D g,String id,Rectangle box,LmcMachine.Transfer transfer){
        boolean active=transfer.active().contains(id);
        g.setColor(active?Theme.selected():Theme.subtle());g.fillRoundRect(box.x,box.y,box.width,box.height,19,19);
        if(active){
            Color focus=Theme.dark?Theme.ACCENT:Theme.accentText();
            g.setColor(new Color(focus.getRed(),focus.getGreen(),focus.getBlue(),45));
            g.setStroke(new BasicStroke(5.5f));g.drawRoundRect(box.x,box.y,box.width,box.height,19,19);
            g.setColor(focus);g.setStroke(new BasicStroke(2.6f));
        }else{g.setColor(Theme.stroke());g.setStroke(new BasicStroke(1.2f));}
        g.drawRoundRect(box.x,box.y,box.width,box.height,19,19);
        g.setFont(new Font("Segoe UI",Font.BOLD,16));g.setColor(active?Theme.accentText():Theme.text());
        String heading=switch(id){case "MEM"->"Main memory";case "IN"->"Input";case "OUT"->"Output";default->id;};
        g.drawString(heading,box.x+11,box.y+22);
        g.setFont(new Font("Segoe UI",Font.PLAIN,11));g.setColor(Theme.muted());
        String description=switch(id){
            case "PC"->"Program counter";case "MAR"->"Memory address";case "MDR"->"Memory data";
            case "IR"->"Instruction register";case "ACC"->"Accumulator";case "IOR"->"I/O register";
            case "CU"->"Control unit";case "ALU"->"Arithmetic and logic";case "MEM"->"Selected mailbox";
            case "IN"->"Input basket";case "OUT"->"Output basket";default->"";
        };
        g.drawString(description,box.x+11,box.y+39);
        String value=switch(id){
            case "MEM"->{int address=machine.register(LmcMachine.Register.MAR);yield String.format("M[%02d] = %03d",address,machine.readMemory(address));}
            case "CU"->transfer.signal().isEmpty()?"Ready":transfer.signal();
            case "ALU"->transfer.signal().startsWith("ALU ")?transfer.signal().substring(4):"Ready";
            case "IN"->machine.inputs().isEmpty()?"Empty":String.valueOf(machine.inputs().getFirst());
            case "OUT"->machine.outputs().isEmpty()?"Empty":String.valueOf(machine.outputs().getLast());
            case "PC","MAR"->String.format("%02d",machine.register(LmcMachine.Register.valueOf(id)));
            case "MDR","IR"->word(machine.register(LmcMachine.Register.valueOf(id)));
            default->String.valueOf(machine.register(LmcMachine.Register.valueOf(id)));
        };
        g.setColor(Theme.text());int fontSize=value.length()>12?14:value.length()>8?17:23;
        g.setFont(new Font("Consolas",Font.BOLD,fontSize));g.drawString(value,box.x+11,box.y+65);
        if(active){g.setColor(Theme.accentText());g.fillOval(box.x+box.width-15,box.y+9,6,6);}
    }
    private static String word(int value){return String.format("%03d",value);}
    private String transferValue(LmcMachine.Transfer t){
        String target=t.to();
        return switch(target){
            case "MEM"->word(machine.readMemory(machine.register(LmcMachine.Register.MAR)));
            case "OUT"->machine.outputs().isEmpty()?"":String.valueOf(machine.outputs().getLast());
            case "CU"->word(machine.register(LmcMachine.Register.IR));
            case "PC","MAR"->String.format("%02d",machine.register(LmcMachine.Register.valueOf(target)));
            case "MDR","IR"->word(machine.register(LmcMachine.Register.valueOf(target)));
            case "ACC","IOR"->String.valueOf(machine.register(LmcMachine.Register.valueOf(target)));
            default->"";
        };
    }
    private void bus(Graphics2D g,int y,String label,Color color,boolean active){
        g.setColor(active?color:Theme.stroke());
        g.setStroke(new BasicStroke(active?2.6f:1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.drawLine(12,y,966,y);
        g.setColor(active?color:Theme.muted());g.setFont(new Font("Segoe UI",Font.BOLD,12));
        g.drawString(label,978,y+4);
    }
    private void route(Graphics2D g,Rectangle from,Rectangle to,int lane,Color color,String value,boolean animate,double progress){
        int x1=(int)from.getCenterX(),x2=(int)to.getCenterX();
        int y1=from.y<100?from.y+from.height:from.y,y2=to.y<100?to.y+to.height:to.y;
        if(from==to){
            // A register updating itself is highlighted in place, with a small loop.
            x1-=22;x2+=22;
        }
        int[] xs={x1,x1,x2,x2},ys={y1,lane,lane,y2};
        g.setColor(color);g.drawPolyline(xs,ys,4);
        int sign=y2<lane?-1:1;
        Path2D.Double arrow=new Path2D.Double();
        arrow.moveTo(x2,y2);arrow.lineTo(x2-5,y2-8*sign);arrow.lineTo(x2+5,y2-8*sign);arrow.closePath();
        g.fill(arrow);
        if(!animate)return;
        double[] lengths={Math.abs(y1-lane),Math.abs(x1-x2),Math.abs(y2-lane)};
        double distance=Math.min(0.95,progress)*(lengths[0]+lengths[1]+lengths[2]);
        for(int i=0;i<3;i++){
            if(distance<=lengths[i]||i==2){
                double fraction=lengths[i]==0?0:Math.min(1,distance/lengths[i]);
                int x=(int)(xs[i]+fraction*(xs[i+1]-xs[i])),y=(int)(ys[i]+fraction*(ys[i+1]-ys[i]));
                if(value==null||value.isEmpty()){g.setColor(color);g.fillOval(x-5,y-5,10,10);}
                else{
                    g.setFont(new Font("Consolas",Font.BOLD,12));int pillWidth=g.getFontMetrics().stringWidth(value)+16;
                    g.setColor(Theme.surface());g.fillRoundRect(x-pillWidth/2,y-9,pillWidth,18,10,10);
                    Stroke routeStroke=g.getStroke();
                    g.setColor(color);g.setStroke(new BasicStroke(1.5f));g.drawRoundRect(x-pillWidth/2,y-9,pillWidth,18,10,10);
                    g.setStroke(routeStroke);
                    g.drawString(value,x-g.getFontMetrics().stringWidth(value)/2,y+4);
                }
                break;
            }
            distance-=lengths[i];
        }
    }
}
