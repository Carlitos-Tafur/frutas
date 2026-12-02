import com.fruitexplorer.model.Fruit;
import com.fruitexplorer.ui.FruitFilters;

import java.util.Arrays;
import java.util.List;

/** Pruebas del catálogo que no necesitan emulador ni librerías externas. */
public final class FruitFiltersTest {
    public static void main(String[] args) {
        Fruit banana = fruit(10, "Plátano", "platano", "Costa, Selva");
        Fruit mango = fruit(20, "Mango", "mango", "Costa");
        Fruit aguaje = fruit(30, "Aguaje", "aguaje", "Selva");
        List<Fruit> catalog = Arrays.asList(banana, mango, aguaje);

        expect(FruitFilters.search(catalog, "PLATANO").equals(Arrays.asList(banana)),
                "Buscar sin tilde y sin distinguir mayúsculas");
        expect(FruitFilters.search(catalog, "").size() == 3,
                "La consulta vacía muestra el catálogo completo");
        expect(FruitFilters.search(catalog, "desconocida").isEmpty(),
                "Una consulta sin coincidencias no devuelve frutas");
        expect(FruitFilters.byRegion(catalog, "Selva").equals(Arrays.asList(banana, aguaje)),
                "Una fruta puede pertenecer a más de una región");
        expect(FruitFilters.byRegion(catalog, "Sel").isEmpty(),
                "El filtro de región exige el nombre completo");
        expect(FruitFilters.byRegion(catalog, FruitFilters.ALL_REGIONS).equals(catalog),
                "Todas conserva el orden del catálogo");
        expect(FruitFilters.featured(catalog).equals(Arrays.asList(mango, aguaje)),
                "Las destacadas dependen de la etiqueta, no del ID de SQLite");
        expect(catalog.size() == 3 && catalog.get(0) == banana,
                "Los filtros no modifican el catálogo original");

        System.out.println("OK: 8 comprobaciones de búsqueda, regiones y frutas destacadas.");
    }

    private static Fruit fruit(long id, String name, String label, String regions) {
        return new Fruit(id, name, label, "Descripción", "Sabor", "Apariencia", regions);
    }

    private static void expect(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
