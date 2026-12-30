[English](README.md)

# Centurião

Aparelho pequeno com tela (ESP32-C3) que percebe, pelo sinal do Wi-Fi, que há movimento no ambiente, e avisa.

## O que ele faz

- **Avisa presença:** quando o sinal do Wi-Fi balança, a tela fica vermelha.
- **Estima a distância** e se é 1, 2 ou 3 ou mais pessoas. É um palpite, não uma contagem.
- **Manda o aviso para a sua página na internet**, quando a situação muda e a cada 10 segundos.

## Telas (trocam sozinhas a cada 15 segundos)

1. Cidade, data, hora, clima, dólar, euro e bitcoin.
2. Números do dia: minutos, segundos, dia do ano e dias que faltam.
3. Radar: se há presença, distância e pessoas.
4. Local: cidade, latitude, longitude e altitude aproximadas.

## Botões

- Com o alerta vermelho na tela, o primeiro aperto fecha o alerta por 1 minuto.
- Um botão trava ou solta a troca de telas. O outro passa para a próxima.

## O que ele não faz

- Não mostra quem é a pessoa nem onde ela está no cômodo.
- Não descobre quem usa o seu Wi-Fi.
- Pode não perceber uma pessoa parada.

## Licença

MIT. Veja o arquivo `LICENSE`.
