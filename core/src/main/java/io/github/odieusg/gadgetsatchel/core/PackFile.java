package io.github.odieusg.gadgetsatchel.core;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** The item resource pack built into the jar, with its SHA-1. */
public final class PackFile {
    public static final String RESOURCE = "/" + GadgetSatchel.MOD_ID + "-pack.zip";

    private static PackFile instance;

    private final byte[] bytes;
    private final String sha1;
    private final String fileName;

    private PackFile(byte[] bytes, String version) {
        this.bytes = bytes;
        this.sha1 = sha1(bytes);
        this.fileName = GadgetSatchel.MOD_ID + "-pack-" + version + ".zip";
    }

    /** Loads the pack from the jar once. Returns null if the jar has no pack. */
    public static synchronized PackFile get() {
        if (instance == null) {
            try (InputStream in = PackFile.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    return null;
                }
                instance = new PackFile(in.readAllBytes(), GadgetSatchel.MOD_VERSION);
            } catch (IOException exception) {
                return null;
            }
        }
        return instance;
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    byte[] rawBytes() {
        return bytes;
    }

    public String sha1() {
        return sha1;
    }

    public String fileName() {
        return fileName;
    }

    public static String sha1(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
