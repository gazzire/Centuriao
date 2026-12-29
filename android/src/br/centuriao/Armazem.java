package br.centuriao;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Tudo salvo só neste aparelho: resultados e histórico de subdomínios. Nada sai daqui. */
public class Armazem {

    private final SharedPreferences prefs;

    Armazem(Context c) {
        prefs = c.getSharedPreferences("centuriao_dados", Context.MODE_PRIVATE);
    }

    public static class Resultado {
        public final String data, titulo, detalhe;
        Resultado(String data, String titulo, String detalhe) { this.data = data; this.titulo = titulo; this.detalhe = detalhe; }
    }

    public void addResultado(String titulo, String detalhe) {
        String data = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
        List<String> lista = lerLista("resultados");
        lista.add(0, data + "\u0001" + titulo + "\u0001" + detalhe);
        salvarLista("resultados", lista);
    }

    public List<Resultado> resultados() {
        List<Resultado> saida = new ArrayList<Resultado>();
        for (String linha : lerLista("resultados")) {
            String[] p = linha.split("\u0001", 3);
            if (p.length == 3) saida.add(new Resultado(p[0], p[1], p[2]));
        }
        return saida;
    }

    public List<String> subdominiosAnteriores(String dominio) { return lerLista("sub:" + dominio); }

    public void salvarSubdominios(String dominio, List<String> nomes) { salvarLista("sub:" + dominio, nomes); }

    private List<String> lerLista(String chave) {
        List<String> saida = new ArrayList<String>();
        try {
            JSONArray a = new JSONArray(prefs.getString(chave, "[]"));
            for (int i = 0; i < a.length(); i++) saida.add(a.getString(i));
        } catch (Exception ignorado) {
            // lista vazia
        }
        return saida;
    }

    private void salvarLista(String chave, List<String> lista) {
        JSONArray a = new JSONArray();
        for (String s : lista) a.put(s);
        prefs.edit().putString(chave, a.toString()).apply();
    }
}
