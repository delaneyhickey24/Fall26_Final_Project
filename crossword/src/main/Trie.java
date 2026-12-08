package crossword.src.main;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Prefix tree over A-Z with exact, prefix and wildcard ('_') lookup. */
public final class Trie {
    private static final class Node {
        final Node[] next = new Node[26];
        boolean end;
    }

    private final Node root = new Node();

    public void insert(String word) {
        Node n = root;
        for (char ch : validate(word).toCharArray()) {
            int i = ch - 'A';
            if (n.next[i] == null) n.next[i] = new Node();
            n = n.next[i];
        }
        n.end = true;
    }

    public boolean contains(String word) {
        Node n = find(word);
        return n != null && n.end;
    }

    public boolean startsWith(String prefix) { return find(prefix) != null; }

    /** All words with the same length as the pattern where '_' matches any letter. */
    public List<String> matches(String pattern) {
        List<String> out = new ArrayList<>();
        collect(root, pattern.toUpperCase(Locale.ROOT), 0, new StringBuilder(), out);
        return out;
    }

    private void collect(Node n, String pat, int i, StringBuilder sb, List<String> out) {
        if (i == pat.length()) {
            if (n.end) out.add(sb.toString());
            return;
        }
        char want = pat.charAt(i);
        for (int k = 0; k < 26; k++) {
            if (n.next[k] == null) continue;
            char ch = (char) ('A' + k);
            if (want == '_' || want == ch) {
                sb.append(ch);
                collect(n.next[k], pat, i + 1, sb, out);
                sb.deleteCharAt(sb.length() - 1);
            }
        }
    }

    private Node find(String s) {
        Node n = root;
        for (char ch : validate(s).toCharArray()) {
            n = n.next[ch - 'A'];
            if (n == null) return null;
        }
        return n;
    }

    private static String validate(String s) {
        String u = s == null ? "" : s.toUpperCase(Locale.ROOT);
        if (!u.matches("[A-Z]*")) throw new IllegalArgumentException("only letters A-Z allowed: " + s);
        return u;
    }
}
