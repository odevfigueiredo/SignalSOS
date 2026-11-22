# Pesquisa aplicada ao SignalSOS 0.3

## Prioridade sob pressão

O guia de comunicação em emergências do CDC recomenda mensagens concisas, claras e orientadas à ação, considerando que a pressão pode reduzir a capacidade de leitura e retenção. A tela inicial do SignalSOS oferece três ações com nomes explícitos. GPS e contatos têm abas fixas e rotuladas. Durante a emissão, o controle inferior dá lugar a **Parar sinal**. Na emissão pela tela, a área que pulsa fica acima desse controle. [CDC, Messages and Audiences](https://www.cdc.gov/cerc/media/pdfs/CERC_Messages_and_Audiences.pdf)

## Hierarquia e acessibilidade

As três modalidades têm o mesmo peso visual porque a escolha depende da situação. O destaque quente identifica a aba selecionada, a ação principal do GPS e a parada. Ícones acompanham nomes escritos. Estados de localização e progresso também aparecem por extenso. A interface usa controles nativos, alvos de pelo menos 48 dp, texto em sp e áreas roláveis. A composição em duas colunas do GPS passa para uma coluna em telas estreitas ou com fonte maior. As margens de segurança do Android protegem a navegação e a parada das barras do sistema. [Material 3, cores](https://m3.material.io/styles/color/the-color-system/key-colors-tones) · [Android, acessibilidade visual e motora](https://developer.android.com/design/ui/mobile/guides/foundations/accessibility) · [Android, escala de fonte](https://developer.android.com/about/versions/14/features#non-linear-font-scaling) · [Android, margens do sistema](https://developer.android.com/develop/ui/views/layout/edge-to-edge)

Os pares de referência da paleta foram calculados pelo método de luminância relativa do W3C. São **15,50:1** para texto principal sobre cartão, **9,20:1** para texto secundário sobre cartão, **5,82:1** para texto secundário mais discreto sobre a superfície elevada e **10,07:1** para o texto escuro sobre a ação quente. Esses pares descrevem superfícies sólidas. A fotografia da abertura usa área de respiro escura e uma camada de proteção sob o texto. [W3C, contraste](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html)

## Emissão luminosa

O ciclo mantém a unidade de 240 ms e as três repetições do SOS contínuo, com 19,92 s de duração nominal. Sem interrupções, a sequência tem até três inícios de pulso e até cinco transições em uma janela de um segundo. O app bloqueia o reinício luminoso por um segundo após o fim ou a interrupção. Há um aviso antes do uso e o som fica disponível como outra forma de sinalizar. A referência do W3C orienta a redução de risco e o teste mede a sequência nominal. O brilho e a emissão física variam com o aparelho. [UIT, sinal contínuo](https://search.itu.int/history/HistoryDigitalCollectionDocLibrary/4.117.43.en.100.pdf#page=133) · [W3C, técnica G19](https://www.w3.org/WAI/WCAG22/Techniques/general/G19)

## Localização e chamadas

A localização precisa é pedida ao tocar em **Obter coordenadas**. A tela distingue acesso aproximado, permissão negada, GPS desativado, busca e leitura disponível. A busca dura até dois minutos e pode ser cancelada. Uma leitura recente do aparelho é identificada como anterior. A idade deriva do relógio monotônico e o texto de compartilhamento inclui a hora de captura em UTC quando disponível. A cópia marca a informação como sensível para o Android. O aplicativo trabalha com a localização em memória e o usuário escolhe quando copiar ou abrir o menu de compartilhamento. [Android, permissões de localização](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime) · [Android, cópia de dados sensíveis](https://developer.android.com/develop/ui/views/touch-and-input/copy-paste)

A lista de contatos mostra o serviço e o número. O app preenche o discador com `ACTION_DIAL` e a confirmação fica no discador. A verificação do APK confere que permissões de internet, ligação direta e envio de SMS estão ausentes. [Android, intenções de telefonia](https://developer.android.com/guide/components/intents-common#Phone) · [Ministério das Comunicações, números de emergência](https://www.gov.br/mcom/pt-br/noticias/2026/setembro/emergencia-voce-sabe-para-quem-ligar-quando-precisa-de-ajuda/)

## Validação e próximos testes

As capturas do README registram a interface nativa em execução e usam uma localização simulada. A próxima rodada em aparelho físico deve verificar alcance e resposta da lanterna, audibilidade nos alto-falantes e em fones, aquisição GPS a céu aberto em modo avião e a navegação completa com TalkBack. Vale medir o tempo para localizar **Parar sinal** e **Copiar coordenadas** em tarefas simuladas antes de aumentar a quantidade de opções. [Android, validação de acessibilidade em Views](https://developer.android.com/guide/topics/ui/accessibility/views/testing-views)

## Arte do cartão SOS

A imagem do sinalizador foi criada com o ImageGen integrado e é distribuída [dentro do APK](../app/src/main/res/drawable-nodpi/signal_beacon.webp).

<details>
<summary>Prompt usado no ImageGen</summary>

> undefined

</details>
