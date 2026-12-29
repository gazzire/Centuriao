package br.centuriao;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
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

    static final int FUNDO = Color.parseColor("#101418");
    static final int CARTAO = Color.parseColor("#1a2129");
    static final int LINHA = Color.parseColor("#2b3540");
    static final int TEXTO = Color.parseColor("#f2f5f7");
    static final int SUAVE = Color.parseColor("#aeb9c2");
    static final int OURO = Color.parseColor("#d9a441");
    static final int VERDE = Color.parseColor("#35b26f");
    static final int VERMELHO = Color.parseColor("#e05252");
    static final int CAMPO = Color.parseColor("#0d1116");

    static final int REQ_FOTO = 1, REQ_EXPORTAR_TXT = 2, REQ_EXPORTAR_CSV = 3;

    Armazem armazem;
    FrameLayout paletaTelas;
    View[] telas = new View[6];
    Button[] botoesNav = new Button[6];
    String[] rotulosTelas = {"Buscar", "Scanner", "Recuperar câmera", "Resultado", "Vigia", "Chaves"};

    EditText campoTermo;
    TextView saidaBusca;
    LinearLayout listaAparelhos, listaArea, listaResultado, listaVigia;
    TextView situacaoScanner;
    Button botaoVarrer;
    EditText campoApNome, campoApEndereco, campoAreaNome;
    Spinner spinnerApConhecido, spinnerAreaSinal, spinnerAreaMinha;
    ImageView previaFoto;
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
        telas[2] = telaCamera();
        telas[3] = telaResultado();
        telas[4] = telaVigia();
        telas[5] = telaChaves();
        for (View t : telas) paletaTelas.addView(t);
        raiz.addView(paletaTelas);

        mostrarTela(0);
        setContentView(raiz);

        atualizarResultados();
        atualizarVigias();
        carregarChavesSalvas();
    }

    private View cabecalho() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(22), dp(18), dp(8));
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView titulo = new TextView(this);
        titulo.setText("CENTURIÃO");
        titulo.setTextColor(TEXTO);
        titulo.setTextSize(30);
        c.addView(titulo);
        TextView lema = texto("Ele entrega quem está roubando a sua rede.", 14, SUAVE);
        lema.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(lema);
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
            botoesNav[i].setBackgroundColor(i == indice ? OURO : CARTAO);
            botoesNav[i].setTextColor(i == indice ? Color.parseColor("#171106") : TEXTO);
        }
    }

    // ---------- tela Buscar ----------

    private View telaBuscar() {
        LinearLayout c = cartao();
        c.addView(h2("Buscar subdomínios de um domínio"));
        c.addView(texto("Grátis, sem chave, pelo registro público de certificados.", 14, SUAVE));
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
        c.addView(texto("Automático: aperte o botão e o Centurião procura os aparelhos da sua rede, entregando "
                + "primeiro quem tem cara de câmera. Só na sua rede ou em equipamento autorizado.", 14, SUAVE));

        botaoVarrer = botaoPrincipal("Varrer minha rede agora");
        botaoVarrer.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { varrerRede(); } });
        c.addView(botaoVarrer);

        situacaoScanner = texto("Ligue o Wi-Fi de casa e toque no botão.", 14, TEXTO);
        c.addView(situacaoScanner);

        listaAparelhos = new LinearLayout(this);
        listaAparelhos.setOrientation(LinearLayout.VERTICAL);
        c.addView(listaAparelhos);

        c.addView(texto("Cadastro manual é só reserva, se você quiser anotar um aparelho conhecido.", 14, SUAVE));
        c.addView(rotulo("Nome do aparelho"));
        campoApNome = campo("Exemplo: câmera da garagem");
        c.addView(campoApNome);
        c.addView(rotulo("Endereço na rede"));
        campoApEndereco = campo("Exemplo: 192.168.0.25");
        c.addView(campoApEndereco);
        c.addView(rotulo("Você reconhece este aparelho?"));
        spinnerApConhecido = new Spinner(this);
        spinnerApConhecido.setAdapter(adaptador("Sim, é meu", "Não reconheço"));
        c.addView(spinnerApConhecido);
        Button botaoAparelho = botaoPrincipal("Adicionar ao inventário");
        botaoAparelho.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { adicionarAparelho(); } });
        c.addView(botaoAparelho);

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
        int cameras = 0;
        for (Varredura.Aparelho a : achados) if (a.pareceCamera()) cameras++;
        situacaoScanner.setText(achados.isEmpty()
                ? "Nenhum aparelho respondeu nesta rede."
                : achados.size() + " aparelho(s) achado(s), " + cameras + " com cara de câmera.");
        listaAparelhos.removeAllViews();
        for (final Varredura.Aparelho a : achados) {
            String portas;
            synchronized (a.portas) { portas = a.portas.isEmpty() ? "nenhuma das testadas" : a.portas.toString(); }
            TextView item = itemLista(
                    (a.pareceCamera() ? "CÂMERA PROVÁVEL: " : "Aparelho: ") + a.endereco,
                    "Portas abertas: " + portas + (a.servico.isEmpty() ? "" : " | Serviço: " + a.servico)
                            + "\nToque para adicionar ao inventário como seu.",
                    a.pareceCamera() ? VERMELHO : LINHA);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    campoApNome.setText(a.pareceCamera() ? "Câmera em " + a.endereco : "Aparelho em " + a.endereco);
                    campoApEndereco.setText(a.endereco);
                    spinnerApConhecido.setSelection(0);
                    adicionarAparelho();
                }
            });
            listaAparelhos.addView(item);
        }
        armazem.addResultado("Varredura da rede", achados.size() + " aparelho(s), " + cameras + " com cara de câmera");
        atualizarResultados();
    }

    private void adicionarAparelho() {
        String nome = campoApNome.getText().toString().trim();
        if (nome.isEmpty()) nome = "Aparelho sem nome";
        String endereco = campoApEndereco.getText().toString().trim();
        if (endereco.isEmpty()) endereco = "sem endereço";
        boolean conhecido = spinnerApConhecido.getSelectedItemPosition() == 0;
        armazem.addResultado("Inventário da rede", nome + " | " + endereco + " | " + (conhecido ? "reconhecido" : "desconhecido"));
        atualizarResultados();
    }

    private void registrarArea() {
        String nome = campoAreaNome.getText().toString().trim();
        if (nome.isEmpty()) nome = "Câmera provável sem nome";
        String sinal = String.valueOf(spinnerAreaSinal.getSelectedItem());
        boolean minha = spinnerAreaMinha.getSelectedItemPosition() == 0;
        armazem.addResultado("Varredura de área", nome + " | sinal " + sinal + " | " + (minha ? "minha câmera" : "desconhecida, só avisar"));
        atualizarResultados();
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
                + "cifrada no Keystore do Android, e nunca entra no código.", 14, SUAVE));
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

    // ---------- fábricas de view ----------

    private LinearLayout cartao() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(CARTAO);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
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
        TextView t = texto(conteudo, 20, TEXTO);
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
        e.setBackgroundColor(CAMPO);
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
        b.setTextColor(Color.parseColor("#171106"));
        b.setBackgroundColor(OURO);
        b.setLayoutParams(linhaInteira());
        return b;
    }

    private Button botaoSecundario(String rotulo) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(rotulo);
        b.setTextColor(TEXTO);
        b.setBackgroundColor(Color.parseColor("#26313d"));
        return b;
    }

    private TextView aviso(String conteudo) {
        TextView t = texto(conteudo, 13, SUAVE);
        t.setBackgroundColor(Color.parseColor("#141a21"));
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
        t.setBackgroundColor(corBorda == VERMELHO ? Color.parseColor("#2a1414") : CARTAO);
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
