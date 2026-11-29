package com.sunnyslopes.dungeonfinder.app;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads dungeonjni from java.library.path or extracted classpath resources. */
public final class NativeLoader {
    private static boolean loaded;

    private NativeLoader() {}

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        try {
            System.loadLibrary("dungeonjni");
            loaded = true;
            return;
        } catch (UnsatisfiedLinkError ignored) {
            // fall through
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        String folder;
        String libName;
        if (os.contains("win")) {
            folder = "native/windows/";
            libName = "dungeonjni.dll";
        } else if (os.contains("mac")) {
            folder = "native/macos/";
            libName = "dungeonjni.dylib";
        } else {
            folder = "native/linux/";
            libName = "dungeonjni.so";
        }
        String resource = "/" + folder + libName;
        try (InputStream in = NativeLoader.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new UnsatisfiedLinkError("Missing resource " + resource
                        + " and System.loadLibrary(dungeonjni) failed");
            }
            Path tmp = Files.createTempDirectory("dungeonjni");
            tmp.toFile().deleteOnExit();
            Path lib = tmp.resolve(libName);
            Files.copy(in, lib, StandardCopyOption.REPLACE_EXISTING);
            lib.toFile().deleteOnExit();
            System.load(lib.toAbsolutePath().toString());
            loaded = true;
        } catch (IOException e) {
            throw new UnsatisfiedLinkError("Failed to extract dungeonjni: " + e.getMessage());
        }
    }
}