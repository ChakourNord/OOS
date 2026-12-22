package src.main.java.de.fh_aachen.oos.bank;

import de.fh_aachen.oos.bank.*;

/**
 * Einstiegspunkt des Programms. Erzeugt eine {@link PrivateBank}, die ihre
 * Konten im Ordner {@code konten} speichert, und gibt alle Konten aus.
 * Die Tests stehen in {@code src/test/java}.
 *
 * @author Chakour Bouraima
 */
public class Main {

    /** Nur statische Methoden, deshalb soll kein Objekt erzeugt werden. */
    private Main() {
    }

    /**
     * Legt beim ersten Start zwei Konten mit Beispieltransaktionen an. Bei
     * jedem weiteren Start werden die gespeicherten Konten eingelesen.
     * Anschließend werden alle Konten mit Kontostand ausgegeben.
     *
     * @param args Kommandozeilenargumente (werden nicht verwendet)
     * @throws Exception wenn eine Bank-Methode fehlschlägt
     */
    public static void main(String[] args) throws Exception {
        var bank = new PrivateBank("Sparkasse", 0.05, 0.1, "konten");

        if (bank.getTransactions("Konto Adam").isEmpty()) {
            bank.createAccount("Konto Adam");
            bank.createAccount("Konto Eva");
            bank.addTransaction("Konto Adam", new Payment("01.11.2026", 1000.0, "Einzahlung"));
            bank.addTransaction("Konto Adam",
                    new OutgoingTransfer("02.11.2026", 100.0, "Miete", "Konto Adam", "Konto Eva"));
            bank.addTransaction("Konto Eva",
                    new IncomingTransfer("02.11.2026", 100.0, "Miete", "Konto Adam", "Konto Eva"));
        }

        for (String account : new String[] { "Konto Adam", "Konto Eva" }) {
            IO.println(account + ": Kontostand " + bank.getAccountBalance(account));
            for (Transaction transaction : bank.getTransactions(account)) {
                IO.println("  " + transaction);
            }
        }
    }
}
