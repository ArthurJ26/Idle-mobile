package com.example.idle.ui.promocoes;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;

import com.example.idle.R;
import com.example.idle.dados.modelo.Promocao;
import com.example.idle.dados.repositorio.RepositorioPromocoes;

import java.util.ArrayList;
import java.util.List;

public class ListaOfertasActivity extends AppCompatActivity {

    private RecyclerView recycler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_ofertas);

        recycler = findViewById(R.id.recyclerOfertas);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        String titulo = getIntent().getStringExtra("titulo");

        new RepositorioPromocoes(this).buscarTodasPromocoes()
                .observe(this, lista -> {

                    List<Promocao> filtrada = new ArrayList<>();

                    if (lista != null && titulo != null) {
                        for (Promocao p : lista) {
                            if (p.title != null && p.title.equalsIgnoreCase(titulo)) {
                                filtrada.add(p);
                            }
                        }
                    }

                    // 🔥 FALSE = NÃO MOSTRA BOTÃO
                    recycler.setAdapter(new AdaptadorPromocoes(filtrada, false));
                });
    }
}