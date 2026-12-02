# Quick Notes

Aplicativo Android de **anotações rápidas**. Resolve o problema de perder uma ideia enquanto ela ainda não tem lugar certo: a nota é salva em poucos toques (texto ou voz) numa **Inbox**, e a organização (tags, pastas, links entre notas) fica para depois.

> Capturar primeiro. Organizar depois.

## Status

- **Em desenvolvimento**, versão `0.1.0` (`app/build.gradle.kts`).
- Sem badges: o repositório não tem CI, publicação em loja nem arquivo de licença.

## Funcionalidades

**Captura**
- Criação de notas de texto pelo app.
- Widget na tela inicial (Jetpack Glance) com entrada de texto, gravação de voz, acesso à Inbox e lista de notas recentes.
- Captura por texto e por voz em sobreposição (overlay) sobre outros apps; exige permissão de sobreposição, guiada por onboarding.
- Voz via `SpeechRecognizer` do Android, com três comportamentos configuráveis em Ajustes: salvar automaticamente, revisar antes de salvar ou continuar editando.

**Organização**
- **Inbox** com notas ainda não organizadas.
- **Tags** (uma nota pode ter várias).
- **Pastas** hierárquicas (cada pasta pode ter uma pasta-pai).
- **Favoritos** e **Arquivados** (arquivar não exclui).
- **Busca** por título, conteúdo, tags e pastas.
- Ações em lote: favoritar, arquivar/desarquivar, excluir (com desfazer) e mover para pasta.

**Links entre notas**
- Escreva `[[Título da nota]]` no conteúdo ou use o botão **Ligar nota** no editor. A correspondência ignora maiúsculas/minúsculas e espaços nas pontas.
- Link para nota inexistente vira **fantasma**; criar a nota com esse título resolve o link.
- Renomear uma nota reescreve `[[Título Antigo]]` em todas as notas que a referenciam. Renomear para um título já existente transforma os links em fantasmas.
- Excluir uma nota transforma os links recebidos em fantasmas. Desfazer a exclusão reinsere a nota com o mesmo id e religa esses fantasmas.
- O editor mostra a seção **Ligações** (backlinks e links de saída). Fantasmas são anunciados como "nota fantasma"; tocar neles abre uma nota nova com o título preenchido.

**Grafo**
- Aba **Grafo** com notas, tags e fantasmas. Arrastar move a vista, pinça dá zoom, tocar numa tag filtra o grafo (tocar de novo limpa).
- Nós sem semântica individual para o TalkBack, que lê "Grafo com N nós".

**Seleção em lote**
- Toque longo numa nota das listas ativa a multi-seleção; ações em lote disponíveis na barra de seleção.

**Acessibilidade**
- Alvos de toque de pelo menos 48dp nas linhas de ligação do editor; fantasmas anunciados como "nota fantasma".

**Limites conhecidos**
- O grafo usa simulação O(n²) e fica lento acima de ~300 nós (notas + tags + fantasmas). Evolução prevista: Barnes-Hut.

**Roadmap (ainda não implementado)**
- Compartilhamento de conteúdo para o app (`captureSource` `SHARE`).
- Anexos.
- Histórico de edição.
- Backup, importação e exportação.
- Sincronização opcional entre dispositivos.

## Demonstração

Sem screenshots ou GIFs no repositório.

## Tecnologias

- **Linguagem:** Kotlin 1.9.24, JVM target 17.
- **UI:** Jetpack Compose (BOM 2024.09.00, Material 3), Navigation Compose 2.7.7, Lifecycle 2.8.4.
- **Widget:** Jetpack Glance 1.1.0 (`glance-appwidget`, `glance-material3`).
- **Persistência:** Room 2.6.1 (com `kapt`), DataStore Preferences 1.1.1.
- **Voz:** `SpeechRecognizer` do Android.
- **Build:** Android Gradle Plugin 8.5.2, Gradle 8.7 (wrapper).
- **Testes:** JUnit 4.13.2, kotlinx-coroutines-test 1.8.1, AndroidX Test, Espresso 3.6.1, Compose UI test, Room testing.

## Pré-requisitos e Instalação

**Pré-requisitos**
- JDK 17 (o projeto compila com `sourceCompatibility`/`jvmTarget` 17). Android Studio já traz um JDK compatível.
- Android SDK com `compileSdk` 34.
- Dispositivo ou emulador com Android 8.0 (API 26) ou superior (`minSdk` 26; `targetSdk` 34).

**Passos**

```bash
git clone <url-do-repositorio>
cd FastNote
./gradlew assembleDebug        # gera o APK de debug em app/build/outputs/apk/debug/
./gradlew installDebug         # instala no dispositivo ou emulador conectado
```

No Windows, use `gradlew.bat` no lugar de `./gradlew`.

## Como Usar

1. Abra o app. A tela inicial é a **Inbox**.
2. Para capturar, use o botão de nova nota ou o widget na tela inicial. Se usar voz pela primeira vez, conceda o microfone e a permissão de sobreposição quando o onboarding pedir.
3. Organize depois: adicione tags e pastas, favorite ou arquive notas.
4. Para relacionar notas, escreva `[[Título]]` no texto ou use **Ligar nota**. Veja as conexões na seção **Ligações** do editor ou na aba **Grafo**.

**Testes**

```bash
./gradlew test                       # testes unitários (JVM)
./gradlew connectedDebugAndroidTest  # testes instrumentados (exige dispositivo ou emulador)
```

Variáveis de ambiente: nenhuma necessária.

## Contribuição

O fluxo está descrito em `CONTRIBUTING.md`:

- Branches: `main` (estável), `develop` (integração), `feature/<nome>` e `fix/<nome>` saem de `develop`; `release/<versao>` e `hotfix/<nome>` seguem o fluxo descrito no arquivo.
- Commits no formato `tipo[nome-da-branch]: descrição curta`, com tipos `feature`, `fix`, `chore`, `docs` e `refactor`. Exemplo: `feature[quick-capture-widget]: adiciona overlay de captura de texto`.

## Licença e Autor

- **Licença:** não definida (não há arquivo `LICENSE` no repositório).
- **Autor:** Gabriel (`Foka4a`).
