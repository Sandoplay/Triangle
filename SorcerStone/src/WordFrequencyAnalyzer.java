import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;

/**
 * Counts English words in an ASCII-compatible byte stream (Windows-1252, UTF-8, ...);
 * every byte that is not an ASCII letter, including all non-ASCII bytes, is a separator.
 */
public final class WordFrequencyAnalyzer {
    private static final int BUFFER_SIZE = 32 * 1024;

    private static final VarHandle EIGHT_BYTES =
            MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final long HIGH_BITS = 0x8080808080808080L;

    private WordFrequencyAnalyzer() {
    }

    public record WordFrequency(String word, int count) {
    }

    /** Reads in chunks without closing the caller-owned stream. */
    public static WordCounts countWords(InputStream input) throws IOException {
        WordCounts counts = new WordCounts();
        byte[] buffer = new byte[BUFFER_SIZE];
        int pending = 0;
        int read;
        while ((read = input.read(buffer, pending, buffer.length - pending)) != -1) {
            int end = pending + read;
            int start = 0;
            int i = pending;
            while (i < end) {
                if (i == start && end - i >= Long.BYTES) {
                    long lower = (long) EIGHT_BYTES.get(buffer, i) | 0x2020202020202020L;
                    int length = leadingLetters(lower);
                    if (length < Long.BYTES) {
                        if (length > 0) {
                            long key = lower & ((1L << (length * 8)) - 1);
                            counts.increment(key, buffer, start, length);
                        }
                        i += length + 1;
                        start = i;
                        continue;
                    }
                }
                // Long words and prefixes carried from a previous read.
                while (i < end) {
                    int lower = buffer[i] | 0x20;
                    if (lower < 'a' || lower > 'z') {
                        break;
                    }
                    buffer[i++] = (byte) lower;
                }
                if (i < end) {
                    if (i > start) {
                        counts.incrementSlice(buffer, start, i - start);
                    }
                    start = ++i;
                }
            }
            pending = end - start;
            if (pending == buffer.length) {
                buffer = Arrays.copyOf(buffer, buffer.length * 2);
            } else if (start > 0 && pending > 0) {
                System.arraycopy(buffer, start, buffer, 0, pending);
            }
        }
        if (pending > 0) {
            counts.incrementSlice(buffer, 0, pending);
        }
        return counts;
    }

    /** Counts initial ASCII letters in eight lowercase-folded bytes, least significant first. */
    private static int leadingLetters(long lower) {
        long ascii = lower & ~HIGH_BITS;
        // Each sum stays below 256 per byte, so carries never cross byte boundaries.
        // Bit 7 of x + 31 means x >= 97 ('a'); bit 7 of x + 5 means x >= 123 ('z' + 1).
        long separators = (~(ascii + 0x1f1f1f1f1f1f1f1fL) | (ascii + 0x0505050505050505L) | lower) & HIGH_BITS;
        return Long.numberOfTrailingZeros(separators) / Byte.SIZE;
    }

    /** Orders by descending frequency, then alphabetically for reproducible ties. */
    public static List<WordFrequency> topWords(WordCounts counts, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
        // Keeps only the best `limit` word indexes, sorted, instead of sorting every word.
        int[] top = new int[Math.min(limit, counts.size())];
        int filled = 0;
        for (int index = 0; index < counts.size(); index++) {
            if (filled == top.length && !counts.ranksBefore(index, top[filled - 1])) {
                continue;
            }
            int position = insertionPoint(counts, top, filled, index);
            int moved = (filled < top.length ? filled++ : filled - 1) - position;
            System.arraycopy(top, position, top, position + 1, moved);
            top[position] = index;
        }
        WordFrequency[] result = new WordFrequency[filled];
        for (int i = 0; i < filled; i++) {
            result[i] = new WordFrequency(counts.word(top[i]), counts.count(top[i]));
        }
        return List.of(result);
    }

    private static int insertionPoint(WordCounts counts, int[] top, int filled, int index) {
        int low = 0;
        int high = filled;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (counts.ranksBefore(index, top[middle])) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        return low;
    }
}
