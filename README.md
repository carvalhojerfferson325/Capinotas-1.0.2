# Capinotas — Android nativo

Projeto Android em Kotlin + Jetpack Compose. Não usa HTML, CSS nem WebView.

## Visual e ilustrações
- Interface estilizada com Compose (cores, gradientes, superfícies, bordas arredondadas e espaçamento), que cumpre o papel visual que o CSS teria numa aplicação web.
- Ilustrações vetoriais Android em `app/src/main/res/drawable/` (`ic_capybara.xml` e `ic_minecraft_grass.xml`). São VectorDrawables nativos, vetoriais e escaláveis, adequados ao Android; não são SVGs renderizados por navegador.

## Easter eggs
No editor de notas, digite `~capivara~` ou `~minecraft~` (não diferencia maiúsculas/minúsculas). O app mostra os adesivos correspondentes na área de prévia. O texto digitado permanece na nota.

## Compilar pelo GitHub
1. Envie o conteúdo desta pasta para um repositório GitHub.
2. Use a branch `main`.
3. Abra **Actions** e execute **Build Capinotas APK** (ou faça um push em `main`).
4. Ao terminar, baixe o artefato `Capinotas-debug-apk` na execução do workflow.

O workflow usa Java 17, Gradle 8.9 e Android SDK 35.
