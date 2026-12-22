package de.fh_aachen.oos.ui;

import java.io.IOException;
import java.util.Optional;

import de.fh_aachen.oos.bank.PrivateBank;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/**
 * Oberklasse aller Controller. Hier steht alles, was beide Controller
 * brauchen: Fenster, Bank, Scene-Wechsel, Fehlermeldung und Ja/Nein-Frage.
 *
 * @author Chakour Bouraima
 */
public abstract class Controller {

    /** Das Fenster, in dem die Scenes angezeigt werden. */
    protected Stage stage;
    /** Die Bank, mit der alle Controller arbeiten. */
    protected PrivateBank bank;

    /**
     * Lädt eine FXML-Datei und zeigt sie im Fenster an. Fenster und Bank
     * werden an den Controller der neuen Scene weitergegeben (Datenaustausch).
     *
     * @param stage das Fenster
     * @param bank  die Bank
     * @param fxml  Name der FXML-Datei
     * @return der Controller der neuen Scene
     * @throws IOException wenn die FXML-Datei nicht geladen werden kann
     */
    public static Controller loadScene(Stage stage, PrivateBank bank, String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(Controller.class.getResource(fxml));
        Parent root = loader.load();

        Controller controller = loader.getController();
        controller.stage = stage;
        controller.bank = bank;

        stage.setScene(new Scene(root, 800, 500));
        controller.onShow();
        return controller;
    }

    /**
     * Wird aufgerufen, sobald Fenster und Bank gesetzt sind.
     * Hier laden die Unterklassen ihre Daten.
     */
    protected abstract void onShow();

    /**
     * Wechselt im selben Fenster zu einer anderen Scene.
     *
     * @param fxml Name der FXML-Datei
     * @return der Controller der neuen Scene, oder {@code null} bei einem Fehler
     */
    protected Controller switchScene(String fxml) {
        try {
            return loadScene(stage, bank, fxml);
        } catch (IOException e) {
            showError("Ansicht konnte nicht geladen werden: " + e.getMessage());
            return null;
        }
    }

    /**
     * Zeigt eine Fehlermeldung als Alert an.
     *
     * @param message die Fehlermeldung
     */
    protected void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Fehler");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Fragt mit einem Dialog Ja oder Nein ab.
     *
     * @param question die Frage
     * @return {@code true}, wenn der Benutzer "Ja" gedrückt hat
     */
    protected boolean askYesNo(String question) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        alert.setTitle("Bestätigung");
        alert.setHeaderText(null);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.YES;
    }
}
