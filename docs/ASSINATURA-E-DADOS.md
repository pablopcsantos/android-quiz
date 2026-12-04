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

4. Inicie uma compilação e confirme que o aviso de assinatura temporária não apareceu. Em builds seguintes, use sempre **a mesma chave**, o mesmo `applicationId` e o mesmo canal de instalação. **Nunca publique o arquivo .jks nem os segredos no código**.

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
