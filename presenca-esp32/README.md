# Presença ESP32 — projeto dentro do Centurião

Sensor de presença Wi-Fi para ambientes, usando ESP32 com tela.

## O que já funciona (testado na placa real)

- Equipamento: ESP32-C3 com tela LCD 1.44" (ST7735), conectado via USB.
- Detecção de presença por CSI (Channel State Information) do Wi-Fi, com linha de base adaptativa.
- Estimativa aproximada de distância da pessoa, por RSSI.
- Estimativa aproximada de quantidade de pessoas (1 ou 2+), por variação do sinal.
- Tela física com 3 modos, trocando sozinha a cada 15s ou travando no botão (GPIO8):
  1. Relógio, clima e câmbio (dólar, euro, bitcoin).
  2. Estatísticas do dia (minutos, segundos, dia do ano, dias restantes).
  3. Status do radar (presença, distância aproximada, estimativa de pessoas).
- Alerta vermelho na tela quando detecta presença.
- Envio do status por HTTPS para uma página web.

## Visão: uma sentinela por cômodo

A ideia é que cada ESP32 vire uma sentinela independente de um cômodo: quarto 1, quarto 2, sala, cozinha, banheiro, área etc. Cada um relata presença do seu espaço, e o conjunto forma um mapa de presença da casa inteira.

## Ainda não existe (não prometido como pronto)

- Múltiplos ESP32 reportando ao mesmo painel, identificados por cômodo.
- Painel único mostrando todos os cômodos ao mesmo tempo.
- Nomeação/configuração de cada sentinela (qual cômodo ela representa).
