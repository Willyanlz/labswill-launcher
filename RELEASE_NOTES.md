# LabsWill Launcher 1.3.27

- Novo **Gerenciador** nas Configurações (porte do Stickman, MIT): controle remapeável botão a botão (pressionar, toque duplo e segurar, perfis por app), tarefas e memória, velocidade, sono, privacidade, limpeza do sistema com desfazer, atalhos e status — tudo em português.
- Nova ponte ADB interna via VPN: permissões de TV, launcher padrão, restaurar e force-stop funcionam sem computador.
- Instalador de apps com catálogo próprio do LabsWill e atualização automática enquanto a TV dorme.

# LabsWill Launcher 1.3.26

- Banner de Destaques mais alto (42% da altura da tela, até 250dp): a imagem aparece melhor, com menos corte. O restante da home não muda.

# LabsWill Launcher 1.3.25

- Cinco minutos de inatividade para o protetor e vidro Preto puro (OLED) passam a ser os padrões. Preferências explícitas continuam prevalecendo.

# LabsWill Launcher 1.3.24

- O protetor de tela automático aguarda a Home ficar em primeiro plano e a reprodução de áudio em segundo plano terminar.
- O guia explica como desligar o protetor nativo da TV e configurar cinco minutos no LabsWill.

# LabsWill Launcher 1.3.23

- Mantém a rotação automática dos Destaques quando o cartão recebe o foco na inicialização ou ao apertar Home.
- Reinicia a contagem de 12 segundos ao trocar de Destaque com as setas do controle.

# LabsWill Launcher 1.3.22

- Consulta o manifesto público da release se a API do GitHub limitar a consulta de atualização.

# LabsWill Launcher 1.3.21

- Distingue Voltar de Home no redirecionamento da tela da Amazon.

# LabsWill Launcher 1.3.20

- Restaura a posição e o cartão focado ao voltar de um app, inclusive quando o Fire OS devolve o foco ao cabeçalho.

# LabsWill Launcher 1.3.19

- Consolida a abertura nos Destaques, o redesenho do dock no retorno e a compatibilidade do atualizador com o Fire OS 7.

# LabsWill Launcher 1.3.18

- Corrige a leitura dos certificados durante a atualização no Fire OS 7. O atualizador continua verificando o SHA-256 e os certificados do APK.

# LabsWill Launcher 1.3.17

- Abre no topo da tela inicial ao ligar ou apertar Home, com foco nos Destaques quando disponíveis.
- Preserva a posição ao voltar de outro app com Voltar.
- Recalcula a área do dock quando a janela volta ao primeiro plano e mantém um único recorte vertical para a home com Destaques.

# LabsWill Launcher 1.3.16

- Usa o serviço nativo do LabsWill para Home e abertura após reiniciar a Fire TV.
- Atualiza o guia para configurar e verificar o serviço nativo.
- Redesenha o recorte da tela inicial ao voltar de outro app, evitando a faixa que escondia o dock no Fire OS.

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
- O APK do complemento é verificado por SHA-256 e certificado; o release inclui o código-fonte e a licença GPL-3.0-or-later.
- Instalar não concede `WRITE_SECURE_SETTINGS` nem ativa o serviço. Alguns Fire OS exigem ADB externo uma vez; mantenha apenas um redirecionador Home ativo.

LabsWill Launcher 1.3.2

- Ativação do `HomeKeyService` via ADB local quando o Fire OS não lista o serviço em Acessibilidade; funciona sem PC apenas em firmwares que aceitam ADB iniciado pela própria TV.
- Preserva os serviços de Acessibilidade já ativos e não altera o HOME da Amazon.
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

Base: Matcher / CleanYourTV, créditos e licença MIT preservados.
