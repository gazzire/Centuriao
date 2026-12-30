# Presença ESP32 — projeto dentro do Centurião

Um ESP32-C3 com tela de 1.44" (equipamento usado neste projeto) que analisa se tem gente no ambiente pelo sinal de Wi-Fi, e mostra na própria tela: hora, data, localização (cidade, latitude, longitude, altitude), clima e câmbio.

## O que já funciona (testado na placa real)

- Equipamento: ESP32-C3 com tela LCD 1.44" (ST7735), conectado via USB.
- Detecção de presença por CSI (Channel State Information) do Wi-Fi, com linha de base adaptativa.
- Estimativa aproximada de distância da pessoa, por RSSI.
- Estimativa aproximada de quantidade de pessoas (1 ou 2+), por variação do sinal.
- Localização (cidade, latitude, longitude, altitude) detectada automaticamente pelo IP, sem precisar configurar nada.
- Tela física com 4 modos, trocando sozinha a cada 15s, com botão pra travar numa tela (GPIO8) e botão pra avançar na mão (GPIO10):
  1. Relógio, clima e câmbio (dólar, euro, bitcoin), com o nome da cidade detectada.
  2. Estatísticas do dia (minutos, segundos, dia do ano, dias restantes).
  3. Status do radar (presença, distância aproximada, estimativa de pessoas).
  4. Localização (cidade, latitude, longitude, altitude).
- Alerta vermelho na tela quando detecta presença.
- Envio do status por HTTPS para uma página web.

## Especificações técnicas

**Hardware**
- Chip: ESP32-C3 (RISC-V, 1 núcleo, 160MHz, 400KB SRAM), Wi-Fi 4 + BLE 5.
- Placa: Spotpear ESP32-C3 1.44", tela ST7735 128x128 (SPI: MOSI 4, SCLK 3, CS 2, DC 0, RST 5).
- Conexão: USB (porta serial COM6 neste projeto).
- Botão GPIO8: trava/destrava a troca automática de tela.
- Botão GPIO10: avança manualmente para a próxima tela.

**Detecção de presença**
- Wi-Fi CSI (Channel State Information), lido pelo `esp_wifi.h`.
- Linha de base adaptativa (ajusta sozinha ao ambiente, fator de adaptação 0.02).
- Entra em alerta quando a variância do sinal passa 2.5x a linha de base; sai do alerta abaixo de 1.6x.
- Estimativa de distância: fórmula de perda de sinal por log-distância a partir do RSSI (`RSSI_REF_1M = -40`, expoente de perda 2.5). Aproximada, não exata (paredes, multipercurso e o corpo da pessoa interferem).
- Estimativa de quantidade de pessoas (1 ou 2+): razão entre a variância atual e a linha de base. Também aproximada, não exata.

**Relógio e fuso**
- Hora via NTP (`pool.ntp.org`, `a.st1.ntp.br`), fuso fixo em -03:00 (Brasil, sem horário de verão).

**Localização automática**
- Serviço: ipapi.co (geolocalização por IP, gratuito, sem chave).
- Dados obtidos: cidade, latitude, longitude.
- Altitude: vem junto da resposta do Open-Meteo (campo `elevation`), usando a latitude/longitude detectadas.

**Clima**
- Serviço: Open-Meteo (gratuito, sem chave).
- Dados: temperatura, umidade, chance de chuva. Atualiza a cada 10 minutos.

**Câmbio**
- Serviço: AwesomeAPI economia (gratuito, sem chave).
- Dados: cotação de dólar, euro e bitcoin em reais. Atualiza a cada 10 minutos.

**Comunicação com a web**
- Envio de status por HTTPS (presença, distância estimada, quantidade de pessoas estimada) para uma página.

## Visão: uma sentinela por cômodo

A ideia é que cada ESP32 vire uma sentinela independente de um cômodo: quarto 1, quarto 2, sala, cozinha, banheiro, área etc. Cada um relata presença do seu espaço, e o conjunto forma um mapa de presença da casa inteira.

## Ainda não existe (não prometido como pronto)

- Múltiplos ESP32 reportando ao mesmo painel, identificados por cômodo.
- Painel único mostrando todos os cômodos ao mesmo tempo.
- Nomeação/configuração de cada sentinela (qual cômodo ela representa).
