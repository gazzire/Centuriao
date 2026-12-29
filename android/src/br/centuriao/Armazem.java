package br.centuriao;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Tudo salvo só neste aparelho: resultados, inventário, vigia e chaves. Nada sai daqui. */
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

    public void addVigia(String dominio) {
        List<String> lista = lerLista("vigias");
        if (!lista.contains(dominio)) {
            lista.add(0, dominio);
            salvarLista("vigias", lista);
        }
    }

    public void removerVigia(String dominio) {
        List<String> lista = lerLista("vigias");
        lista.remove(dominio);
        salvarLista("vigias", lista);
    }

    public List<String> vigias() { return lerLista("vigias"); }

    public List<String> subdominiosAnteriores(String dominio) { return lerLista("sub:" + dominio); }

    public void salvarSubdominios(String dominio, List<String> nomes) { salvarLista("sub:" + dominio, nomes); }

    /** Endereços vistos na última varredura de rede, para marcar quem é novo desde então. */
    public List<String> enderecosDaUltimaVarredura() { return lerLista("ultima_varredura"); }

    public void salvarEnderecosDaVarredura(List<String> enderecos) { salvarLista("ultima_varredura", enderecos); }

    public void salvarChaves(String c1, String c2, String c3, String c4) {
        try {
            prefs.edit()
                    .putString("chave1_cifrada", Cofre.cifrar(c1))
                    .putString("chave2_cifrada", Cofre.cifrar(c2))
                    .putString("chave3_cifrada", Cofre.cifrar(c3))
                    .putString("chave4_cifrada", Cofre.cifrar(c4))
                    .remove("chave1").remove("chave2").remove("chave3").remove("chave4") // nunca mais em texto puro
                    .apply();
        } catch (Exception erro) {
            // se o Keystore do aparelho recusar, nada é salvo em texto puro
        }
    }

    public String chave(int n) {
        String cifrada = prefs.getString("chave" + n + "_cifrada", null);
        if (cifrada != null) return Cofre.decifrar(cifrada);
        return prefs.getString("chave" + n, ""); // só para ler o que ficou salvo antes desta versão
    }

    public int chavesFaltando() {
        int faltam = 0;
        for (int i = 1; i <= 3; i++) if (chave(i).trim().isEmpty()) faltam++;
        return faltam;
    }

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
