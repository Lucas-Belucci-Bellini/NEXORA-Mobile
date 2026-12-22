# NEXORA-Mobile

Sistema operacional de celular NEXORA. O projeto está no começo: hoje existe só a
**tela inicial (launcher)**, que roda como app em um celular Android comum. Ainda não
há imagem do sistema.

## O que o launcher faz

- Relógio e data, no idioma e no formato do aparelho.
- Até 5 apps fixados: toque e segure um app para fixar ou remover.
- Lista de todos os apps, com busca que ignora acentos.
- Deslizar para cima ou tocar em **Todos os apps** abre a lista.
- Não pede nenhuma permissão e não acessa a internet.

Ainda não faz: widgets, pastas, notificações e apps do perfil de trabalho. As cores e o
ícone são provisórios.

## Compilar e testar

Requer JDK 17 ou mais novo e o Android SDK. O Android Studio instala os dois.

```sh
./gradlew testDebugUnitTest      # testes sem aparelho
./gradlew installDebug           # instala no celular ligado por cabo ou no emulador
```

Funciona do Android 8 (API 26) em diante. Para voltar à tela inicial antiga, escolha
outra em Configurações > Apps > Apps padrão, ou desinstale o NEXORA.

O workflow [`android.yml`](.github/workflows/android.yml) compila o APK, roda os testes e
abre o launcher em um emulador a cada pull request.
