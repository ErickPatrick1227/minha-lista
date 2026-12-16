package com.erick.appseries.tmdb;

public final class ImageUrls {

    private static final String BASE = "https://image.tmdb.org/t/p/";

    private ImageUrls() {
    }

    public static String poster(String path) {
        return build("w500", path);
    }

    public static String backdrop(String path) {
        return build("w780", path);
    }

    public static String logo(String path) {
        return build("w92", path);
    }

    public static String still(String path) {
        return build("w300", path);
    }

    private static String build(String size, String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        if (path.startsWith("http")) {
            return path;
        }
        return BASE + size + path;
    }
}
