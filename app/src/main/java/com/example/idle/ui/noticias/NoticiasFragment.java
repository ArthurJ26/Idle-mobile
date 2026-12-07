package com.example.idle.ui.noticias;

import android.os.Bundle;
import android.view.*;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.*;

import com.example.idle.R;
import com.example.idle.dados.repositorio.RepositorioNoticias;

import java.util.ArrayList;

public class NoticiasFragment extends Fragment {

    private RecyclerView recycler;
    private AdaptadorNoticias adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_noticias, container, false);

        recycler = view.findViewById(R.id.recyclerNoticias);
        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new AdaptadorNoticias(new ArrayList<>());
        recycler.setAdapter(adapter);

        new RepositorioNoticias(requireContext()).buscarNoticias()
                .observe(getViewLifecycleOwner(), lista -> {
                    if (lista != null) {
                        adapter = new AdaptadorNoticias(lista);
                        recycler.setAdapter(adapter);
                    }
                });

        return view;
    }
}