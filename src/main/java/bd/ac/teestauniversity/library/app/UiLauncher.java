package bd.ac.teestauniversity.library.app;

import bd.ac.teestauniversity.library.ui.LoginFrame;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

public class UiLauncher {
    public static void main(String[] args) {
        // initialize datasource so LoginFrame can use it
        DataSourceFactory.getDataSource();
        LoginFrame.showDefault();
    }
}
