package com.example.idle.ui.chat;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.idle.R;
import com.example.idle.dados.modelo.conversa;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.*;

public class ListaChatsFragment extends Fragment {

    private RecyclerView recyclerAmigos, recyclerGrupos, recyclerTimes;
    private TextView     labelAmigos, labelGrupos, labelTimes;

    private List<conversa> listaAmigos = new ArrayList<>();
    private List<conversa> listaGrupos = new ArrayList<>();
    private List<conversa> listaTimes  = new ArrayList<>();

    private AdaptadorChats adapterAmigos, adapterGrupos, adapterTimes;

    private FirebaseFirestore      db;
    private String                 userId;
    private boolean                abriuChat = false;
    private ListenerRegistration   listener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_lista_chats, container, false);

        recyclerAmigos = view.findViewById(R.id.recyclerChatsAmigos);
        recyclerGrupos = view.findViewById(R.id.recyclerChatsGrupos);
        recyclerTimes  = view.findViewById(R.id.recyclerChatsTimes);
        labelAmigos    = view.findViewById(R.id.labelAmigos);
        labelGrupos    = view.findViewById(R.id.labelGrupos);
        labelTimes     = view.findViewById(R.id.labelTimes);

        recyclerAmigos.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerGrupos.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerTimes .setLayoutManager(new LinearLayoutManager(getContext()));

        db     = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        adapterAmigos = new AdaptadorChats(listaAmigos, c -> abrirChat(c));
        adapterGrupos = new AdaptadorChats(listaGrupos, c -> abrirChat(c));
        adapterTimes  = new AdaptadorChats(listaTimes,  c -> abrirChat(c));

        recyclerAmigos.setAdapter(adapterAmigos);
        recyclerGrupos.setAdapter(adapterGrupos);
        recyclerTimes .setAdapter(adapterTimes);

        FloatingActionButton fab = view.findViewById(R.id.fabNovaConversa);
        fab.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.nav_host, new NovaConversaFragment())
                        .addToBackStack(null)
                        .commit());

        carregarConversas();
        return view;
    }

    private void carregarConversas() {

        listener = db.collection("conversas")
                .whereArrayContains("participantes", userId)
                .addSnapshotListener((value, error) -> {

                    if (value == null || abriuChat) return;

                    listaAmigos.clear();
                    listaGrupos.clear();
                    listaTimes .clear();

                    for (DocumentSnapshot doc : value.getDocuments()) {

                        conversa c = doc.toObject(conversa.class);
                        if (c == null) continue;
                        c.id = doc.getId();

                        // Ignora conversas excluídas pelo usuário
                        List<String> excluiram = (List<String>) doc.get("excluiram");
                        if (excluiram != null && excluiram.contains(userId)) continue;

                        String nomeGrupo = c.nomeGrupo;
                        String equipeId  = doc.getString("equipeId");

                        boolean isTime  = equipeId != null && !equipeId.isEmpty();
                        boolean isGrupo = !isTime
                                && nomeGrupo != null
                                && !nomeGrupo.isEmpty()
                                && !nomeGrupo.equals("Chat");

                        if (isTime)       listaTimes .add(c);
                        else if (isGrupo) listaGrupos.add(c);
                        else              listaAmigos.add(c);
                    }

                    Comparator<conversa> porRecente = (a, b) -> Long.compare(b.timestamp, a.timestamp);
                    listaAmigos.sort(porRecente);
                    listaGrupos.sort(porRecente);
                    listaTimes .sort(porRecente);

                    setSecaoVisivel(labelAmigos, recyclerAmigos, listaAmigos, adapterAmigos);
                    setSecaoVisivel(labelGrupos, recyclerGrupos, listaGrupos, adapterGrupos);
                    setSecaoVisivel(labelTimes,  recyclerTimes,  listaTimes,  adapterTimes);
                });
    }

    private void setSecaoVisivel(TextView label, RecyclerView rv,
                                  List<conversa> lista, AdaptadorChats adapter) {
        boolean vazio = lista.isEmpty();
        label.setVisibility(vazio ? View.GONE : View.VISIBLE);
        rv   .setVisibility(vazio ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private void abrirChat(conversa c) {
        if (c == null || c.id == null) return;
        abriuChat = true;

        Bundle args = new Bundle();
        args.putString("conversaId", c.id);

        ChatFragment chat = new ChatFragment();
        chat.setArguments(args);

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, chat)
                .addToBackStack(null)
                .commit();
    }

    @Override public void onResume()      { super.onResume(); abriuChat = false; }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
    }
}
