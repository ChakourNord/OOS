package de.fh_aachen.oos.bank;

import java.lang.reflect.Type;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

/**
 * Custom Serializer und Deserializer für {@link Transaction}s mit Gson.
 * Jede Transaktion wird als JSON-Objekt mit zwei Properties gespeichert:
 * <ul>
 *   <li>{@code CLASSNAME}: die konkrete Klasse ({@code Payment}, {@code Transfer},
 *       {@code IncomingTransfer} oder {@code OutgoingTransfer})</li>
 *   <li>{@code INSTANCE}: die Attribute der Transaktion</li>
 * </ul>
 * Beispiel:
 * <pre>{@code
 * {
 *   "CLASSNAME": "Payment",
 *   "INSTANCE": {
 *     "incomingInterest": 0.05,
 *     "outgoingInterest": 0.1,
 *     "date": "01.11.2026",
 *     "amount": 1000.0,
 *     "description": "Einzahlung"
 *   }
 * }
 * }</pre>
 * Über {@code CLASSNAME} weiß der Deserializer, welches Objekt er erzeugen muss.
 * Registriert wird die Klasse mit
 * {@code new GsonBuilder().registerTypeAdapter(Transaction.class, new TransactionSerializer())}.
 *
 * @author Chakour Bouraima
 * @see PrivateBank
 * @see Transaction
 */
public class TransactionSerializer implements JsonSerializer<Transaction>, JsonDeserializer<Transaction> {

    /** Name der Property mit der konkreten Klasse der Transaktion. */
    private static final String CLASSNAME = "CLASSNAME";
    /** Name der Property mit den Attributen der Transaktion. */
    private static final String INSTANCE = "INSTANCE";

    /** Erzeugt einen Serializer, der bei Gson registriert werden kann. */
    public TransactionSerializer() {
    }

    /**
     * Wandelt eine Transaktion in ein JSON-Objekt mit {@code CLASSNAME} und
     * {@code INSTANCE} um.
     *
     * @param src       die Transaktion, die serialisiert wird
     * @param typeOfSrc der Typ von {@code src} (wird nicht benötigt)
     * @param context   der Kontext von Gson (wird nicht benötigt)
     * @return das JSON-Objekt der Transaktion
     */
    @Override
    public JsonElement serialize(Transaction src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject instance = new JsonObject();
        // Zuerst die Attribute der Unterklasse, danach die aus Transaction
        if (src instanceof Payment payment) {
            instance.addProperty("incomingInterest", payment.getIncomingInterest());
            instance.addProperty("outgoingInterest", payment.getOutgoingInterest());
        } else if (src instanceof Transfer transfer) {
            instance.addProperty("sender", transfer.getSender());
            instance.addProperty("recipient", transfer.getRecipient());
        }
        instance.addProperty("date", src.getDate());
        instance.addProperty("amount", src.getAmount());
        instance.addProperty("description", src.getDescription());

        JsonObject result = new JsonObject();
        result.addProperty(CLASSNAME, src.getClass().getSimpleName());
        result.add(INSTANCE, instance);
        return result;
    }

    /**
     * Erzeugt aus einem JSON-Objekt mit {@code CLASSNAME} und {@code INSTANCE}
     * wieder die passende Transaktion.
     *
     * @param json    das JSON-Objekt einer Transaktion
     * @param typeOfT der gewünschte Typ (immer {@link Transaction})
     * @param context der Kontext von Gson (wird nicht benötigt)
     * @return die erzeugte Transaktion
     * @throws JsonParseException wenn das JSON-Objekt unvollständig ist oder
     *                            {@code CLASSNAME} unbekannt ist
     */
    @Override
    public Transaction deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
            throws JsonParseException {
        if (json == null || !json.isJsonObject()) {
            throw new JsonParseException("Transaktion muss ein JSON-Objekt sein: " + json);
        }
        JsonObject object = json.getAsJsonObject();
        String className = getString(object, CLASSNAME);
        JsonElement instanceElement = object.get(INSTANCE);
        if (className == null || instanceElement == null || !instanceElement.isJsonObject()) {
            throw new JsonParseException("CLASSNAME oder INSTANCE fehlt: " + json);
        }
        JsonObject instance = instanceElement.getAsJsonObject();

        String date = getString(instance, "date");
        double amount = getDouble(instance, "amount");
        String description = getString(instance, "description");

        return switch (className) {
            case "Payment" -> new Payment(date, amount, description,
                    getDouble(instance, "incomingInterest"), getDouble(instance, "outgoingInterest"));
            case "Transfer" -> new Transfer(date, amount, description,
                    getString(instance, "sender"), getString(instance, "recipient"));
            case "IncomingTransfer" -> new IncomingTransfer(date, amount, description,
                    getString(instance, "sender"), getString(instance, "recipient"));
            case "OutgoingTransfer" -> new OutgoingTransfer(date, amount, description,
                    getString(instance, "sender"), getString(instance, "recipient"));
            default -> throw new JsonParseException("Unbekannte Transaktionsklasse: " + className);
        };
    }

    /**
     * Liest eine String-Property. Fehlt sie oder ist sie {@code null}, wird
     * {@code null} zurückgegeben (z. B. ein Transfer ohne Sender).
     *
     * @param object das JSON-Objekt
     * @param name   der Name der Property
     * @return der Wert oder {@code null}
     */
    private static String getString(JsonObject object, String name) {
        JsonElement element = object.get(name);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }

    /**
     * Liest eine Zahl-Property.
     *
     * @param object das JSON-Objekt
     * @param name   der Name der Property
     * @return der Wert
     * @throws JsonParseException wenn die Property fehlt
     */
    private static double getDouble(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || element.isJsonNull()) {
            throw new JsonParseException("Property " + name + " fehlt: " + object);
        }
        return element.getAsDouble();
    }
}
