import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.*;

/**
 * Decrypts HTC Sense "Messages" SMS backups -- the files named
 *   SD_YYYYMMDD_xxxxxx_0
 * that the built-in HTC Messages app writes to /sdcard/sms_backup/ when you use
 * its "Back up SMS" feature.
 *
 * Two on-disk variants are handled automatically:
 *
 *   1. "Old device" checkbox path  (the common "no password I set" case)
 *        - whole file is AES-192/ECB/PKCS5Padding ciphertext
 *        - key is derived from the FIXED password "htc20100416"
 *
 *   2. Password-protected path
 *        - file starts with the 15-byte ASCII header "HTCMSGBACKUP_V1",
 *          followed by a 16-byte IV, then AES-192/CBC/PKCS5Padding ciphertext
 *        - key is derived from the password YOU typed when creating the backup
 *
 * Key derivation (both variants): HTC's SHA1PRNG-based derivator, 24-byte AES-192
 * key from the UTF-8 password bytes (see Cf.java).
 *
 * Output is a pipe-delimited ("|") text table: the first line is the column
 * header; each following line is one SMS. See README.md for the columns and a
 * helper to turn it into CSV.
 *
 * Usage:
 *   java HtcSmsDecrypt <SD_ backup file> [output.txt] [password]
 *     output.txt  defaults to <input>.decrypted.txt
 *     password    defaults to "htc20100416" (the checkbox / "passwordless" path)
 */
public class HtcSmsDecrypt {
    static final String DEFAULT_PASSWORD = "htc20100416";
    static final byte[] HEADER = "HTCMSGBACKUP_V1".getBytes(StandardCharsets.US_ASCII);
    static final int KEY_BYTES = 24; // AES-192

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java HtcSmsDecrypt <SD_ backup file> [output.txt] [password]");
            System.err.println("  password defaults to \"" + DEFAULT_PASSWORD + "\"");
            System.exit(2);
        }
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args.length >= 2 ? args[1] : args[0] + ".decrypted.txt");
        String password = args.length >= 3 ? args[2] : DEFAULT_PASSWORD;

        byte[] data = Files.readAllBytes(in);
        byte[] key = Cf.a(password.getBytes(StandardCharsets.UTF_8), KEY_BYTES);

        boolean hasHeader = data.length >= HEADER.length
                && Arrays.equals(Arrays.copyOfRange(data, 0, HEADER.length), HEADER);

        byte[] plain;
        try {
            if (hasHeader) {
                byte[] iv = Arrays.copyOfRange(data, HEADER.length, HEADER.length + 16);
                byte[] ct = Arrays.copyOfRange(data, HEADER.length + 16, data.length);
                Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
                c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
                plain = c.doFinal(ct);
                System.out.println("format : HTCMSGBACKUP_V1 (AES-192/CBC, password-protected)");
            } else {
                Cipher c = Cipher.getInstance("AES/ECB/PKCS5Padding");
                c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"));
                plain = c.doFinal(data);
                System.out.println("format : no header (AES-192/ECB, 'old device' checkbox)");
            }
        } catch (BadPaddingException e) {
            System.err.println("Decryption failed: wrong password (padding check failed).");
            if (hasHeader) {
                System.err.println("This backup is password-protected. Pass the password you set as the 3rd argument:");
                System.err.println("  java HtcSmsDecrypt " + args[0] + " out.txt YOURPASSWORD");
            } else {
                System.err.println("This looks like the checkbox/'old device' variant but the fixed key did not work.");
                System.err.println("If you set a password, pass it as the 3rd argument.");
            }
            System.exit(1);
            return;
        }

        Files.write(out, plain);
        String text = new String(plain, StandardCharsets.UTF_8);
        String[] lines = text.split("\n", -1);
        int messages = 0;
        for (int i = 1; i < lines.length; i++) if (!lines[i].trim().isEmpty()) messages++;
        System.out.println("ok     : decrypted " + plain.length + " bytes");
        System.out.println("output : " + out.toAbsolutePath());
        System.out.println("messages: " + messages);
        if (lines.length > 0) System.out.println("columns: " + lines[0]);
        System.out.println();
        System.out.println("Next: turn it into a spreadsheet with");
        System.out.println("  python3 tools/parse_sms.py \"" + out + "\" messages.csv");
    }
}
