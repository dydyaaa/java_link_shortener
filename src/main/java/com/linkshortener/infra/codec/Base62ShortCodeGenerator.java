package com.linkshortener.infra.codec;

import com.linkshortener.core.service.ShortCodeGenerator;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

public final class Base62ShortCodeGenerator implements ShortCodeGenerator {

    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final BigInteger BASE = BigInteger.valueOf(ALPHABET.length());

    private final int codeLength;

    public Base62ShortCodeGenerator(int codeLength) {
        if (codeLength <= 0) {
            throw new IllegalArgumentException(
                    "Длина кода должна быть положительной: " + codeLength);
        }
        this.codeLength = codeLength;
    }

    @Override
    public String generate(UUID ownerId, String originalUrl, int attempt) {
        String input = ownerId + "|" + originalUrl + "|" + attempt;
        byte[] digest = sha256(input);
        return toBase62(digest, codeLength);
    }

    private static byte[] sha256(String input) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }

    private static String toBase62(byte[] digest, int length) {
        BigInteger number = new BigInteger(1, digest);
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            BigInteger[] divRem = number.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(divRem[1].intValue()));
            number = divRem[0];
        }
        return sb.toString();
    }
}
