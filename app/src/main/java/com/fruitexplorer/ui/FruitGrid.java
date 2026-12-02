package com.fruitexplorer.ui;

import android.graphics.Rect;
import android.view.View;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fruitexplorer.R;
import com.fruitexplorer.model.Fruit;
import java.util.List;
import java.util.function.Consumer;

/** Configura el catálogo de dos columnas, reutilizando su Adapter al buscar. */
final class FruitGrid {
    private FruitGrid() {
    }

    static void display(View root, List<Fruit> fruits, Consumer<Fruit> onFruitSelected) {
        RecyclerView list = root.findViewById(R.id.fruit_grid);
        FruitAdapter adapter = (FruitAdapter) list.getAdapter();
        if (adapter == null) {
            list.setLayoutManager(new GridLayoutManager(root.getContext(), 2));
            list.setNestedScrollingEnabled(false);
            list.setItemAnimator(null);
            int spacing = Math.round(6 * root.getResources().getDisplayMetrics().density);
            list.addItemDecoration(new RecyclerView.ItemDecoration() {
                @Override
                public void getItemOffsets(Rect out, View view, RecyclerView parent,
                                           RecyclerView.State state) {
                    int position = parent.getChildAdapterPosition(view);
                    out.set(position % 2 == 0 ? 0 : spacing, 0,
                            position % 2 == 0 ? spacing : 0, spacing * 2);
                }
            });
            adapter = new FruitAdapter(onFruitSelected);
            list.setAdapter(adapter);
        }
        adapter.updateFruits(fruits);
        View empty = root.findViewById(R.id.empty);
        if (empty != null) {
            empty.setVisibility(fruits.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }
}
