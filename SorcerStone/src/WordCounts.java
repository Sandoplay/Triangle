import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Hash table from lowercase ASCII words to counts. Keys are stored back to back
 * in one byte array, so counting allocates nothing per word.
 */
public final class WordCounts {
    // Enough for one book (Harry Potter 1 has 5 764 distinct words) without growing.
    private static final int INITIAL_WORDS = 8192;

    private byte[] letters = new byte[INITIAL_WORDS * 8];
    // Word i occupies letters[offsets[i]] .. letters[offsets[i + 1] - 1].
    private int[] offsets = new int[INITIAL_WORDS + 1];
    private int[] counts = new int[INITIAL_WORDS];
    // Open addressing with linear probing: word index + 1, or 0 for a free slot.
    private int[] slots = new int[INITIAL_WORDS * 2];
    // Positive keys are exact packed words (up to seven bytes); negative keys hash longer words.
    private long[] keys = new long[INITIAL_WORDS];
    private int size;

    WordCounts() {
    }

    public int size() {
        return size;
    }

    public String word(int index) {
        checkIndex(index);
        return new String(letters, offsets[index], offsets[index + 1] - offsets[index],
                StandardCharsets.US_ASCII);
    }

    public int count(int index) {
        checkIndex(index);
        return counts[index];
    }

    /** Count a normalized slice from the scalar scanner. */
    void incrementSlice(byte[] word, int start, int length) {
        long key = 0;
        if (length < Long.BYTES) {
            for (int i = start + length - 1; i >= start; i--) {
                key = (key << 8) | word[i];
            }
        } else {
            for (int i = start; i < start + length; i++) {
                key = 31 * key + word[i];
            }
            key |= Long.MIN_VALUE;
        }
        increment(key, word, start, length);
    }

    void increment(long key, byte[] word, int start, int length) {
        int mask = slots.length - 1;
        for (int slot = hashSlot(key, mask); ; slot = (slot + 1) & mask) {
            int index = slots[slot] - 1;
            if (index < 0) {
                slots[slot] = add(key, word, start, length) + 1;
                if (size == counts.length) {
                    grow();
                }
                return;
            }
            if (keys[index] == key && (key >= 0 || Arrays.equals(letters, offsets[index],
                    offsets[index + 1], word, start, start + length))) {
                counts[index] = Math.incrementExact(counts[index]);
                return;
            }
        }
    }

    private static int hashSlot(long key, int mask) {
        return Long.hashCode(key * 0x9e3779b97f4a7c15L) & mask;
    }

    /** Report order: higher count first, then alphabetical. */
    boolean ranksBefore(int left, int right) {
        if (counts[left] != counts[right]) {
            return counts[left] > counts[right];
        }
        return Arrays.compare(letters, offsets[left], offsets[left + 1],
                letters, offsets[right], offsets[right + 1]) < 0;
    }

    private int add(long key, byte[] word, int from, int length) {
        int start = offsets[size];
        if (start + length > letters.length) {
            letters = Arrays.copyOf(letters, Math.max(letters.length * 2, start + length));
        }
        keys[size] = key;
        if (key >= 0) {
            for (int i = 0; i < length; i++) {
                letters[start + i] = (byte) key;
                key >>>= 8;
            }
        } else {
            System.arraycopy(word, from, letters, start, length);
        }
        offsets[size + 1] = start + length;
        counts[size] = 1;
        return size++;
    }

    private void grow() {
        counts = Arrays.copyOf(counts, counts.length * 2);
        offsets = Arrays.copyOf(offsets, counts.length + 1);
        keys = Arrays.copyOf(keys, counts.length);
        slots = new int[counts.length * 2];
        int mask = slots.length - 1;
        for (int index = 0; index < size; index++) {
            int slot = hashSlot(keys[index], mask);
            while (slots[slot] != 0) {
                slot = (slot + 1) & mask;
            }
            slots[slot] = index + 1;
        }
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(index);
        }
    }
}
