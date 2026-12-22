package de.fh_aachen.oos.bank;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests für {@link Transfer}: Konstruktoren, Copy-Konstruktor, {@code calculate()},
 * {@code equals} und {@code toString}. Bei {@code calculate()} werden zusätzlich
 * {@link IncomingTransfer} und {@link OutgoingTransfer} getestet.
 *
 * @author Chakour Bouraima
 */
class TransferTest {

    /** Überweisung über 100 von Adam an Eva. */
    private Transfer transfer;
    /** Dieselbe Überweisung aus Sicht von Eva (Empfang). */
    private IncomingTransfer incoming;
    /** Dieselbe Überweisung aus Sicht von Adam (Sendung). */
    private OutgoingTransfer outgoing;

    /** Legt vor jedem Test die Überweisungen neu an. */
    @BeforeEach
    void init() {
        transfer = new Transfer("01.11.2026", 100.0, "Miete", "Adam", "Eva");
        incoming = new IncomingTransfer("01.11.2026", 100.0, "Miete", "Adam", "Eva");
        outgoing = new OutgoingTransfer("01.11.2026", 100.0, "Miete", "Adam", "Eva");
    }

    // ---------- Konstruktoren ----------

    @Test
    @DisplayName("Konstruktor mit allen Attributen")
    void testConstructor() {
        assertEquals("01.11.2026", transfer.getDate());
        assertEquals(100.0, transfer.getAmount());
        assertEquals("Miete", transfer.getDescription());
        assertEquals("Adam", transfer.getSender());
        assertEquals("Eva", transfer.getRecipient());
    }

    @Test
    @DisplayName("Konstruktor ohne Sender und Empfänger")
    void testConstructorWithoutSenderAndRecipient() {
        Transfer t = new Transfer("02.11.2026", 50.0, "Geschenk");
        assertEquals("02.11.2026", t.getDate());
        assertEquals(50.0, t.getAmount());
        assertEquals("Geschenk", t.getDescription());
        assertNull(t.getSender());
        assertNull(t.getRecipient());
    }

    @Test
    @DisplayName("Copy-Konstruktor: gleiche Werte, aber neues Objekt")
    void testCopyConstructor() {
        Transfer copy = new Transfer(transfer);
        assertEquals(transfer, copy);
        assertNotSame(transfer, copy);
        assertEquals(transfer.getSender(), copy.getSender());
        assertEquals(transfer.getRecipient(), copy.getRecipient());
    }

    // ---------- Setter und Validierung ----------

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, -0.01, -100.0 })
    @DisplayName("Betrag <= 0 wird abgelehnt, der alte Wert bleibt")
    void testInvalidAmountIsRejected(double amount) {
        transfer.setAmount(amount);
        assertEquals(100.0, transfer.getAmount());
        assertTrue(transfer.valid());
    }

    @ParameterizedTest
    @ValueSource(doubles = { -1.0, 0.0 })
    @DisplayName("Transfer mit Betrag <= 0 im Konstruktor ist ungültig")
    void testInvalidAmountInConstructor(double amount) {
        Transfer invalid = new Transfer("01.11.2026", amount, "ungültig", "Adam", "Eva");
        assertEquals(0.0, invalid.getAmount());
        assertFalse(invalid.valid());
    }

    // ---------- calculate ----------

    @ParameterizedTest
    @ValueSource(doubles = { 0.01, 1.0, 100.0, 12345.67 })
    @DisplayName("calculate(): Transfer und IncomingTransfer positiv, OutgoingTransfer negativ")
    void testCalculate(double amount) {
        transfer.setAmount(amount);
        incoming.setAmount(amount);
        outgoing.setAmount(amount);
        assertEquals(amount, transfer.calculate());
        assertEquals(amount, incoming.calculate());
        assertEquals(-amount, outgoing.calculate());
        assertEquals(amount, outgoing.getAmount(), "amount darf sich nicht ändern");
    }

    // ---------- equals ----------

    @Test
    @DisplayName("equals: gleiche Attribute sind gleich")
    void testEqualsTrue() {
        assertEquals(transfer, transfer);
        assertEquals(transfer, new Transfer("01.11.2026", 100.0, "Miete", "Adam", "Eva"));
    }

    @Test
    @DisplayName("equals: unterschiedliche Attribute, null und andere Klassen")
    void testEqualsFalse() {
        assertNotEquals(transfer, new Transfer("01.11.2026", 100.0, "Miete", "Eva", "Adam"));
        assertNotEquals(transfer, new Transfer("01.11.2026", 100.0, "Miete", "Adam", "Max"));
        assertNotEquals(transfer, new Transfer("01.11.2026", 200.0, "Miete", "Adam", "Eva"));
        assertNotEquals(transfer, null);
        assertNotEquals(transfer, new Payment("01.11.2026", 100.0, "Miete"));
        assertNotEquals(transfer, incoming, "Transfer und IncomingTransfer sind verschiedene Klassen");
    }

    // ---------- toString ----------

    @Test
    @DisplayName("toString enthält alle Attribute")
    void testToString() {
        assertEquals("Transfer: Datum: 01.11.2026, Betrag: 100.0, Beschreibung: Miete, "
                + "Sender: Adam, Empfänger: Eva", transfer.toString());
    }
}
