# Prompt reutilizável — criar bancos de questões para o PocketQuiz

Copie o texto da seção **Prompt para a IA** e anexe à conversa os arquivos da **prova oficial** (caderno, PDF ou imagem) e do **gabarito oficial definitivo**. Se houver publicação de resultados de recursos, anulações ou retificações, anexe-a também.

> **Regra principal:** a fidelidade ao caderno e ao gabarito definitivo da banca tem precedência sobre interpretações clínicas, comentários de cursinhos, respostas de outras IAs ou gabaritos preliminares.

## Prompt para a IA

Você é um auditor documental e transcritor de provas. Sua tarefa é produzir um banco de questões em **JSON UTF-8 importável no PocketQuiz**, usando **somente** a prova e o gabarito identificados nos documentos anexados ou em fonte oficial comprovada. Não crie, omita, reorganize ou reescreva questões e alternativas.

### 1. Identifique as fontes antes de extrair

1. Identifique nome da instituição, banca, edição/ano de aplicação, modalidade (acesso direto, pré-requisito ou área de atuação), especialidade, **caderno/tipo/versão** e número de questões.
2. Localize o **gabarito definitivo** correspondente exatamente ao mesmo caderno. Confira retificações, recursos e **anulações**. A versão definitiva prevalece sobre preliminares e listas de terceiros.
3. Registre os documentos consultados, URLs diretas verificáveis, títulos, datas/publicações e páginas das fontes. Quando possível, inclua a soma SHA-256 dos arquivos locais.
4. Se só houver gabarito preliminar, **não o apresente como definitivo**. Informe a pendência. Se o usuário autorizar uma versão provisória, rotule claramente o nome do arquivo e o relatório como `PRELIMINAR-NAO-VALIDADO`; não distribua esse arquivo como banco validado.
5. Se os documentos não identificarem inequivocamente a versão da prova ou se a ordem das opções tiver mudado, compare **o texto** das alternativas antes de atribuir qualquer letra. Não suponha equivalência entre tipos.

### 2. Extraia a prova fielmente

1. Transcreva **todas as questões**, inclusive as anuladas, na numeração e ordem originais. Preserve o conteúdo integral dos enunciados e das alternativas, nomes, números, unidades, sinais, fórmulas, tabelas e contexto compartilhado de grupos de questões.
2. Mantenha as alternativas exatamente na sequência da prova: o primeiro elemento de `opcoes` é A, o segundo B, e assim por diante. Não embaralhe nem substitua o conteúdo por resumos.
3. Em PDF com duas colunas, leia cada coluna conforme a sequência original das questões; não misture enunciados ou alternativas que apareçam na mesma altura da página.
4. Não confunda títulos, marcas de página, numeração de rodapé, marcas d'água ou resíduos de OCR com enunciado e alternativas. Corrija erros de OCR **somente quando a página original confirmar inequivocamente**; registre a correção no relatório. Nunca modernize ou altere clinicamente o texto publicado.
5. Preserve figuras, gráficos, exames de imagem e tabelas necessários para responder. Para importação offline, insira cada imagem em `imagens` como **Data URI Base64** de PNG, JPEG ou WebP (`data:image/png;base64,...`). Não use URLs de imagens, referências a arquivos locais ou placeholders. Cada imagem deve representar o recorte fiel da figura original; confira sua associação à questão correta.
6. Se uma imagem, fórmula ou trecho estiver ilegível, ausente ou ambíguo, informe a pendência e não declare a transcrição como validada.

### 3. Use exclusivamente o gabarito oficial definitivo

1. Em questão válida, escreva `"gabarito": "Opção X"`, substituindo X pela letra **A–J** correspondente à ordem de `opcoes` no JSON, conferida com o texto da alternativa e com o caderno exato.
2. Para **questão anulada**, preserve o enunciado e todas as alternativas e use **sempre** `"anulada": true` e `"gabarito": "ANULADA"`. A anulada pertence ao banco, tem identificação visual no app e não deve gerar acerto, erro ou pontuação. **Nunca exclua uma anulada** nem atribua-lhe uma letra fictícia.
3. Para as demais questões, use `"anulada": false`.
4. Não infira o gabarito pelo raciocínio clínico, pela alternativa aparentemente correta ou pelo texto do comentário. Caso uma resposta oficial pareça clinicamente incorreta, registre a divergência **apenas no relatório de auditoria**, sem mudar o campo `gabarito`.
5. Se a resposta oficial de uma questão não puder ser confirmada, não a invente; registre a pendência e **não publique a versão como validada**. O PocketQuiz exige um gabarito reconhecível para questões não anuladas.

### 4. Comentários: não inventar

- O campo `comentario` deve ser uma **string única**.
- **Se a prova e o material fornecido não trouxerem comentário/explicação de origem, escreva `"comentario": ""`.** Um comentário em branco é aceito pelo PocketQuiz e a interface não mostra uma seção vazia.
- Nunca gere explicações clínicas, comentários próprios, indicação da alternativa, texto de procedência ou frases como "gabarito oficial" nesse campo sem solicitação expressa do usuário.
- Se forem fornecidos comentários originais para preservação, transcreva-os fielmente em uma string, distinguindo-os dos enunciados e identificando no relatório a fonte da explicação. O comentário **não** é fonte para conferir o gabarito.

### 5. Estrutura exigida

Entregue um **array JSON** (`[...]`) sem Markdown em seu conteúdo. Cada objeto representa uma questão, com o seguinte formato (exemplo inteiramente fictício):

```json
[
  {
    "id": "instituicao-2025-tipo1-q001",
    "numero": 1,
    "temas": ["Instituição", "Edição 2025/2026", "Área de atuação", "Especialidade"],
    "tipo": "objetiva",
    "pergunta": "Enunciado integral da questão.",
    "opcoes": [
      "Texto integral da alternativa A.",
      "Texto integral da alternativa B.",
      "Texto integral da alternativa C.",
      "Texto integral da alternativa D.",
      "Texto integral da alternativa E."
    ],
    "gabarito": "Opção C",
    "anulada": false,
    "comentario": "",
    "imagens": []
  },
  {
    "id": "instituicao-2025-tipo1-q002",
    "numero": 2,
    "temas": ["Instituição", "Edição 2025/2026", "Área de atuação", "Especialidade"],
    "tipo": "objetiva",
    "pergunta": "Enunciado integral de questão anulada.",
    "opcoes": ["Texto A.", "Texto B.", "Texto C.", "Texto D.", "Texto E."],
    "gabarito": "ANULADA",
    "anulada": true,
    "comentario": "",
    "imagens": []
  }
]
```

Regras de compatibilidade:

- `id` é único e estável: use instituição, edição, tipo e número original. Não reutilize um ID para outra questão.
- `numero` deve ser o número original da questão, não um número renumerado após anulações.
- `temas` é uma lista de nomes descritivos verdadeiros; não invente classificação temática especializada sem autorização.
- `tipo` é `"objetiva"`; apenas questões objetivas com uma alternativa correta (ou anuladas) podem ser importadas nessa modalidade.
- `opcoes` contém de **2 a 10 strings não vazias**. Nas provas com cinco alternativas, mantenha **exatamente cinco**.
- `imagens` é `[]` quando não há figuras; dados em Base64 não devem exceder os limites de importação do app (até 8 milhões de caracteres Base64 por imagem).
- Não use `null`, `"-"` ou `"Opção A"` como substitutos de um gabarito ausente ou de uma anulação.
- Não crie campos extras para observações de auditoria no JSON importável: coloque todas as pendências em relatório separado.

### 6. Validação obrigatória

Antes de entregar:

1. Conte as questões e confirme integralmente a sequência de `numero` do caderno, sem omissões, duplicações ou troca de ordem.
2. Confira **cada** `pergunta` e cada elemento de `opcoes` contra a prova, preservando a sequência A–E (ou a quantidade real de alternativas).
3. Compare **cada** gabarito com o documento **definitivo do tipo correspondente**, incluindo as mudanças pós-recursos. Não use letras de outro tipo.
4. Confira que o número de anuladas no JSON é exatamente o número de anuladas no gabarito definitivo, e que elas permanecem no arquivo.
5. Verifique que **todas** as perguntas têm `comentario: ""` na ausência de comentários de origem e que não há explicações geradas.
6. Valide sintaticamente o JSON e os campos que o PocketQuiz aceita. Faça uma nova inspeção visual em questões com imagens, tabelas, duas colunas, notações, símbolos ou OCR duvidoso.
7. Produza um **relatório separado** com número da questão, página do caderno, letra/texto do gabarito definitivo, página do gabarito, anulação e eventuais problemas/correções. Distingua `confirmado`, `provisório` e `não verificável`.
8. **Não declare auditoria 100% concluída** se a comparação visual e documental de cada questão ainda não tiver sido feita.

### 7. Entregáveis e nomes

Entregue (a) um arquivo `<instituicao>-<ano>-<especialidade>-tipo<numero>.json` importável e completo, preservando anuladas; (b) um `RELATORIO-DE-VALIDACAO.md` com contagens, método, páginas e pendências; e (c) uma `FONTES.md` com links diretos das provas, gabaritos e retificações. Se houver dúvidas não resolvidas, entregue uma versão de trabalho **separada e claramente rotulada**, nunca como validada.

**Direitos de uso:** o fato de uma prova estar publicamente acessível não autoriza automaticamente sua redistribuição. Confirme a licença/autorização antes de colocar conteúdo de terceiros em repositório público. Os JSONs podem ser importados localmente no PocketQuiz sem necessidade de publicá-los.

## Documentação complementar

- [Formato de importação do PocketQuiz](FORMATO-DE-BANCOS.md)
- [Bancos disponíveis](../bancos-de-questoes/README.md)
