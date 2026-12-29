package br.centuriao;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

public class MainActivity extends Activity {

    // paleta futurista: fundo quase preto, acento ciano neon
    static final int FUNDO = Color.parseColor("#070b10");
    static final int CARTAO = Color.parseColor("#0d151c");
    static final int LINHA = Color.parseColor("#1c2b33");
    static final int TEXTO = Color.parseColor("#e8f6fb");
    static final int SUAVE = Color.parseColor("#7fa3af");
    static final int OURO = Color.parseColor("#00e5ff");
    static final int VERDE = Color.parseColor("#39ff9d");
    static final int VERMELHO = Color.parseColor("#ff3b64");
    static final int CAMPO = Color.parseColor("#040a0e");

    static final int REQ_FOTO = 1, REQ_EXPORTAR_TXT = 2, REQ_EXPORTAR_CSV = 3;

    Armazem armazem;
    FrameLayout paletaTelas;
    View[] telas = new View[7];
    Button[] botoesNav = new Button[7];
    String[] nomesTelas = {"buscar", "scanner", "area", "camera", "resultado", "vigia", "chaves"};
    String[] rotulosTelas = {"Buscar", "Scanner", "Área", "Recuperar câmera", "Resultado", "Vigia", "Chaves"};

    // referências usadas entre métodos
    EditText campoTermo;
    TextView saidaBusca;
    LinearLayout listaAparelhos, listaArea, listaResultado, listaVigia;
    TextView situacaoArea;
    TextView situacaoScanner;
    Button botaoVarrer;
    EditText campoAreaNome;
    Spinner spinnerAreaSinal, spinnerAreaMinha;
    ImageView previaFoto;
    Uri fotoEscolhida;
    EditText campoModelo;
    TextView saidaFalha;
    EditText campoDominio;
    TextView saidaVigia;
    EditText campoChave1, campoChave2, campoChave3, campoChave4;
    TextView saidaChaves;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        armazem = new Armazem(this);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(FUNDO);

        raiz.addView(cabecalho());
        raiz.addView(barraNav());

        paletaTelas = new FrameLayout(this);
        paletaTelas.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
        telas[0] = telaBuscar();
        telas[1] = telaScanner();
        telas[2] = telaArea();
        telas[3] = telaCamera();
        telas[4] = telaResultado();
        telas[5] = telaVigia();
        telas[6] = telaChaves();
        for (View t : telas) paletaTelas.addView(t);
        raiz.addView(paletaTelas);

        mostrarTela(0);
        setContentView(raiz);

        atualizarResultados();
        atualizarVigias();
        atualizarAparelhos();
        atualizarArea();
        carregarChavesSalvas();
    }

    // ---------- estrutura ----------

    private View cabecalho() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(22), dp(18), dp(12));
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView titulo = new TextView(this);
        titulo.setText("CENTURIÃO");
        titulo.setTextColor(OURO);
        titulo.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titulo.setLetterSpacing(0.12f);
        titulo.setTextSize(28);
        c.addView(titulo);
        TextView lema = texto("Ele entrega quem está roubando a sua rede.", 13, SUAVE);
        lema.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(lema);
        View linha = new View(this);
        LinearLayout.LayoutParams lpLinha = new LinearLayout.LayoutParams(dp(60), dp(2));
        lpLinha.topMargin = dp(10);
        linha.setLayoutParams(lpLinha);
        linha.setBackgroundColor(OURO);
        LinearLayout envolveLinha = new LinearLayout(this);
        envolveLinha.setGravity(Gravity.CENTER_HORIZONTAL);
        envolveLinha.addView(linha);
        c.addView(envolveLinha);
        return c;
    }

    private View barraNav() {
        HorizontalScrollView rolagem = new HorizontalScrollView(this);
        rolagem.setHorizontalScrollBarEnabled(false);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(10), dp(10), dp(10), dp(10));
        for (int i = 0; i < rotulosTelas.length; i++) {
            final int indice = i;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(rotulosTelas[i]);
            b.setTextSize(13);
            b.setLetterSpacing(0.02f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(dp(4), 0, dp(4), 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { mostrarTela(indice); }
            });
            botoesNav[i] = b;
            nav.addView(b);
        }
        rolagem.addView(nav);
        return rolagem;
    }

    private void mostrarTela(int indice) {
        for (int i = 0; i < telas.length; i++) {
            telas[i].setVisibility(i == indice ? View.VISIBLE : View.GONE);
            botoesNav[i].setBackground(pilula(i == indice ? OURO : CARTAO, i == indice ? OURO : LINHA));
            botoesNav[i].setTextColor(i == indice ? Color.parseColor("#02141a") : TEXTO);
        }
    }

    // ---------- tela Buscar ----------

    private View telaBuscar() {
        LinearLayout c = cartao();
        c.addView(h2("Buscar subdomínios de um domínio"));
        c.addView(texto("Grátis, sem chave. Mostra o que apareceu de novo desde a última vez.", 14, SUAVE));

        c.addView(rotulo("Domínio"));
        campoTermo = campo("Exemplo: minhaempresa.com.br");
        c.addView(campoTermo);

        Button botaoSub = botaoPrincipal("Buscar subdomínios");
        botaoSub.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { buscarSubdominios(); } });
        c.addView(botaoSub);

        saidaBusca = texto("", 14, TEXTO);
        c.addView(saidaBusca);

        c.addView(aviso("A busca por equipamento exposto nas três fontes pagas (Shodan/Censys/ZoomEye) ainda não "
                + "está ligada de verdade — depende de chave própria de cada uma. Enquanto isso, use o Scanner "
                + "para achar aparelhos na sua própria rede."));

        return envolver(c);
    }


    private void buscarSubdominios() {
        String dominio = campoTermo.getText().toString().trim()
                .replaceFirst("^https?://", "").replaceFirst("^www\\.", "").split("/")[0];
        if (dominio.isEmpty() || !dominio.contains(".")) {
            saidaBusca.setText("Escreva um domínio para buscar os subdomínios grátis.");
            return;
        }
        final String dominioFinal = dominio;
        saidaBusca.setText("Buscando subdomínios no registro público de certificados, sem gastar crédito...");
        new Thread(new Runnable() { public void run() {
            try {
                final List<String> nomes = Fontes.subdominios(dominioFinal);
                final List<String> anteriores = armazem.subdominiosAnteriores(dominioFinal);
                int novos = 0;
                for (String n : nomes) if (!anteriores.contains(n)) novos++;
                final int novosFinal = novos;
                armazem.salvarSubdominios(dominioFinal, nomes);
                runOnUiThread(new Runnable() { public void run() {
                    StringBuilder sb = new StringBuilder();
                    sb.append(nomes.size()).append(" subdomínio(s) achado(s) para ").append(dominioFinal);
                    if (novosFinal > 0) sb.append(", ").append(novosFinal).append(" novo(s) desde a última conferência");
                    sb.append(".\n");
                    int mostrados = Math.min(nomes.size(), 60);
                    for (int i = 0; i < mostrados; i++) sb.append("\n• ").append(nomes.get(i));
                    saidaBusca.setText(sb.toString());
                    armazem.addResultado("Subdomínios de " + dominioFinal, nomes.size() + " achado(s), " + novosFinal + " novo(s)");
                    atualizarResultados();
                } });
            } catch (final Exception erro) {
                runOnUiThread(new Runnable() { public void run() {
                    saidaBusca.setText("O registro público não respondeu agora. Tente de novo em alguns minutos; nenhum crédito foi gasto.");
                } });
            }
        } }).start();
    }

    // ---------- tela Scanner ----------

    private View telaScanner() {
        LinearLayout c = cartao();
        c.addView(h2("Scanner da sua rede"));
        c.addView(texto("Aperte o botão: o Centurião acha os aparelhos da sua rede e já guarda tudo no inventário "
                + "sozinho — fabricante, cara de câmera, senha de fábrica conhecida e se é novo desde a última "
                + "varredura. Nada para preencher. Só na sua rede ou em equipamento autorizado.", 14, SUAVE));

        botaoVarrer = botaoPrincipal("Varrer minha rede agora");
        botaoVarrer.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { varrerRede(); } });
        c.addView(botaoVarrer);

        situacaoScanner = texto("Ligue o Wi-Fi de casa e toque no botão.", 14, TEXTO);
        c.addView(situacaoScanner);

        listaAparelhos = new LinearLayout(this);
        listaAparelhos.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaAparelhos);

        return envolver(c);
    }

    private void varrerRede() {
        botaoVarrer.setEnabled(false);
        listaAparelhos.removeAllViews();
        situacaoScanner.setText("Procurando. Leva menos de um minuto...");
        new Thread(new Runnable() { public void run() {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            WifiManager.MulticastLock trava = wifi.createMulticastLock("centuriao");
            try {
                trava.acquire();
                final String meu = Varredura.meuEndereco();
                if (meu == null) {
                    runOnUiThread(new Runnable() { public void run() { situacaoScanner.setText("Não achei uma rede local. Ligue o Wi-Fi de casa."); } });
                    return;
                }
                final List<Varredura.Aparelho> achados = Varredura.procurar(meu);
                final List<String> anteriores = armazem.enderecosDaUltimaVarredura();
                final List<String> enderecosAgora = new java.util.ArrayList<String>();
                for (Varredura.Aparelho a : achados) {
                    enderecosAgora.add(a.endereco);
                    a.novoDesdeAUltimaVez = !anteriores.isEmpty() && !anteriores.contains(a.endereco);
                    if (!a.mac.isEmpty()) a.fabricante = Fontes.fabricante(a.mac);
                }
                armazem.salvarEnderecosDaVarredura(enderecosAgora);
                runOnUiThread(new Runnable() { public void run() { mostrarAchadosRede(achados); } });
            } catch (final Exception erro) {
                runOnUiThread(new Runnable() { public void run() { situacaoScanner.setText("A busca falhou: " + erro.getMessage()); } });
            } finally {
                if (trava.isHeld()) trava.release();
                runOnUiThread(new Runnable() { public void run() { botaoVarrer.setEnabled(true); } });
            }
        } }).start();
    }

    private void mostrarAchadosRede(List<Varredura.Aparelho> achados) {
        int cameras = 0, novos = 0;
        for (Varredura.Aparelho a : achados) {
            if (a.pareceCamera()) cameras++;
            if (a.novoDesdeAUltimaVez) novos++;
        }
        situacaoScanner.setText(achados.isEmpty()
                ? "Nenhum aparelho respondeu nesta rede."
                : achados.size() + " aparelho(s) achado(s), " + cameras + " com cara de câmera, " + novos + " novo(s) desde a última varredura.");
        listaAparelhos.removeAllViews();
        List<String> jaSalvos = lerAparelhos();
        for (final Varredura.Aparelho a : achados) {
            String portas;
            synchronized (a.portas) { portas = a.portas.isEmpty() ? "nenhuma das testadas" : a.portas.toString(); }
            String fabricante = a.fabricante == null || a.fabricante.isEmpty() ? "fabricante não identificado" : a.fabricante;
            SenhasPadrao.Marca marca = SenhasPadrao.procurarPorFabricante(fabricante);
            StringBuilder detalhe = new StringBuilder();
            detalhe.append("Fabricante: ").append(fabricante);
            if (a.novoDesdeAUltimaVez) detalhe.append(" | NOVO nesta rede");
            detalhe.append("\nPortas abertas: ").append(portas);
            if (!a.servico.isEmpty()) detalhe.append(" | Serviço: ").append(a.servico);
            if (marca != null) {
                detalhe.append("\nSenha de fábrica conhecida da ").append(marca.nome).append(": ");
                detalhe.append(android.text.TextUtils.join(", ", marca.usuarioSenha));
            }
            TextView item = itemLista(
                    (a.pareceCamera() ? "CÂMERA PROVÁVEL: " : "Aparelho: ") + a.endereco,
                    detalhe.toString(),
                    a.pareceCamera() ? VERMELHO : LINHA);
            listaAparelhos.addView(item);

            boolean jaTem = false;
            for (String linha : jaSalvos) if (linha.contains("\u0001" + a.endereco + "\u0001")) { jaTem = true; break; }
            if (!jaTem) {
                String nome = (a.pareceCamera() ? "Câmera em " : "Aparelho em ") + a.endereco
                        + (fabricante.equals("fabricante não identificado") ? "" : " (" + fabricante + ")");
                List<String> lista = lerAparelhos();
                lista.add(0, nome + "\u0001" + a.endereco + "\u0001" + true);
                salvarAparelhos(lista);
                jaSalvos = lerAparelhos();
            }
        }
        armazem.addResultado("Varredura da rede", achados.size() + " aparelho(s), " + cameras + " com cara de câmera, " + novos + " novo(s)");
        atualizarResultados();
    }

    private List<String> lerAparelhos() { return listaDoArmazem("aparelhos"); }
    private void salvarAparelhos(List<String> lista) { salvarNoArmazem("aparelhos", lista); }

    private void atualizarAparelhos() {
        listaAparelhos.removeAllViews();
        for (String linha : lerAparelhos()) {
            String[] p = linha.split("\u0001", 3);
            if (p.length != 3) continue;
            boolean conhecido = Boolean.parseBoolean(p[2]);
            listaAparelhos.addView(itemLista(
                    (conhecido ? p[0] : "DESCONHECIDO: " + p[0]),
                    p[1] + " | " + (conhecido ? "reconhecido pelo dono" : "entregue para conferência"),
                    conhecido ? LINHA : VERMELHO));
        }
    }

    // ---------- tela Área ----------

    private View telaArea() {
        LinearLayout c = cartao();
        c.addView(h2("Varredura de área"));
        c.addView(texto("Câmeras próximas, não só na sua rede Wi-Fi. Registre o que você escutou ou viu ao redor, "
                + "sem conectar na câmera de ninguém.", 14, SUAVE));
        c.addView(aviso("Minha câmera: entra pelo acesso oficial do dono, com a sua conta, para conferir e retomar a guarda.\n"
                + "Câmera desconhecida: só detecta e entrega na lista. Nunca entra e nunca vê imagem."));

        c.addView(rotulo("Nome ou sinal achado na área"));
        campoAreaNome = campo("Exemplo: câmera provável na garagem");
        c.addView(campoAreaNome);
        c.addView(rotulo("Força do sinal"));
        spinnerAreaSinal = new Spinner(this);
        spinnerAreaSinal.setAdapter(adaptador("Forte, bem perto", "Médio", "Fraco, longe"));
        c.addView(spinnerAreaSinal);
        c.addView(rotulo("É a sua câmera?"));
        spinnerAreaMinha = new Spinner(this);
        spinnerAreaMinha.setAdapter(adaptador("Sim, é minha, pode entrar e conferir", "Não sei ou não é minha, só avisar"));
        c.addView(spinnerAreaMinha);
        Button botaoArea = botaoPrincipal("Registrar na varredura de área");
        botaoArea.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { registrarArea(); } });
        c.addView(botaoArea);

        listaArea = new LinearLayout(this);
        listaArea.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaArea);

        return envolver(c);
    }

    private void registrarArea() {
        String nome = campoAreaNome.getText().toString().trim();
        if (nome.isEmpty()) nome = "Câmera provável sem nome";
        String sinal = String.valueOf(spinnerAreaSinal.getSelectedItem());
        boolean minha = spinnerAreaMinha.getSelectedItemPosition() == 0;
        List<String> lista = listaDoArmazem("area");
        lista.add(0, nome + "\u0001" + sinal + "\u0001" + minha);
        salvarNoArmazem("area", lista);
        atualizarArea();
        armazem.addResultado("Varredura de área", nome + " | sinal " + sinal + " | " + (minha ? "minha câmera" : "desconhecida, só avisar"));
        atualizarResultados();
    }

    private void atualizarArea() {
        listaArea.removeAllViews();
        for (String linha : listaDoArmazem("area")) {
            String[] p = linha.split("\u0001", 3);
            if (p.length != 3) continue;
            boolean minha = Boolean.parseBoolean(p[2]);
            listaArea.addView(itemLista(
                    minha ? p[0] : "CÂMERA PROVÁVEL: " + p[0],
                    "Sinal " + p[1] + " | " + (minha ? "minha câmera, entrar pelo acesso do dono" : "desconhecida, só avisar, nunca entrar"),
                    minha ? LINHA : VERMELHO));
        }
    }

    // ---------- tela Recuperar câmera ----------

    private View telaCamera() {
        LinearLayout c = cartao();
        c.addView(h2("Recuperar câmera"));
        c.addView(texto("Escolha uma foto do aplicativo ou da câmera. O Centurião ajuda a conferir vulnerabilidade "
                + "conhecida já divulgada e a retomar a guarda pelo caminho oficial do dono.", 14, SUAVE));

        Button botaoFoto = botaoSecundario("Escolher foto");
        botaoFoto.setLayoutParams(linhaInteira());
        botaoFoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                startActivityForResult(Intent.createChooser(i, "Escolher foto"), REQ_FOTO);
            }
        });
        c.addView(botaoFoto);

        previaFoto = new ImageView(this);
        LinearLayout.LayoutParams lpFoto = new LinearLayout.LayoutParams(-1, dp(220));
        lpFoto.topMargin = dp(10);
        previaFoto.setLayoutParams(lpFoto);
        previaFoto.setVisibility(View.GONE);
        c.addView(previaFoto);

        c.addView(rotulo("Marca e modelo, se você souber"));
        campoModelo = campo("Exemplo: câmera solar da garagem");
        c.addView(campoModelo);

        Button botaoFalha = botaoPrincipal("Conferir vulnerabilidade conhecida");
        botaoFalha.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { conferirFalha(); } });
        c.addView(botaoFalha);

        saidaFalha = texto("", 14, TEXTO);
        c.addView(saidaFalha);

        c.addView(h2("Passo a passo"));
        c.addView(passo("1. Corte o risco", "Tampe a lente se der para alcançar com segurança."));
        c.addView(passo("2. Confira a conta", "Aparelho desconhecido, compartilhamento e sessão aberta."));
        c.addView(passo("3. Retome a guarda", "Senha nova, derrube sessões e remova compartilhamentos."));
        c.addView(passo("4. Cadastre de novo", "Reinício físico só pelo procedimento do modelo."));
        c.addView(passo("5. Blindagem e prova", "Verificação em duas etapas, atualização e teste final de acesso."));

        return envolver(c);
    }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent dados) {
        super.onActivityResult(codigo, resultado, dados);
        if (resultado != RESULT_OK || dados == null) return;
        Uri uri = dados.getData();
        if (uri == null) return;
        if (codigo == REQ_FOTO) {
            fotoEscolhida = uri;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                Bitmap imagem = BitmapFactory.decodeStream(in);
                in.close();
                previaFoto.setImageBitmap(imagem);
                previaFoto.setVisibility(View.VISIBLE);
            } catch (Exception erro) {
                Toast.makeText(this, "Não consegui abrir essa foto.", Toast.LENGTH_SHORT).show();
            }
        } else if (codigo == REQ_EXPORTAR_TXT || codigo == REQ_EXPORTAR_CSV) {
            try {
                OutputStream saida = getContentResolver().openOutputStream(uri);
                saida.write(montarExportacao(codigo == REQ_EXPORTAR_CSV).getBytes("UTF-8"));
                saida.close();
                Toast.makeText(this, "Resultado salvo.", Toast.LENGTH_SHORT).show();
            } catch (Exception erro) {
                Toast.makeText(this, "Não consegui salvar o arquivo.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void conferirFalha() {
        final String modelo = campoModelo.getText().toString().trim();
        if (modelo.isEmpty()) {
            saidaFalha.setText("Escreva a marca e o modelo para conferir a falha conhecida.");
            return;
        }
        saidaFalha.setText("Conferindo vulnerabilidade conhecida já divulgada...");
        new Thread(new Runnable() { public void run() {
            try {
                final List<Fontes.Vulnerabilidade> itens = Fontes.vulnerabilidades(modelo);
                runOnUiThread(new Runnable() { public void run() {
                    if (itens.isEmpty()) {
                        saidaFalha.setText("Nenhuma vulnerabilidade conhecida encontrada para esse modelo na base pública consultada.");
                    } else {
                        StringBuilder sb = new StringBuilder();
                        for (Fontes.Vulnerabilidade v : itens) sb.append(v.id).append(": ").append(v.descricao).append("\n\n");
                        saidaFalha.setText(sb.toString().trim());
                    }
                    armazem.addResultado("Falha conhecida conferida", modelo + " | " + itens.size() + " registro(s)");
                    atualizarResultados();
                } });
            } catch (final Exception erro) {
                runOnUiThread(new Runnable() { public void run() {
                    saidaFalha.setText("A base pública não respondeu agora. Tente de novo em alguns minutos; nenhum teste de invasão foi feito.");
                } });
            }
        } }).start();
    }

    // ---------- tela Resultado ----------

    private View telaResultado() {
        LinearLayout c = cartao();
        c.addView(h2("Resultado junto"));
        c.addView(texto("Os resultados das buscas e do inventário aparecem aqui, sem duplicar, com data.", 14, SUAVE));
        listaResultado = new LinearLayout(this);
        listaResultado.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaResultado);

        Button botaoExportarTxt = botaoSecundario("Exportar resultado em texto");
        botaoExportarTxt.setLayoutParams(linhaInteira());
        botaoExportarTxt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TITLE, "centuriao-resultado.txt");
                startActivityForResult(i, REQ_EXPORTAR_TXT);
            }
        });
        c.addView(botaoExportarTxt);

        Button botaoExportarCsv = botaoSecundario("Salvar resultado em planilha");
        botaoExportarCsv.setLayoutParams(linhaInteira());
        botaoExportarCsv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/csv");
                i.putExtra(Intent.EXTRA_TITLE, "centuriao-resultado.csv");
                startActivityForResult(i, REQ_EXPORTAR_CSV);
            }
        });
        c.addView(botaoExportarCsv);

        return envolver(c);
    }

    private String montarExportacao(boolean csv) {
        StringBuilder sb = new StringBuilder();
        if (csv) sb.append("data;titulo;detalhe\n");
        for (Armazem.Resultado r : armazem.resultados()) {
            if (csv) {
                sb.append('"').append(r.data.replace("\"", "\"\"")).append("\";\"")
                        .append(r.titulo.replace("\"", "\"\"")).append("\";\"")
                        .append(r.detalhe.replace("\"", "\"\"")).append("\"\n");
            } else {
                sb.append(r.data).append(" | ").append(r.titulo).append(" | ").append(r.detalhe).append("\n");
            }
        }
        return sb.toString();
    }

    private void atualizarResultados() {
        listaResultado.removeAllViews();
        List<Armazem.Resultado> lista = armazem.resultados();
        if (lista.isEmpty()) {
            listaResultado.addView(itemLista("Nada ainda", "Faça uma busca ou cadastre um aparelho no Scanner.", LINHA));
            return;
        }
        for (Armazem.Resultado r : lista) listaResultado.addView(itemLista(r.titulo, r.detalhe + "\n" + r.data, LINHA));
    }

    // ---------- tela Vigia ----------

    private View telaVigia() {
        LinearLayout c = cartao();
        c.addView(h2("Vigia do meu domínio"));
        c.addView(texto("Cadastre o seu domínio para conferir subdomínios expostos e receber aviso do que apareceu de novo.", 14, SUAVE));
        c.addView(rotulo("Domínio"));
        campoDominio = campo("Exemplo: minhaempresa.com.br");
        c.addView(campoDominio);
        Button botaoVigia = botaoPrincipal("Colocar no vigia e conferir agora");
        botaoVigia.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { colocarNoVigia(); } });
        c.addView(botaoVigia);
        c.addView(aviso("A conferência de segurança lê só o que o próprio servidor entrega de público: "
                + "cabeçalho, redirecionamento para HTTPS, 10 caminhos costumeiros e a versão do WordPress, se houver. "
                + "Nenhum plugin é testado, nenhuma senha é tentada."));
        saidaVigia = texto("", 14, TEXTO);
        c.addView(saidaVigia);
        listaVigia = new LinearLayout(this);
        listaVigia.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaVigia);
        return envolver(c);
    }

    private void colocarNoVigia() {
        final String dominio = campoDominio.getText().toString().trim();
        if (dominio.isEmpty()) return;
        armazem.addVigia(dominio);
        atualizarVigias();
        new Thread(new Runnable() { public void run() {
            try {
                List<String> nomes = Fontes.subdominios(dominio);
                armazem.salvarSubdominios(dominio, nomes);
                armazem.addResultado("Domínio no vigia", dominio + " | " + nomes.size() + " subdomínio(s) na primeira conferência");
            } catch (Exception ignorado) {
                armazem.addResultado("Domínio no vigia", dominio + " | primeira conferência não respondeu agora");
            }
            runOnUiThread(new Runnable() { public void run() { atualizarResultados(); } });
        } }).start();
    }

    private void conferirSeguranca(final String dominio) {
        saidaVigia.setText("Conferindo " + dominio + " (cabeçalho, caminhos sensíveis, WordPress, plugins, temas)...");
        final String chaveWpscan = armazem.chave(4);
        new Thread(new Runnable() { public void run() {
            final VigiaChecagem.Resultado r = VigiaChecagem.conferir(dominio);
            StringBuilder vulnerabilidades = new StringBuilder();
            int itensInstalados = 0, itensVulneraveis = 0;
            try {
                String versaoWp = VigiaChecagem.versaoWordpress(dominio);
                if (versaoWp != null) {
                    itensInstalados++;
                    List<Fontes.Vulnerabilidade> vs = chaveWpscan.trim().isEmpty()
                            ? Fontes.vulnerabilidades("WordPress " + versaoWp)
                            : Fontes.wpscan("wordpresses", versaoWp, chaveWpscan);
                    if (!vs.isEmpty()) {
                        itensVulneraveis++;
                        vulnerabilidades.append("\n\nNúcleo do WordPress ").append(versaoWp).append(":");
                        for (Fontes.Vulnerabilidade v : vs) vulnerabilidades.append("\n  • ").append(v.id).append(": ").append(v.descricao);
                    }
                }
                if (!chaveWpscan.trim().isEmpty()) {
                    for (VigiaChecagem.Instalado p : VigiaChecagem.plugins(dominio)) {
                        itensInstalados++;
                        List<Fontes.Vulnerabilidade> vs = Fontes.wpscan("plugins", p.slug, chaveWpscan);
                        if (!vs.isEmpty()) {
                            itensVulneraveis++;
                            vulnerabilidades.append("\n\nPlugin ").append(p.slug).append(" ").append(p.versao).append(":");
                            for (Fontes.Vulnerabilidade v : vs) vulnerabilidades.append("\n  • ").append(v.id).append(": ").append(v.descricao);
                        }
                    }
                    for (VigiaChecagem.Instalado t : VigiaChecagem.temas(dominio)) {
                        itensInstalados++;
                        List<Fontes.Vulnerabilidade> vs = Fontes.wpscan("themes", t.slug, chaveWpscan);
                        if (!vs.isEmpty()) {
                            itensVulneraveis++;
                            vulnerabilidades.append("\n\nTema ").append(t.slug).append(" ").append(t.versao).append(":");
                            for (Fontes.Vulnerabilidade v : vs) vulnerabilidades.append("\n  • ").append(v.id).append(": ").append(v.descricao);
                        }
                    }
                }
            } catch (Exception ignorado) {
                // a base de vulnerabilidade não respondeu agora; a conferência passiva continua valendo
            }
            final String vulnFinal = vulnerabilidades.toString();
            final int instaladosFinal = itensInstalados, vulneraveisFinal = itensVulneraveis;
            runOnUiThread(new Runnable() { public void run() {
                StringBuilder sb = new StringBuilder();
                sb.append(r.resumo).append("\n");
                for (String linha : r.linhas) sb.append("\n• ").append(linha);
                if (chaveWpscan.trim().isEmpty()) {
                    sb.append("\n\nSem a chave do WPScan (aba Chaves): conferido só o núcleo do WordPress pela base pública de CVE. "
                            + "Com a chave, confere também plugin e tema comuns na base real do WPScan.");
                } else {
                    sb.append("\n\n").append(instaladosFinal).append(" item(ns) de WordPress conferido(s) na base real do WPScan, ")
                            .append(vulneraveisFinal).append(" com vulnerabilidade conhecida.");
                }
                if (vulnFinal.length() > 0) sb.append(vulnFinal);
                saidaVigia.setText(sb.toString());
                armazem.addResultado("Conferência de segurança: " + dominio, r.resumo + " | " + vulneraveisFinal + " vulnerabilidade(s) achada(s)");
                atualizarResultados();
            } });
        } }).start();
    }

    private void atualizarVigias() {
        listaVigia.removeAllViews();
        for (final String dominio : armazem.vigias()) {
            LinearLayout linha = new LinearLayout(this);
            linha.setOrientation(LinearLayout.VERTICAL);
            linha.setBackgroundColor(LINHA);
            linha.setPadding(dp(12), dp(12), dp(12), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(10);
            linha.setLayoutParams(lp);
            linha.addView(texto(dominio, 16, TEXTO));
            linha.addView(texto("No vigia. Toque em Buscar subdomínios na aba Buscar para conferir de novo.", 13, SUAVE));
            Button conferir = botaoSecundario("Conferir segurança agora");
            conferir.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { conferirSeguranca(dominio); }
            });
            linha.addView(conferir);
            Button excluir = botaoSecundario("Excluir do vigia");
            excluir.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { armazem.removerVigia(dominio); atualizarVigias(); }
            });
            linha.addView(excluir);
            listaVigia.addView(linha);
        }
    }

    // ---------- tela Chaves ----------

    private View telaChaves() {
        LinearLayout c = cartao();
        c.addView(h2("Chaves e créditos"));
        c.addView(texto("Cada pessoa usa a própria chave grátis. A chave fica guardada só neste aparelho, "
                + "mascarada na tela, e nunca entra no código.", 14, SUAVE));
        c.addView(rotulo("Chave da busca de equipamentos"));
        campoChave1 = campoSenha();
        c.addView(campoChave1);
        c.addView(rotulo("Chave do mapa de serviços"));
        campoChave2 = campoSenha();
        c.addView(campoChave2);
        c.addView(rotulo("Chave da busca por domínio"));
        campoChave3 = campoSenha();
        c.addView(campoChave3);
        c.addView(rotulo("Chave do WPScan (base real de vulnerabilidade de WordPress, grátis em wpscan.com/api)"));
        campoChave4 = campoSenha();
        c.addView(campoChave4);
        Button botaoSalvar = botaoPrincipal("Salvar neste aparelho");
        botaoSalvar.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { salvarChaves(); } });
        c.addView(botaoSalvar);
        saidaChaves = texto("", 14, VERDE);
        c.addView(saidaChaves);
        return envolver(c);
    }

    private void salvarChaves() {
        armazem.salvarChaves(campoChave1.getText().toString(), campoChave2.getText().toString(),
                campoChave3.getText().toString(), campoChave4.getText().toString());
        saidaChaves.setText("Chaves salvas só neste aparelho, cifradas no Keystore do Android.");
    }

    private void carregarChavesSalvas() {
        campoChave1.setText(armazem.chave(1));
        campoChave2.setText(armazem.chave(2));
        campoChave3.setText(armazem.chave(3));
        campoChave4.setText(armazem.chave(4));
    }

    // ---------- armazém auxiliar para listas simples (aparelhos, área) ----------

    private List<String> listaDoArmazem(String chave) {
        return getSharedPreferences("centuriao_listas", MODE_PRIVATE).getAll().containsKey(chave)
                ? new java.util.ArrayList<String>(java.util.Arrays.asList(
                        getSharedPreferences("centuriao_listas", MODE_PRIVATE).getString(chave, "").split("\u0002", -1)))
                : new java.util.ArrayList<String>();
    }

    private void salvarNoArmazem(String chave, List<String> lista) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) sb.append('\u0002');
            sb.append(lista.get(i));
        }
        getSharedPreferences("centuriao_listas", MODE_PRIVATE).edit().putString(chave, sb.toString()).apply();
    }

    // ---------- fábricas de view ----------

    private LinearLayout cartao() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(caixaArredondada(CARTAO, LINHA, 1));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    /** Caixa com cantos arredondados e borda fina, visual de painel futurista. */
    private GradientDrawable caixaArredondada(int fundo, int borda, int espessuraDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fundo);
        d.setCornerRadius(dp(10));
        d.setStroke(dp(espessuraDp), borda);
        return d;
    }

    private GradientDrawable pilula(int fundo, int borda) {
        GradientDrawable d = caixaArredondada(fundo, borda, 1);
        d.setCornerRadius(dp(20));
        return d;
    }

    private View envolver(View conteudo) {
        ScrollView s = new ScrollView(this);
        s.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        FrameLayout caixa = new FrameLayout(this);
        caixa.setPadding(dp(14), dp(6), dp(14), dp(30));
        caixa.addView(conteudo);
        s.addView(caixa);
        return s;
    }

    private TextView texto(String conteudo, int tamanho, int cor) {
        TextView t = new TextView(this);
        t.setText(conteudo);
        t.setTextSize(tamanho);
        t.setTextColor(cor);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private TextView h2(String conteudo) {
        TextView t = texto(conteudo.toUpperCase(), 17, OURO);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.05f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(16);
        t.setLayoutParams(lp);
        return t;
    }

    private TextView rotulo(String conteudo) {
        TextView t = texto(conteudo, 14, TEXTO);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(12);
        t.setLayoutParams(lp);
        return t;
    }

    private EditText campo(String dica) {
        EditText e = new EditText(this);
        e.setHint(dica);
        e.setHintTextColor(SUAVE);
        e.setTextColor(TEXTO);
        e.setBackground(caixaArredondada(CAMPO, LINHA, 1));
        e.setPadding(dp(12), dp(12), dp(12), dp(12));
        e.setLayoutParams(linhaInteira());
        return e;
    }

    private EditText campoSenha() {
        EditText e = campo("");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private LinearLayout.LayoutParams linhaInteira() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        return lp;
    }

    private ArrayAdapter<String> adaptador(String... itens) {
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, itens);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private Button botaoPrincipal(String rotulo) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(rotulo);
        b.setTextColor(Color.parseColor("#02141a"));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(caixaArredondada(OURO, OURO, 1));
        b.setLayoutParams(linhaInteira());
        return b;
    }

    private Button botaoSecundario(String rotulo) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(rotulo);
        b.setTextColor(OURO);
        b.setBackground(caixaArredondada(CARTAO, OURO, 1));
        return b;
    }

    private TextView aviso(String conteudo) {
        TextView t = texto(conteudo, 13, SUAVE);
        t.setBackground(caixaArredondada(Color.parseColor("#0a1217"), LINHA, 1));
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout passo(String titulo, String detalhe) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        l.setLayoutParams(lp);
        l.addView(texto(titulo, 15, TEXTO));
        l.addView(texto(detalhe, 13, SUAVE));
        return l;
    }

    private TextView itemLista(String titulo, String detalhe, int corBorda) {
        TextView t = new TextView(this);
        t.setText(titulo + "\n" + detalhe);
        t.setTextColor(TEXTO);
        t.setBackground(caixaArredondada(corBorda == VERMELHO ? Color.parseColor("#200a10") : CARTAO, corBorda, 1));
        t.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
