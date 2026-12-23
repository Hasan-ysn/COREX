package corex.ui.visual;

import corex.simulation.Cache;
import corex.ui.Theme;
import java.awt.*;
import javax.swing.*;

public final class CacheFlow extends JComponent {
    private Cache.Access access;
    private long start;
    private final Timer timer=new Timer(25,e->{repaint();if(System.nanoTime()-start>500_000_000L)((Timer)e.getSource()).stop();});
    public CacheFlow(){setPreferredSize(new Dimension(600,72));}
    public void showAccess(Cache.Access next){access=next;start=System.nanoTime();timer.restart();repaint();}
    public void reset(){timer.stop();access=null;repaint();}
    @Override protected void paintComponent(Graphics original){
        Graphics2D g=(Graphics2D)original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth(),h=getHeight(),bw=Math.min(170,w/4),y=10,cy=h/2;
        int[] x={14,(w-bw)/2,w-bw-14};
        Color active=access==null?Theme.stroke():access.hit()?Theme.ACCENT:Theme.BLUE;
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(Theme.stroke());g.drawLine(x[0]+bw,cy,x[2],cy);
        if(access!=null){g.setColor(active);g.drawLine(x[0]+bw,cy,x[1],cy);if(!access.hit()||access.write())g.drawLine(x[1]+bw,cy,x[2],cy);}
        String[] names={"CPU", "Cache","Main memory"};
        String[] detail={access==null?"Request":String.format("Address %d",access.address()),access==null?"Tag lookup":"Set "+access.set()+" · way "+access.way(),access==null?"Block transfer":"Block "+access.block()};
        for(int i=0;i<3;i++){
            g.setColor(Theme.surface());g.fillRoundRect(x[i],y,bw,h-20,12,12);
            g.setColor(i==1&&access!=null?active:Theme.stroke());g.drawRoundRect(x[i],y,bw,h-20,12,12);
            g.setFont(new Font("Segoe UI",Font.BOLD,13));g.setColor(Theme.text());g.drawString(names[i],x[i]+10,y+19);
            g.setFont(new Font("Segoe UI",Font.PLAIN,12));g.setColor(Theme.muted());g.drawString(detail[i],x[i]+10,y+36);
        }
        if(access!=null){
            double t=Math.min(1,(System.nanoTime()-start)/500_000_000.0);
            int from=access.hit()?x[1]:x[2],to=x[0]+bw;
            if(access.write()){from=x[0]+bw;to=access.hit()?x[1]:x[2];}
            g.setColor(active);g.fillOval((int)(from+(to-from)*t)-5,cy-5,10,10);
        }
        g.dispose();
    }
}
