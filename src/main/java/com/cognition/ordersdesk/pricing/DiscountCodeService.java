package com.cognition.ordersdesk.pricing;

import com.cognition.ordersdesk.web.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class DiscountCodeService {

    /** Includes the non-breaking and other Unicode spaces that pasted text can carry. */
    private static final Pattern SURROUNDING_SPACE = Pattern.compile("^[\\s\\p{Z}]+|[\\s\\p{Z}]+$");

    private final DiscountCodeRepository codes;

    public DiscountCodeService(DiscountCodeRepository codes) {
        this.codes = codes;
    }

    /**
     * Finds the code a customer gave, ignoring letter case and surrounding spaces.
     * Empty when no code was given. Throws DISCOUNT_CODE_INVALID when the code does
     * not exist or is outside its valid dates, judged in UTC at the given moment.
     */
    public Optional<DiscountCode> resolve(String entered, Instant at) {
        if (entered == null) {
            return Optional.empty();
        }
        String normalised = SURROUNDING_SPACE.matcher(entered).replaceAll("").toUpperCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            return Optional.empty();
        }
        DiscountCode code = codes.findById(normalised)
                .orElseThrow(() -> invalid("Discount code " + normalised + " is not valid"));
        if (!code.isValidOn(LocalDate.ofInstant(at, ZoneOffset.UTC))) {
            throw invalid("Discount code " + normalised + " is not valid today");
        }
        return Optional.of(code);
    }

    private static ApiException invalid(String message) {
        return ApiException.unprocessable("DISCOUNT_CODE_INVALID", message);
    }
}
