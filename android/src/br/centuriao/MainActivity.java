package br.centuriao;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.List;

public class MainActivity extends Activity {

    static final int FUNDO = Color.parseColor("#101418");
    static final int CARTAO = Color.parseColor("#1a2129");
    static final int LINHA = Color.parseColor("#2b3540");
    static final int TEXTO = Color.parseColor("#f2f5f7");
    static final int SUAVE = Color.parseColor("#aeb9c2");
    static final int OURO = Color.parseColor("#d9a441");
    static final int VERMELHO = Color.parseColor("#e05252");
    static final int CAMPO = Color.parseColor("#0d1116");

    Armazem armazem;
    FrameLayout paletaTelas;
    View[] telas = new View[2];
    Button[] botoesNav = new Button[2];
    String[] rotulosTelas = {"Buscar", "Scanner"};

    EditText campoTermo;
    TextView saidaBusca;
    LinearLayout listaAparelhos;
    TextView situacaoScanner;
    Button botaoVarrer;
    EditText campoApNome, campoApEndereco;
    Spinner spinnerApConhecido;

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
        for (View t : telas) paletaTelas.addView(t);
        raiz.addView(paletaTelas);

        mostrarTela(0);
        setContentView(raiz);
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
    }

    private void adicionarAparelho() {
        String nome = campoApNome.getText().toString().trim();
        if (nome.isEmpty()) nome = "Aparelho sem nome";
        String endereco = campoApEndereco.getText().toString().trim();
        if (endereco.isEmpty()) endereco = "sem endereço";
        boolean conhecido = spinnerApConhecido.getSelectedItemPosition() == 0;
        armazem.addResultado("Inventário da rede", nome + " | " + endereco + " | " + (conhecido ? "reconhecido" : "desconhecido"));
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
