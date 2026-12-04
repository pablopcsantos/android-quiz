# ROADMAP — aplicativo Android de questões offline

**Referências:** revisão de dezembro de 2026 do relatório *Quiz Portátil — Relatório de melhorias* e análise do código Android nativo. A numeração A/M/B do relatório é preservada como referência, **mas a arquitetura HTML/file:// não se aplica a este app**.

**Premissas:** o aplicativo continua **100% offline** durante estudo e importação de arquivos locais; bancos JSON são fornecidos pelo usuário; o banco de demonstração existente é preservado; nenhuma sincronização, conta ou telemetria é introduzida. O aplicativo deve poder trabalhar com **qualquer área de conhecimento**.

## Prioridades altas — implementação iniciada

| Origem | Entrega | Critério para considerar validada |
| --- | --- | --- |
| A1 | Histórico individual de cada resposta, com data, modo e tempo | Revisar a mesma questão várias vezes não sobrescreve as tentativas; as respostas anteriores permanecem acessíveis |
| A2 | Estatísticas por assunto e evolução diária | Totais, acertos e tempo médio exibidos e conferidos com o histórico, incluindo assuntos com múltiplos temas |
| A6 | Backup de progresso com mesclagem por identidade de questão | Restaurar mesmo banco, inclusive reordenado, sem excluir o progresso local nem criar duplicata indevida |
| M1 | Revisão espaçada offline | Erros retornam à fila após 1 dia; acertos seguem intervalos crescentes; questões devidas ficam filtráveis |
| M3 | Identidade estável, formatos robustos e anuladas | IDs preservados nas exportações; bancos legados importam; questões anuladas são armazenadas sem gabarito inventado e excluídas da pontuação |
| Segurança | Preservação de bancos ao sair e migrar | Migração SQLite somente aditiva, carregamento explícito, alerta de catálogo inesperadamente vazio, teste de sair/voltar com cinco bancos |

**Status:** códigos e testes unitários desta fase foram introduzidos. **O teste em aparelho real e o cenário de cinco bancos não devem ser considerados aprovados apenas pelo build do CI.** A causa original do desaparecimento relatado ainda precisa ser investigada com informações do dispositivo caso volte a ocorrer.

## Prioridades médias — backlog aprovado como proposta, ainda não implementado

| Ordem | Item | Escopo sugerido | Dependências / aceite |
| --- | --- | --- | --- |
| 1 | **A3 — Cadernos e filtros salvos** | Criar cadernos de questões com seleção manual, filtros nomeados (por tema, erradas, favoritas e revisões vencidas) e opção de organizar sem duplicar a questão | IDs estáveis; cadernos preservados em backup e não modificam bancos originais |
| 2 | **B1 — Autopercepção e anotações** | Registrar "sabia", "tinha dúvida" e "chutei", mais anotação particular vinculada à questão | Histórico individual; comentários do banco continuam distintos de notas pessoais; dados offline |
| 3 | **M2 — Metas e constância** | Meta diária/semanal, calendário de atividade e sequência de dias, sem punição por ausência | Histórico por data; metas locais e opcionais, sem notificações compulsivas |
| 4 | **M5 — Acessibilidade e usabilidade** | Revisar áreas de toque, leitores de tela, contraste, escalonamento de fonte, foco, navegação e estados de carregamento/erro | Testes com TalkBack e aparelhos compactos/grandes; nenhuma ação destrutiva vinculada ao botão Voltar |
| 5 | **B3 — Pontuação configurável** | Modos de correção: acerto simples, pontuação negativa, anuladas e nota de corte | Regras por simulado explícitas; cálculo auditável; método de pontuação não muda gabaritos |
| 6 | **M4 — Armazenamento e desempenho** | Revisar índices SQLite, limites de histórico, importações grandes, imagens Base64 e consumo de memória | Medir tempo/RAM com bancos grandes; sem descartar questões para economizar espaço |
| 7 | **A5 — Refinamentos do simulado** | Cartão-resposta mais completo, tempo por questão e revisão guiada das erradas sem revelar comentários antes da entrega | Histórico individual e novas regras de pontuação; teste de interrupções do Android |

## Não priorizar nesta fase

- **B2 — Exportação para Anki/CSV**: pode ser retomada quando os cadernos e identidades estiverem estabilizados.
- **B4 — Distribuição em HTML único**: fora do escopo do aplicativo **Android nativo**.
- Rankings públicos, conta, sincronização automática, banco hospedado e comentários da comunidade: contrariam o objetivo de independência de Internet e não fazem parte da proposta atual.

## Regras de compatibilidade

1. Toda migração do SQLite deve **preservar as tabelas e dados preexistentes**.
2. Os bancos antigos sem ID e com `gabarito` textual ou `comentario` opcional continuarão importáveis.
3. Questões anuladas devem ser preservadas sem fabricar resposta, excluídas de simulações pontuadas.
4. Backups de versões anteriores continuam restauráveis.
5. Não empacotar bancos adicionais no APK; manter o banco de exemplo mesmo após a adoção do nome PocketQuiz, até eventual mudança de demonstração previamente aprovada.
6. Alterar o nome do aplicativo, seu `applicationId`, assinatura ou canal de distribuição **exige plano de migração de dados**. Mudar o `applicationId` cria outra instalação e pode fazer o usuário pensar que perdeu seus bancos.

## Validação de cada versão

- `gradle :app:testDebugUnitTest :app:assembleDebug` aprovado no CI.
- Teste manual Android 8+ e Android atual: importar cinco bancos, navegar, responder, sair com Voltar, abrir novamente, reiniciar o aparelho, verificar persistência.
- Teste de restauração repetida, banco idêntico reordenado, banco com nome diferente, duplicações de pergunta e divergência de gabarito.
- Atualização do APK usando a **mesma assinatura**, sem desinstalar o app e sem limpar dados.
- Não considerar resolvido o incidente de desaparecimento sem teste reprodutível em aparelho real.

## Identidade visual e terminologia

**PocketQuiz** é o nome adotado para o aplicativo, com posicionamento genérico para diferentes áreas do conhecimento. O nome mostrado ao usuário, os READMEs e o artefato de compilação foram atualizados. **O `applicationId` `br.com.androidquiz`, os pacotes Kotlin, o SQLite `android_quiz.db` e o identificador dos backups anteriores permanecem inalterados para proteger os dados existentes.** Qualquer migração futura desses identificadores exigirá estratégia específica de preservação de dados. Os bancos de exemplo foram mantidos.
