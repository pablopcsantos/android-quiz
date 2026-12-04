# Bancos de questões: formato de importação

O Android Quiz importa arquivos JSON UTF-8 **sem conexão com a Internet** via seletor de documentos Android. Bancos são armazenados na base privada SQLite do aplicativo.

## Formato legado HRPP (compatível)

```json
[
  {
    "numero": 1,
    "temas": ["Neurologia", "Emergências"],
    "tipo": "objetiva",
    "pergunta": "Exemplo de enunciado (fictício).",
    "opcoes": ["Alternativa A", "Alternativa B", "Alternativa C", "Alternativa D", "Alternativa E"],
    "gabarito": "Opção C",
    "explicacao": "Comentário opcional.",
    "imagens": []
  }
]
```

## Variações aceitas

A raiz pode ser um array ou objeto com `questoes`, `questions` ou `items`.

| Campo canônico | Alternativas |
| --- | --- |
| `pergunta` | `enunciado`, `question`, `text` |
| `opcoes` | `alternativas`, `options` |
| `temas` | `subjects`, `topics` |
| `tema` (texto único) | `assunto`, `subject` |
| `gabarito` | `resposta`, `answer`, `correctAnswer` |
| `explicacao` | `comentario`, `explanation`, `comment` |
| `imagens` | `images` |
| `numero` | `number` |

Gabarito: `"Opção C"`, `"C"`, `"Alternativa C"`, `3` (base 1) ou texto completo da alternativa. Não se aceita `"0"` como índice. Entre 2 e 10 alternativas, com ao menos uma resposta inequívoca.

As imagens devem vir como Data URI com Base64 embutido, por exemplo `data:image/jpeg;base64,...` (JPEG, PNG ou WebP). **URLs remotas não são baixadas**: o aplicativo precisa ser utilizável em modo avião. Bancos externos que usam links precisam converter imagens para Data URI antes da importação.

## Validação e limites da versão inicial

- JSON UTF-8 válido, até 50 MB (tamanho do texto já lido).
- Até 50.000 questões por arquivo, 2–10 alternativas por questão.
- Imagens codificadas até 8 milhões de caracteres Base64 por imagem.
- Importação atômica: caso uma questão falhe, nenhum item desse arquivo é inserido.
- Cada importação cria uma nova entrada de banco. A detecção automática de duplicatas e mesclagem é trabalho futuro.
- Questões com vários temas são filtráveis por qualquer um desses temas.
- O campo `tipo` é aceito, mas nesta versão somente questões objetivas com uma resposta são interpretadas corretamente. Não importar provas discursivas ou múltipla seleção como se fossem objetivas.

## Segurança, direitos e qualidade

Importe apenas bancos cuja utilização seja permitida. **A presença de um arquivo JSON não comprova autorização para redistribuir questões ou imagens**. Confirme o gabarito e os enunciados na fonte original. Imagens Base64 e conteúdo de terceiros permanecem no aparelho; não são publicados automaticamente no repositório.
