<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&amp;color=0:7F1D1D,100:EA580C&amp;height=190&amp;section=header&amp;text=SignalSOS&amp;fontSize=52&amp;fontColor=ffffff&amp;animation=fadeIn&amp;fontAlignY=35&amp;desc=Sinaliza%C3%A7%C3%A3o%20de%20emerg%C3%AAncia%2C%20mesmo%20sem%20internet&amp;descAlignY=58&amp;descSize=17" alt="SignalSOS" />

<div align="center">
  <p><strong>Sinais de socorro por lanterna, tela e som, com consulta de coordenadas GPS e acesso rápido aos serviços de emergência.</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Status-Em_desenvolvimento-C2410C?style=for-the-badge" alt="Status: em desenvolvimento" />
    <img src="https://img.shields.io/badge/Vers%C3%A3o-0.3.0-9A3412?style=for-the-badge" alt="Versão 0.3.0" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 8.0 ou superior" />
    <img src="https://img.shields.io/badge/Opera%C3%A7%C3%A3o-Offline-111827?style=for-the-badge" alt="Operação offline" />
  </p>
</div>

[![Compilar e testar SignalSOS](https://github.com/odevfigueiredo/SignalSOS/actions/workflows/build-apk.yml/badge.svg?branch=main)](https://github.com/odevfigueiredo/SignalSOS/actions/workflows/build-apk.yml)

---

## 🚨 Sobre

**SignalSOS** é um aplicativo Android de **sinalização manual de emergência**. Ele permite emitir sinais de socorro pela lanterna, pela tela ou pelo alto-falante, consultar a localização do dispositivo e abrir rapidamente o discador para números de emergência no Brasil.

A emissão dos sinais e a consulta ao GPS podem funcionar **sem acesso à internet**. O envio de coordenadas e as ligações dependem dos aplicativos, da cobertura e dos serviços disponíveis no aparelho.

<div align="center">
  <a href="screenshots/sos.png"><img src="screenshots/sos.png" width="340" alt="Tela inicial do SignalSOS com atalhos para lanterna, tela e som e navegação inferior" /></a>
  <br>
  <sub>As três formas de sinalizar aparecem logo ao abrir o aplicativo.</sub>
</div>

---

## ✨ Funcionalidades

- **Interface:** abas SOS, GPS e Contatos em uma barra inferior. Durante a emissão, **Parar sinal** fica fixo embaixo da tela.
- **Sinalização SOS:** emissão do padrão Morse `...---...` usando lanterna, tela ou áudio.
- **Ciclos controlados:** três repetições do sinal por acionamento, em aproximadamente 20 segundos.
- **Interrupção imediata:** botão **Parar sinal** e interrupção automática quando o aplicativo sai do primeiro plano.
- **Consulta de GPS:** obtenção das coordenadas do dispositivo, com busca cancelável de até dois minutos e solicitação de localização precisa.
- **Dados de localização:** identificação de leituras antigas e indicação de idade e precisão estimada, quando disponíveis.
- **Cópia e compartilhamento:** possibilidade de copiar ou compartilhar uma leitura com menos de 30 minutos.
- **Contatos de emergência:** atalhos para abrir o discador com **190**, **192**, **193** e **199**.
- **Uso offline:** sinais locais e GPS independentes de conexão com a internet, respeitando as limitações do dispositivo.

> O SignalSOS não envia mensagens nem realiza chamadas automaticamente. O usuário escolhe se deseja compartilhar informações ou iniciar uma ligação.

---

## 📱 Telas do aplicativo

<table align="center">
  <tr>
    <td align="center"><a href="screenshots/sinal-ativo.png"><img src="screenshots/sinal-ativo.png" width="226" alt="Emissão SOS por som com indicador de ciclo, progresso e controle fixo Parar sinal" /></a></td>
    <td align="center"><a href="screenshots/gps.png"><img src="screenshots/gps.png" width="226" alt="Tela de GPS com latitude, longitude, precisão, idade e opções para copiar ou compartilhar" /></a></td>
    <td align="center"><a href="screenshots/contatos.png"><img src="screenshots/contatos.png" width="226" alt="Contatos brasileiros com números e botões para abrir o discador" /></a></td>
  </tr>
  <tr>
    <td align="center"><sub>Emissão em andamento</sub></td>
    <td align="center"><sub>Posição GPS</sub></td>
    <td align="center"><sub>Contatos de emergência</sub></td>
  </tr>
</table>

Capturas do APK executado em um emulador Android 16 em modo avião. As coordenadas são simuladas.

---

## 🧱 Tecnologias

<div align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/JDK_17-ED8B00?style=for-the-badge&amp;logo=openjdk&amp;logoColor=white" alt="JDK 17" />
  <img src="https://img.shields.io/badge/Gradle-02303A?style=for-the-badge&amp;logo=gradle&amp;logoColor=white" alt="Gradle" />
  <img src="https://img.shields.io/badge/GPS-9A3412?style=for-the-badge" alt="GPS" />
  <img src="https://img.shields.io/badge/C%C3%B3digo_Morse-C2410C?style=for-the-badge" alt="Código Morse" />
  <img src="https://img.shields.io/badge/GitHub_Actions-2088FF?style=for-the-badge&amp;logo=githubactions&amp;logoColor=white" alt="GitHub Actions" />
</div>

---

## 📱 Como usar

### 1. Emitir um sinal de socorro

1. Abra o aplicativo e escolha **Lanterna**, **Tela** ou **Som**.
2. Inicie a sinalização para emitir três sequências de SOS (`...---...`).
3. Utilize **Parar sinal** para encerrar a emissão antes do fim do ciclo.

O sinal também é interrompido quando o aplicativo sai do primeiro plano. Após uma emissão luminosa, aguarde um segundo para reiniciá-la.

### 2. Consultar sua localização

1. Na aba **GPS**, toque em **Obter coordenadas** e conceda a **permissão de localização precisa**.
2. Mantenha o aplicativo aberto enquanto o GPS procura uma posição, por até dois minutos. Toque em **Cancelar busca** para interromper.
3. Confira as coordenadas, a idade da leitura e a precisão estimada, quando informada.
4. Copie ou compartilhe a posição se a leitura tiver **menos de 30 minutos**.

> Uma localização recente não significa necessariamente uma localização exata. Confira a idade e a precisão da leitura antes de enviá-la.

### 3. Solicitar ajuda

O aplicativo disponibiliza atalhos para os seguintes serviços brasileiros:

| Número | Serviço |
|:--:|---|
| **190** | Polícia Militar |
| **192** | SAMU |
| **193** | Corpo de Bombeiros |
| **199** | Defesa Civil |

Os atalhos **abrem o discador**; a ligação não é iniciada automaticamente. Também é possível copiar as coordenadas e compartilhá-las pelo aplicativo escolhido.

---

## 🗂️ Arquivos e distribuição

O projeto utiliza um módulo Android `app/` e o Gradle Wrapper para compilação.

```text
SignalSOS/
├── .github/
│   └── workflows/
│       └── build-apk.yml       # Workflow de compilação e testes
├── app/                        # Aplicativo Android
├── screenshots/                # Capturas da interface em execução
├── gradlew                     # Gradle Wrapper para Linux/macOS
├── gradlew.bat                 # Gradle Wrapper para Windows
└── README.md
```

> A estrutura acima resume os componentes usados nas instruções de compilação. Outros diretórios e arquivos podem existir no repositório.

---

## 🚀 Instalação e compilação

### 1. Requisitos

- **Android 8.0 ou superior** para executar o aplicativo.
- **JDK 17** para compilar.
- **Android SDK Platform 35** e **Build Tools 34.0.0**.
- Android Studio ou terminal com o SDK configurado.

### 2. Obtenha o código

```bash
git clone https://github.com/odevfigueiredo/SignalSOS.git
cd SignalSOS
```

### 3. Compile o APK de testes

**Windows (PowerShell):**

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug
```

**Linux/macOS:**

```bash
bash ./gradlew :app:assembleDebug :app:lintDebug
```

O APK gerado estará em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

A primeira compilação pode precisar de internet para baixar ferramentas e dependências. Se uma pasta sincronizada pelo OneDrive causar falhas na compilação, utilize uma cópia do projeto fora da pasta sincronizada.

### 4. Instale no Android

Transfira o APK para o celular e abra-o, ou instale por USB com o Android Debug Bridge:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

O APK da variante `debug` é assinado com uma **chave de depuração**, apropriada para testes. Não deve ser tratado como uma versão de produção.

Prefira compilar o APK de teste a partir de uma revisão identificada ou obter o artefato correspondente em [GitHub Actions](https://github.com/odevfigueiredo/SignalSOS/actions). Os APKs de depuração históricos permanecem preservados, mas não constituem releases de produção. A [demonstração offline](SignalSOS_Demonstracao_Offline.html) pode ser aberta no navegador. A demonstração oferece sinais por tela e som. A localização nela depende das permissões e do navegador.

---

## 🧪 Testes e qualidade

O fluxo de integração contínua prepara **JDK 17**, **Android SDK 35** e **Build Tools 34.0.0** e executa:

- Testes Java da cadência Morse, da validade de coordenadas e da formatação de localização.
- Compilação do APK de depuração (`:app:assembleDebug`).
- Análise estática pelo Android Lint (`:app:lintDebug`).
- Verificação da assinatura e das permissões do APK. O fluxo falha se encontrar internet, ligação direta ou envio de SMS.
- Publicação do APK compilado como artefato no GitHub Actions.

Para executar os testes de lógica em um terminal Bash com JDK 17:

```bash
mkdir -p build/checks
javac --release 17 -encoding UTF-8 -d build/checks \
  app/src/main/java/br/com/signalsos/offline/Morse.java \
  app/src/main/java/br/com/signalsos/offline/GpsFix.java \
  tests/MorseTest.java tests/GpsFixTest.java
java -cp build/checks MorseTest
java -cp build/checks br.com.signalsos.offline.GpsFixTest
```

No GitHub, abra **Actions → Compilar e testar SignalSOS**, execute o fluxo e, quando a compilação concluir com sucesso, baixe o artefato `signalsos-debug-apk`.

### Validação da versão 0.3.0

- Os testes de Morse e coordenadas passaram. O APK foi compilado, teve a assinatura conferida e passou pelo Android Lint sem erros.
- Em Android 16, com modo avião ativo, a emissão pela tela concluiu três ciclos e parou ao ir para segundo plano. A interface de áudio iniciou a sinalização e respondeu ao botão **Parar sinal**.
- No GPS, conferi a permissão aproximada, o cancelamento da busca, a leitura simulada, a cópia e a abertura do compartilhamento. A lista mostrou os quatro números e o atalho da Polícia Militar abriu o discador sem ligar.
- Em uma tela de 320 dp com a fonte do Android em 200%, conferi os alvos da navegação inferior, o acesso aos controles por rolagem e as coordenadas em uma coluna.

### Verificação em dispositivo

Teste em um aparelho Android real, preferencialmente em **modo avião**, para conferir:

- A emissão e a interrupção do sinal por lanterna, tela e som.
- A busca de GPS em ambiente aberto e a informação de precisão/idade da leitura.
- O comportamento do aplicativo ao sair do primeiro plano.
- Os atalhos do discador e a opção de compartilhamento, **sem realizar chamadas de emergência para testes**.

---

## ⚠️ Segurança e limitações

- Os sinais luminosos são intermitentes. Evite apontá-los diretamente para pessoas fotossensíveis.
- A lanterna depende da presença e disponibilidade do flash; ela pode não funcionar se a câmera estiver ocupada.
- O áudio respeita o volume de mídia e a saída sonora configurados no Android.
- O GPS pode apresentar atraso ou indisponibilidade em ambientes fechados e não garante precisão exata.
- A sinalização visual e sonora não garante que alguém perceba o pedido de socorro.
- Chamadas telefônicas e compartilhamento externo dependem da infraestrutura e dos serviços disponíveis.

> **Em uma emergência real, priorize o contato direto com o serviço de emergência adequado sempre que houver um meio disponível.** O aplicativo é uma ferramenta complementar de sinalização, não um substituto do atendimento profissional.

---

## 🧭 Pesquisa de design

A [pesquisa aplicada ao SignalSOS](docs/DECISOES_DE_DESIGN.md) reúne as fontes, a análise de contraste e as decisões sobre uso sob pressão, controles de sinalização e privacidade do GPS.

---

<div align="center">
  <sub>Desenvolvido por <a href="https://github.com/odevfigueiredo">Jonatha Figueiredo</a>.</sub>
</div>


## Critérios para uma próxima versão

Verificar lanterna, tela e áudio em aparelhos físicos; interrupção ao sair do primeiro plano; GPS antigo ou impreciso; permissão negada; modo avião e botão de parada acessível. Não realizar chamadas reais de emergência durante testes. Alertar antes de sinal luminoso; evitar exposição de pessoas fotossensíveis. O aplicativo não garante que um sinal seja recebido. Uma distribuição estável exige pacote assinado, checksum, revisão de permissões, licença e relatório de testes. Não foram publicados novos binários nesta revisão.
