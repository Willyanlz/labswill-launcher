# LabsWill Launcher 1.3.15

- Inicia o serviço do botão Home antes do desbloqueio sem acessar as preferências protegidas pelo usuário.
- Mantém o dock na área visível ao voltar de outro app.
- Reúne UniTV, Willflix TV, Everycine e VeloPlay na Loja LabsWill.

# LabsWill Launcher 1.3.14

- Corrige a compilação Java de FeaturePrefs, removendo definições duplicadas e fechamentos indevidos da classe.
- Preserva os métodos de backup e restauração de preferências e os recursos existentes.
- Mantém a identidade de assinatura e as verificações do APK e do manifesto OTA.

# LabsWill Launcher 1.3.7

- Corrige a home da 1.3.5/1.3.6: medi??o completa da grade, uma ?nica rolagem vertical, foco vis?vel e recorte abaixo do rel?gio/cabe?alho.
- Destaques maiores, com t?tulo e sinopse mais leg?veis; t?tulos sem descri??o deixam de ser promovidos.
- Atalhos Baixar UniTV e Baixar Willflix TV no fim da grade. Download Android em segundo plano, retomada da tela, valida??o do APK e confirma??o de instala??o pelo sistema.
- Guia INSTALAR_COM_IA.md para instala??o pelo IP, Home on Fire na Fire TV e limpeza espec?fica por modelo. Amazon Home e servi?os existentes s?o preservados.
- Atualiza??o sobre a instala??o existente, mantendo assinatura, temas, prefer?ncias e dados.

LabsWill Launcher 1.3.6

- Corrige a inicialização da Home em aparelhos afetados pela nova área de rolagem.

LabsWill Launcher 1.3.5

- Destaques, Continuar assistindo e a grade de apps agora rolam juntos na Home; o cabeçalho permanece fixo e o controle remoto navega entre as seções.

LabsWill Launcher 1.3.4

- Corrige a grade de apps que ficava fora da área visível quando Destaques do Willflix e Continuar assistindo estavam ativos; a fileira do dock agora aparece logo abaixo das faixas.

LabsWill Launcher 1.3.3

- Destaques Willflix agora aparecem em um carrossel próprio antes de Continuar assistindo.
- Separação visual e hierarquia reforçadas entre destaque, retomada e dock de apps; navegação por controle remoto acompanha essa ordem.
- Segue o padrão de featured carousel para TV: imagem com scrim, título, sinopse curta e ação clara.
- Configuração do botão Home mais fácil de encontrar: seção Fire TV no topo; a ativação local depende do suporte a loopback ADB no firmware.
- Primeira abertura em Fire TV oferece instalar o Home on Fire oficial como app separado, com confirmação do instalador do Android.
- O APK do complemento é verificado por SHA-256 e certificado; o release inclui o código-fonte e a licença GPL-3.0-or-later.
- Instalar não concede `WRITE_SECURE_SETTINGS` nem ativa o serviço. Alguns Fire OS exigem ADB externo uma vez; mantenha apenas um redirecionador Home ativo.

LabsWill Launcher 1.3.2

- Ativação do `HomeKeyService` via ADB local quando o Fire OS não lista o serviço em Acessibilidade; funciona sem PC apenas em firmwares que aceitam ADB iniciado pela própria TV.
- Preserva os serviços de Acessibilidade já ativos e não altera o HOME da Amazon.
- Recusa ativar o redirecionamento se o serviço do Home on Fire estiver ativo, evitando dois interceptadores.
- Compatibilidade ainda precisa ser confirmada por modelo e versão do Fire OS.

LabsWill Launcher 1.3.1

- Redirecionamento do botão Home integrado ao launcher para Fire TV, sem app auxiliar.
- Amazon Home permanece instalado, habilitado e como HOME do sistema.
- A configuração usa o serviço interno de Acessibilidade; valide o controle físico no modelo/firmware da TV.

- Novo nome, ícone LW, banner e identidade LabsWill.
- Temas, recursos e configurações da base preservados.
- Atualizações pelo repositório Willyanlz/labswill-launcher, com assinatura estável e SHA-256.
- Migração dos repositórios antigos sem desinstalar ou apagar dados.
- Continuar assistindo na home, até 20 itens sem limite por aplicativo.
- Destaques opcionais do Willflix com banner, sinopse e abertura direta no player.
- Localização configurável no dispositivo, sem cidade pessoal embutida no APK público.

Base: Matcher / CleanYourTV, créditos e licença MIT preservados. Nenhum código do app Home on Fire foi incorporado; a função interna usa o `HomeKeyService` do LabsWill.
