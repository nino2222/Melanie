// Run from the repository root with a full JDK 11 or later: java QuickStart.java
import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.tools.ToolProvider;

public class QuickStart {
    private static final Path CACHE = Path.of(".melanie");
    private static final String MAVEN = "https://repo.maven.apache.org/maven2/";

    private static String sha256(Path file) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
        StringBuilder text = new StringBuilder();
        for (byte b : digest) text.append(String.format("%02x", b & 255));
        return text.toString();
    }

    private static String jar(String path, String hash) throws Exception {
        Path file = CACHE.resolve(Path.of(path).getFileName());
        if (!Files.exists(file)) {
            System.err.println("Downloading " + file.getFileName() + " from Maven Central");
            Path tmp = Files.createTempFile(CACHE, "download-", ".part");
            try {
                var connection = URI.create(MAVEN + path).toURL().openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(45000);
                try (var in = connection.getInputStream()) {
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                }
                if (!sha256(tmp).equals(hash)) throw new IOException("Checksum failed for " + path);
                Files.move(tmp, file);
            } finally {
                Files.deleteIfExists(tmp);
            }
        }
        if (!sha256(file).equals(hash)) throw new IOException("Remove the damaged file and retry: " + file);
        return file.toString();
    }

    private static int run(String[] args) throws Exception {
        if (!Files.exists(Path.of("src/Melanie.java")) || !Files.exists(Path.of("examples/TargetAccuracy.java")))
            throw new IOException("Run java QuickStart.java from the Melanie repository root.");
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IOException("Install a full JDK 11 or later and put it on PATH.");
        Path classes = Files.createDirectories(CACHE.resolve("classes"));
        String jars = String.join(File.pathSeparator,
            jar("nz/ac/waikato/cms/moa/moa/2018.6.0/moa-2018.6.0.jar",
                "8445e43e55c53dd05fdd664f7b791f903aca84cd4962e4940530fb732a655457"),
            jar("org/apache/poi/poi/3.17/poi-3.17.jar",
                "30181821dd2e849727b638b9e329aeff4a64f3445c4142b13cf7a18bb3552edd"),
            jar("nz/ac/waikato/cms/weka/weka-dev/3.9.2/weka-dev-3.9.2.jar",
                "efc12171fdc5a3a1733f586c55de36666ec330d12001f67a808ff6c603a69815"));
        int status = compiler.run(null, null, null, "-proc:none", "-encoding", "UTF-8",
            "-cp", jars, "-d", classes.toString(), "src/Melanie.java", "src/Others/Output.java",
            "src/Others/DuEvaluateModel.java", "examples/TargetAccuracy.java");
        if (status != 0) return status;
        String exe = File.separatorChar == '\\' ? "java.exe" : "java";
        var cmd = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", exe).toString(),
            "-cp", classes + File.pathSeparator + jars, "TargetAccuracy"));
        Collections.addAll(cmd, args);
        return new ProcessBuilder(cmd).inheritIO().start().waitFor();
    }

    public static void main(String[] args) {
        try {
            System.exit(run(args));
        } catch (Exception e) {
            System.err.println("Setup failed. " + e);
            System.exit(1);
        }
    }
}
