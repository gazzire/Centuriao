package br.centuriao;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Fontes públicas e grátis, sem chave. */
public class Fontes {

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
