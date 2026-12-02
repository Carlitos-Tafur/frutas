package com.fruitexplorer;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.fruitexplorer.data.FruitRepository;
import com.fruitexplorer.data.FruitApi;
import com.fruitexplorer.model.Fruit;
import com.fruitexplorer.ui.NavigationState;
import com.fruitexplorer.ui.Screen;
import com.fruitexplorer.ui.ScreenRenderer;
import com.fruitexplorer.voice.FruitSpeaker;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Coordina el ciclo de vida, la carga del catálogo y la navegación. */
public class MainActivity extends Activity implements ScreenRenderer.Actions {
    private static final String LOG_TAG = "FruitExplorer";

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final NavigationState navigation = new NavigationState();
    private List<Fruit> fruits = new ArrayList<>();

    private FrameLayout content;
    private ScrollView scroll;
    private ScreenRenderer screens;
    private FruitSpeaker speaker;
    private boolean catalogReady;
    private boolean catalogFailed;

    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        navigation.restore(savedState);
        setContentView(R.layout.activity_main);

        content = findViewById(R.id.content);
        scroll = findViewById(R.id.scroll);
        screens = new ScreenRenderer(content, this);
        speaker = new FruitSpeaker(this);

        configureNavigation();
        updateNavigationSelection();
        screens.showMessage(R.string.catalog_loading);
        loadCatalog();
    }

    private void configureNavigation() {
        findViewById(R.id.nav_home).setOnClickListener(view -> navigateTo(Screen.HOME));
        findViewById(R.id.nav_explore).setOnClickListener(view -> navigateTo(Screen.EXPLORE));
        findViewById(R.id.nav_scan).setOnClickListener(view -> navigateTo(Screen.SCAN));
        findViewById(R.id.nav_search).setOnClickListener(view -> navigateTo(Screen.SEARCH));
    }

    private void loadCatalog() {
        FruitRepository repository = new FruitRepository(getApplicationContext());
        TextView status = findViewById(R.id.connection_status);
        status.setText(R.string.catalog_connecting);
        databaseExecutor.execute(() -> {
            boolean localAvailable = false;
            try {
                List<Fruit> loadedFruits = repository.loadCatalog();
                runOnUiThread(() -> onCatalogLoaded(loadedFruits));
                localAvailable = true;
            } catch (Exception exception) {
                Log.e(LOG_TAG, "No se pudo cargar el catálogo SQLite", exception);
            }
            try {
                List<Fruit> remoteFruits = new FruitApi().loadCatalog();
                repository.saveRemoteCatalog(remoteFruits);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    status.setText(R.string.catalog_online);
                    if (!catalogReady) {
                        onCatalogLoaded(remoteFruits);
                    } else {
                        // No interrumpir la escritura en Buscar ni cambiar el desplazamiento.
                        fruits = remoteFruits;
                    }
                });
            } catch (Exception exception) {
                Log.i(LOG_TAG, "API no disponible: se conserva el catálogo local");
                boolean showError = !localAvailable;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    status.setText(R.string.catalog_offline);
                    if (showError) onCatalogFailed();
                });
            }
        });
    }

    @Override
    public void retryCatalog() {
        catalogFailed = false;
        screens.showMessage(R.string.catalog_loading);
        loadCatalog();
    }

    private void onCatalogLoaded(List<Fruit> loadedFruits) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        fruits = loadedFruits;
        catalogReady = true;
        displayCurrentScreen();
        restoreScrollPosition();
    }

    private void onCatalogFailed() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        catalogFailed = true;
        screens.showMessage(R.string.catalog_error);
    }

    @Override
    public void navigateTo(Screen destination) {
        hideKeyboard();
        navigation.screen = destination;
        navigation.scrollPosition = 0;
        displayCurrentScreen();
        restoreScrollPosition();
    }

    @Override
    public void selectRegion(String region) {
        navigation.region = region;
        navigateTo(Screen.EXPLORE);
    }

    @Override
    public void openFruit(Fruit fruit) {
        navigation.detailOrigin = navigation.screen;
        navigation.selectedFruitId = fruit.id;
        navigateTo(Screen.DETAIL);
    }

    @Override
    public void updateSearchQuery(String query) {
        navigation.searchQuery = query;
    }

    @Override
    public void readFruit(Fruit fruit) {
        speaker.speak(fruit);
    }

    private void displayCurrentScreen() {
        updateNavigationSelection();
        if (catalogReady) {
            screens.display(navigation, fruits);
        } else {
            screens.showMessage(catalogFailed ? R.string.catalog_error : R.string.catalog_loading);
        }
    }

    private void updateNavigationSelection() {
        selectNavigationButton(R.id.nav_home, Screen.HOME);
        selectNavigationButton(R.id.nav_explore, Screen.EXPLORE);
        selectNavigationButton(R.id.nav_scan, Screen.SCAN);
        selectNavigationButton(R.id.nav_search, Screen.SEARCH);
    }

    private void selectNavigationButton(int buttonId, Screen screen) {
        TextView button = findViewById(buttonId);
        boolean selected = navigation.screen == screen;
        button.setSelected(selected);
        button.setTextColor(getColor(selected ? R.color.green : R.color.muted));
    }

    private void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(content.getWindowToken(), 0);
        }
    }

    private void restoreScrollPosition() {
        scroll.post(() -> scroll.scrollTo(0, navigation.scrollPosition));
    }

    @Override
    public void onBackPressed() {
        if (navigation.screen == Screen.DETAIL) {
            navigateTo(navigation.detailOrigin);
        } else if (navigation.screen != Screen.HOME) {
            navigateTo(Screen.HOME);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle savedState) {
        super.onSaveInstanceState(savedState);
        // Si SQLite sigue cargando, conservar el desplazamiento pendiente de restaurar.
        int position = catalogReady ? scroll.getScrollY() : navigation.scrollPosition;
        navigation.save(savedState, position);
    }

    @Override
    protected void onStop() {
        speaker.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        databaseExecutor.shutdownNow();
        speaker.close();
        super.onDestroy();
    }
}
