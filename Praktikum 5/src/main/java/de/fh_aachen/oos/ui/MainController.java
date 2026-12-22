package de.fh_aachen.oos.ui;

import java.io.IOException;
import java.util.Optional;

import de.fh_aachen.oos.bank.exception.AccountAlreadyExistsException;
import de.fh_aachen.oos.bank.exception.AccountDoesNotExistException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;

/**
 * Controller der Mainview. Zeigt alle Accounts in einer ListView.
 * Kontextmenü: Auswählen und Löschen. Button: neuen Account anlegen.
 *
 * @author Chakour Bouraima
 */
public class MainController extends Controller {

    /** Liste aller Accounts (aus der FXML-Datei). */
    @FXML
    private ListView<String> accountList;

    /** Daten der ListView. Änderungen hier erscheinen direkt in der ListView. */
    private final ObservableList<String> accounts = FXCollections.observableArrayList();

    /** Lädt alle Accounts aus der Bank in die Liste. */
    @Override
    protected void onShow() {
        accounts.setAll(bank.getAllAccounts());
        accountList.setItems(accounts);
    }

    /** Kontextmenü "Auswählen": wechselt zur Accountview. */
    @FXML
    private void onSelect() {
        String account = accountList.getSelectionModel().getSelectedItem();
        if (account == null) {
            return;
        }
        // Den gewählten Account an die neue Scene übergeben
        AccountController controller = (AccountController) switchScene("AccountView.fxml");
        if (controller != null) {
            controller.setAccount(account);
        }
    }

    /** Kontextmenü "Löschen": nach Bestätigung aus Bank und Liste löschen. */
    @FXML
    private void onDelete() {
        String account = accountList.getSelectionModel().getSelectedItem();
        if (account == null) {
            return;
        }
        if (!askYesNo("Account \"" + account + "\" wirklich löschen?")) {
            return;
        }
        try {
            bank.deleteAccount(account);
            accounts.remove(account);
        } catch (AccountDoesNotExistException e) {
            showError("Der Account existiert nicht.");
        } catch (IOException e) {
            showError("Die Datei konnte nicht gelöscht werden.");
        }
    }

    /** Button "Neuer Account": Namen abfragen und Account anlegen. */
    @FXML
    private void onNewAccount() {
        // TextInputDialog ist automatisch modal
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Neuer Account");
        dialog.setHeaderText(null);
        dialog.setContentText("Name des Accounts:");

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return; // Abbrechen gedrückt
        }
        String name = result.get().trim();
        if (name.isEmpty()) {
            showError("Der Name darf nicht leer sein.");
            return;
        }
        try {
            bank.createAccount(name);
            accounts.add(name);
        } catch (AccountAlreadyExistsException e) {
            showError("Der Account \"" + name + "\" existiert bereits.");
        } catch (IOException e) {
            showError("Der Account konnte nicht gespeichert werden.");
        }
    }
}
