package corex.app;

import corex.persistence.Settings;
import corex.ui.MainFrame;
import corex.ui.Theme;
import javax.swing.SwingUtilities;

public final class CorexApp {
    private CorexApp(){}
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            boolean smoke=args.length>0&&args[0].equals("--smoke");
            try{
                Settings settings=smoke?new Settings():Settings.load();
                Theme.install(settings.dark);
                MainFrame frame=new MainFrame(settings);
                frame.setVisible(true);
                if(smoke){
                    var screenshots=java.nio.file.Path.of(args.length>1?args[1]:"target/gui-smoke");
                    frame.verifyPages(screenshots.resolve("dark"));
                    frame.verifyThemeSwitch(false);
                    frame.setSize(1100,740);frame.validate();
                    frame.verifyPages(screenshots.resolve("light"));
                    frame.verifyThemeSwitch(true);
                    frame.dispose();
                    System.out.println("COREX GUI pages initialized in both themes and live button contrast verified.");
                    System.exit(0);
                }
            }catch(Throwable e){e.printStackTrace();if(smoke)System.exit(1);else javax.swing.JOptionPane.showMessageDialog(null,e.toString(),"COREX startup",javax.swing.JOptionPane.ERROR_MESSAGE);}
        });
    }
}
