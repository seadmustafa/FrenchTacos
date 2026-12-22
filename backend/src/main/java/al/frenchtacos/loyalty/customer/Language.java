package al.frenchtacos.loyalty.customer;

import java.util.Locale;

public enum Language {
    SQ, EN, IT, ES;

    public Locale locale() {
        return Locale.of(name().toLowerCase(Locale.ROOT));
    }
}
