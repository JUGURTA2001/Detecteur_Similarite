package io;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import model.SourceFile;

public class FileLoader {

    /** Taille maximale d'un fichier chargé (2 Mo). */
    private static final long MAX_SIZE = 2_000_000L;

    private FileLoader() {
    }

    // ---------- Chargement d'un fichier ----------

    public static SourceFile load(Path path) throws IOException {
        if (!isTextFile(path)) {
            throw new IOException("Ce n'est pas un fichier texte (ou il est trop gros) : "
                    + path.getFileName());
        }
        return new SourceFile(path, readText(path));
    }

    // ---------- Chargement d'un dossier ----------

    /** Charge tous les fichiers texte d'un dossier (sans les sous-dossiers ni les fichiers cachés). */
    public static List<SourceFile> loadFolder(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files
                .filter(Files::isRegularFile)
                .filter(p -> !isHidden(p))
                .filter(FileLoader::isTextFile)
                .sorted()
                .map(p -> {
                    try {
                        return load(p);
                    } catch (IOException e) {
                        return null;
                    }
                })
                .filter(s -> s != null)
                .toList();
        }
    }

    // ---------- Détection d'un fichier texte ----------

    /** Vrai si le fichier est un texte lisible (pas un binaire) de taille raisonnable. */
    public static boolean isTextFile(Path p) {
        try {
            if (!Files.isRegularFile(p)) {
                return false;
            }
            long size = Files.size(p);
            if (size > MAX_SIZE) {
                return false;
            }
            if (size == 0) {
                return true; // fichier vide : accepté
            }
            byte[] head;
            try (InputStream in = Files.newInputStream(p)) {
                head = in.readNBytes(4096);
            }
            if (hasUtf16Bom(head)) {
                return true; // UTF-16 contient des octets nuls, mais c'est bien du texte
            }
            for (byte b : head) {
                if (b == 0) {
                    return false; // octet nul : fichier binaire (image, exécutable, zip...)
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // ---------- Lecture avec détection de l'encodage ----------

    /**
     * Lit un fichier texte : UTF-16 (avec BOM), UTF-8 (avec ou sans BOM),
     * sinon Windows-1252 (encodage « ANSI » du Bloc-notes Windows).
     */
    public static String readText(Path p) throws IOException {
        byte[] bytes = Files.readAllBytes(p);

        if (hasUtf16Bom(bytes)) {
            return new String(bytes, StandardCharsets.UTF_16); // le BOM est géré par UTF_16
        }
        try {
            String s = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
            return s.startsWith("\uFEFF") ? s.substring(1) : s; // retire le BOM UTF-8
        } catch (CharacterCodingException e) {
            return new String(bytes, ansiCharset());
        }
    }

    private static boolean hasUtf16Bom(byte[] b) {
        return b.length >= 2
                && ((b[0] == (byte) 0xFF && b[1] == (byte) 0xFE)
                 || (b[0] == (byte) 0xFE && b[1] == (byte) 0xFF));
    }

    private static Charset ansiCharset() {
        try {
            return Charset.forName("windows-1252");
        } catch (Exception e) {
            return StandardCharsets.ISO_8859_1; // repli si le jeu de caractères est absent
        }
    }

    private static boolean isHidden(Path p) {
        try {
            return Files.isHidden(p) || p.getFileName().toString().startsWith(".");
        } catch (IOException e) {
            return false;
        }
    }
}