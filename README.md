# LabsWill Launcher

![LabsWill](assets/labswill-mark.svg)

Seu launcher para Android TV e Fire TV: temas Liquid Glass, aplicativos, widgets, busca, controle remoto, **Continuar assistindo na home** e destaques do Willflix com abertura direta no player.

Projeto independente mantido pela LabsWill, baseado em **Matcher** (ryslavy) e **CleanYourTV** (Gathin). Histórico, temas, funcionalidades e avisos de licença foram preservados. Consulte [LICENSE](LICENSE), [créditos](CREDITS.md) e a [documentação original](MATCHER_README.md). A licença existente é MIT; esta edição não altera os créditos dos autores anteriores.

## Instalar com uma IA pelo IP

Copie: **?Leia [INSTALAR_COM_IA.md](INSTALAR_COM_IA.md) e configure o LabsWill Launcher na minha TV em `<IP>:<PORTA>`.?** O guia identifica o modelo, valida o APK oficial, preserva configura??es, configura Home on Fire na Fire TV e aplica apenas limpezas seguras para aquele aparelho. A Amazon Home permanece instalada e habilitada.

## Instalar e atualizar

- [Baixar a versão mais recente em Releases](https://github.com/Willyanlz/labswill-launcher/releases/latest).
- Quem já usa o Matcher Willflix desta conta pode instalar como atualização: assinatura e identidade interna foram preservadas, mantendo configurações, temas e integrações.
- O identificador Android continua `com.willyanlz.matcher` por compatibilidade; o nome exibido é **LabsWill Launcher**.
- Em Configurações → Atualizações (GitHub), o repositório padrão é **`Willyanlz/labswill-launcher`**. A migração troca apenas os repositórios antigos da nossa edição; outros repositórios escolhidos explicitamente são preservados.
- A verificação semanal fica ativa por padrão, respeitando quem a desligou explicitamente. O Android pode solicitar confirmação para instalar uma atualização.
- Cada release inclui o APK assinado do launcher, o APK oficial separado do Home on Fire, `manifest.json`, SHA-256, fonte do complemento e licença GPL. O instalador do Android pede confirmação para o app separado.

**Fire TV:** na primeira abertura, o launcher oferece instalar o Home on Fire oficial como app separado; também é possível fazê-lo em **Configurações → Fire TV**. É necessário confirmar a instalação no sistema. O app não concede permissões nem ativa o redirecionamento sozinho: alguns Fire OS exigem ADB externo uma vez para conceder `WRITE_SECURE_SETTINGS`. Escolha apenas um redirecionador Home ativo. Consulte o [guia Fire TV](docs/amazon-fire-tv.md).

## Home e downloads

Destaques, Continuar assistindo e aplicativos compartilham uma rolagem vertical, com o rel?gio e cabe?alho fixos fora da ?rea rol?vel. O foco do D-pad acompanha cada se??o. O banner maior d? mais espa?o ? imagem, ao t?tulo e ? sinopse, seguindo a hierarquia de [carross?is de destaque para TV do Android](https://developer.android.com/design/ui/tv/guides/components/featured-carousel).

No fim da grade h? **Baixar UniTV** e **Baixar Willflix TV**. O clique inicia o download no gerenciador Android; voc? pode sair dessa tela durante o download. Ao voltar, o mesmo download continua. A instala??o exige confirma??o Android e, quando necess?rio, permiss?o para instalar apps desta origem. N?o ? solicitado acesso geral ao armazenamento. Um download com erro oferece nova tentativa, sem travar a navega??o. Bloqueios de seguran?a do pr?prio aparelho s?o informados e respeitados: o atalho n?o garante que todo APK de terceiros seja aceito pelo Fire OS.

## Recursos preservados

Temas e wallpapers, seis estilos de vidro, fontes, widgets e relógio, atalhos e remapeamento do controle, pastas, busca e biblioteca de apps. A fileira opcional Continuar assistindo suporta até 20 entradas sem cota por aplicativo. A integração opcional com Willflix lê somente metadados locais autorizados e acompanha o perfil ativo, sem copiar credenciais ou consultar APIs continuamente.

O monograma LW, o banner e os textos desta edição identificam a LabsWill. Veja a [captura real da home v1.3.7](docs/GALLERY.md). Configurações de localização pertencem ao dispositivo: o APK público não inclui a cidade pessoal do mantenedor. Defina sua cidade nas configurações do launcher.

## Desenvolvimento

Java 17 e Android SDK 34. A arquitetura de overlays é mantida: `patches/` é a fonte versionada; `cleanyourtv/` é uma cópia ignorada do upstream fixado em `release-config.json`. As orientações técnicas estão em [AGENTS.md](AGENTS.md), [SKILL.md](SKILL.md) e [UPDATE.md](UPDATE.md). Mudanças visuais devem preservar os invariantes de renderização e a navegação por D-pad.

```powershell
python tools/build_labswill.py --signing CAMINHO_PRIVADO/signing.json --sdk CAMINHO_SDK --java CAMINHO_JDK_17
python tools/test_release.py
```

As chaves ficam fora do Git. O build local gera o mesmo contrato de atualização em `dist/`. Não use parâmetros de cidade pessoal para um APK público. O histórico anterior permanece disponível; mudanças nesta edição não dependem de revisão dos projetos originais.

Para publicar, atualize `release-config.json` e `RELEASE_NOTES.md`, valide e envie uma tag correspondente (por exemplo `v1.3.6`). O workflow testa, executa lint, compila, verifica os certificados esperados e publica o launcher, o complemento Home on Fire, o manifesto, os checksums, a licença e o arquivo-fonte. A assinatura usa as quatro secrets `RELEASE_KEYSTORE_*` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`, nunca valores no código.

A versão inicial foi validada em Fire TV AFTKM/Fire OS 8. Outros modelos precisam de validação própria. A disponibilidade dos títulos e das miniaturas continua dependendo do app/provedor responsável; o launcher não fornece fontes de vídeo.
