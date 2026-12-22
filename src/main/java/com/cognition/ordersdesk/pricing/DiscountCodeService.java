package com.cognition.ordersdesk.pricing;

import com.cognition.ordersdesk.web.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DiscountCodeService {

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
        if (entered == null || entered.isBlank()) {
            return Optional.empty();
        }
        String normalised = entered.trim().toUpperCase(Locale.ROOT);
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
