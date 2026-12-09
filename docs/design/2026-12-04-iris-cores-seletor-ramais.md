# Cores dos ramais e seletor de ramal

Autoria: ÍRIS (UX e produto). Data: 04/12/2026. Tarefas: S-051 (cores) e S-053 (seletor).
Status: **proposta aprovada pelo Luciano na regra de cor e no seletor; aguarda implementação pelo Hefesto.** Nenhum código alterado.
Fonte da cor: amostragem dos traçados na imagem da malha enviada em 03/12 (arquivo de 1125×455, mesmo original do anexo de 04/12). Os hex são estimados por amostragem e devem ser conferidos a olho contra a imagem oficial antes do build.

## 1. Regra de cor

- **Hex base**: identidade do ramal. Usada em legendas, cabeçalhos e lista de ramais.
- **Neon**: rastreio ativo, sobre o mapa escuro (fundo #03221C).
- **Apagado**: sem rastreio, sobre o mapa claro (fundo branco). Mais escuro que o base, mesma matiz.
- Sem cinza em nenhum ramal.

## 2. Tabela de cores

Contraste calculado pela fórmula WCAG (razão de luminância). Mínimo exigido: 3:1 contra o fundo do mapa onde a cor é usada.

| Ramal | Hex base | Neon (mapa escuro) | Apagado (mapa claro) | Base vs branco | Neon vs #03221C | Apagado vs branco |
|---|---|---|---|---|---|---|
| Deodoro | #B82040 | #FF3D66 | #6F2031 | 6,33 | 4,89 | 10,90 |
| Santa Cruz | #60A848 | #6EFF3D | #346F20 | 2,92 | 12,83 | 6,10 |
| Japeri | #2098C8 | #3DC8FF | #20586F | 3,29 | 8,73 | 7,82 |
| Paracambi | #70C0D8 | #3DD2FF | #205D6F | 2,05 | 9,49 | 7,35 |
| Belford Roxo | #503090 | #7E3DFF | #3A206F | 9,69 | 3,20 | 12,99 |
| Saracuruna | #E08028 | #FF9A3D | #6F4620 | 2,88 | 7,96 | 8,16 |
| Vila Inhomirim | #A8A040 | #FFF03D | #6F6920 | 2,70 | 14,23 | 5,65 |
| Guapimirim | #F8D030 | #FFD83D | #6F5F20 | 1,49 | 12,12 | 6,30 |

### Limites conhecidos (VERIFICADO por cálculo)

- **Base sobre branco abaixo de 3:1** em Santa Cruz, Paracambi, Saracuruna, Vila Inhomirim e Guapimirim. Por isso o hex base não é usado como cor de linha sobre o mapa claro; o mapa usa o apagado.
- **Neon sobre fundo escuro** fica em 3,20 para Belford Roxo, no limite. Qualquer escurecimento do fundo derruba esse caso; o fundo do mapa não pode ficar mais escuro que #03221C sem recalcular.
- **Apagado sobre fundo escuro** cai abaixo de 3:1 em quase todos (ex.: 1,29 em Belford Roxo). Por isso o apagado nunca é usado sobre o mapa escuro.

## 3. Seletor de ramal (tela de trem)

Referência: artefato "Malha Viva em 3D". Copia-se o cartão superior com o nome do ramal e o segmento de duas opções ("Seguir trem / Visão geral"). Sem login.

**Local:** cartão do topo da tela de trem, no lugar do título fixo "Ramal Santa Cruz".

**Estados de cada opção:**

| Estado | Visual | Comportamento |
|---|---|---|
| Ativo (selecionado e rastreado) | cor neon, marcador de posição, rótulo "Ativo" | traçado neon e trens no mapa |
| Rastreando (rastreado, não selecionado, trem recebido agora) | hex base, com anel escuro, rótulo "Rastreando" | no mapa, o traçado fica apagado e os trens não aparecem; só o seletor indica |
| Inativo (rastreado, sem trem recebido agora) | hex base, com anel escuro, rótulo "Sem trem agora" | igual ao Rastreando; o rótulo muda |
| Sem rastreio | apagado, com anel escuro, rótulo "Sem rastreio" | ramal sem rastreio; a troca é permitida, sem trens |
| Carregando | esqueleto no lugar do nome | aguarda o traçado do ramal |
| Erro de rede | texto + ação "tentar de novo" | não troca o ramal até o retorno |

Regra: a cor não é o único sinal. Cada estado tem rótulo textual. "Rastreando" e "Inativo" usam a mesma cor e se diferenciam pelo texto, porque ambos são o mesmo ramal rastreado.

**Troca sem reinício:**
- A câmera vai para o novo ramal sem reiniciar o app.
- Traçado e estações são substituídos pelos do novo ramal.
- Sinais brutos da tela anterior são limpos.
- O trem mantém o último estado conhecido até chegar sinal novo. Não há reinício da sessão de rastreio.

**Acessibilidade:**
- Fonte em 130%: o rótulo quebra em duas linhas e o seletor passa a ser lista vertical. Nenhum texto é cortado.
- Alvo de toque mínimo de 48 px.
- Estado comunicado por texto, não só por cor.

## 4. Fora de escopo

- Lógica de rastreio, posição e envio de dados.
- Login e identificação de usuário.
- Backend, migrações e pertencimento de estações.
- v2 de implantação de rastreio em todos os ramais ao mesmo tempo: consolidação da ATENA com MÍMIR.

## 4.1 Decisões aprovadas pelo Luciano (04/12)

- Regra de cor por fundo: base = identidade; neon sobre mapa escuro; apagado sobre mapa claro.
- Hex base de Santa Cruz (#60A848, 2,92:1 sobre branco) fica como identidade no seletor, com anel escuro.
- Exceção aceita: linha neon com contorno #03221C de 9 px quando o mapa está claro.
- Pendente: conferir o tom contra a malha original em tamanho maior (não recebido ainda).

## 5. Próximo passo

Hefesto implementa as cores e o seletor depois de aprovação do Luciano para execução. Antes do build, conferir os hex contra a imagem oficial em tamanho maior, se disponível.
