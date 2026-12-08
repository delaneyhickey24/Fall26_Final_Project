package crossword.src.test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TrieTest {
    private Trie sample() {
        Trie t = new Trie();
        for (String w : List.of("CAT", "CAR", "CART", "DOG")) t.insert(w);
        return t;
    }

    @Test void containsAndPrefix() {
        Trie t = sample();
        assertTrue(t.contains("CAR"));
        assertFalse(t.contains("CA"));
        assertTrue(t.startsWith("CA"));
        assertFalse(t.startsWith("CB"));
    }

    @Test void wildcardMatchesSameLengthOnly() {
        Trie t = sample();
        assertEquals(List.of("CAR", "CAT"), t.matches("CA_"));
        assertEquals(List.of("CART"), t.matches("C_R_"));
        assertTrue(t.matches("___X").isEmpty());
    }

    @Test void rejectsUnsupportedCharacters() {
        assertThrows(IllegalArgumentException.class, () -> new Trie().insert("CAFÉ"));
        assertThrows(IllegalArgumentException.class, () -> new Trie().insert("A1"));
    }
}