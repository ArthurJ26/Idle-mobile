package com.example.idle.ui.perfil;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import android.widget.*;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.Amigo;
import com.example.idle.dados.modelo.Notificacao;
import com.example.idle.utils.NotificacaoHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdicionarAmigoFragment extends Fragment {

    private EditText editNome;
    private RecyclerView recycler;

    private List<Amigo> lista = new ArrayList<>();
    private AdaptadorAmigos adapter;

    private FirebaseFirestore db;
    private String userId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_adicionar_amigo, container, false);

        editNome = view.findViewById(R.id.editNome);
        recycler = view.findViewById(R.id.recyclerResultados);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        // Ao clicar num resultado → envia pedido
        adapter = new AdaptadorAmigos(lista, amigo -> enviarPedido(amigo));
        recycler.setAdapter(adapter);

        view.findViewById(R.id.btnBuscar).setOnClickListener(v -> buscar());

        return view;
    }

    private void buscar() {

        String nome = editNome.getText().toString().trim();

        if (nome.isEmpty()) {
            Toast.makeText(getContext(), "Digite um nome", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("usuarios")
                .whereEqualTo("nome", nome)
                .get()
                .addOnSuccessListener(query -> {

                    lista.clear();

                    for (var doc : query) {

                        String id = doc.getId();

                        // Não mostra o próprio usuário
                        if (id.equals(userId)) continue;

                        String nomeUsuario = doc.getString("nome");
                        String foto = doc.getString("foto");

                        lista.add(new Amigo(id, nomeUsuario, foto));
                    }

                    if (lista.isEmpty()) {
                        Toast.makeText(getContext(), "Nenhum usuário encontrado", Toast.LENGTH_SHORT).show();
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Erro ao buscar: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void enviarPedido(Amigo destino) {

        // Primeiro busca os dados do usuário atual para montar o pedido
        db.collection("usuarios")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) return;

                    String meuNome = doc.getString("nome");
                    String minhaFoto = doc.getString("foto");

                    Amigo eu = new Amigo(userId, meuNome, minhaFoto != null ? minhaFoto : "");

                    // Verifica se já é amigo
                    db.collection("usuarios")
                            .document(destino.id)
                            .collection("amigos")
                            .document(userId)
                            .get()
                            .addOnSuccessListener(amigoDoc -> {

                                if (amigoDoc.exists()) {
                                    Toast.makeText(getContext(), "Vocês já são amigos!", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                // Verifica se pedido já foi enviado
                                db.collection("usuarios")
                                        .document(destino.id)
                                        .collection("pedidos")
                                        .document(userId)
                                        .get()
                                        .addOnSuccessListener(pedidoDoc -> {

                                            if (pedidoDoc.exists()) {
                                                Toast.makeText(getContext(), "Pedido já enviado!", Toast.LENGTH_SHORT).show();
                                                return;
                                            }

                                            // Envia o pedido para a coleção do DESTINATÁRIO
                                            db.collection("usuarios")
                                                    .document(destino.id)
                                                    .collection("pedidos")
                                                    .document(userId)
                                                    .set(eu)
                                                    .addOnSuccessListener(unused -> {
                                                            Toast.makeText(getContext(), "Pedido enviado para " + destino.nome + "!", Toast.LENGTH_SHORT).show();
                                                            NotificacaoHelper.criar(
                                                                    destino.id, Notificacao.TIPO_PEDIDO_AMIZADE,
                                                                    userId, meuNome, minhaFoto,
                                                                    userId, "enviou um pedido de amizade");
                                                    })
                                                    .addOnFailureListener(e ->
                                                            Toast.makeText(getContext(), "Erro ao enviar pedido", Toast.LENGTH_SHORT).show()
                                                    );
                                        });
                            });
                });
    }
}
