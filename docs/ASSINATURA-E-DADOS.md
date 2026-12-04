# Publicar o PocketQuiz no GitHub

## Primeira publicação no GitHub (Windows)

Para publicar o aplicativo, você precisa de **uma chave de distribuição**. Ela é criada por você, no seu computador, uma única vez. O Android usa a assinatura dessa chave para reconhecer as próximas versões do PocketQuiz como atualizações do mesmo aplicativo. A chave de teste é opcional. Você pode deixar o aviso “Assinatura de teste temporária” como está e seguir este guia.

**Qual é o seu caso?**

- **Até agora você só instalou APKs de teste ou gerou um APK sem assinatura?** Comece pelo passo 1. É normal ainda não ter a chave de distribuição.
- **Você já entregou um APK assinado como versão oficial, inclusive fora do GitHub?** Procure o arquivo de assinatura e a senha no backup usado para aquela publicação. Se outra pessoa publicou, peça que ela identifique onde foram guardados. O APK antigo permite consultar o certificado público, mas a chave privada não pode ser recuperada dele. Se perdeu a chave e não há backup, uma chave nova permite uma nova instalação. Quem usa a versão antiga precisará salvar seus dados antes de reinstalar.

### 1. Criar e guardar sua chave

No Windows, abra **Iniciar**, digite **PowerShell** e abra o aplicativo. Cole o bloco abaixo inteiro e pressione **Enter**. Ele procura a ferramenta de assinatura já usada para compilar o PocketQuiz e cria uma pasta chamada `PocketQuiz-Assinatura` na sua pasta de usuário.

```powershell
$tool = Get-Command keytool.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1
if (!$tool) {
    $tool = Get-ChildItem "$env:LOCALAPPDATA\Temp\pocketquiz-android-release\jdk-*\bin\keytool.exe" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName -First 1
}
if (!$tool) { throw "Ferramenta Java ausente. Siga a instrução abaixo deste bloco." }
$pasta = Join-Path $env:USERPROFILE 'PocketQuiz-Assinatura'
New-Item -ItemType Directory -Force -Path $pasta | Out-Null
Set-Location $pasta
if (Test-Path '.\pocketquiz-release.jks') { throw "O arquivo de assinatura já existe nesta pasta. Preserve-o e use a senha original." }
& $tool -genkeypair -keystore pocketquiz-release.jks -storetype PKCS12 -alias pocketquizrelease -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=PocketQuiz"
```

Quando aparecer o pedido de senha, digite uma senha longa e exclusiva, pressione **Enter** e repita. Os caracteres ficam invisíveis enquanto você digita. Se apareceu **Ferramenta Java ausente**, execute `winget install --id EclipseAdoptium.Temurin.17.JDK -e`, feche e reabra o PowerShell e repita o bloco.

**Confira o resultado:** digite `explorer.exe .` no PowerShell. A pasta aberta deve conter **pocketquiz-release.jks**. Guarde uma cópia em um backup privado e a senha em seu gerenciador de senhas. Mantenha o PowerShell aberto para o passo 2. Se já possui uma chave oficial, use a pasta, o nome do arquivo, o alias e as senhas originais nos passos seguintes.

### 2. Entregar a chave ao GitHub de forma privada

Abra as [configurações de ambientes do PocketQuiz](https://github.com/pablopcsantos/pocket-quiz-app/settings/environments). Clique em **New environment**, escreva **distribution** e clique em **Configure environment**. Se **distribution** já aparecer na lista, clique nele. Dentro desse ambiente você cadastrará quatro segredos e uma variável.

Primeiro, volte à mesma janela do PowerShell e cole este comando. Ele coloca na área de transferência uma cópia da chave em formato de texto.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path '.\pocketquiz-release.jks'))) | Set-Clipboard
```

Em **Environment secrets**, clique em **Add environment secret**. Para cada linha abaixo, preencha **Name** e **Value** e salve. Cole o primeiro valor antes de copiar qualquer outro texto. Para isso, digite o primeiro nome à mão ou prepare o campo **Name** antes de executar o comando acima.

| Name | O que colocar em Value |
| --- | --- |
| `ANDROID_RELEASE_KEYSTORE_BASE64` | Pressione **Ctrl+V** para colar o conteúdo copiado pelo comando. |
| `ANDROID_RELEASE_KEYSTORE_PASSWORD` | Digite a senha criada no passo 1. |
| `ANDROID_RELEASE_KEY_ALIAS` | Digite `pocketquizrelease`. É o nome dado à chave no comando do passo 1. |
| `ANDROID_RELEASE_KEY_PASSWORD` | Digite novamente a mesma senha. |

Falta um valor público que permite ao GitHub conferir se assinou com a chave certa. Na mesma janela do PowerShell, execute o bloco abaixo. Digite a senha se for solicitada. Ele copia a impressão digital do certificado e substitui a chave na área de transferência.

```powershell
& $tool -exportcert -keystore pocketquiz-release.jks -alias pocketquizrelease -file pocketquiz-publico.cer
if ($LASTEXITCODE -eq 0) {
    (Get-FileHash '.\pocketquiz-publico.cer' -Algorithm SHA256).Hash | Set-Clipboard
}
```

Em **Environment variables**, clique em **Add environment variable**. No campo **Name**, digite `ANDROID_RELEASE_CERT_SHA256`. Em **Value**, pressione **Ctrl+V** e salve. Você deverá ver **quatro nomes em Environment secrets e um em Environment variables**. O arquivo privado e a senha ficam fora dos arquivos públicos do repositório.

### 3. Publicar e baixar o aplicativo

1. Abra [PocketQuiz Release no GitHub Actions](https://github.com/pablopcsantos/pocket-quiz-app/actions/workflows/release.yml). Clique em **Run workflow**, selecione **main** e confirme em **Run workflow**.
2. Abra a execução que apareceu e aguarde a marca verde nas etapas **build** e **publish**. Se aparecer uma marca vermelha, abra a etapa que falhou. Uma mensagem `Missing ANDROID_RELEASE_…` indica qual campo do passo 2 precisa ser preenchido no ambiente **distribution**. Corrija o campo e use **Re-run failed jobs**.
3. Abra [Releases do PocketQuiz](https://github.com/pablopcsantos/pocket-quiz-app/releases). Na versão **v0.1.0**, abra **Assets** e baixe **PocketQuiz-0.1.0.apk**. Esse é o arquivo assinado para instalar ou compartilhar.

**Se o PocketQuiz de teste já está no seu celular:** antes de remover a versão de teste, abra **Configurações → Backup e exportação**, exporte o backup e confirme que o arquivo foi salvo. Se o Android recusar a instalação por conflito de assinatura, você poderá instalar a versão oficial depois de remover a de teste e restaurar esse backup. Para as próximas versões oficiais, reutilize a chave de distribuição do passo 1.
