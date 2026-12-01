package com.dailycodebuffer.router.route;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs on this laptop BEFORE any cloud call, because Jev is a cloud API too.
 * It finds known patterns, not every possible secret. Jev's `sensitive` answer is the second layer:
 * it can still keep a missed secret away from Claude, but by then Jev has already seen it.
 */
@Component
public class SecretGuard {

    private static final Map<String, Pattern> PATTERNS = new LinkedHashMap<>();

    static {
        add("private key", "-----BEGIN [A-Z ]*PRIVATE KEY");
        add("API key", "(?:AKIA|ASIA)[A-Z0-9]{16}|[sr]k_(?:live|test)_\\w{8,}|sk-[\\w-]{16,}"
                + "|gh[pousr]_\\w{20,}|github_pat_\\w{20,}|xox[abprs]-[\\w-]{10,}|AIza[\\w-]{30,}");
        add("token", "eyJ[\\w-]{8,}\\.[\\w-]{8,}|(?i:bearer)\\s+[\\w.~+/-]{16,}");
        add("credentials in a URL", "://[^\\s/:@]+:[^\\s/@]+@");
        // keyword = value or keyword: value. Skips ${PLACEHOLDERS}, method calls and type names.
        add("password or secret", "(?i)(?:password|passwd|pwd|secret|token|api[_-]?key|access[_-]?key)\\w*[\"']?\\s*"
                + "(?:[=:]\\s*(?:[\"'](?!\\$\\{)[^\"'\\n]{4,}[\"']|(?!\\$\\{|<|[\"']|[a-z_.]+\\(|(?:string|null|true|false)\\b)\\S{6,})"
                + "|is\\s+[\"'][^\"'\\n]{4,}[\"'])");
        add("email address", "[\\w.%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");
        add("phone number", "\\+\\d[\\d ()-]{8,}\\d");
    }

    private static final Pattern CARD = Pattern.compile("(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)");

    private static void add(String kind, String regex) {
        PATTERNS.put(kind, Pattern.compile(regex));
    }

    /** The KIND of secret found, never the secret itself. */
    public Optional<String> find(String prompt) {
        if (prompt == null) return Optional.empty();
        for (var e : PATTERNS.entrySet()) {
            if (e.getValue().matcher(prompt).find()) return Optional.of(e.getKey());
        }
        Matcher m = CARD.matcher(prompt);
        while (m.find()) {
            if (luhn(m.group().replaceAll("\\D", ""))) return Optional.of("card number");
        }
        return Optional.empty();
    }

    private static boolean luhn(String d) {
        int sum = 0;
        for (int i = 0; i < d.length(); i++) {
            int n = d.charAt(d.length() - 1 - i) - '0';
            if (i % 2 == 1 && (n *= 2) > 9) n -= 9;
            sum += n;
        }
        return sum % 10 == 0;
    }
}
