# Bancos de questões — importação offline

Esta pasta reúne **15 bancos JSON padronizados** para importação manual no Android Quiz. Os arquivos **não são compilados dentro do APK**. A exceção é o **banco de demonstração HRPP 2024**, já armazenado separadamente em `public/assets/aistudio/` e preservado conforme a configuração existente do aplicativo.

## Como importar

1. Baixe **somente** o arquivo JSON desejado desta pasta para o aparelho Android.
2. No aplicativo, abra **Configurações → Importação → Importar banco JSON do dispositivo**.
3. Escolha o arquivo baixado. As questões, imagens Base64 e comentários opcionais são lidos e armazenados localmente.
4. Depois da importação, é possível estudar e consultar o banco **sem Internet**. Evite importar o mesmo banco repetidamente: o aplicativo ainda não elimina automaticamente duplicatas.

## Bancos disponíveis

| Banco | Questões importáveis | Imagens Base64 | Comentários |
| --- | ---: | ---: | ---: |
| HRPP 2024 | 50 | 3 | 0 |
| HRPP 2025 | 50 | 3 | 0 |
| HRPP 2026 | 50 | 0 | 0 |
| SES-DF 2018 — Neurologia Pediátrica | 117 | 0 | 0 |
| SES-DF 2021 — Neurologia Pediátrica | 120 | 0 | 0 |
| SES-DF 2022 — Neurologia Pediátrica | 119 | 0 | 0 |
| SES-DF 2024 — Neurologia Pediátrica | 99 | 2 | 0 |
| SES-DF 2024 — R+ de Pediatria | 95 | 5 | 0 |
| SES-DF 2025 — R+ de Pediatria | 80 | 0 | 0 |
| SES-DF 2026 — R+ de Pediatria | 73 | 0 | 0 |
| SUS-BA 2022 | 45 | 0 | 0 |
| SUS-BA 2023 | 44 | 0 | 3 |
| SUS-BA 2024 | 45 | 0 | 0 |
| SUS-BA 2025 | 44 | 0 | 1 |
| SUS-BA 2026 | 45 | 0 | 0 |
| **Total importável** | **1.076** | **13** | **4** |

Os valores de imagens são o número de imagens incorporadas, não necessariamente o número de questões distintas com imagens.

## Padronização aplicada

Todos os arquivos importáveis usam um array JSON de questões objetivas com `numero`, `temas`, `tipo`, `pergunta`, `opcoes` e `gabarito`. As imagens originais incorporadas em Base64 foram preservadas no campo `imagens`. O campo **`comentario` é opcional e único por questão**, exibido pelo app após a resposta (ou durante revisão pós-simulado). Os números ausentes nos arquivos originais foram preenchidos sequencialmente, sem mudar a ordem das questões. Gabaritos válidos foram mantidos como fornecidos, sem reinterpretação médica.

**Atenções sobre o conteúdo de origem:**

- **SUS-BA 2023, questão original nº 31:** a banca marcou a questão como **anulada** (sem alternativa válida). Para não inventar resposta nem quebrar o importador, essa questão foi separada em [`anuladas/SUS-BA-2023.json`](anuladas/SUS-BA-2023.json). Esse arquivo de arquivo histórico **não deve ser importado como banco**. As 44 demais questões permanecem no arquivo principal, com a numeração original para permitir comparação.
- **HRPP 2025:** as 50 perguntas, alternativas, gabaritos e imagens recebidas são **idênticas às do HRPP 2024**; apenas os metadados de identificação/temas do ano diferem. Os dois bancos foram mantidos fielmente aos anexos, mas a origem do conteúdo de 2025 merece conferência.
- **SUS-BA 2023 e 2025:** observações fornecidas em `informacoesComplementares` foram transformadas em texto simples no campo `comentario`, removendo apenas marcas HTML de apresentação. Observações sobre imagens ausentes e sobre possíveis divergências de gabarito foram preservadas.
- Algumas questões dos bancos de origem mencionam imagens que **não vieram incorporadas** nos arquivos. Não foram inventadas imagens nem baixadas automaticamente da Internet.
- A validação aqui é **estrutural**, não uma auditoria de autenticidade das provas, precisão clínica ou gabaritos oficiais. A utilização e redistribuição desses materiais dependem dos direitos de seus respectivos titulares.

O formato detalhado de importação está descrito em [`docs/FORMATO-DE-BANCOS.md`](../docs/FORMATO-DE-BANCOS.md).
