# Proteção de dados e atualização dos APKs de teste

## O que acontece ao pressionar Voltar?

O botão **Voltar** do Android encerra uma sessão ou sai do aplicativo. Ele **não exclui bancos**. No código, a exclusão de um banco depende de uma ação explícita **Excluir** seguida do diálogo de confirmação. O SQLite é privado à instalação do app.

O banco de dados é `pocketquiz.db`, no armazenamento interno privado do Android. Os dados **não são apagados ao fechar normalmente** a atividade ou reiniciar o telefone.

## Nome PocketQuiz e compatibilidade da instalação

PocketQuiz é o nome público e o identificador técnico do aplicativo. Como ainda não há versão lançada ou instalações a migrar, o `applicationId` e namespace agora são `br.com.pocketquiz`, o banco local é `pocketquiz.db` e o identificador do backup é `pocketquiz_backup_v1`. A assinatura estável continuará importante para as **próximas versões de teste**, depois que os usuários começarem a instalar APKs.

## Risco real: desinstalar para atualizar o APK

APKs gerados como **debug** no GitHub Actions costumam ser assinados com chaves diferentes quando a execução usa um runner novo. O Android exige a **mesma identidade de aplicativo e a mesma assinatura** para atualizar uma instalação preservando os dados.

Se o sistema apresentar `INSTALL_FAILED_UPDATE_INCOMPATIBLE` ou erro de assinatura, **não desinstale a versão instalada antes de exportar um backup**. A desinstalação (assim como **Limpar armazenamento/dados** nas configurações do Android) apaga o SQLite e as preferências do aplicativo. Esse mecanismo é do Android; pressionar Voltar, por si só, não provoca essa exclusão.

A partir da versão com esta documentação, o workflow aceita **assinatura estável opcional**, por segredos do repositório. Até que ela seja configurada, a ação emite um aviso e o APK permanece inadequado para atualizações consecutivas com preservação garantida dos dados.

### Como configurar uma assinatura estável para builds de teste

1. Em uma máquina confiável, com JDK instalado, gere uma chave dedicada **somente para testes**:

   ```bash
   keytool -genkeypair -v -keystore pocketquiz-test.jks -storetype PKCS12 -alias pocketquiztest -keyalg RSA -keysize 3072 -validity 3650
   ```

2. Converta o arquivo binário para **Base64 sem quebras de linha**. No Linux:

   ```bash
   base64 -w 0 pocketquiz-test.jks
   ```

   No PowerShell:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("pocketquiz-test.jks"))
   ```

3. No GitHub, abra **Settings → Secrets and variables → Actions** e cadastre os quatro segredos:

   - `ANDROID_STABLE_KEYSTORE_BASE64` — conteúdo Base64 do keystore
   - `ANDROID_STABLE_KEYSTORE_PASSWORD` — senha do keystore
   - `ANDROID_STABLE_KEY_ALIAS` — alias, por exemplo `pocketquiztest`
   - `ANDROID_STABLE_KEY_PASSWORD` — senha da chave

**Importante:** se você já criou uma chave de teste anteriormente, reutilize **a mesma chave e alias**. Renomear o arquivo existente ou gerar uma nova chave não mantém a assinatura digital; as instruções acima são apenas para uma instalação nova. A ausência desses segredos mantém o aviso **Assinatura de teste temporária** no GitHub Actions, intencionalmente.

4. Em **Settings → Secrets and variables → Actions → Variables**, cadastre também `ANDROID_STABLE_CERT_SHA256`. Use os 64 dígitos da impressão SHA-256 do certificado da chave de teste (consulte o comando abaixo). O workflow compara esse valor com o certificado de cada APK.
5. Inicie uma compilação e confirme que o aviso de assinatura temporária não apareceu. Em builds seguintes, use sempre **a mesma chave**, o mesmo `applicationId` e o mesmo canal de instalação. **Nunca publique o arquivo .jks nem os segredos no código**.

5. Para atualizar via ADB, use `adb install -r app-debug.apk`. Se houver conflito de assinatura, mantenha o app atual instalado até salvar um backup com êxito. O fato de criar uma nova chave agora **não permite** atualizar automaticamente um APK antigo assinado por outra chave.

## Proteções adicionadas

- A migração de SQLite v2 para v3 **cria novas tabelas**, sem apagar bancos ou substituir tabelas antigas.
- O catálogo exibe **Carregando** até terminar a leitura em disco e é consultado novamente quando a atividade volta ao primeiro plano.
- A aplicação registra internamente importações e exclusões confirmadas (`bank_events`), sem envio pela rede.
- É mantida uma contagem anterior de bancos nas preferências. Se o catálogo aparecer vazio enquanto essa contagem indicar bancos anteriores, o aplicativo exibe um alerta. Isso ajuda no diagnóstico, mas **não é um mecanismo de recuperação**.
- Respostas confirmadas são gravadas em transações SQLite; a gravação foi protegida contra cancelamento imediato da tela.
- Backups manuais JSON incluem agora histórico de tentativas e informações da revisão espaçada. Ao restaurar, bancos de mesmo nome e mesmo conteúdo podem ter o progresso **mesclado sem apagar dados locais**.

## Se os bancos parecerem ter sumido

1. **Não desinstale, não limpe o armazenamento e não reinstale o APK.**
2. Aguarde o carregamento completo e volte à aba **Bancos**. Feche e reabra o mesmo aplicativo instalado, sem instalar outra versão.
3. Verifique em **Configurações do Android → Aplicativos** se foi aberto exatamente o mesmo aplicativo/perfil de usuário (identificador `br.com.pocketquiz`).
4. Se houver um backup JSON feito anteriormente, utilize **Configurações → Backup e exportação → Restaurar**. O app tentará mesclar o progresso dos bancos de mesmo conteúdo e título.
5. Se o problema persistir, registre a versão do Android, origem/versão do APK, momento em que o desaparecimento ocorreu e, se possível, logs de `adb logcat` contendo **AndroidQuiz**, **SQLite** ou erros fatais. Sem esses dados não é possível afirmar a causa do episódio no dispositivo.

**Importante:** uma exclusão real do banco causada por desinstalação, limpeza de dados, falha de armazenamento ou alguma versão anterior não pode ser revertida automaticamente se não existir uma cópia de segurança. O código não envia os bancos para servidores.

## Checklist de regressão (dispositivo real)

- Instalar com banco de exemplo e importar **cinco bancos** locais.
- Abrir cada banco, responder questões, usar Voltar até fechar o aplicativo e reabrir: verificar os cinco bancos e o histórico.
- Repetir após fechar o processo, reiniciar o aparelho e alternar para outro aplicativo.
- Exportar backup; restaurar na mesma instalação; verificar mesclagem sem duplicação de bancos idênticos e sem perda de favoritos.
- Atualizar com APK assinado **pela mesma chave** e confirmar preservação do SQLite.
- Tentar importar um JSON inválido e confirmar que não há exclusão de bancos existentes.
- Excluir intencionalmente **um** banco (com diálogo explícito) e confirmar que os outros permanecem.

## Primeira publicação no GitHub (Windows)

1. **Guarde as chaves.** Use uma pasta privada fora do repositório, guarde as senhas no seu gerenciador e faça uma cópia de segurança criptografada dos dois arquivos. Para um app já distribuído, reutilize a chave que assinou as instalações existentes. Se for a primeira publicação, abra o PowerShell nessa pasta. Os comandos abaixo criam duas identidades distintas e pedem a senha sem mostrá-la. Execute apenas o comando da chave que falta. Com PKCS12 a senha da chave é a mesma do arquivo.

   ```powershell
   keytool -genkeypair -keystore pocketquiz-test.jks -storetype PKCS12 -alias pocketquiztest -keyalg RSA -keysize 3072 -validity 10000
   keytool -genkeypair -keystore pocketquiz-release.jks -storetype PKCS12 -alias pocketquizrelease -keyalg RSA -keysize 3072 -validity 10000
   ```

   Se o PowerShell não encontrar `keytool`, use o executável `bin\keytool.exe` do JDK. Em cada comando abaixo, copie o valor indicado por SHA256. Essa impressão é pública.

   ```powershell
   keytool -list -v -keystore pocketquiz-test.jks -alias pocketquiztest
   keytool -list -v -keystore pocketquiz-release.jks -alias pocketquizrelease
   ```

2. **Cadastre os valores de teste** em **Settings → Secrets and variables → Actions**. Use a aba **Secrets** para os quatro valores privados e **Variables** para o certificado. **Cadastre os valores de distribuição** em **Settings → Environments → New environment → distribution**, usando os campos **Environment secrets** e **Environment variables**. Restrinja as branches/tags de implantação a `main` e tags de versão `v*`. Limite a criação dessas tags a mantenedores confiáveis.

   | Valor | Teste (repositório) | Distribuição (ambiente distribution) |
   | --- | --- | --- |
   | Arquivo em Base64, secret | `ANDROID_STABLE_KEYSTORE_BASE64` | `ANDROID_RELEASE_KEYSTORE_BASE64` |
   | Senha do arquivo, secret | `ANDROID_STABLE_KEYSTORE_PASSWORD` | `ANDROID_RELEASE_KEYSTORE_PASSWORD` |
   | Alias, secret | `ANDROID_STABLE_KEY_ALIAS` | `ANDROID_RELEASE_KEY_ALIAS` |
   | Senha da chave, secret | `ANDROID_STABLE_KEY_PASSWORD` | `ANDROID_RELEASE_KEY_PASSWORD` |
   | SHA-256 do certificado, variable | `ANDROID_STABLE_CERT_SHA256` | `ANDROID_RELEASE_CERT_SHA256` |

   Para preencher o segredo Base64 sem imprimir a chave no terminal, copie um arquivo por vez, cole no respectivo campo do GitHub e limpe a área de transferência. Use o nome do segundo arquivo quando cadastrar a distribuição.

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\pocketquiz-test.jks))) | Set-Clipboard
   # Depois de colar e salvar no GitHub
   Set-Clipboard -Value ' '
   ```

3. **Verifique os testes.** Em **Actions → PocketQuiz Android → Run workflow**, selecione `main`. Execute duas vezes, aguardando cada execução terminar. Em **Build and verify debug APK**, confira a linha `Signer #1 certificate SHA-256 digest` nos dois logs. Ela deve coincidir com a variável de teste. Pull requests usam uma assinatura temporária e não recebem as chaves.

4. **Publique.** Em **Actions → PocketQuiz Release → Run workflow**, selecione `main`. O workflow deriva a tag da versão do APK (por exemplo, `v0.1.0`), confere o commit e usa a chave de distribuição apenas na etapa de assinatura. Também é possível iniciar com o envio da tag correspondente. O workflow verifica o certificado, o pacote, a versão e o modo de depuração, compara o hash do anexo baixado do rascunho e publica. Em seguida, verifica novamente o download público. Consulte o resultado em **Releases**. Para atualizar o app, aumente o código e o nome de versão e preserve a chave de distribuição. Se uma execução parar após criar o rascunho, confira a tag, o commit, o anexo e os hashes antes de decidir se deve concluir ou remover o rascunho. Uma versão existente é preservada.
