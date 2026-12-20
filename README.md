# Minuet

Gerencie seu repertório musical com cifras, tonalidades e set-lists — direto no Android.

---

## Sobre

O Minuet é um aplicativo Android voltado para músicos que precisam organizar seu repertório de forma prática: cadastrar músicas com cifras, controlar tonalidades e montar set-lists para apresentações.

O app é projetado como **smartphone-first**, com suporte a layout adaptativo para tablets via `ListDetailPaneScaffold`, permitindo visualizar lista e detalhe lado a lado em telas maiores.

---

## Funcionalidades

### Conta
- **Login com e-mail e senha** — obrigatório no primeiro uso; a sessão fica salva e funciona offline. Não há cadastro no app, e a senha pode ser redefinida por e-mail
- Músicas e set-lists ficam no Cloud Firestore, separados por conta; o app funciona offline e sincroniza quando há rede
- O ajuste de tom é pessoal de cada usuário

### Repertório
- **Lista de músicas** — visualize todo o repertório com título, artista, tonalidade e andamento
- **Criação e edição de música** — cadastre título, artista, tonalidade original e a cifra em texto simples; ao colar uma cifra, o tom, o título e o artista são identificados pelo cabeçalho
- **Visualização de cifra** — cifra em tela cheia com acordes realçados, transposição de tom, zoom e duas colunas quando couber
- Ações destrutivas (excluir música) exibem confirmação modal antes de prosseguir

### Set-Lists
- **Lista de set-lists** — visualize todos os set-lists com título e tags
- **Criação e edição de set-list** — monte a ordem das músicas com suporte a drag-and-drop
- **Marcador por música** — identifique opcionalmente cada música do set-list (ex.: "Entrada", "Salmo do dia"), com sugestões dos marcadores já usados
- **Apresentação de set-list** — capa com as músicas e seus marcadores, uma tela por música e tela final; toque nas laterais para voltar e avançar, com a tela sempre ligada
- Ações destrutivas (excluir set-list) exibem confirmação modal antes de prosseguir

---

## Modelo de Dados

### Song

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `String` (UUID) | Identificador único |
| `createdAt` | `Long` (timestamp) | Data de criação |
| `title` | `String` | Título da música |
| `artist` | `String` | Artista ou banda |
| `key` | `String?` | Tonalidade original (ex: `"C"`, `"G#"`) |
| `tonalAdjustment` | `Int` (0–11) | Semitons transpostos em relação à tonalidade original |
| `content` | `String` | Conteúdo da cifra em texto simples |

### SetList

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `String` (UUID) | Identificador único |
| `title` | `String` | Título do set-list |
| `tags` | `List<String>` | Categorias ou etiquetas |
| `createdAt` | `Long` (timestamp) | Data de criação |
| `orderedSongIds` | `List<String>` | IDs das músicas em ordem de apresentação |
| `songLabels` | `Map<String, String>` | Marcador opcional de cada música, por ID |

---

## Configuração do Firebase

O build precisa de `app/google-services.json`, que não é versionado.

1. No [console do Firebase](https://console.firebase.google.com), crie um projeto (ou abra o existente) e adicione um app Android com o package `com.dosei.music.repertoire`.
2. Em Authentication → Sign-in method, ative o provedor **Email/Password**.
3. Baixe o `google-services.json` e salve em `app/`.
4. Crie as contas em Authentication → Users → **Add user**.
5. Em Authentication → Settings → User actions, desmarque **Enable create (sign-up)**, para que ninguém crie contas pela API.

---

## Configuração do Firestore

1. No console, abra **Firestore Database** → **Create database**: edição Standard, ID `(default)`, local `southamerica-east1`, modo Production.
2. Na aba **Rules**, cole o conteúdo de [`firestore.rules`](firestore.rules) e publique. Repita sempre que o arquivo mudar.

Estrutura: `songs/{id}` e `setlists/{id}` (com `ownerId` e `memberIds`, prontos para compartilhamento) e `users/{uid}/songPrefs/{songId}` (ajuste de tom).

---

## Tech Stack e Arquitetura

### Plataforma
- **Linguagem**: Kotlin
- **UI**: Jetpack Compose + Material3
- **Layout adaptativo**: `ListDetailPaneScaffold` para suporte a tablets
- **Armazenamento**: Cloud Firestore, com cache local persistente
- **Injeção de dependência**: Hilt
- **Navegação**: Navigation Compose
- **Assíncrono**: Coroutines + Flow

### Arquitetura
Segue **Clean Architecture** com **MVVM** na camada de apresentação:

```
app/
└── src/main/java/com/dosei/music/repertoire/
    ├── data/    # Repositórios, fontes de dados do Firestore
    ├── domain/  # Entidades, use cases, interfaces de repositório (puro Kotlin)
    ├── ui/      # Screens, ViewModels, Composables, navegação
    └── di/      # Módulos Hilt
```

A camada `domain` não possui dependências Android. A abstração dos repositórios prepara o app do Firestore.

### Cifras
- Formato **texto simples**: acordes e letra digitados livremente pelo usuário, sem marcação ou parsing especial

---

## Roadmap

- [x] Sincronização na nuvem via Firebase Firestore
- [x] Autenticação de usuário (Firebase Auth)
- [ ] Compartilhamento de músicas e set-lists
- [ ] Modo de apresentação (tela cheia, auto-scroll)
- [ ] Suporte a múltiplos instrumentos / afinações alternativas
- [ ] Exportação de set-list em PDF
