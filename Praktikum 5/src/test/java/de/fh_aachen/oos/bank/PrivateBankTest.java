package de.fh_aachen.oos.bank;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.fh_aachen.oos.bank.exception.AccountAlreadyExistsException;
import de.fh_aachen.oos.bank.exception.AccountDoesNotExistException;
import de.fh_aachen.oos.bank.exception.TransactionAlreadyExistException;
import de.fh_aachen.oos.bank.exception.TransactionAttributeException;
import de.fh_aachen.oos.bank.exception.TransactionDoesNotExistException;

/**
 * Tests für {@link PrivateBank}: Konstruktoren, alle Methoden des Interfaces
 * {@link Bank}, {@code equals}, {@code toString} und die Persistierung der Konten.
 *
 * @author Chakour Bouraima
 */
class PrivateBankTest {

    /** Ordner, in dem die Testbank ihre Konten speichert. */
    private static final String DIRECTORY = Path.of("build", "test-konten").toString();

    /** Die Bank, die getestet wird. */
    private PrivateBank bank;
    /** Einzahlung von Adam über 1000 (berechnet 950). */
    private Payment deposit;
    /** Auszahlung von Adam über -500 (berechnet -550). */
    private Payment withdrawal;
    /** Sendung von Adam an Eva über 100 (berechnet -100). */
    private OutgoingTransfer outgoing;
    /** Empfang derselben Überweisung bei Eva (berechnet 100). */
    private IncomingTransfer incoming;

    /**
     * Legt vor jedem Test eine Bank mit den Konten Adam (Einzahlung, Auszahlung,
     * Sendung) und Eva (Empfang) an.
     *
     * @throws Exception wenn die Testdaten nicht angelegt werden können
     */
    @BeforeEach
    void init() throws Exception {
        bank = new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY);
        deposit = new Payment("01.11.2026", 1000.0, "Einzahlung");
        withdrawal = new Payment("02.11.2026", -500.0, "Auszahlung");
        outgoing = new OutgoingTransfer("03.11.2026", 100.0, "Miete", "Adam", "Eva");
        incoming = new IncomingTransfer("03.11.2026", 100.0, "Miete", "Adam", "Eva");

        bank.createAccount("Adam");
        bank.createAccount("Eva");
        bank.addTransaction("Adam", deposit);
        bank.addTransaction("Adam", withdrawal);
        bank.addTransaction("Adam", outgoing);
        bank.addTransaction("Eva", incoming);
    }

    /**
     * Löscht nach jedem Test den Ordner mit allen gespeicherten Konten, damit
     * der nächste Test ohne alte Dateien startet.
     *
     * @throws IOException wenn eine Datei nicht gelöscht werden kann
     */
    @AfterEach
    void cleanUp() throws IOException {
        Path directory = Path.of(DIRECTORY);
        if (Files.exists(directory)) {
            try (Stream<Path> paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    // ---------- Konstruktoren ----------

    @Test
    @DisplayName("Konstruktor setzt alle Attribute und legt den Ordner an")
    void testConstructor() {
        assertEquals("Sparkasse", bank.getName());
        assertEquals(0.05, bank.getIncomingInterest());
        assertEquals(0.1, bank.getOutcomingInterest());
        assertEquals(DIRECTORY, bank.getDirectoryName());
        assertTrue(Files.isDirectory(Path.of(DIRECTORY)));
    }

    @Test
    @DisplayName("Konstruktor liest gespeicherte Konten ein")
    void testConstructorReadsAccounts() throws IOException {
        PrivateBank loaded = new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY);
        assertEquals(bank, loaded);
        assertEquals(bank.getTransactions("Adam"), loaded.getTransactions("Adam"));
        assertEquals(bank.getTransactions("Eva"), loaded.getTransactions("Eva"));
        assertEquals(300.0, loaded.getAccountBalance("Adam"), 1e-9);
    }

    @Test
    @DisplayName("Konstruktor mit leerem Ordner: Bank ohne Konten")
    void testConstructorEmptyDirectory() throws IOException {
        Path emptyDirectory = Path.of(DIRECTORY, "leer");
        PrivateBank empty = new PrivateBank("Volksbank", 0.01, 0.02, emptyDirectory.toString());
        assertTrue(empty.getTransactions("Adam").isEmpty());
        assertTrue(Files.isDirectory(emptyDirectory));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "das ist kein JSON",
            "[42]",
            "[{\"CLASSNAME\": \"Payment\"}]",
            "[{\"INSTANCE\": {\"date\": \"01.11.2026\", \"amount\": 10.0, \"description\": \"x\"}}]",
            "[{\"CLASSNAME\": \"Gutschein\", \"INSTANCE\": {\"date\": \"01.11.2026\", \"amount\": 10.0}}]",
            "[{\"CLASSNAME\": \"Payment\", \"INSTANCE\": {\"date\": \"01.11.2026\", \"description\": \"x\"}}]"
    })
    @DisplayName("Konstruktor wirft IOException bei ungültiger JSON-Datei")
    void testConstructorInvalidJson(String content) throws IOException {
        Files.writeString(Path.of(DIRECTORY, "Kaputt.json"), content);
        assertThrows(IOException.class, () -> new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY));
    }

    @Test
    @DisplayName("Konto mit leerer Datei wird als leeres Konto eingelesen")
    void testConstructorEmptyFile() throws IOException {
        Files.writeString(Path.of(DIRECTORY, "Leer.json"), "");
        PrivateBank loaded = new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY);
        assertTrue(loaded.getTransactions("Leer").isEmpty());
        assertThrows(AccountAlreadyExistsException.class, () -> loaded.createAccount("Leer"));
    }

    @Test
    @DisplayName("Copy-Konstruktor übernimmt alle Attribute und Konten")
    void testCopyConstructor() throws IOException {
        PrivateBank copy = new PrivateBank(bank);
        assertEquals(bank, copy);
        assertNotSame(bank, copy);
        assertEquals(bank.getDirectoryName(), copy.getDirectoryName());
    }

    // ---------- createAccount ----------

    @ParameterizedTest
    @ValueSource(strings = { "Max", "Konto Lisa", "Bob123" })
    @DisplayName("createAccount legt ein leeres Konto an und speichert es")
    void testCreateAccount(String account) {
        assertDoesNotThrow(() -> bank.createAccount(account));
        assertTrue(bank.getTransactions(account).isEmpty());
        assertTrue(Files.exists(Path.of(DIRECTORY, account + ".json")));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Adam", "Eva" })
    @DisplayName("createAccount wirft AccountAlreadyExistsException bei vorhandenem Konto")
    void testCreateAccountAlreadyExists(String account) {
        assertThrows(AccountAlreadyExistsException.class, () -> bank.createAccount(account));
        assertThrows(AccountAlreadyExistsException.class, () -> bank.createAccount(account, List.of()));
    }

    @Test
    @DisplayName("createAccount mit Transaktionsliste")
    void testCreateAccountWithTransactions() throws IOException {
        List<Transaction> transactions = List.of(
                new Payment("04.11.2026", 200.0, "Gehalt", 0.05, 0.1),
                new Payment("05.11.2026", -50.0, "Einkauf", 0.05, 0.1),
                new Transfer("06.11.2026", 20.0, "Taschengeld"));
        assertDoesNotThrow(() -> bank.createAccount("Max", transactions));
        assertEquals(transactions, bank.getTransactions("Max"));
        assertEquals(155.0, bank.getAccountBalance("Max"), 1e-9);
        assertEquals(transactions, new PrivateBank(bank).getTransactions("Max"), "Konto wurde gespeichert");
    }

    @Test
    @DisplayName("createAccount mit Liste wirft TransactionAlreadyExistException bei Duplikaten")
    void testCreateAccountWithDuplicates() {
        List<Transaction> duplicates = List.of(new Payment(deposit), new Payment(deposit));
        assertThrows(TransactionAlreadyExistException.class, () -> bank.createAccount("Max", duplicates));
        assertTrue(bank.getTransactions("Max").isEmpty());
        assertFalse(Files.exists(Path.of(DIRECTORY, "Max.json")));
    }

    @Test
    @DisplayName("createAccount mit Liste wirft TransactionAttributeException bei ungültiger Transaktion")
    void testCreateAccountWithInvalidTransaction() {
        List<Transaction> invalid = List.of(new Transfer("04.11.2026", -30.0, "ungültig", "Adam", "Eva"));
        assertThrows(TransactionAttributeException.class, () -> bank.createAccount("Max", invalid));
        assertFalse(Files.exists(Path.of(DIRECTORY, "Max.json")));
    }

    // ---------- addTransaction ----------

    @Test
    @DisplayName("addTransaction fügt hinzu, übernimmt die Bank-Zinsen und speichert")
    void testAddTransaction() throws IOException {
        Payment payment = new Payment("06.11.2026", 300.0, "Bonus", 0.5, 0.5);
        assertDoesNotThrow(() -> bank.addTransaction("Eva", payment));
        assertTrue(bank.containsTransaction("Eva", payment));
        assertEquals(0.05, payment.getIncomingInterest());
        assertEquals(0.1, payment.getOutgoingInterest());
        assertTrue(new PrivateBank(bank).containsTransaction("Eva", payment), "Konto wurde gespeichert");
    }

    @Test
    @DisplayName("addTransaction wirft AccountDoesNotExistException bei unbekanntem Konto")
    void testAddTransactionAccountDoesNotExist() {
        assertThrows(AccountDoesNotExistException.class,
                () -> bank.addTransaction("Unbekannt", new Payment("06.11.2026", 1.0, "x")));
    }

    @Test
    @DisplayName("addTransaction wirft TransactionAlreadyExistException bei vorhandener Transaktion")
    void testAddTransactionAlreadyExists() {
        assertThrows(TransactionAlreadyExistException.class, () -> bank.addTransaction("Adam", deposit));
        assertThrows(TransactionAlreadyExistException.class,
                () -> bank.addTransaction("Adam", new Payment(deposit)));
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, -1.0, -250.0 })
    @DisplayName("addTransaction wirft TransactionAttributeException bei ungültiger Transaktion")
    void testAddTransactionInvalid(double amount) {
        Transfer invalid = new Transfer("06.11.2026", amount, "ungültig", "Adam", "Eva");
        assertThrows(TransactionAttributeException.class, () -> bank.addTransaction("Adam", invalid));
        assertFalse(bank.containsTransaction("Adam", invalid));
    }

    // ---------- removeTransaction ----------

    @Test
    @DisplayName("removeTransaction entfernt die Transaktion und speichert")
    void testRemoveTransaction() throws IOException {
        assertDoesNotThrow(() -> bank.removeTransaction("Adam", withdrawal));
        assertFalse(bank.containsTransaction("Adam", withdrawal));
        assertEquals(2, bank.getTransactions("Adam").size());
        assertFalse(new PrivateBank(bank).containsTransaction("Adam", withdrawal), "Konto wurde gespeichert");
    }

    @Test
    @DisplayName("removeTransaction wirft AccountDoesNotExistException bei unbekanntem Konto")
    void testRemoveTransactionAccountDoesNotExist() {
        assertThrows(AccountDoesNotExistException.class, () -> bank.removeTransaction("Unbekannt", deposit));
    }

    @Test
    @DisplayName("removeTransaction wirft TransactionDoesNotExistException bei unbekannter Transaktion")
    void testRemoveTransactionDoesNotExist() {
        assertThrows(TransactionDoesNotExistException.class, () -> bank.removeTransaction("Eva", deposit));
    }

    // ---------- containsTransaction ----------

    @Test
    @DisplayName("containsTransaction: vorhanden, nicht vorhanden, unbekanntes Konto")
    void testContainsTransaction() {
        assertTrue(bank.containsTransaction("Adam", deposit));
        assertTrue(bank.containsTransaction("Eva", incoming));
        assertFalse(bank.containsTransaction("Eva", deposit));
        assertFalse(bank.containsTransaction("Unbekannt", deposit));
    }

    // ---------- getAccountBalance ----------

    @Test
    @DisplayName("getAccountBalance: 950 - 550 - 100 = 300 bzw. 100 bei Eva")
    void testGetAccountBalance() {
        assertEquals(300.0, bank.getAccountBalance("Adam"), 1e-9);
        assertEquals(100.0, bank.getAccountBalance("Eva"), 1e-9);
        assertEquals(0.0, bank.getAccountBalance("Unbekannt"));
    }

    // ---------- getTransactions ----------

    @Test
    @DisplayName("getTransactions liefert eine Kopie aller Transaktionen")
    void testGetTransactions() {
        assertEquals(List.of(deposit, withdrawal, outgoing), bank.getTransactions("Adam"));
        assertEquals(List.of(incoming), bank.getTransactions("Eva"));
        assertTrue(bank.getTransactions("Unbekannt").isEmpty());

        bank.getTransactions("Adam").clear();
        assertEquals(3, bank.getTransactions("Adam").size(), "interne Liste darf sich nicht ändern");
    }

    // ---------- getTransactionsSorted ----------

    @Test
    @DisplayName("getTransactionsSorted aufsteigend nach berechnetem Betrag")
    void testGetTransactionsSortedAscending() {
        assertEquals(List.of(withdrawal, outgoing, deposit), bank.getTransactionsSorted("Adam", true));
    }

    @Test
    @DisplayName("getTransactionsSorted absteigend nach berechnetem Betrag")
    void testGetTransactionsSortedDescending() {
        assertEquals(List.of(deposit, outgoing, withdrawal), bank.getTransactionsSorted("Adam", false));
    }

    // ---------- getTransactionsByType ----------

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    @DisplayName("getTransactionsByType liefert nur positive bzw. negative Transaktionen")
    void testGetTransactionsByType(boolean positive) {
        List<Transaction> result = bank.getTransactionsByType("Adam", positive);
        List<Transaction> expected = positive ? List.of(deposit) : List.of(withdrawal, outgoing);
        assertEquals(expected, result);
        for (Transaction t : result) {
            assertEquals(positive, t.calculate() >= 0);
        }
    }

    // ---------- equals ----------

    @Test
    @DisplayName("equals: gleiche Attribute und Konten sind gleich")
    void testEqualsTrue() throws IOException {
        assertEquals(bank, bank);
        assertEquals(bank, new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY));
    }

    @Test
    @DisplayName("equals: unterschiedliche Attribute, Konten, null und andere Klassen")
    void testEqualsFalse() throws Exception {
        assertNotEquals(bank, new PrivateBank("Volksbank", 0.05, 0.1, DIRECTORY));
        assertNotEquals(bank, new PrivateBank("Sparkasse", 0.06, 0.1, DIRECTORY));
        assertNotEquals(bank, new PrivateBank("Sparkasse", 0.05, 0.2, DIRECTORY));
        assertNotEquals(bank, new PrivateBank("Sparkasse", 0.05, 0.1, Path.of(DIRECTORY, "anders").toString()));
        assertNotEquals(bank, null);
        assertNotEquals(bank, "Sparkasse");

        PrivateBank other = new PrivateBank(bank);
        other.createAccount("Max");
        assertNotEquals(bank, other);
    }

    // ---------- deleteAccount / getAllAccounts (P5) ----------

    @Test
    @DisplayName("getAllAccounts liefert alle Konten sortiert")
    void testGetAllAccounts() throws Exception {
        assertEquals(List.of("Adam", "Eva"), bank.getAllAccounts());
        bank.createAccount("Bert");
        assertEquals(List.of("Adam", "Bert", "Eva"), bank.getAllAccounts());
    }

    @Test
    @DisplayName("deleteAccount entfernt das Konto aus der Bank und vom Dateisystem")
    void testDeleteAccount() throws Exception {
        Path file = Path.of(DIRECTORY, "Adam.json");
        assertTrue(Files.exists(file));

        bank.deleteAccount("Adam");

        assertEquals(List.of("Eva"), bank.getAllAccounts());
        assertTrue(bank.getTransactions("Adam").isEmpty());
        assertFalse(Files.exists(file));
        assertEquals(List.of("Eva"), new PrivateBank("Sparkasse", 0.05, 0.1, DIRECTORY).getAllAccounts());
        // Gelöschtes Konto kann neu angelegt werden
        assertDoesNotThrow(() -> bank.createAccount("Adam"));
    }

    @Test
    @DisplayName("deleteAccount wirft AccountDoesNotExistException bei unbekanntem Konto")
    void testDeleteAccountDoesNotExist() {
        assertThrows(AccountDoesNotExistException.class, () -> bank.deleteAccount("Max"));
    }

    // ---------- toString ----------

    @Test
    @DisplayName("toString enthält alle Attribute und Konten")
    void testToString() {
        String text = bank.toString();
        assertTrue(text.startsWith("PrivateBank: name: Sparkasse, incomingInterest: 0.05, "
                + "outcomingInterest: 0.1, directoryName: " + DIRECTORY + ", accountsToTransaction: "));
        assertTrue(text.contains("Adam=" + List.of(deposit, withdrawal, outgoing)));
        assertTrue(text.contains("Eva=" + List.of(incoming)));
    }
}
