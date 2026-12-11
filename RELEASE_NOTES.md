# LabsWill Launcher 1.3.34

- **Correção do cartão Home da Amazon:** apertar o botão **Home** do controle durante a visita à home da Amazon agora volta para o LabsWill. Na v1.3.33 a volta dependia de um caminho que o Fire TV não entrega, e a visita nunca encerrava pelo Home.
- O cartão **Home da Amazon** agora só aparece em aparelhos que têm a home da Amazon (Fire TV). Em outros aparelhos ele não é mostrado.
- Configurações, regras do remapeador e ordem dos cartões existentes são preservadas.

# LabsWill Launcher 1.3.33

- Novo cartão **Home da Amazon** na grade da Central de Controle: abre a home original do Fire TV sem sair do LabsWill. Segure OK para reordená-lo, como os outros cartões.
- Durante a visita à home da Amazon, o LabsWill não te puxa de volta sozinho. Para retornar, aperte o botão **Home** do controle.
- Configurações, regras do remapeador e ordem dos cartões existentes são preservadas; o novo cartão entra no fim da grade.

# LabsWill Launcher 1.3.32

- Corrigida a instalação do remapeador na Fire TV: o próprio Android entrega o executável em uma pasta acessível ao shell. A pasta externa usada na versão anterior também era bloqueada pelo Fire OS.
- Atualização instalada e testada na Fire TV: o remapeador inicia automaticamente e a regra Prime Video → Willflix é salva e aplicada sem o erro anterior. Configurações e regras existentes são preservadas.
- Gerenciador integrado à grade da Central de Controle, com ícone vetorial e a mesma navegação dos outros cartões. Segure OK para reordená-lo.
- A publicação passa a verificar o empacotamento do remapeador dentro do APK, evitando uma versão sem o executável funcional.

# LabsWill Launcher 1.3.31

- **Correção do remapeador (parte 2):** na v1.3.30 o binário do remapeador passou a ser extraído do próprio APK, mas para a pasta privada do app — e a bridge, que executa o remapeador como usuário shell do sistema, não tem permissão de leitura nessa pasta, então ele continuava sem iniciar (o motivo aparecia na página Status do Gerenciador). Agora a extração vai para a pasta externa do app (Android/data), que a bridge consegue ler.
- Todo o resto da v1.3.30 permanece: **Gerenciador** como primeiro item da modal da engrenagem e o diagnóstico do remapeador na página Status.
- **Aviso:** mapeamentos de botões criados no remapeador antigo não migram. Recrie os seus em **Gerenciador → Controle**.

# LabsWill Launcher 1.3.30

- **Correção do remapeador de botões:** o binário do remapeador agora é extraído do próprio APK durante a configuração. Desde a v1.3.27 ele era copiado de uma pasta onde o Android não o entrega como arquivo (o APK o carrega direto, sem extrair), então o remapeador nunca iniciava e o remapeamento de botões não aplicava — a automação em segundo plano funcionava, o remapeador não.
- **Gerenciador na engrenagem:** a opção **Gerenciador** agora é o primeiro item da modal que abre ao clicar na engrenagem na home.
- **Aviso:** mapeamentos de botões criados no remapeador antigo não migram. Recrie os seus em **Gerenciador → Controle**.

# LabsWill Launcher 1.3.29

- **Gerenciador no menu da engrenagem:** a opção **Gerenciador** agora aparece no menu rápido da engrenagem no topo da home, sem precisar entrar nas Configurações.
- **Correção:** o remapeador de botões volta a usar o binário de 32 bits, o mesmo do projeto original — o binário de 64 bits das versões anteriores não subia em Fire TVs de 64 bits, então o remapeamento não aplicava.
- Se o remapeador ainda assim não iniciar, a página **Status** do Gerenciador agora mostra o erro dele em texto, em vez de só dizer que não está rodando.

# LabsWill Launcher 1.3.28

- **Correção:** a tela **Controle** do Gerenciador volta a navegar pelos botões do controle desenhado usando o D-pad — uma linha de roteamento de teclas do código original se perdeu no porte da v1.3.27.
- Auditoria completa da ponte ADB e do Gerenciador contra o código original (chave, sessão, daemon, avisos de erro): nenhum outro defeito encontrado.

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
