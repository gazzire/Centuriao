package br.centuriao;

import java.util.ArrayList;
import java.util.List;

/**
 * Senha padrão de fábrica por marca, pública e divulgada pelo próprio fabricante ou em manual.
 * Isso não quebra senha nenhuma: é a senha que já vem de fábrica, para você tentar na sua câmera
 * se nunca trocou ou se vai fazer reset físico e precisa saber qual entrar depois.
 */
public class SenhasPadrao {

    public static class Marca {
        public final String nome;
        public final List<String> usuarioSenha;
        Marca(String nome, String... pares) {
            this.nome = nome;
            this.usuarioSenha = new ArrayList<String>();
            for (String p : pares) this.usuarioSenha.add(p);
        }
    }

    private static final Marca[] MARCAS = {
            new Marca("Hikvision", "admin / 12345", "admin / (senha impressa na etiqueta do aparelho, modelos novos)"),
            new Marca("Dahua", "admin / admin", "admin / (senha impressa na etiqueta, modelos novos)"),
            new Marca("Xiongmai / genéricas chinesas (XM, XMEye)", "admin / (em branco)", "root / xc3511", "admin / 123456"),
            new Marca("TP-Link", "admin / admin", "admin / (em branco)"),
            new Marca("D-Link", "admin / (em branco)", "admin / admin"),
            new Marca("Ubiquiti", "ubnt / ubnt"),
            new Marca("Axis Communications", "root / pass", "root / (senha definida na primeira entrada)"),
            new Marca("Foscam", "admin / (em branco)"),
            new Marca("Intelbras", "admin / admin", "admin / intelbras"),
            new Marca("Reolink", "admin / (em branco)"),
            new Marca("Tapo (TP-Link)", "conta na nuvem Tapo, sem senha local padrão"),
    };

    /** Procura pelo nome do fabricante (texto livre, vindo do MAC) uma marca conhecida. */
    public static Marca procurarPorFabricante(String fabricanteTexto) {
        if (fabricanteTexto == null) return null;
        String t = fabricanteTexto.toLowerCase();
        for (Marca m : MARCAS) {
            String chave = m.nome.toLowerCase();
            String primeira = chave.split(" / | \\(|,")[0].trim();
            if (t.contains(primeira)) return m;
        }
        if (t.contains("xiongmai") || t.contains("anjhov") || t.contains("xmeye")) return MARCAS[2];
        return null;
    }

    public static Marca[] todas() { return MARCAS; }
}
