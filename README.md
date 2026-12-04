# Android Quiz — residência médica (Android, offline)

Aplicativo Android nativo em **Kotlin + Jetpack Compose**, criado para resolver questões objetivas de provas de residência médica **sem conta, anúncios, servidor ou acesso à Internet**. Código-base da versão de desenvolvimento 0.1.0.

## Recursos implementados

- Importação de arquivos locais **JSON** pelo seletor de arquivos do Android (Storage Access Framework).
- Leitura do formato legado HRPP e de variações comuns documentadas em [FORMATO-DE-BANCOS.md](docs/FORMATO-DE-BANCOS.md).
- Múltiplos bancos independentes; importação atômica, com validação prévia.
- Questões com 2 a 10 alternativas, identificadas por tema e número.
- Imagens incorporadas em JPEG/PNG/WebP Base64, mesmo no modo avião.
- Filtro por tema; opção de embaralhar questões; revisão de questões respondidas incorretamente.
- Correção por questão, gabarito e comentários quando presentes no banco.
- Armazenamento SQLite local das provas e do histórico de acertos/erros.
- Exclusão de banco com confirmação; suporte automático ao tema claro/escuro do sistema.

## Como compilar

1. Abra este repositório com **Android Studio** que suporte Android Gradle Plugin 8.13.0, Kotlin 2.1.0 e JDK 17.
2. Sincronize o Gradle (é necessário acesso à Internet apenas para baixar o SDK e as dependências **durante o desenvolvimento**, não para usar o APK).
3. Execute a configuração **app** em emulador Android 8.0+ ou dispositivo físico.
4. Como alternativa, instale Gradle 8.13 e execute `gradle :app:assembleDebug`.
5. O workflow **Android debug APK** no GitHub Actions tenta compilar e publica o APK de debug como artefato quando a compilação termina com sucesso. **Até a confirmação de uma execução bem-sucedida, não se deve tratar o APK como testado.**

> O projeto não contém os scripts `gradlew` nem o JAR wrapper. Use o Gradle instalado pelo Android Studio ou a versão especificada no workflow. Não há APK anexado neste README.

## Como testar

1. Copie [samples/exemplo-ficticio.json](samples/exemplo-ficticio.json) para o aparelho, ou utilize o `HRPP-2024.json` disponibilizado separadamente pelo titular do banco.
2. Abra o aplicativo e toque em **Importar banco JSON do dispositivo**.
3. Selecione o JSON; a tela deverá confirmar a contagem de questões importadas.
4. Abra o banco, selecione um **tema**, toque em **Começar estudo**, escolha uma alternativa e pressione **Confirmar resposta**.
5. Confira o gabarito, avance e conclua. Reabra o banco para verificar o histórico persistente.
6. Habilite **Revisar apenas questões erradas** para testar a seleção; desligue a rede do aparelho para confirmar que tudo funciona offline.
7. Teste um JSON inválido: o aplicativo deverá rejeitar a importação sem criar banco parcial.
8. Exclua o banco de teste e verifique sua remoção.

## Decisões de arquitetura

- Código novo, deliberadamente **não derivado do código GPL-3.0 do Nazo**, que serviu como referência arquitetural para Android/Compose, sessões e histórico. Não foram copiados arquivos de implementação do Nazo.
- O repositório original Nazo está licenciado sob **GPL-3.0**. Copiar componentes dele exigiria examinar e cumprir os termos aplicáveis de distribuição e licença.
- O exemplo HRPP-2024 analisado contém **50 questões**, 5 alternativas por questão e **3 questões com imagens Base64**. A prova real **não foi republicada no repositório público** porque a autorização de redistribuição do texto e das imagens não foi verificada.
- O aplicativo pode receber bancos já baixados da Internet, mas **não pesquisa nem baixa conteúdo**: isso é intencional para a operação offline.

## Próximas etapas

- Validar a compilação e o uso em dispositivo Android; corrigir o que os testes revelarem.
- Melhorar fluxo de revisão, simulados cronometrados, paginação, estatísticas por especialidade, favoritos, backup/exportação.
- Criar adaptadores configuráveis de formatos adicionais (CSV, ZIP com imagens, outros JSON), detecção de duplicatas e identificação de versão de cada banco.
- Tratar importações grandes por streaming e processamento em segundo plano, com limites de memória e proteção contra arquivos maliciosos.
- Auditoria editorial de gabaritos e atribuição de fontes, sem assumir que bancos externos sejam corretos.

O aplicativo não substitui orientação médica nem valida automaticamente informações clínicas presentes nos bancos importados.
