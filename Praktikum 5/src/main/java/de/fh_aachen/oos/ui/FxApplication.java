package de.fh_aachen.oos.ui;

import de.fh_aachen.oos.bank.PrivateBank;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Startklasse der GUI. Erzeugt die Bank und zeigt die Mainview an.
 * Start mit {@code gradlew run} oder {@code mvn javafx:run}.
 *
 * @author Chakour Bouraima
 */
public class FxApplication extends Application {

    /**
     * Wird von JavaFX beim Start aufgerufen.
     *
     * @param stage das Fenster der Applikation
     * @throws Exception wenn die Bank oder die FXML-Datei nicht geladen werden kann
     */
    @Override
    public void start(Stage stage) throws Exception {
        // Immer derselbe Ordner "konten", damit es nur eine Bank gibt
        PrivateBank bank = new PrivateBank("Sparkasse", 0.05, 0.1, "konten");

        stage.setTitle("Sparkasse");
        Controller.loadScene(stage, bank, "MainView.fxml");
        stage.show();
    }

    /**
     * Startet die JavaFX-Applikation.
     *
     * @param args Kommandozeilenargumente
     */
    public static void main(String[] args) {
        launch(args);
    }
}
