package model;

import java.nio.file.Path;

import algo.niveau1.Niveau1;

public class SourceFile {
    private final String name;
    private final Path path;
    private final String language;
    private final String content;

    public SourceFile(Path path, String content) {
        this.path = path;
        this.name = path.getFileName().toString();
        this.content = content;
        this.language = detectLanguage(name);
    }

    private static String detectLanguage(String fileName) {
        switch (Niveau1.detectLanguage(fileName)) {
            case JAVA:   return "Java";
            case PYTHON: return "Python";
            case C:      return "C";
            case CPP:    return "C++";
            case JS:     return "JavaScript";
            case DART:   return "Dart";
            case PASCAL: return "Pascal";
            case TEXT:   return "Texte";
            default:     return "Inconnu";
        }
    }

    public String getName()     { return name; }
    public Path getPath()       { return path; }
    public String getLanguage() { return language; }
    public String getContent()  { return content; }

    @Override
    public String toString() { return name + "  [" + language + "]"; }
}