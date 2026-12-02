package com.fruitexplorer.model;

/** Datos de una fruta del catálogo local. */
public final class Fruit {
    public final long id;
    public final String name;
    public final String modelLabel;
    public final String description;
    public final String taste;
    public final String appearance;
    public final String regions;

    public Fruit(long id, String name, String modelLabel, String description,
                 String taste, String appearance, String regions) {
        this.id = id;
        this.name = name;
        this.modelLabel = modelLabel;
        this.description = description;
        this.taste = taste;
        this.appearance = appearance;
        this.regions = regions;
    }
}
