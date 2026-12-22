package de.fh_aachen.oos.bank;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests für {@link Payment}: Konstruktoren, Copy-Konstruktor, {@code calculate()}
 * (mit incomingInterest und outgoingInterest), {@code equals} und {@code toString}.
 *
 * @author Chakour Bouraima
 */
class PaymentTest {

    /** Einzahlung über 1000 mit 5 % Einzahlungs- und 10 % Auszahlungszins. */
    private Payment deposit;
    /** Auszahlung über -500 mit denselben Zinssätzen. */
    private Payment withdrawal;

    /** Legt vor jedem Test eine Ein- und eine Auszahlung neu an. */
    @BeforeEach
    void init() {
        deposit = new Payment("01.11.2026", 1000.0, "Einzahlung", 0.05, 0.1);
        withdrawal = new Payment("02.11.2026", -500.0, "Auszahlung", 0.05, 0.1);
    }

    // ---------- Konstruktoren ----------

    @Test
    @DisplayName("Konstruktor mit allen Attributen")
    void testConstructor() {
        assertEquals("01.11.2026", deposit.getDate());
        assertEquals(1000.0, deposit.getAmount());
        assertEquals("Einzahlung", deposit.getDescription());
        assertEquals(0.05, deposit.getIncomingInterest());
        assertEquals(0.1, deposit.getOutgoingInterest());
    }

    @Test
    @DisplayName("Konstruktor ohne Zinssätze: beide Zinssätze sind 0")
    void testConstructorWithoutInterest() {
        Payment payment = new Payment("03.11.2026", 200.0, "Gehalt");
        assertEquals("03.11.2026", payment.getDate());
        assertEquals(200.0, payment.getAmount());
        assertEquals("Gehalt", payment.getDescription());
        assertEquals(0.0, payment.getIncomingInterest());
        assertEquals(0.0, payment.getOutgoingInterest());
    }

    @Test
    @DisplayName("Copy-Konstruktor: gleiche Werte, aber neues Objekt")
    void testCopyConstructor() {
        Payment copy = new Payment(deposit);
        assertEquals(deposit, copy);
        assertNotSame(deposit, copy);
        assertEquals(deposit.getIncomingInterest(), copy.getIncomingInterest());
        assertEquals(deposit.getOutgoingInterest(), copy.getOutgoingInterest());
    }

    // ---------- Setter und Validierung ----------

    @ParameterizedTest
    @ValueSource(doubles = { -0.5, -0.01, 1.01, 2.0 })
    @DisplayName("Ungültige Zinssätze werden abgelehnt, der alte Wert bleibt")
    void testInvalidInterestIsRejected(double interest) {
        deposit.setIncomingInterest(interest);
        deposit.setOutgoingInterest(interest);
        assertEquals(0.05, deposit.getIncomingInterest());
        assertEquals(0.1, deposit.getOutgoingInterest());
        assertTrue(deposit.valid());
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, 0.25, 1.0 })
    @DisplayName("Gültige Zinssätze von 0 bis 1 werden übernommen")
    void testValidInterestIsAccepted(double interest) {
        deposit.setIncomingInterest(interest);
        deposit.setOutgoingInterest(interest);
        assertEquals(interest, deposit.getIncomingInterest());
        assertEquals(interest, deposit.getOutgoingInterest());
        assertTrue(deposit.valid());
    }

    // ---------- calculate ----------

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, 0.05, 0.5, 1.0 })
    @DisplayName("calculate() bei Einzahlung: amount * (1 - incomingInterest)")
    void testCalculateIncomingInterest(double incomingInterest) {
        deposit.setIncomingInterest(incomingInterest);
        assertEquals(1000.0 * (1 - incomingInterest), deposit.calculate(), 1e-9);
        assertEquals(1000.0, deposit.getAmount(), "amount darf sich nicht ändern");
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, 0.1, 0.5, 1.0 })
    @DisplayName("calculate() bei Auszahlung: amount * (1 + outgoingInterest)")
    void testCalculateOutgoingInterest(double outgoingInterest) {
        withdrawal.setOutgoingInterest(outgoingInterest);
        assertEquals(-500.0 * (1 + outgoingInterest), withdrawal.calculate(), 1e-9);
        assertEquals(-500.0, withdrawal.getAmount(), "amount darf sich nicht ändern");
    }

    @Test
    @DisplayName("calculate() mit den Werten aus init()")
    void testCalculate() {
        assertEquals(950.0, deposit.calculate(), 1e-9);
        assertEquals(-550.0, withdrawal.calculate(), 1e-9);
    }

    // ---------- equals ----------

    @Test
    @DisplayName("equals: gleiche Attribute sind gleich")
    void testEqualsTrue() {
        assertEquals(deposit, deposit);
        assertEquals(deposit, new Payment("01.11.2026", 1000.0, "Einzahlung", 0.05, 0.1));
    }

    @Test
    @DisplayName("equals: unterschiedliche Attribute, null und andere Klassen")
    void testEqualsFalse() {
        assertNotEquals(deposit, withdrawal);
        assertNotEquals(deposit, new Payment("01.11.2026", 1000.0, "Einzahlung", 0.06, 0.1));
        assertNotEquals(deposit, new Payment("01.11.2026", 1000.0, "Einzahlung", 0.05, 0.2));
        assertNotEquals(deposit, null);
        assertNotEquals(deposit, new Transfer("01.11.2026", 1000.0, "Einzahlung"));
        assertNotEquals(deposit, "Einzahlung");
    }

    // ---------- toString ----------

    @Test
    @DisplayName("toString enthält alle Attribute und den berechneten Betrag")
    void testToString() {
        assertEquals("Payment: Datum: 01.11.2026, Betrag: 950.0, Beschreibung: Einzahlung, "
                + "incomingInterest: 0.05, outgoingInterest: 0.1", deposit.toString());
    }
}
