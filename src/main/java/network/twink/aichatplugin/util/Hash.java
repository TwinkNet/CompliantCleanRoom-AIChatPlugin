package network.twink.aichatplugin.util;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class Hash {

    public static String hashMessage(String message) {
        String p = message.toLowerCase().replaceAll("\\W", "");
        return generateHash(p);
    }

    public static String generateHash(String str) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            ByteBuffer buf = ByteBuffer.allocate(str.length() * 4);
            for (char i : str.toCharArray()) {
                buf.putChar(i);
            }
            byte[] arr = buf.array();
            return toHex(md.digest(arr));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        BigInteger bi = new BigInteger(1, bytes);
        return String.format("%0" + (bytes.length << 1) + "X", bi);
    }
}
