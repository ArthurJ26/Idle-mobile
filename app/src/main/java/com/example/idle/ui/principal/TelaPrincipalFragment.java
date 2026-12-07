package com.example.idle.ui.principal;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.example.idle.MainActivity;
import com.example.idle.R;
import com.example.idle.ui.comunidade.ComunidadeFragment;
import com.example.idle.ui.noticias.NoticiasFragment;
import com.example.idle.ui.perfil.MeuPerfilFragment;
import com.example.idle.ui.promocoes.PromocoesFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class TelaPrincipalFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tela_principal, container, false);

        if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).setNavVisible(true);

        // Nome do usuário no topo
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            FirebaseFirestore.getInstance()
                    .collection("usuarios").document(uid).get()
                    .addOnSuccessListener(doc -> {
                        String nome = doc.getString("nome");
                        TextView tv = view.findViewById(R.id.textNomeUsuario);
                        if (tv != null && nome != null) tv.setText(nome);
                    });
        }

        // Cards de acesso rápido
        view.findViewById(R.id.cardNoticias)
                .setOnClickListener(v -> navegar(new NoticiasFragment()));
        view.findViewById(R.id.cardPromocoes)
                .setOnClickListener(v -> navegar(new PromocoesFragment()));
        view.findViewById(R.id.cardPerfil)
                .setOnClickListener(v -> navegar(new MeuPerfilFragment()));
        view.findViewById(R.id.cardComunidade)
                .setOnClickListener(v -> navegar(new ComunidadeFragment()));

        return view;
    }

    private void navegar(Fragment frag) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, frag)
                .addToBackStack(null)
                .commit();
    }
}
