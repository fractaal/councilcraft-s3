package frametweaks;

import java.util.regex.Pattern;

public class ShortcodeTest {
    public static void main(String[] args) {
        int flags = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        for (String source : new String[]{":smile:", ":test_1:|:test-2:"}) {
            if (!Shortcode.requiresColons(Pattern.compile(source, flags))) throw new AssertionError(source);
        }
        for (String source : new String[]{":smile:|smile", ":x:|z", "a|:emoji:", ":x:?", ":.*", "\\bsmile\\b", "foo", ""}) {
            if (Shortcode.requiresColons(Pattern.compile(source, flags))) throw new AssertionError(source);
        }
        System.out.println("Shortcode checks passed");
    }
}
