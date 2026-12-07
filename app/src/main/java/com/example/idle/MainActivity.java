package com.example.idle;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.idle.utils.PresenceManager;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

// packages CORRETOS baseados na estrutura real do projeto
import com.example.idle.ui.autenticacao.LoginFragment;
import com.example.idle.ui.chat.ListaChatsFragment;
import com.example.idle.ui.comunidade.ComunidadeFragment;
import com.example.idle.ui.jogos.ListaJogosFragment;
import com.example.idle.ui.matchmaking.JogadoresFragment;
import com.example.idle.ui.noticias.NoticiasFragment;
import com.example.idle.ui.perfil.AdicionarAmigoFragment;   // ui.perfil (não ui.amigos)
import com.example.idle.ui.perfil.MeuPerfilFragment;
import com.example.idle.ui.notificacoes.NotificacoesFragment;
import com.example.idle.ui.principal.TelaPrincipalFragment;
import com.example.idle.ui.promocoes.PromocoesFragment;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout         drawerLayout;
    private Toolbar              toolbar;
    private BottomNavigationView bottomNav;
    private NavigationView       navView;
    private ImageView            imgPerfilTopo;
    private View                 toolbarDivider;
    private ImageButton          btnNotificacoes;
    private TextView             textBadgeNotificacoes;
    private ListenerRegistration notificacoesListener;
    // Últimos valores carregados do perfil (para reaplicar ao mostrar nav)
    private String ultimoNome  = null;
    private Bitmap ultimaFoto  = null;

    private FirebaseAuth         auth;
    private FirebaseFirestore    db;
    private ListenerRegistration headerListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        drawerLayout   = findViewById(R.id.drawerLayout);
        toolbar        = findViewById(R.id.toolbar);
        bottomNav      = findViewById(R.id.bottomNav);
        navView        = findViewById(R.id.navView);
        imgPerfilTopo  = findViewById(R.id.imgPerfilTopo);
        toolbarDivider = findViewById(R.id.toolbarDivider);
        btnNotificacoes        = findViewById(R.id.btnNotificacoes);
        textBadgeNotificacoes  = findViewById(R.id.textBadgeNotificacoes);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null)
            getSupportActionBar().setDisplayShowTitleEnabled(false);

        // Hamburger toggle
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.app_name, R.string.app_name);
        toggle.getDrawerArrowDrawable()
              .setColor(getResources().getColor(R.color.steam_text_primary, getTheme()));
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // Barra inferior
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home)       { navegar(new TelaPrincipalFragment()); return true; }
            if (id == R.id.nav_chat)       { navegar(new ListaChatsFragment());    return true; }
            if (id == R.id.nav_jogos)      { navegar(new ListaJogosFragment());    return true; }
            if (id == R.id.nav_match)      { navegar(new JogadoresFragment());     return true; }
            if (id == R.id.nav_comunidade) { navegar(new ComunidadeFragment());    return true; }
            return false;
        });

        // Drawer lateral
        navView.setNavigationItemSelectedListener(item -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            if (id == R.id.menu_perfil)    navegar(new MeuPerfilFragment());
            if (id == R.id.menu_amigo)     navegar(new AdicionarAmigoFragment());
            if (id == R.id.menu_noticias)  navegar(new NoticiasFragment());
            if (id == R.id.menu_promocoes) navegar(new PromocoesFragment());
            if (id == R.id.menu_logout)    logout();
            return true;
        });

        // Foto de perfil no topo → abre perfil
        imgPerfilTopo.setOnClickListener(v -> navegar(new MeuPerfilFragment()));

        // Sino de notificações no topo → abre tela de notificações
        btnNotificacoes.setOnClickListener(v -> navegar(new NotificacoesFragment()));

        // Decide qual tela mostrar
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            setNavVisible(true);
            carregarDadosHeader(user.getUid());
            PresenceManager.iniciar(user.getUid()); // ativa presença automática
            escutarNotificacoesNaoLidas(user.getUid());
            navegar(new TelaPrincipalFragment());
        } else {
            setNavVisible(false);
            navegar(new LoginFragment());
        }
    }

    /** Observa em tempo real a quantidade de notificações não lidas e atualiza o badge do sino */
    public void escutarNotificacoesNaoLidas(String uid) {
        if (notificacoesListener != null) notificacoesListener.remove();
        notificacoesListener = db.collection("usuarios").document(uid)
                .collection("notificacoes")
                .whereEqualTo("lida", false)
                .addSnapshotListener((query, error) -> {
                    if (error != null || query == null || textBadgeNotificacoes == null) return;
                    int qtd = query.size();
                    if (qtd > 0) {
                        textBadgeNotificacoes.setVisibility(View.VISIBLE);
                        textBadgeNotificacoes.setText(qtd > 99 ? "99+" : String.valueOf(qtd));
                    } else {
                        textBadgeNotificacoes.setVisibility(View.GONE);
                    }
                });
    }

    /** Mostra ou esconde toolbar + bottomNav (ocultos em Login/Cadastro) */
    public void setNavVisible(boolean visible) {
        int v = visible ? View.VISIBLE : View.GONE;
        toolbar.setVisibility(v);
        toolbarDivider.setVisibility(v);
        bottomNav.setVisibility(v);
        drawerLayout.setDrawerLockMode(visible
                ? DrawerLayout.LOCK_MODE_UNLOCKED
                : DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
        // Reaplicar nome e foto sempre que a nav ficar visível (com pequeno delay
        // para garantir que o NavigationView terminou de montar o header)
        if (visible) {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                if (ultimoNome != null || ultimaFoto != null) aplicarDadosHeader();
                // Se ainda não temos dados, re-busca (ex: primeiro acesso após login)
                else if (auth.getCurrentUser() != null)
                    carregarDadosHeader(auth.getCurrentUser().getUid());
            }, 150);
        }
    }

    /** Carrega nome, e-mail e foto no header do drawer e na toolbar */
    public void carregarDadosHeader(String uid) {
        // Remove o listener da conta anterior (se houver) para não misturar dados
        // de contas diferentes quando o usuário troca de login na mesma sessão do app
        if (headerListener != null) { headerListener.remove(); headerListener = null; }

        // Limpa o cache local imediatamente — evita mostrar dados da conta antiga
        // por uma fração de segundo até o novo snapshot do Firestore chegar
        ultimoNome = null;
        ultimaFoto = null;

        headerListener = db.collection("usuarios").document(uid)
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) return;

                    // Punição aplicada pelo painel admin enquanto o app está aberto
                    String bloqueio = com.example.idle.utils.ContaStatus.motivoBloqueio(doc);
                    if (bloqueio != null) { bloquearConta(bloqueio); return; }

                    String nome  = doc.getString("nome");
                    String email = auth.getCurrentUser() != null
                                   ? auth.getCurrentUser().getEmail() : "";
                    String foto  = doc.getString("foto");

                    ultimoNome = (nome != null && !nome.isEmpty()) ? nome : "Jogador";
                    if (foto != null && !foto.isEmpty()) {
                        Bitmap bmp = base64ToBitmap(foto);
                        if (bmp != null) ultimaFoto = bmp;
                    }
                    aplicarDadosHeader();
                });
    }

    public void navegar(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host, fragment)
                .addToBackStack(null)
                .commit();
    }

    /** Desconecta uma conta suspensa/banida e explica o motivo. */
    private void bloquearConta(String mensagem) {
        logout();
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Acesso bloqueado")
                .setMessage(mensagem)
                .setPositiveButton("OK", null)
                .show();
    }

    private void logout() {
        PresenceManager.parar(); // marca offline e desliga a presença desta conta
        auth.signOut();

        // Limpa completamente os dados da conta que estava logada
        if (headerListener != null) { headerListener.remove(); headerListener = null; }
        if (notificacoesListener != null) { notificacoesListener.remove(); notificacoesListener = null; }
        textBadgeNotificacoes.setVisibility(View.GONE);
        ultimoNome = null;
        ultimaFoto = null;
        imgPerfilTopo.setImageResource(android.R.drawable.sym_def_app_icon);
        try {
            View header = navView.getHeaderView(0);
            ImageView imgDraw = header.findViewById(R.id.drawerImgPerfil);
            if (imgDraw != null) imgDraw.setImageResource(android.R.drawable.sym_def_app_icon);
        } catch (Exception ignored) {}

        setNavVisible(false);
        getSupportFragmentManager().popBackStack(null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        navegar(new LoginFragment());
    }

    // Presença precisa: online só enquanto o app está visível
    @Override
    protected void onStart() {
        super.onStart();
        if (auth.getCurrentUser() != null) {
            PresenceManager.iniciar(auth.getCurrentUser().getUid());
            PresenceManager.marcarOnline();
            com.example.idle.utils.AcessoLogger.registrar(this, auth.getCurrentUser().getUid());
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        PresenceManager.marcarOffline();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }


    /** Aplica nome e foto no toolbar e no drawer header com os dados em cache */
    private void aplicarDadosHeader() {
        try {
            // Toolbar — foto de perfil (ou ícone padrão se a conta não tiver foto)
            if (ultimaFoto != null) imgPerfilTopo.setImageBitmap(ultimaFoto);
            else imgPerfilTopo.setImageResource(android.R.drawable.sym_def_app_icon);

            // Drawer header
            View header   = navView.getHeaderView(0);
            TextView  tvNome  = header.findViewById(R.id.drawerTextNome);
            TextView  tvEmail = header.findViewById(R.id.drawerTextEmail);
            ImageView imgDraw = header.findViewById(R.id.drawerImgPerfil);

            String email = auth.getCurrentUser() != null ? auth.getCurrentUser().getEmail() : "";
            if (tvNome  != null) tvNome.setText(ultimoNome != null ? ultimoNome : "Jogador");
            if (tvEmail != null) tvEmail.setText(email != null ? email : "");

            // Mesma lógica: reseta para o ícone padrão se a conta não tiver foto,
            // em vez de deixar a foto da conta anterior "presa" na view
            if (imgDraw != null) {
                if (ultimaFoto != null) imgDraw.setImageBitmap(ultimaFoto);
                else imgDraw.setImageResource(android.R.drawable.sym_def_app_icon);
            }
        } catch (Exception ignored) {}
    }

    private Bitmap base64ToBitmap(String b64) {
        try { byte[] b = Base64.decode(b64, Base64.DEFAULT);
              return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) { return null; }
    }
}
