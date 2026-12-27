package ma.ako.technologie.devis.mail;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

final class MailFormat {
    private MailFormat() {}

    static String number(BigDecimal v) {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.FRANCE);
        f.setMaximumFractionDigits(2);
        return f.format(v);
    }
}
