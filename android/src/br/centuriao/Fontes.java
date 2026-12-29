package br.centuriao;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Fontes públicas e grátis, sem chave: subdomínios por certificado e vulnerabilidade conhecida. */
public class Fontes {

    public static class Vulnerabilidade {
        public final String id;
        public final String descricao;
        Vulnerabilidade(String id, String descricao) { this.id = id; this.descricao = descricao; }
    }

    /** Subdomínios ligados ao domínio, pelo registro público de certificados (crt.sh). Grátis, sem chave. */
    public static List<String> subdominios(String dominio) throws Exception {
        String url = "https://crt.sh/?q=%25." + URLEncoder.encode(dominio, "UTF-8") + "&output=json";
        String corpo = baixar(url);
        JSONArray lista = new JSONArray(corpo);
        LinkedHashSet<String> nomes = new LinkedHashSet<String>();
        for (int i = 0; i < lista.length(); i++) {
            String valor = lista.getJSONObject(i).optString("name_value", "");
            for (String linha : valor.split("\n")) {
                String limpo = linha.trim().toLowerCase();
                if (limpo.endsWith(dominio.toLowerCase())) nomes.add(limpo);
            }
        }
        List<String> ordenada = new ArrayList<String>(nomes);
        java.util.Collections.sort(ordenada);
        return ordenada;
    }

    /** Vulnerabilidade conhecida já divulgada, pela base pública NVD. Grátis, sem chave. */
    public static List<Vulnerabilidade> vulnerabilidades(String modelo) throws Exception {
        String url = "https://services.nvd.nist.gov/rest/json/cves/2.0?keywordSearch="
                + URLEncoder.encode(modelo, "UTF-8") + "&resultsPerPage=5";
        String corpo = baixar(url);
        JSONObject raiz = new JSONObject(corpo);
        JSONArray itens = raiz.optJSONArray("vulnerabilities");
        List<Vulnerabilidade> achadas = new ArrayList<Vulnerabilidade>();
        if (itens == null) return achadas;
        for (int i = 0; i < itens.length(); i++) {
            JSONObject cve = itens.getJSONObject(i).getJSONObject("cve");
            String id = cve.optString("id", "?");
            String descricao = "";
            JSONArray descricoes = cve.optJSONArray("descriptions");
            if (descricoes != null && descricoes.length() > 0) {
                descricao = descricoes.getJSONObject(0).optString("value", "");
            }
            if (descricao.length() > 220) descricao = descricao.substring(0, 220);
            achadas.add(new Vulnerabilidade(id, descricao));
        }
        return achadas;
    }

    /**
     * Base de dados real do WPScan, pela internet com a sua própria chave grátis.
     * O programa WPScan em si (Ruby) não roda dentro do app; isso chama a mesma base dele.
     * tipo: "plugins", "themes" ou "wordpresses".
     */
    public static List<Vulnerabilidade> wpscan(String tipo, String slug, String chave) throws Exception {
        List<Vulnerabilidade> achadas = new ArrayList<Vulnerabilidade>();
        if (chave == null || chave.trim().isEmpty()) return achadas;
        HttpURLConnection c = (HttpURLConnection) new URL("https://wpscan.com/api/v3/" + tipo + "/" + slug).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent", "Centuriao/0.4 (aplicativo defensivo pessoal)");
        c.setRequestProperty("Authorization", "Token token=" + chave.trim());
        int codigo = c.getResponseCode();
        if (codigo != 200) { c.disconnect(); return achadas; }
        String corpo = ler(c.getInputStream());
        c.disconnect();
        JSONObject raiz = new JSONObject(corpo);
        JSONObject item = raiz.optJSONObject(slug);
        if (item == null) return achadas;
        JSONArray vulns = item.optJSONArray("vulnerabilities");
        if (vulns == null) return achadas;
        for (int i = 0; i < vulns.length(); i++) {
            JSONObject v = vulns.getJSONObject(i);
            String titulo = v.optString("title", "?");
            String corrigidoEm = v.optString("fixed_in", "sem correção divulgada");
            achadas.add(new Vulnerabilidade("WPScan", titulo + " (corrigido em " + corrigidoEm + ")"));
        }
        return achadas;
    }

    /** Fabricante do aparelho pelos 3 primeiros blocos do MAC (base pública macvendors.com, grátis, sem chave). */
    public static String fabricante(String mac) {
        if (mac == null || mac.length() < 8) return "";
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://api.macvendors.com/" + mac).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setRequestProperty("User-Agent", "Centuriao/0.5 (aplicativo defensivo pessoal)");
            int codigo = c.getResponseCode();
            if (codigo != 200) { c.disconnect(); return ""; }
            String nome = ler(c.getInputStream());
            c.disconnect();
            return nome.trim();
        } catch (Exception semResposta) {
            return "";
        }
    }

    private static String ler(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) saida.write(buf, 0, n);
        in.close();
        return saida.toString("UTF-8");
    }

    private static String baixar(String endereco) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(endereco).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent", "Centuriao/0.1 (aplicativo defensivo pessoal)");
        c.setRequestProperty("Accept", "application/json");
        InputStream in = c.getInputStream();
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) saida.write(buf, 0, n);
            return saida.toString("UTF-8");
        } finally {
            in.close();
            c.disconnect();
        }
    }
}
