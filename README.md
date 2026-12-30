# Centurião

Ele entrega quem está roubando a sua rede.

Aplicativo defensivo, em português e celular primeiro, para conferir o que é seu. Está em construção: abaixo, o que já funciona e o que ainda não.

Há duas versões: a página `index.html` e o aplicativo Android, em código-fonte na pasta `android/`.

## O que funciona no Android

- **Buscar:** acha os subdomínios de um domínio no registro público de certificados (crt.sh), sem chave, e conta os novos desde a última busca.
- **Scanner:** varre a sua rede local, mostra os aparelhos, as portas abertas, quais parecem câmera e quais são novos. Quando o Android deixa ler o endereço físico do aparelho, mostra o fabricante e a senha de fábrica conhecida da marca.
- **Área:** anotação manual de câmeras vistas ou escutadas por perto. Não procura sozinho.
- **Recuperar câmera:** você escreve marca e modelo e ele consulta as falhas já divulgadas (base NVD). Mostra um passo a passo para retomar a guarda pelo caminho oficial do dono. A foto só aparece na tela, não é analisada.
- **Vigia:** guarda o seu domínio e, quando você toca no botão, confere HTTPS, cabeçalhos, arquivos expostos e a versão do WordPress. Com chave do WPScan, confere também plugins e temas comuns.
- **Resultado:** histórico com data, exportado em texto ou planilha.
- **Chaves:** guardadas cifradas no aparelho.

## O que funciona na página

- Subdomínios pelo crt.sh e falhas conhecidas pela base NVD.
- Inventário, área e vigia são anotações manuais, salvas no navegador.
- Exportação em texto ou planilha.
- A busca automática por Bluetooth só roda em navegador que permita escutar aparelhos próximos.
- A página não varre a rede Wi-Fi e não confere a segurança do domínio.

## Ainda não funciona

- Busca de equipamento exposto em Shodan, Censys e ZoomEye.
- Identificar a câmera pela foto.
- Entrar na câmera para conferir.
- Procurar sozinho câmeras ao redor, no aplicativo Android.
- Aviso automático do vigia: a conferência só acontece quando você pede.

## O que sai do aparelho

As consultas vão para os serviços usados: o domínio para o crt.sh, o modelo para a base NVD, o endereço físico dos aparelhos achados para o macvendors.com e, com a sua chave, os nomes de plugins e temas para o WPScan. A conferência do Vigia acessa o próprio site cadastrado.

## Regras do Centurião

- Sem função de ataque, sem tentar senha e sem explorar vulnerabilidade.
- Sem varredura própria da internet inteira.
- Só na sua rede, no seu domínio ou em equipamento autorizado.

## Como abrir

Abra o arquivo `index.html` no navegador do celular ou do computador.

Para testar a página: `python -m unittest discover -s tests`

## Licença

MIT. Veja o arquivo `LICENSE`.
