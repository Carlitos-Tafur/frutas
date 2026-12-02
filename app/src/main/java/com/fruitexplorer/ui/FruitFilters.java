package com.fruitexplorer.ui;

import com.fruitexplorer.model.Fruit;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Filtros del catálogo, independientes de las vistas Android. */
public final class FruitFilters {
    public static final String ALL_REGIONS = "Todas";
    private static final Set<String> FEATURED_LABELS = new HashSet<>(
            Arrays.asList("mango", "aguaje", "cocona", "camu_camu"));

    private FruitFilters() {
    }

    public static List<Fruit> featured(List<Fruit> fruits) {
        List<Fruit> result = new ArrayList<>();
        for (Fruit fruit : fruits) {
            if (FEATURED_LABELS.contains(fruit.modelLabel)) {
                result.add(fruit);
            }
        }
        return result;
    }

    public static List<Fruit> byRegion(List<Fruit> fruits, String region) {
        List<Fruit> result = new ArrayList<>();
        for (Fruit fruit : fruits) {
            if (ALL_REGIONS.equals(region) || belongsToRegion(fruit, region)) {
                result.add(fruit);
            }
        }
        return result;
    }

    public static List<Fruit> search(List<Fruit> fruits, String query) {
        String normalizedQuery = normalize(query);
        List<Fruit> result = new ArrayList<>();
        for (Fruit fruit : fruits) {
            if (normalize(fruit.name).contains(normalizedQuery)) {
                result.add(fruit);
            }
        }
        return result;
    }

    private static boolean belongsToRegion(Fruit fruit, String region) {
        for (String fruitRegion : fruit.regions.split(",")) {
            if (fruitRegion.trim().equals(region)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
