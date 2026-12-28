package org.gradle.wrapper;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Transparent Gradle 8.11.1 bootstrap launcher.
 * Ships instead of the upstream Gradle wrapper binary because the build sandbox
 * has no network access. Uses the official Gradle distribution URL from properties.
 * After first sync, run `./gradlew wrapper --gradle-version 8.11.1`
 * to replace this jar with Gradle's official implementation.
 */
public final class GradleWrapperMain {
    public static void main(String[] args) throws Exception {
        Path root = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        Path propsPath = root.resolve("gradle/wrapper/gradle-wrapper.properties");
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(propsPath)) { props.load(in); }
        String url = props.getProperty("distributionUrl");
        if (url == null || !url.startsWith("https://services.gradle.org/distributions/gradle-8.11.1-bin.zip"))
            throw new IllegalStateException("Unexpected distributionUrl: " + url);
        String home = System.getenv("GRADLE_USER_HOME");
        Path cache = Paths.get(home != null && !home.isEmpty() ? home : System.getProperty("user.home") + "/.gradle")
            .resolve("wrapper/dists/the-shinning-gradle-8.11.1");
        Path installed = cache.resolve("gradle-8.11.1");
        String bin = System.getProperty("os.name").toLowerCase().contains("win") ? "gradle.bat" : "gradle";
        Path executable = installed.resolve("bin/" + bin);
        if (!Files.isRegularFile(executable)) {
            Files.createDirectories(cache);
            Path zip = cache.resolve("gradle-8.11.1-bin.zip");
            System.out.println("Downloading official Gradle 8.11.1 distribution: " + url);
            URLConnection connection = new URL(url).openConnection();
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(60000);
            try (InputStream in = connection.getInputStream()) { Files.copy(in, zip, StandardCopyOption.REPLACE_EXISTING); }
            try (ZipInputStream input = new ZipInputStream(Files.newInputStream(zip))) {
                ZipEntry entry;
                while ((entry = input.getNextEntry()) != null) {
                    Path dest = cache.resolve(entry.getName()).normalize();
                    if (!dest.startsWith(cache)) throw new IOException("Invalid archive path");
                    if (entry.isDirectory()) Files.createDirectories(dest);
                    else { Files.createDirectories(dest.getParent()); Files.copy(input, dest, StandardCopyOption.REPLACE_EXISTING); }
                    input.closeEntry();
                }
            }
            Files.deleteIfExists(zip);
            executable.toFile().setExecutable(true);
        }
        if (!Files.isRegularFile(executable)) throw new IOException("Gradle bootstrap extraction failed");
        List<String> command = new ArrayList<>();
        if (bin.equals("gradle.bat")) { command.add("cmd"); command.add("/c"); }
        command.add(executable.toAbsolutePath().toString());
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command).directory(root.toFile()).inheritIO().start();
        System.exit(process.waitFor());
    }
}
