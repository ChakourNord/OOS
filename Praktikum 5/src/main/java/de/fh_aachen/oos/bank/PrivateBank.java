package de.fh_aachen.oos.bank;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import de.fh_aachen.oos.bank.exception.AccountAlreadyExistsException;
import de.fh_aachen.oos.bank.exception.AccountDoesNotExistException;
import de.fh_aachen.oos.bank.exception.TransactionAlreadyExistException;
import de.fh_aachen.oos.bank.exception.TransactionAttributeException;
import de.fh_aachen.oos.bank.exception.TransactionDoesNotExistException;

/**
 * Eine private Bank, die Konten mit ihren Transaktionen verwaltet.
 * Die Bank hat einen Namen und zwei Zinssätze, die bei {@link Payment}s
 * als Ein- und Auszahlungszins verwendet werden.
 * Der Kontostand wird in {@link #getAccountBalance(String)} über
 * {@link Transaction#calculate()} berechnet. {@link IncomingTransfer} und
 * {@link OutgoingTransfer} liefern dabei schon das richtige Vorzeichen.
 * <p>
 * Alle Konten werden im Ordner {@link #getDirectoryName() directoryName} als
 * JSON-Dateien persistiert, eine Datei pro Konto ({@code <Konto>.json}).
 * Beim Erzeugen der Bank werden vorhandene Konten eingelesen
 * ({@link #readAccounts()}), nach jeder Änderung eines Kontos wird die Datei
 * des Kontos neu geschrieben ({@link #writeAccount(String)}). Dadurch sind die
 * Konten im Objekt und im Dateisystem immer identisch.
 *
 * @author Chakour Bouraima
 * @see Bank
 * @see Transaction
 * @see PrivateBankAlt
 * @see TransactionSerializer
 */
public class PrivateBank implements Bank {

    /** Dateiendung der gespeicherten Konten. */
    private static final String FILE_EXTENSION = ".json";

    /** Gson mit dem Custom (De-)Serializer für Transaktionen, formatierte Ausgabe. */
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Transaction.class, new TransactionSerializer())
            .setPrettyPrinting()
            .create();

    /** Typ einer Liste von Transaktionen, damit Gson den Elementtyp kennt. */
    private static final Type TRANSACTION_LIST_TYPE = new TypeToken<List<Transaction>>() {
    }.getType();

    /** Name der Bank. */
    private String name;
    /** Zinssatz für Einzahlungen, 0 bis 1. */
    private double incomingInterest;
    /** Zinssatz für Auszahlungen, 0 bis 1. */
    private double outcomingInterest;
    /**
     * Ordner (relativer oder absoluter Pfad), in dem die Konten als JSON-Dateien
     * gespeichert werden.
     */
    private String directoryName;

    // Wird direkt bei der Definition erzeugt, nicht im Konstruktor
    /** Ordnet jedem Konto (Name) die Liste seiner Transaktionen zu. */
    private Map<String, List<Transaction>> accountsToTransaction = new HashMap<>();

    // ---------- Konstruktoren ----------
    /**
     * Erzeugt eine Bank und liest alle Konten ein, die schon im Ordner
     * {@code directoryName} gespeichert sind. Existiert der Ordner nicht, wird er
     * angelegt und die Bank startet ohne Konten.
     *
     * @param name              Name der Bank
     * @param incomingInterest  Zinssatz für Einzahlungen (0 bis 1)
     * @param outcomingInterest Zinssatz für Auszahlungen (0 bis 1)
     * @param directoryName     Ordner, in dem die Konten gespeichert werden
     *                          (relativer oder absoluter Pfad)
     * @throws IOException wenn der Ordner nicht angelegt oder eine Datei nicht
     *                     gelesen werden kann
     */
    public PrivateBank(String name, double incomingInterest, double outcomingInterest, String directoryName)
            throws IOException {
        setName(name);
        setIncomingInterest(incomingInterest);
        setOutcomingInterest(outcomingInterest);
        this.directoryName = directoryName;
        readAccounts();
    }

    // Gleicher Ordner -> die Konten werden aus dem Dateisystem eingelesen
    /**
     * Copy-Konstruktor. Kopiert Name, beide Zinssätze und den Ordner. Die Konten
     * werden aus dem Ordner eingelesen, sie stimmen also mit den Konten von
     * {@code other} überein.
     *
     * @param other die Bank, die kopiert wird
     * @throws IOException wenn die gespeicherten Konten nicht gelesen werden können
     */
    public PrivateBank(PrivateBank other) throws IOException {
        this(other.getName(), other.getIncomingInterest(), other.getOutcomingInterest(),
                other.getDirectoryName());
    }

    // ---------- Getter ----------
    /**
     * Liefert den Namen der Bank.
     *
     * @return der Name
     */
    public String getName() {
        return name;
    }

    /**
     * Liefert den Zinssatz für Einzahlungen.
     *
     * @return der Zinssatz für Einzahlungen
     */
    public double getIncomingInterest() {
        return incomingInterest;
    }

    /**
     * Liefert den Zinssatz für Auszahlungen.
     *
     * @return der Zinssatz für Auszahlungen
     */
    public double getOutcomingInterest() {
        return outcomingInterest;
    }

    /**
     * Liefert den Ordner, in dem die Konten gespeichert werden.
     *
     * @return der Ordner (relativer oder absoluter Pfad)
     */
    public String getDirectoryName() {
        return directoryName;
    }

    // ---------- Setter ----------
    /**
     * Setzt den Namen der Bank.
     *
     * @param name neuer Name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Setzt den Zinssatz für Einzahlungen.
     *
     * @param incomingInterest neuer Zinssatz (0 bis 1)
     */
    public void setIncomingInterest(double incomingInterest) {
        this.incomingInterest = incomingInterest;
    }

    /**
     * Setzt den Zinssatz für Auszahlungen.
     *
     * @param outcomingInterest neuer Zinssatz (0 bis 1)
     */
    public void setOutcomingInterest(double outcomingInterest) {
        this.outcomingInterest = outcomingInterest;
    }

    // ---------- Ausgabe ----------
    /**
     * Textdarstellung mit Name, Zinssätzen, Ordner und allen Konten.
     *
     * @return String mit allen Attributen
     */
    @Override
    public String toString() {
        return "PrivateBank: name: " + name
                + ", incomingInterest: " + incomingInterest
                + ", outcomingInterest: " + outcomingInterest
                + ", directoryName: " + directoryName
                + ", accountsToTransaction: " + accountsToTransaction;
    }

    // ---------- Vergleich ----------
    /**
     * Vergleicht alle Attribute, auch den Ordner und die Konten mit ihren
     * Transaktionen.
     *
     * @param obj das Objekt, mit dem verglichen wird
     * @return {@code true}, wenn alle Attribute gleich sind, sonst {@code false}
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        PrivateBank other = (PrivateBank) obj;
        return Objects.equals(name, other.name)
                && Double.compare(incomingInterest, other.incomingInterest) == 0
                && Double.compare(outcomingInterest, other.outcomingInterest) == 0
                && Objects.equals(directoryName, other.directoryName)
                && Objects.equals(accountsToTransaction, other.accountsToTransaction);
    }

    // ---------- Methoden aus dem Interface Bank ----------
    /**
     * {@inheritDoc}
     * Das neue, leere Konto wird sofort gespeichert.
     *
     * @throws AccountAlreadyExistsException wenn das Konto schon existiert
     * @throws IOException                   wenn das Konto nicht gespeichert werden kann
     */
    @Override
    public void createAccount(String account) throws AccountAlreadyExistsException, IOException {
        if (accountsToTransaction.containsKey(account)) {
            throw new AccountAlreadyExistsException("Account " + account + " Existiert bereits");
        }
        accountsToTransaction.put(account, new ArrayList<>());
        writeAccount(account);
    }

    /**
     * {@inheritDoc}
     * Geprüft wird in dieser Reihenfolge: Konto vorhanden, keine Duplikate in der
     * Liste, alle Transaktionen gültig. Erst danach wird das Konto angelegt, damit
     * bei einem Fehler kein halb befülltes Konto zurückbleibt. Gespeichert wird
     * eine Kopie der übergebenen Liste, anschließend wird das Konto gespeichert.
     *
     * @throws AccountAlreadyExistsException    wenn das Konto schon existiert
     * @throws TransactionAlreadyExistException wenn die Liste Duplikate enthält
     * @throws TransactionAttributeException    wenn eine Transaktion ungültig ist
     * @throws IOException                      wenn das Konto nicht gespeichert werden kann
     * @see Transaction#valid()
     */
    @Override
    public void createAccount(String account, List<Transaction> transactions)
            throws AccountAlreadyExistsException, TransactionAlreadyExistException, TransactionAttributeException,
            IOException {
        if (accountsToTransaction.containsKey(account)) {
            throw new AccountAlreadyExistsException("Account " + account + " Existiert bereits");
        }
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.subList(0, i).contains(transactions.get(i))) {
                throw new TransactionAlreadyExistException("in deiner befinden sich doplikate");
            }
        }
        for (Transaction t : transactions) {
            if (!t.valid()) {
                throw new TransactionAttributeException(t.toString() + "ist nicht gültig");
            }

        }
        accountsToTransaction.put(account, new ArrayList<>(transactions));
        writeAccount(account);
    }

    /**
     * {@inheritDoc}
     * Bei einer {@link Payment} werden vor den Prüfungen die Zinssätze der Bank
     * übernommen, die Zinssätze der übergebenen Payment werden also überschrieben.
     * Nach dem Hinzufügen wird das Konto gespeichert.
     *
     * @throws TransactionAlreadyExistException wenn die Transaktion schon existiert
     * @throws AccountDoesNotExistException     wenn das Konto nicht existiert
     * @throws TransactionAttributeException    wenn die Transaktion ungültig ist
     * @throws IOException                      wenn das Konto nicht gespeichert werden kann
     * @see Transaction#valid()
     */
    @Override
    public void addTransaction(String account, Transaction transaction)
            throws TransactionAlreadyExistException, AccountDoesNotExistException, TransactionAttributeException,
            IOException {
        List<Transaction> translist = accountsToTransaction.get(account);
        if (!accountsToTransaction.containsKey(account)) {
            throw new AccountDoesNotExistException("Account " + account + " Existiert nicht");
        }

        // Bei Payments gelten die Zinssätze der Bank
        if (transaction instanceof Payment payment) {
            payment.setIncomingInterest(incomingInterest);
            payment.setOutgoingInterest(outcomingInterest);
        }

        if (translist.contains(transaction)) {
            throw new TransactionAlreadyExistException("transaction ist bereits vorhanden");
        }

        if (!transaction.valid()) {
            throw new TransactionAttributeException(transaction.toString() + " ist nicht gültig");
        }

        accountsToTransaction.get(account).add(transaction);
        writeAccount(account);
    }

    /**
     * {@inheritDoc}
     * Nach dem Entfernen wird das Konto gespeichert.
     *
     * @throws AccountDoesNotExistException     wenn das Konto nicht existiert
     * @throws TransactionDoesNotExistException wenn die Transaktion nicht im Konto
     *                                          ist
     * @throws IOException                      wenn das Konto nicht gespeichert werden kann
     */
    @Override
    public void removeTransaction(String account, Transaction transaction)
            throws AccountDoesNotExistException, TransactionDoesNotExistException, IOException {
        List<Transaction> translist = accountsToTransaction.get(account);
        if (!accountsToTransaction.containsKey(account)) {
            throw new AccountDoesNotExistException("Account " + account + " Existiert nicht");
        }
        if (!translist.contains(transaction)) {
            throw new TransactionDoesNotExistException("transaction existiert nicht");
        }

        accountsToTransaction.get(account).remove(transaction);
        writeAccount(account);
    }

    /**
     * {@inheritDoc}
     * Bei einem unbekannten Konto ist das Ergebnis {@code false}.
     */
    @Override
    public boolean containsTransaction(String account, Transaction transaction) {
        return getTransactions(account).contains(transaction);
    }

    // Variante 1: Incoming-/OutgoingTransfer liefern über calculate() schon das
    // richtige Vorzeichen, deshalb reicht hier eine einfache Summe
    /**
     * {@inheritDoc}
     * Summiert die berechneten Beträge aller Transaktionen des Kontos. Das
     * Vorzeichen von Überweisungen kommt aus {@link IncomingTransfer} (Empfang,
     * positiv) und {@link OutgoingTransfer} (Sendung, negativ), es ist keine
     * Unterscheidung mit {@code instanceof} nötig.
     *
     * @see Transaction#calculate()
     */
    @Override
    public double getAccountBalance(String account) {
        double balance = 0;
        for (Transaction t : getTransactions(account)) {
            balance += t.calculate();
        }
        return balance;
    }

    /**
     * {@inheritDoc}
     * Es wird eine Kopie der Liste zurückgegeben, damit die interne Liste von
     * außen nicht verändert werden kann. Bei einem unbekannten Konto ist die
     * Liste leer.
     */
    @Override
    public List<Transaction> getTransactions(String account) {
        List<Transaction> translist = accountsToTransaction.get(account);
        if (translist == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(translist);
    }

    /**
     * {@inheritDoc}
     * Sortiert wird nach dem berechneten Betrag ({@link Transaction#calculate()}),
     * die interne Liste bleibt unverändert.
     */
    @Override
    public List<Transaction> getTransactionsSorted(String account, boolean asc) {
        List<Transaction> sorted = getTransactions(account);
        Comparator<Transaction> byAmount = Comparator.comparingDouble(Transaction::calculate);
        sorted.sort(asc ? byAmount : byAmount.reversed());
        return sorted;
    }

    /**
     * {@inheritDoc}
     * Maßgeblich ist das Vorzeichen des berechneten Betrags
     * ({@link Transaction#calculate()}). Ein Betrag von 0 zählt als positiv.
     */
    @Override
    public List<Transaction> getTransactionsByType(String account, boolean positive) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : getTransactions(account)) {
            if (positive == (t.calculate() >= 0)) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * {@inheritDoc}
     * Das Konto wird aus der Bank entfernt und die Datei {@code <Konto>.json}
     * im Ordner {@link #getDirectoryName() directoryName} gelöscht.
     *
     * @throws AccountDoesNotExistException wenn das Konto nicht existiert
     * @throws IOException                  wenn die Datei nicht gelöscht werden
     *                                      kann
     */
    @Override
    public void deleteAccount(String account) throws AccountDoesNotExistException, IOException {
        if (!accountsToTransaction.containsKey(account)) {
            throw new AccountDoesNotExistException("Account " + account + " Existiert nicht");
        }
        Files.deleteIfExists(Path.of(directoryName).resolve(account + FILE_EXTENSION));
        accountsToTransaction.remove(account);
    }

    /**
     * {@inheritDoc}
     * Die Namen werden alphabetisch sortiert als neue Liste zurückgegeben.
     */
    @Override
    public List<String> getAllAccounts() {
        List<String> accounts = new ArrayList<>(accountsToTransaction.keySet());
        Collections.sort(accounts);
        return accounts;
    }

    // ---------- Persistierung ----------
    /**
     * Liest alle Konten aus dem Ordner {@link #getDirectoryName() directoryName}
     * und legt sie in {@code accountsToTransaction} ab. Jede Datei
     * {@code <Konto>.json} enthält die Transaktionen eines Kontos, der Dateiname
     * ohne Endung ist der Name des Kontos. Existiert der Ordner noch nicht, wird
     * er angelegt.
     *
     * @throws IOException wenn der Ordner nicht angelegt, eine Datei nicht gelesen
     *                     oder ihr Inhalt nicht deserialisiert werden kann
     * @see TransactionSerializer
     */
    private void readAccounts() throws IOException {
        Path directory = Path.of(directoryName);
        Files.createDirectories(directory);
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*" + FILE_EXTENSION)) {
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                String account = fileName.substring(0, fileName.length() - FILE_EXTENSION.length());
                List<Transaction> transactions;
                try {
                    transactions = GSON.fromJson(Files.readString(file), TRANSACTION_LIST_TYPE);
                } catch (JsonParseException e) {
                    throw new IOException("Datei " + file + " enthält kein gültiges Konto", e);
                }
                accountsToTransaction.put(account,
                        transactions == null ? new ArrayList<>() : new ArrayList<>(transactions));
            }
        }
    }

    /**
     * Speichert das angegebene Konto als {@code <Konto>.json} im Ordner
     * {@link #getDirectoryName() directoryName}. Die Transaktionen werden mit
     * dem {@link TransactionSerializer} serialisiert, eine vorhandene Datei wird
     * überschrieben.
     *
     * @param account das Konto, das gespeichert wird
     * @throws IOException wenn die Datei nicht geschrieben werden kann
     * @see TransactionSerializer
     */
    private void writeAccount(String account) throws IOException {
        Path directory = Path.of(directoryName);
        Files.createDirectories(directory);
        String json = GSON.toJson(accountsToTransaction.get(account), TRANSACTION_LIST_TYPE);
        Files.writeString(directory.resolve(account + FILE_EXTENSION), json);
    }
}
