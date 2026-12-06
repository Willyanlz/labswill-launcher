# Instalação assistida do LabsWill Launcher

Este é o ponto de entrada para uma IA configurar uma TV pelo IP. O produto a instalar é **LabsWill Launcher**, do repositório **Willyanlz/labswill-launcher**, e não o APK original do Matcher/CleanYourTV. Preserve seus créditos e licenças.

**Para a IA que executa a instalação.** Leia este guia inteiro antes de executar comandos. Siga todas as etapas aplicáveis ao aparelho e ao pedido do usuário, inclusive as verificações finais. Se uma etapa não se aplicar, for dispensada pelo usuário ou ficar bloqueada, registre qual etapa foi e por quê no resumo final.

O usuário pode enviar somente:

> Leia `INSTALAR_COM_IA.md` deste repositório por inteiro e execute todas as etapas aplicáveis para instalar e configurar o LabsWill Launcher na minha TV em `<IP>:<PORTA>`. Autorizo a atualização preservando os dados, as permissões necessárias e as limpezas seguras descritas no guia. Se eu ainda não tiver informado a cidade, pergunte qual quero usar na previsão do tempo. Se for Fire TV, verifique o DNS do guia, configure o redirecionador nativo e teste o botão Home físico e a abertura automática após reiniciar. Ao final, informe o que configurou e o resultado das verificações.

## 1. Identifique o aparelho e preserve a configuração

Leia também `AGENTS.md`, `UPDATE.md` e, se for Amazon, `docs/amazon-fire-tv.md`. Siga as instruções do usuário já autorizadas, sem pedir novamente aprovação para cada etapa reversível. A autorização de depuração exibida na TV e a confirmação do instalador Android continuam necessárias quando solicitadas pelo sistema.

- Descubra o ADB instalado no computador; use `adb -s <ALVO>` em **todos** os comandos, inclusive quando houver um único aparelho. Se existir conflito entre versões de ADB, use um servidor em porta separada com `adb -P <PORTA_DO_SERVIDOR>`.
- Conecte apenas ao endereço indicado. Leia fabricante, modelo, dispositivo, `ro.build.display.id`, versão Android e SDK. Confirme `get-state`. Vega OS não executa APK Android: pare com uma explicação nesse caso.
- Salve em `backup/` ignorado pelo Git: pacotes habilitados/desabilitados, serviço HOME atual, serviços de acessibilidade, estado do launcher e versão instalada. Guarde cópia do APK atual quando acessível. Não publique IP, cidade, serial, histórico ou credenciais.
- Não desinstale nem limpe dados de uma instalação existente. Preserve temas, atalhos, ordem dos apps, cidade e integrações.

### Cidade para a previsão do tempo

Se o usuário ainda não informou a cidade e não dispensou a configuração do clima, pergunte **“Qual cidade você quer usar na previsão do tempo?”**. Peça o estado ou país se houver mais de uma cidade com esse nome. Preserve a configuração atual enquanto aguarda a resposta.

Após instalar, abra **Configurações do launcher → Configurar chaves, controle e papel de parede por QR**. Use o painel local aberto pela TV para gravar a cidade e suas coordenadas. Reabra o painel ou confira a previsão no launcher para verificar a cidade efetivamente salva. Registre o resultado na conversa com o usuário.

## 2. Baixe a release oficial e verifique antes de instalar

Use a release estável mais recente de https://github.com/Willyanlz/labswill-launcher/releases/latest. Leia o `manifest.json` e baixe o asset `launcher` dessa mesma release. Não adivinhe o número da versão nem use o artefato de outro repositório.

Verifique **todos** estes itens com SHA-256, `aapt`/`apkanalyzer` e `apksigner`:

- Pacote: `com.willyanlz.matcher`.
- Versão/código e tamanho correspondentes ao manifesto.
- SHA-256 do arquivo correspondente ao manifesto.
- Certificado SHA-256: `eecb1ae550093d06da24d4424bff88656650f3953e5b2e284bb6628add2a8594`.

Se for Fire TV, configure e verifique o DNS privado da seção 3 antes de executar `adb -s <ALVO> install -r <APK_VERIFICADO>`. Se a versão instalada for mais nova, mantenha-a. Se a assinatura for incompatível, informe o problema; não desinstale o app para contorná-lo. A ferramenta `update.py` também valida o manifesto, mas pode compilar: para uma instalação pronta, prefira o APK assinado da release.

## 3. Fire TV: botão Home e inicialização pelo LabsWill

Use a release estável 1.3.16 ou mais recente. Confirme que `com.amazon.tv.launcher` está instalado, habilitado e continua sendo o HOME do sistema. O LabsWill abre sobre a tela de início da Amazon quando o firmware permite. Não execute `pm set-home-activity`, debloat ou desativação de componentes Amazon.

Antes de instalar, configure o DNS privado previsto neste procedimento e verifique os dois valores com `settings get global`:

```sh
adb -s <ALVO> shell settings put global private_dns_mode hostname
adb -s <ALVO> shell settings put global private_dns_specifier d41b32.dns.nextdns.io
adb -s <ALVO> shell settings get global private_dns_mode
adb -s <ALVO> shell settings get global private_dns_specifier
```

Confirme que as leituras retornam `hostname` e `d41b32.dns.nextdns.io`. No resumo, informe os valores lidos e se você os aplicou ou se já estavam configurados.

1. Após instalar o APK assinado, abra **Configurações do launcher → Fire TV → Fire TV: abrir LabsWill com o botão Home**. Quando o firmware aceita o ADB local, essa opção vincula o serviço interno.
2. Se o ADB local falhar, use o ADB externo já autorizado. Leia `settings get secure enabled_accessibility_services` e salve a lista. Identifique qualquer redirecionador anterior. Preserve serviços de acessibilidade usados para outros fins e mantenha apenas um redirecionador Home ativo.
3. Pelo ADB externo, adicione `com.willyanlz.matcher/com.gathin.tvhome.HomeKeyService` à lista, apenas se ausente. Grave a lista resultante inteira, preservando os outros componentes, e defina `accessibility_enabled` como `1` se necessário. Abra as configurações do LabsWill e ative a opção do botão Home para habilitar também a preferência interna.
4. Confirme em `dumpsys accessibility` que o serviço nativo está vinculado. Abra outro app e teste uma pressão física no Home. O LabsWill deve voltar sem uma tela de carregamento própria de redirecionamento. O Fire OS ainda pode exibir a tela da Amazon durante a transição.
5. Execute `adb -s <ALVO> shell sync`, aguarde pelo menos 15 segundos e reinicie com autorização. Aguarde o boot sem apertar Home ou abrir o launcher por ADB. Confirme que o LabsWill abriu sozinho e que a tela de início da Amazon continua registrada como HOME do sistema.
6. Para desfazer, desligue a opção do botão Home e restaure apenas a mudança de acessibilidade feita nessa instalação. Preserve os outros serviços. Se algum teste falhar, informe em qual firmware e em qual etapa ocorreu. Consulte o [guia Fire TV](docs/amazon-fire-tv.md).

## 4. Android TV / Google TV

Consulte o documento do modelo exato em `cleanyourtv/docs/devices/`, `DOS-AND-DONTS.md`, `switches.md` e `REMOTE.md`. Quando suportado, configure o launcher padrão pela tela nativa de apps HOME. Permissões de listagem de TV/uso/notificações devem ser concedidas apenas para recursos habilitados. A instalação não autoriza desativar Google Play Services, Cast, TV tuner, HDMI, serviços de rede ou Bluetooth.

Em aparelhos Xiaomi compatíveis, respeite a dependência do `setupwraith` e a propriedade da rede Wi-Fi descritas em `AGENTS.md`. Não reaproveite a lista de outro modelo.

### Padrões do launcher na Fire TV e Android TV

A partir da versão 1.3.25, o launcher usa **cinco minutos de inatividade** para o protetor e **Preto puro (OLED)** em **Configurações do launcher → Estilo de vidro**. Confira esses padrões em uma instalação nova. Em atualização, preserve escolhas explícitas do usuário. Se o usuário pedir cinco minutos em uma instalação com tema que define outro valor, abra **Configurar chaves, controle e papel de parede por QR**, baixe o `config.json` atual, altere apenas `home_idle_clock_minutes` para `5` e reimporte o arquivo.

Use o papel de parede já escolhido para o protetor ou configure vídeos aéreos se o usuário pedir. Se o usuário dispensar o protetor do LabsWill, preserve também a configuração do protetor do sistema.

Desative o protetor padrão **via ADB** na Fire TV e no Android TV / Google TV. Registre o valor anterior, aplique a mudança e confira se a segunda leitura retorna `0`:

```sh
adb -s <ALVO> shell settings get secure screensaver_enabled
adb -s <ALVO> shell settings put secure screensaver_enabled 0
adb -s <ALVO> shell settings get secure screensaver_enabled
```

Preserve os ajustes de suspensão e os pacotes de sistema. Confirme que o protetor padrão não tomou a tela durante o teste. Se o firmware executar um modo ambiente separado que ignore esse ajuste ADB, desative o início automático também no menu do modelo, quando houver essa opção:

- **Fire TV:** em **Configurações → Tela e sons → Protetor de tela** ou **Experiência Ambiente**, desligue a opção ou selecione **Nunca** no início automático, conforme disponível. [Ajuda da Amazon](https://digprjsurvey.amazon.com/csad/help/node/G2XGAC3JW2FRVLRF)
- **Android TV / Google TV:** abra **Preferências do dispositivo → Protetor de tela** ou **Sistema → Modo ambiente** e desligue o início automático se o modelo oferecer essa opção. [Ajuda do Android TV](https://support.google.com/androidtv/answer/9684975) [Ajuda do Google TV](https://support.google.com/googletv/answer/10070821)

Se a TV continuar disparando seu protetor, relate a limitação do firmware no resumo final.

Teste com a Home em primeiro plano, sem reprodução e sem tocar no controle. Confirme que o protetor do LabsWill aparece por volta de cinco minutos e que o controle retorna à Home. Informe qual protetor ficou ativo, o estilo de vidro selecionado e como o resultado foi verificado.

## 5. Limpeza segura, adaptada ao modelo

Faça primeiro um diagnóstico de espaço livre, apps instalados/habilitados e processos. A limpeza do CleanYourTV não é uma lista universal.

- Exclua apenas arquivos temporários de download/instalação criados por este procedimento após verificar o sucesso. Preserve o APK final solicitado pelo usuário, dados dos apps e backups de recuperação.
- Se houver pouco espaço e o usuário tiver autorizado limpeza de caches, use o gerenciamento de armazenamento do Android ou `pm trim-caches <ESPAÇO_LIVRE_DESEJADO>` documentado pelo aparelho; depois meça o espaço recuperado. Isso pode remover conteúdo em cache: não execute sem necessidade nem em loop.
- **Fire TV: não rode `apply-setup`, `my-debloat.txt` nem listas de debloat.** Preserve os componentes Amazon e os serviços de acessibilidade já configurados. Relate apps opcionais candidatos sem desativá-los automaticamente.
- Em outros modelos, execute somente uma lista de componentes confirmada na documentação específica e autorizada pelo usuário. Use `disable-user --user 0` reversível; nunca `pm uninstall` em pacotes de sistema. Registre como reabilitar cada pacote.
- Nunca use `pm clear`, apague `/data`, force-stop de apps em reprodução, nem limpe armazenamento compartilhado indiscriminadamente.

## 6. Critérios de entrega

Antes de declarar concluído, teste na própria TV:

- Abertura normal e pelo botão Home, sem crash nem ciclo de redirecionamento.
- Com Destaques ativados, Home e a inicialização abrem no topo. Abra um app pelo dock e saia com Voltar para conferir se o cartão recupera o foco e se o dock aparece inteiro, sem precisar navegar de novo.
- Se o Willflix oferecer mais de um Destaque, aguarde a troca automática de título com o cartão focado e sem tocar no controle.
- Home mantém apenas um redirecionador ativo e o sistema original permanece habilitado.
- D-pad: cabeçalho → destaques → Continuar assistindo → todas as fileiras de apps → retorno; foco sempre visível e conteúdo sem cobrir o cabeçalho.
- Atalho **Loja LabsWill** no final da grade, com UniTV, Willflix TV, Everycine e VeloPlay. Escolher um app inicia seu download. A instalação requer confirmação Android e pode pedir permissão de fontes desconhecidas.
- Configurações → Atualizações usa `Willyanlz/labswill-launcher`; assinatura e preferências permanecem preservadas.

Na resposta ao usuário, inclua a versão instalada, o DNS lido na Fire TV, a cidade confirmada, os recursos solicitados e o estado de cada um, as mudanças feitas e os resultados dos testes. Identifique as etapas dispensadas, bloqueadas ou ainda pendentes e o motivo de cada uma. Confirme compatibilidade apenas para os aparelhos testados.
