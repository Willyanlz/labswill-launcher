LabsWill Launcher 1.3.2

- Ativação do `HomeKeyService` via ADB local quando o Fire OS não lista o serviço em Acessibilidade; requer ADB Debugging e autorização na TV, sem PC.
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
