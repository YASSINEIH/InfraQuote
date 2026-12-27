package ma.ako.technologie.devis.dto;

public record DevisResponse(boolean success, String message, Long id, String quoteReference) {
    public static DevisResponse ok(Long id, String quoteReference, String message) {
        return new DevisResponse(true, message, id, quoteReference);
    }
}
