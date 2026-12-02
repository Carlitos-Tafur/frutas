package com.fruitexplorer.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.fruitexplorer.R;
import com.fruitexplorer.model.Fruit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Enlaza los datos del catálogo con item_fruit.xml, sin consultar SQLite desde la vista. */
public final class FruitAdapter extends RecyclerView.Adapter<FruitAdapter.FruitViewHolder> {
    private final List<Fruit> fruits = new ArrayList<>();
    private final Consumer<Fruit> onFruitSelected;

    public FruitAdapter(Consumer<Fruit> onFruitSelected) {
        this.onFruitSelected = onFruitSelected;
    }

    public void updateFruits(List<Fruit> updatedFruits) {
        fruits.clear();
        fruits.addAll(updatedFruits);
        notifyDataSetChanged();
    }

    @Override
    public FruitViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View card = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_fruit, parent, false);
        return new FruitViewHolder(card);
    }

    @Override
    public void onBindViewHolder(FruitViewHolder holder, int position) {
        Fruit fruit = fruits.get(position);
        holder.name.setText(holder.itemView.getContext()
                .getString(R.string.fruit_card_name, fruit.name));
        holder.regions.setText(fruit.regions);
        FruitPhotos.display(holder.photo, holder.placeholder, fruit.modelLabel);
        holder.itemView.setContentDescription(holder.itemView.getContext()
                .getString(R.string.fruit_card_accessibility, fruit.name, fruit.regions));
        holder.itemView.setOnClickListener(view -> onFruitSelected.accept(fruit));
    }

    @Override
    public int getItemCount() {
        return fruits.size();
    }

    static final class FruitViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView regions;
        final ImageView photo;
        final TextView placeholder;

        FruitViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.fruit_name);
            regions = itemView.findViewById(R.id.fruit_region);
            photo = itemView.findViewById(R.id.fruit_art);
            placeholder = itemView.findViewById(R.id.fruit_photo_placeholder);
        }
    }
}
