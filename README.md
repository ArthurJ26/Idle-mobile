# idle.

Aplicativo Android para jogadores encontrarem parceiros, formarem equipes e conversarem, tudo em um só lugar. Desenvolvido como Trabalho de Conclusão de Curso (TCC).

## Funcionalidades

- **Autenticação:** cadastro e login com e-mail e senha (Firebase Auth)
- **Perfil do jogador:** foto, jogos, plataformas e integração com perfil Steam (biblioteca e conquistas)
- **Matchmaking:** busca de jogadores e equipes por jogo, com convites e pedidos de entrada
- **Equipes:** criação de times, vários times por perfil e chat de equipe criado automaticamente
- **Chat:** conversas diretas e de equipe, com status de presença (online, não perturbe, online recentemente, offline há X)
- **Comunidade:** publicações, curtidas, comentários e avaliações de jogadores
- **Amizades:** pedidos, aceite e lista de amigos
- **Notificações:** curtidas, comentários, amizades e convites de equipe, com contador de não lidas
- **Denúncias e moderação:** denúncia de publicações; contas suspensas ou banidas são bloqueadas no app
- **Catálogo de jogos:** busca de jogos pela API do IGDB
- **Promoções:** ofertas de jogos (CheapShark) com conversão de moeda
- **Notícias:** notícias sobre jogos (NewsAPI)

## Tecnologias

- Java, Android SDK (minSdk 23, compileSdk 36), Gradle 8.13
- Firebase: Authentication, Cloud Firestore, Realtime Database (presença) e Storage
- Retrofit, Gson e OkHttp
- Glide
- APIs externas: IGDB (Twitch), Steam Web API, CheapShark, NewsAPI e ExchangeRate-API

## Como executar

1. Clone o repositório.
2. Crie um projeto no [Firebase](https://console.firebase.google.com), registre o app com o pacote `com.example.idle`, ative Authentication (e-mail/senha), Firestore e Realtime Database. Baixe o `google-services.json` e coloque em `app/` (modelo em `app/google-services.json.example`).
3. Copie `local.properties.example` para `local.properties` e preencha:

   | Chave | Onde obter |
   |---|---|
   | `sdk.dir` | caminho do Android SDK |
   | `IGDB_CLIENT_ID`, `IGDB_CLIENT_SECRET` | [Twitch Developer Console](https://dev.twitch.tv/console) |
   | `STEAM_API_KEY` | [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey) |
   | `NEWS_API_KEY` | [newsapi.org](https://newsapi.org) |
   | `EXCHANGE_RATE_API_KEY` | [exchangerate-api.com](https://www.exchangerate-api.com) |

   A CheapShark não exige chave.
4. Abra no Android Studio, use JDK 17–21 no Gradle e sincronize o projeto.
5. Execute em um emulador ou dispositivo.

> `google-services.json` e `local.properties` estão no `.gitignore`. Nunca os envie ao repositório. Sem as chaves o app compila, mas os recursos que dependem delas não funcionam.

## Estrutura

```
app/src/main/java/com/example/idle/
├── dados/        # modelos, repositórios e clientes das APIs
├── ui/           # telas (autenticação, perfil, comunidade, chat, matchmaking, jogos, notícias, promoções...)
├── utils/        # presença, notificações, equipes, status de conta
└── viewmodel/
```

## Painel administrativo

A moderação (denúncias, advertências, suspensões e banimentos) e as métricas de uso são feitas por um painel web separado, em PHP com Firebase, mantido fora deste repositório.

## Autor

Arthur, projeto de TCC.
