package com.fruitexplorer.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.SearchView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.fruitexplorer.R;
import com.fruitexplorer.model.Fruit;

import java.util.List;

/** Conecta los layouts XML con sus datos y comunica las acciones a MainActivity. */
public final class ScreenRenderer {
    public interface Actions {
        void navigateTo(Screen screen);
        void selectRegion(String region);
        void openFruit(Fruit fruit);
        void updateSearchQuery(String query);
        void readFruit(Fruit fruit);
        void retryCatalog();
    }

    private final FrameLayout container;
    private final Actions actions;

    public ScreenRenderer(FrameLayout container, Actions actions) {
        this.container = container;
        this.actions = actions;
    }

    public void display(NavigationState state, List<Fruit> fruits) {
        switch (state.screen) {
            case HOME:
                showHome(state, fruits);
                break;
            case EXPLORE:
                showCatalog(state, fruits, false);
                break;
            case SEARCH:
                showCatalog(state, fruits, true);
                break;
            case DETAIL:
                showDetail(state, fruits);
                break;
            case SCAN:
                showScan();
                break;
        }
    }

    public void showMessage(int messageResource) {
        View root = inflate(R.layout.screen_message);
        setText(root, R.id.message, messageResource);
        View retry = root.findViewById(R.id.retry);
        retry.setVisibility(messageResource == R.string.catalog_error ? View.VISIBLE : View.GONE);
        retry.setOnClickListener(view -> actions.retryCatalog());
    }

    private void showHome(NavigationState state, List<Fruit> fruits) {
        View root = inflate(R.layout.screen_home);
        bindRegions(root, state.region);
        root.findViewById(R.id.identify).setOnClickListener(
                view -> actions.navigateTo(Screen.SCAN));
        root.findViewById(R.id.view_all).setOnClickListener(
                view -> actions.navigateTo(Screen.EXPLORE));
        FruitGrid.display(root, FruitFilters.featured(fruits), actions::openFruit);
    }

    private void showCatalog(NavigationState state, List<Fruit> fruits, boolean searching) {
        View root = inflate(R.layout.screen_catalog);
        setText(root, R.id.eyebrow,
                searching ? R.string.search_eyebrow : R.string.explore_eyebrow);
        setText(root, R.id.title,
                searching ? R.string.search_title : R.string.explore_title);
        setText(root, R.id.subtitle,
                searching ? R.string.search_subtitle : R.string.explore_subtitle);

        SearchView search = root.findViewById(R.id.search);
        search.setVisibility(searching ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.regions).setVisibility(searching ? View.GONE : View.VISIBLE);

        if (searching) {
            bindSearch(root, search, state.searchQuery, fruits);
        } else {
            bindRegions(root, state.region);
            FruitGrid.display(root, FruitFilters.byRegion(fruits, state.region),
                    actions::openFruit);
        }
    }

    private void bindSearch(View root, SearchView search, String query, List<Fruit> fruits) {
        search.setQuery(query, false);
        search.clearFocus();
        FruitGrid.display(root, FruitFilters.search(fruits, query), actions::openFruit);

        search.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String text) {
                search.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                actions.updateSearchQuery(text);
                FruitGrid.display(root, FruitFilters.search(fruits, text), actions::openFruit);
                return true;
            }
        });
    }

    private void showDetail(NavigationState state, List<Fruit> fruits) {
        Fruit fruit = findFruit(fruits, state.selectedFruitId);
        if (fruit == null) {
            actions.navigateTo(Screen.EXPLORE);
            return;
        }

        View root = inflate(R.layout.screen_detail);
        ImageView photo = root.findViewById(R.id.detail_art);
        TextView photoPlaceholder = root.findViewById(R.id.detail_photo_placeholder);
        FruitPhotos.display(photo, photoPlaceholder, fruit.modelLabel);
        setText(root, R.id.detail_regions,
                root.getContext().getString(R.string.detail_regions, fruit.regions));
        setText(root, R.id.detail_name, fruit.name);
        setText(root, R.id.detail_description, fruit.description);
        setText(root, R.id.detail_taste, fruit.taste);
        setText(root, R.id.detail_appearance, fruit.appearance);
        root.findViewById(R.id.back).setOnClickListener(
                view -> actions.navigateTo(state.detailOrigin));
        root.findViewById(R.id.listen).setOnClickListener(view -> actions.readFruit(fruit));
    }

    private void showScan() {
        View root = inflate(R.layout.screen_scan);
        root.findViewById(R.id.explore).setOnClickListener(
                view -> actions.navigateTo(Screen.EXPLORE));
    }

    private void bindRegions(View root, String selectedRegion) {
        bindRegion(root, R.id.region_all, FruitFilters.ALL_REGIONS, selectedRegion);
        bindRegion(root, R.id.region_coast, "Costa", selectedRegion);
        bindRegion(root, R.id.region_highlands, "Sierra", selectedRegion);
        bindRegion(root, R.id.region_jungle, "Selva", selectedRegion);
    }

    private void bindRegion(View root, int buttonId, String region, String selectedRegion) {
        Button button = root.findViewById(buttonId);
        boolean selected = region.equals(selectedRegion);
        button.setSelected(selected);
        button.setTextColor(root.getContext().getColor(
                selected ? R.color.white : R.color.muted));
        button.setOnClickListener(view -> actions.selectRegion(region));
    }

    private Fruit findFruit(List<Fruit> fruits, long fruitId) {
        for (Fruit fruit : fruits) {
            if (fruit.id == fruitId) {
                return fruit;
            }
        }
        return null;
    }

    private View inflate(int layoutResource) {
        container.removeAllViews();
        Context context = container.getContext();
        View root = LayoutInflater.from(context).inflate(layoutResource, container, false);
        container.addView(root);
        return root;
    }

    private void setText(View root, int viewId, int textResource) {
        TextView textView = root.findViewById(viewId);
        textView.setText(textResource);
    }

    private void setText(View root, int viewId, String text) {
        TextView textView = root.findViewById(viewId);
        textView.setText(text);
    }
}
