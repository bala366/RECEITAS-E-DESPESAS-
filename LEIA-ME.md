# Conta Certa IA Android V003
Projeto Android independente para Android 8 ou superior (SDK 26). Aplicativo de entradas e saídas realizadas, não estoque ou apuração fiscal. Banco SQLite local, com comandos por regras e confirmação. Não utiliza serviços de IA generativa. Reconhecimento de voz via serviço Android, com preferência offline (não garantida), respostas por TTS conforme idioma instalado.

## Compilar no GitHub — modo simples
1. Entre na conta existente bala366. Use o repositório IA-FINAN-AS-GOLD já criado (ou crie outro privado inicializado com README, se preferir).
2. Em Add file > Upload files, envie o arquivo ZIP fechado `Conta_Certa_IA_Android_V003_GitHub.zip` para a raiz. Não renomeie nem extraia. Commit changes.
3. Edite o workflow existente `.github/workflows/main.yml` (ou crie se não existir) e substitua TODO o conteúdo pelo arquivo `compilar-apk-V003.yml` fornecido separadamente. O workflow extrai o ZIP automaticamente. Desative workflows antigos que não deseja executar.
4. Actions > Compilar Conta Certa IA Financas V003 > Run workflow > main > Run workflow. Não dispara automaticamente no upload. Em execução bem-sucedida, Artifacts > Conta_Certa_IA_Android_V003. Baixe e extraia o APK.
5. Em caso de falha, abra o passo vermelho na execução e copie o erro; se existir, baixe Log_Compilacao_V003.
6. No Android, autorize instalação desta fonte se solicitado. Teste com dados fictícios. Desative a autorização após instalar.

## Assinatura de atualização
Sem secrets, o workflow usa assinatura de teste descartável; a próxima compilação pode não atualizar o APK anterior. Para uma assinatura permanente, antes da primeira instalação gere uma chave no computador com JDK 17 (não envie a chave ao repositório):
`keytool -genkeypair -keystore contacerta.jks -alias contacerta -keyalg RSA -keysize 2048 -validity 10000 -storetype PKCS12`
Escolha senha forte (mesma para chave e arquivo). No PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path 'contacerta.jks')))`.
Em Settings > Secrets and variables > Actions, crie `CC_KEYSTORE_BASE64` com o resultado e `CC_KEY_PASSWORD` com a senha. Guarde a chave e senha em backup seguro. Não publique esses valores no workflow. Mantenha applicationId e chave em futuras versões e aumente versionCode. Se mudar assinatura, a atualização pode exigir desinstalação e apagar dados.

## Comandos
- Cria conta Sicredi com saldo anterior de cinco mil reais
- Recebi 800 reais no Sicredi
- Paguei 250 reais de gasolina no Sicredi
- Confirma / cancela (toque no microfone para cada fala)
- Edita lançamento 2 para 300 reais / Edita lançamento 2 descrição para gasolina / Edita lançamento 2 data para 01/12/2026
- Exclui lançamento 2 / Exclui último lançamento
- Qual o saldo do Sicredi? / Exporta
- Saldo anterior Sicredi para 500 reais

Confira toda prévia, especialmente números e conta. Não use frases com múltiplas operações na mesma fala. Entradas/saídas a prazo não são aceitas. A exportação ZIP segue a especificação V051 do desktop, mas não existe importador ERP neste pacote. Não é backup restaurável na V003. Arquivo ZIP não criptografado. Não desinstale com dados reais antes de garantir um método de restauração.

## Testes
`node tests/core.test.js` valida regras financeiras, valores, edição/exclusão, saldos e identificadores. A compilação e execução em Android ainda precisam ser verificadas pelo GitHub e em aparelho físico. Sem Android SDK disponível no ambiente de preparação.
