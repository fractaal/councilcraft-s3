package frametweaks;

import java.util.regex.Pattern;

public interface Shortcode {
    boolean frametweaks$requiresColons();

    // Prove that every alternative requires two literal colons. Anything more
    // expressive, including custom regular expressions, keeps the original matcher.
    Pattern NAMES = Pattern.compile(":[a-zA-Z0-9_-]+:(?:\\|:[a-zA-Z0-9_-]+:)*");

    static boolean requiresColons(Pattern pattern) {
        return pattern.flags() == (Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                && NAMES.matcher(pattern.pattern()).matches();
    }
}
