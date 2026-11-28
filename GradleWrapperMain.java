/*
 * Apache License 2.0
 * NOVA project bootstrap shim. It implements the GradleWrapperMain entry point
 * needed by the included launcher scripts and downloads the pinned Gradle ZIP.
 * The GitHub Actions workflow regenerates the canonical Gradle wrapper before CI build.
 */
package org.gradle.wrapper;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class GradleWrapperMain {
    private GradleWrapperMain() { }

    public static void main(String[] args) {
        try {
            Path projectDir = Paths.get(System.getProperty(
                    "org.gradle.wrapper.projectdir", System.getProperty("user.dir")))
                    .toAbsolutePath().normalize();
            Path propertiesFile = projectDir.resolve("gradle/wrapper/gradle-wrapper.properties");
            if (!Files.isRegularFile(propertiesFile)) {
                throw new IllegalStateException("Missing " + propertiesFile);
            }

            Properties properties = new Properties();
            try (InputStream input = new FileInputStream(propertiesFile.toFile())) {
                properties.load(input);
            }

            String distributionUrl = required(properties, "distributionUrl");
            String fileName = distributionUrl.substring(distributionUrl.lastIndexOf('/') + 1);
            if (!fileName.endsWith(".zip")) {
                throw new IllegalStateException("distributionUrl must point to a ZIP distribution.");
            }
            String distributionName = fileName.replaceFirst("-(bin|all)\\.zip$", "");
            if (distributionName.equals(fileName)) distributionName = fileName.substring(0, fileName.length() - 4);

            String gradleUserHome = System.getenv("GRADLE_USER_HOME");
            Path userHome = gradleUserHome == null || gradleUserHome.trim().isEmpty()
                    ? Paths.get(System.getProperty("user.home"), ".gradle")
                    : Paths.get(gradleUserHome);
            Path distributionPath = userHome.resolve(properties.getProperty("distributionPath", "wrapper/dists"));
            String cacheKey = sha256(distributionUrl.getBytes("UTF-8")).substring(0, 16);
            Path cacheDir = distributionPath.resolve(distributionName).resolve(cacheKey);
            Path zipFile = cacheDir.resolve(fileName);
            Path unpackedDistribution = cacheDir.resolve(distributionName);
            boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
            Path gradleExecutable = unpackedDistribution.resolve(windows ? "bin/gradle.bat" : "bin/gradle");

            if (!Files.isRegularFile(gradleExecutable)) {
                Files.createDirectories(cacheDir);
                if (!Files.isRegularFile(zipFile)) download(distributionUrl, zipFile, properties);
                verifyChecksum(zipFile, properties.getProperty("distributionSha256Sum", "").trim());
                unzip(zipFile, cacheDir);
                if (!Files.isRegularFile(gradleExecutable)) {
                    throw new IllegalStateException("Gradle executable was not found after extracting " + fileName);
                }
                if (!windows) gradleExecutable.toFile().setExecutable(true, false);
            }

            List<String> command = new ArrayList<String>();
            if (windows) {
                command.add("cmd.exe");
                command.add("/c");
            }
            command.add(gradleExecutable.toAbsolutePath().toString());
            for (String arg : args) command.add(arg);

            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(projectDir.toFile());
            builder.inheritIO();
            Map<String, String> environment = builder.environment();
            environment.putIfAbsent("GRADLE_USER_HOME", userHome.toAbsolutePath().toString());
            int exitCode = builder.start().waitFor();
            System.exit(exitCode);
        } catch (Exception exception) {
            System.err.println("NOVA Gradle bootstrap error: " + exception.getMessage());
            System.err.println("Check Java, network access, and gradle/wrapper/gradle-wrapper.properties.");
            System.exit(1);
        }
    }

    private static String required(Properties properties, String name) {
        String value = properties.getProperty(name);
        if (value == null || value.trim().isEmpty()) throw new IllegalStateException("Missing property: " + name);
        return value.trim();
    }

    private static void download(String address, Path destination, Properties properties) throws Exception {
        int timeout = Integer.parseInt(properties.getProperty("networkTimeout", "10000"));
        System.out.println("Downloading Gradle distribution: " + address);
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(timeout);
        connection.setReadTimeout(0);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "NOVA-Gradle-Wrapper/1.0");
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IllegalStateException("Gradle download returned HTTP " + status);
            Path temporary = destination.resolveSibling(destination.getFileName().toString() + ".part");
            try (InputStream in = new BufferedInputStream(connection.getInputStream());
                 OutputStream out = new BufferedOutputStream(Files.newOutputStream(temporary))) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            connection.disconnect();
        }
    }

    private static void verifyChecksum(Path zipFile, String expected) throws Exception {
        if (expected.isEmpty()) return;
        String actual;
        try (InputStream input = new BufferedInputStream(Files.newInputStream(zipFile))) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
            actual = toHex(digest.digest());
        }
        if (!actual.equalsIgnoreCase(expected)) {
            Files.deleteIfExists(zipFile);
            throw new SecurityException("Gradle ZIP SHA-256 mismatch. Expected " + expected + " but received " + actual);
        }
    }

    private static void unzip(Path zipFile, Path destination) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zipFile)))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path output = destination.resolve(entry.getName()).normalize();
                if (!output.startsWith(destination.normalize())) throw new SecurityException("Unsafe ZIP entry: " + entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(output);
                } else {
                    Files.createDirectories(output.getParent());
                    try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(output))) {
                        byte[] buffer = new byte[64 * 1024];
                        int count;
                        while ((count = zip.read(buffer)) != -1) out.write(buffer, 0, count);
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return toHex(digest.digest(bytes));
    }

    private static String toHex(byte[] bytes) {
        StringBuilder output = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) output.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return output.toString();
    }
}
