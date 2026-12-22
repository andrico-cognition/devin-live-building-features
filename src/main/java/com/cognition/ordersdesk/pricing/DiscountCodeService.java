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
        if (entered == null) {
            return Optional.empty();
        }
        String normalised = stripSpaces(entered).toUpperCase(Locale.ROOT);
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

    /** Also strips the non-breaking and other Unicode spaces that pasted text can carry. */
    private static String stripSpaces(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isSpace(text.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static ApiException invalid(String message) {
        return ApiException.unprocessable("DISCOUNT_CODE_INVALID", message);
    }
}
