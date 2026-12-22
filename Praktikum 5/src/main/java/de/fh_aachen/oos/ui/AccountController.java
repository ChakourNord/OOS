package de.fh_aachen.oos.ui;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import de.fh_aachen.oos.bank.IncomingTransfer;
import de.fh_aachen.oos.bank.OutgoingTransfer;
import de.fh_aachen.oos.bank.Payment;
import de.fh_aachen.oos.bank.Transaction;
import de.fh_aachen.oos.bank.exception.AccountDoesNotExistException;
import de.fh_aachen.oos.bank.exception.TransactionAlreadyExistException;
import de.fh_aachen.oos.bank.exception.TransactionAttributeException;
import de.fh_aachen.oos.bank.exception.TransactionDoesNotExistException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Controller der Accountview. Zeigt Name, Kontostand und alle Transaktionen
 * eines Accounts. Transaktionen können sortiert, gefiltert, gelöscht und neu
 * angelegt werden.
 *
 * @author Chakour Bouraima
 */
public class AccountController extends Controller {

    /** Zeigt den Namen des Accounts. */
    @FXML
    private Label accountLabel;
    /** Zeigt den Kontostand. */
    @FXML
    private Label balanceLabel;
    /** Liste der Transaktionen. */
    @FXML
    private ListView<Transaction> transactionList;

    /** Daten der ListView. */
    private final ObservableList<Transaction> transactions = FXCollections.observableArrayList();

    /** Der angezeigte Account. */
    private String account;
    /** Aktuelle Ansicht: "alle", "auf", "ab", "positiv" oder "negativ". */
    private String view = "alle";

    /** Die Daten kommen erst mit {@link #setAccount(String)}. */
    @Override
    protected void onShow() {
        transactionList.setItems(transactions);
    }

    /**
     * Wird von der Mainview aufgerufen und übergibt den gewählten Account.
     *
     * @param account der Account
     */
    public void setAccount(String account) {
        this.account = account;
        accountLabel.setText(account);
        refresh();
    }

    /** Lädt die Transaktionen passend zur Ansicht und berechnet den Kontostand neu. */
    private void refresh() {
        List<Transaction> list;
        switch (view) {
            case "auf" -> list = bank.getTransactionsSorted(account, true);
            case "ab" -> list = bank.getTransactionsSorted(account, false);
            case "positiv" -> list = bank.getTransactionsByType(account, true);
            case "negativ" -> list = bank.getTransactionsByType(account, false);
            default -> list = bank.getTransactions(account);
        }
        transactions.setAll(list);
        balanceLabel.setText("Kontostand: " + String.format("%.2f €", bank.getAccountBalance(account)));
    }

    // ---------- Buttons für Sortierung / Filter ----------

    /** Alle Transaktionen anzeigen. */
    @FXML
    private void onShowAll() {
        view = "alle";
        refresh();
    }

    /** Aufsteigend sortieren. */
    @FXML
    private void onSortAsc() {
        view = "auf";
        refresh();
    }

    /** Absteigend sortieren. */
    @FXML
    private void onSortDesc() {
        view = "ab";
        refresh();
    }

    /** Nur positive Beträge anzeigen. */
    @FXML
    private void onOnlyPositive() {
        view = "positiv";
        refresh();
    }

    /** Nur negative Beträge anzeigen. */
    @FXML
    private void onOnlyNegative() {
        view = "negativ";
        refresh();
    }

    // ---------- Weitere Events ----------

    /** Back-Button: zurück zur Mainview. */
    @FXML
    private void onBack() {
        switchScene("MainView.fxml");
    }

    /** Kontextmenü "Löschen": nach Bestätigung die Transaktion löschen. */
    @FXML
    private void onDeleteTransaction() {
        Transaction transaction = transactionList.getSelectionModel().getSelectedItem();
        if (transaction == null) {
            return;
        }
        if (!askYesNo("Transaktion wirklich löschen?\n" + transaction)) {
            return;
        }
        try {
            bank.removeTransaction(account, transaction);
        } catch (AccountDoesNotExistException | TransactionDoesNotExistException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("Die Änderung konnte nicht gespeichert werden.");
        }
        refresh();
    }

    /**
     * Button "Neue Transaktion": öffnet einen eigenen Dialog (ohne FXML), in dem
     * eine Payment oder ein Transfer angelegt wird.
     */
    @FXML
    private void onNewTransaction() {
        // ----- Dialog aufbauen -----
        ChoiceBox<String> typeBox = new ChoiceBox<>();
        typeBox.getItems().addAll("Payment", "Transfer");
        typeBox.setValue("Payment");
        TextField dateField = new TextField();
        dateField.setPromptText("TT.MM.JJJJ");
        TextField amountField = new TextField();
        TextField descriptionField = new TextField();
        TextField senderField = new TextField();
        senderField.setPromptText("nur bei Transfer");
        TextField recipientField = new TextField();
        recipientField.setPromptText("nur bei Transfer");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Art:"), typeBox);
        grid.addRow(1, new Label("Datum:"), dateField);
        grid.addRow(2, new Label("Betrag:"), amountField);
        grid.addRow(3, new Label("Beschreibung:"), descriptionField);
        grid.addRow(4, new Label("Sender:"), senderField);
        grid.addRow(5, new Label("Empfänger:"), recipientField);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Neue Transaktion");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return; // Abbrechen gedrückt
        }

        // ----- Eingaben prüfen -----
        String date = dateField.getText().trim();
        String description = descriptionField.getText().trim();
        String sender = senderField.getText().trim();
        String recipient = recipientField.getText().trim();
        boolean isPayment = typeBox.getValue().equals("Payment");

        if (date.isEmpty() || amountField.getText().isBlank() || description.isEmpty()
                || (!isPayment && (sender.isEmpty() || recipient.isEmpty()))) {
            showError("Bitte alle Felder ausfüllen. Die Eingabe wurde verworfen.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            showError("Der Betrag ist keine gültige Zahl.");
            return;
        }

        // ----- Transaktion erzeugen -----
        Transaction transaction;
        if (isPayment) {
            transaction = new Payment(date, amount, description);
        } else if (sender.equals(account)) {
            // Account ist Sender -> Geld geht raus
            transaction = new OutgoingTransfer(date, amount, description, sender, recipient);
        } else if (recipient.equals(account)) {
            // Account ist Empfänger -> Geld kommt rein
            transaction = new IncomingTransfer(date, amount, description, sender, recipient);
        } else {
            showError("Der Account \"" + account + "\" muss Sender oder Empfänger sein.");
            return;
        }

        // ----- In der Bank speichern -----
        try {
            bank.addTransaction(account, transaction);
        } catch (TransactionAlreadyExistException e) {
            showError("Diese Transaktion existiert bereits.");
        } catch (TransactionAttributeException e) {
            showError("Ungültige Transaktion (z. B. Transfer mit Betrag <= 0).");
        } catch (AccountDoesNotExistException e) {
            showError("Der Account existiert nicht.");
        } catch (IOException e) {
            showError("Die Transaktion konnte nicht gespeichert werden.");
        }
        refresh();
    }
}
