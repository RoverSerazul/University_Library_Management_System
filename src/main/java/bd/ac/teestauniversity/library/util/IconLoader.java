package bd.ac.teestauniversity.library.util;

import javax.swing.*;
import java.net.URL;

public class IconLoader {

    public static ImageIcon load(String name) {
        // Path: /icons/<name>
        URL url = IconLoader.class.getResource("/icons/" + name);
        if (url == null) {
            System.err.println("Icon not found: " + name);
            return null;
        }
        return new ImageIcon(url);
    }

    public static ImageIcon loadScaled(String name, int size) {
        ImageIcon icon = load(name);
        if (icon == null) return null;
        return new ImageIcon(icon.getImage().getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH));
    }
}
