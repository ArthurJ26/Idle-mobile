package com.example.idle.ui.perfil;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class ListaAmigosFragment extends Fragment {

    private RecyclerView recyclerAmigos, recyclerPedidos;
    private TextView textLabelPedidos;

    private List<Amigo> listaAmigos = new ArrayList<>();
    private List<Amigo> listaPedidos = new ArrayList<>();

    private AdaptadorAmigos adapterAmigos;
    private AdaptadorPedidos adapterPedidos;

    private FirebaseFirestore db;
    private String userId;

    private ListenerRegistration listenerAmigos, listenerPedidos;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_lista_amigos, container, false);

        recyclerAmigos = view.findViewById(R.id.recyclerAmigos);
        recyclerPedidos = view.findViewById(R.id.recyclerPedidos);
        textLabelPedidos = view.findViewById(R.id.textPedidos);

        recyclerAmigos.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerPedidos.setLayoutManager(new LinearLayoutManager(getContext()));

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        adapterAmigos = new AdaptadorAmigos(listaAmigos, null);
        adapterPedidos = new AdaptadorPedidos(listaPedidos, new AdaptadorPedidos.Listener() {
            @Override
            public void onAceitar(Amigo amigo) {
                aceitar(amigo);
            }

            @Override
            public void onIgnorar(Amigo amigo) {
                ignorar(amigo);
            }
        });

        recyclerAmigos.setAdapter(adapterAmigos);
        recyclerPedidos.setAdapter(adapterPedidos);

        escutarAmigos();
        escutarPedidos();

        return view;
    }

    private void escutarAmigos() {

        listenerAmigos = db.collection("usuarios")
                .document(userId)
                .collection("amigos")
                .addSnapshotListener((query, error) -> {

                    if (error != null || query == null) return;

                    listaAmigos.clear();

                    for (var doc : query) {
                        Amigo a = doc.toObject(Amigo.class);
                        if (a != null) listaAmigos.add(a);
                    }

                    adapterAmigos.notifyDataSetChanged();
                });
    }

    private void escutarPedidos() {

        listenerPedidos = db.collection("usuarios")
                .document(userId)
                .collection("pedidos")
                .addSnapshotListener((query, error) -> {

                    if (error != null || query == null) return;

                    listaPedidos.clear();

                    for (var doc : query) {
                        Amigo a = doc.toObject(Amigo.class);
                        if (a != null) listaPedidos.add(a);
                    }

                    // Mostra/oculta seção de pedidos
                    if (textLabelPedidos != null) {
                        textLabelPedidos.setVisibility(listaPedidos.isEmpty() ? View.GONE : View.VISIBLE);
                        recyclerPedidos.setVisibility(listaPedidos.isEmpty() ? View.GONE : View.VISIBLE);
                    }

                    adapterPedidos.notifyDataSetChanged();
                });
    }

    private void aceitar(Amigo amigo) {

        // Adiciona à minha lista de amigos
        db.collection("usuarios")
                .document(userId)
                .collection("amigos")
                .document(amigo.id)
                .set(amigo);

        // Remove da minha lista de pedidos
        db.collection("usuarios")
                .document(userId)
                .collection("pedidos")
                .document(amigo.id)
                .delete();

        // Adiciona EU na lista de amigos DELE (amizade mútua)
        db.collection("usuarios")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) return;

                    String meuNome = doc.getString("nome");
                    String minhaFoto = doc.getString("foto");

                    Amigo eu = new Amigo(userId, meuNome, minhaFoto != null ? minhaFoto : "");

                    db.collection("usuarios")
                            .document(amigo.id)
                            .collection("amigos")
                            .document(userId)
                            .set(eu);
                });

        Toast.makeText(getContext(), amigo.nome + " adicionado!", Toast.LENGTH_SHORT).show();
    }

    private void ignorar(Amigo amigo) {

        db.collection("usuarios")
                .document(userId)
                .collection("pedidos")
                .document(amigo.id)
                .delete();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listenerAmigos != null) listenerAmigos.remove();
        if (listenerPedidos != null) listenerPedidos.remove();
    }
}
