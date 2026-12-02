package com.fruitexplorer.ui;

import android.os.Bundle;

/** Conserva la pantalla y los filtros cuando Android recrea la Activity. */
public final class NavigationState {
    private static final String KEY_SCREEN = "screen";
    private static final String KEY_REGION = "region";
    private static final String KEY_QUERY = "query";
    private static final String KEY_FRUIT_ID = "fruit_id";
    private static final String KEY_DETAIL_ORIGIN = "detail_origin";
    private static final String KEY_SCROLL = "scroll";

    public Screen screen = Screen.HOME;
    public Screen detailOrigin = Screen.EXPLORE;
    public String region = FruitFilters.ALL_REGIONS;
    public String searchQuery = "";
    public long selectedFruitId = -1;
    public int scrollPosition = 0;

    public void restore(Bundle savedState) {
        if (savedState == null) {
            return;
        }
        screen = readScreen(savedState, KEY_SCREEN, Screen.HOME);
        detailOrigin = readScreen(savedState, KEY_DETAIL_ORIGIN, Screen.EXPLORE);
        region = savedState.getString(KEY_REGION, FruitFilters.ALL_REGIONS);
        searchQuery = savedState.getString(KEY_QUERY, "");
        selectedFruitId = savedState.getLong(KEY_FRUIT_ID, -1);
        scrollPosition = savedState.getInt(KEY_SCROLL, 0);
    }

    public void save(Bundle savedState, int currentScroll) {
        savedState.putString(KEY_SCREEN, screen.name());
        savedState.putString(KEY_DETAIL_ORIGIN, detailOrigin.name());
        savedState.putString(KEY_REGION, region);
        savedState.putString(KEY_QUERY, searchQuery);
        savedState.putLong(KEY_FRUIT_ID, selectedFruitId);
        savedState.putInt(KEY_SCROLL, currentScroll);
    }

    private Screen readScreen(Bundle savedState, String key, Screen defaultScreen) {
        try {
            return Screen.valueOf(savedState.getString(key, defaultScreen.name()));
        } catch (IllegalArgumentException exception) {
            return defaultScreen;
        }
    }
}
