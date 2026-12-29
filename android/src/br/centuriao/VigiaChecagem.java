package br.centuriao;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checagem passiva de segurança de um domínio que o próprio usuário cadastrou no Vigia
 * (autoconferência). Só lê o que o servidor já entrega de público: cabeçalho,
 * redirecionamento, caminhos sensíveis costumeiros e, se houver, a versão do WordPress,
 * de plugins e de temas instalados — tudo por arquivo público, sem testar senha nem plugin.
 */
public class VigiaChecagem {

    private static final String[] CAMINHOS_SENSIVEIS = {
            ".env", "wp-config.php.bak", "wp-config.php~", ".git/config", ".htaccess",
            ".DS_Store", "backup.zip", "config.php.bak", ".svn/entries", "dump.sql"
    };

    private static final String[] PLUGINS_COMUNS = {
            "akismet", "jetpack", "contact-form-7", "wordpress-seo", "elementor", "woocommerce",
            "wp-super-cache", "wordfence", "all-in-one-seo-pack", "duplicator", "updraftplus",
            "wpforms-lite", "classic-editor", "really-simple-ssl", "ninja-forms", "litespeed-cache",
            "autoptimize", "wp-optimize", "advanced-custom-fields", "redirection", "wp-mail-smtp",
            "sucuri-scanner", "limit-login-attempts-reloaded", "loco-translate", "w3-total-cache",
            "wp-fastest-cache", "bbpress", "buddypress", "rank-math", "polylang", "wpml",
            "mailpoet", "tablepress", "smush"
    };

    private static final String[] TEMAS_COMUNS = {
            "twentytwentyfour", "twentytwentythree", "twentytwentytwo", "twentytwentyone", "twentytwenty",
            "astra", "divi", "avada", "oceanwp", "generatepress"
    };

    public static class Resultado {
        public final String resumo;
        public final List<String> linhas;
        Resultado(String resumo, List<String> linhas) { this.resumo = resumo; this.linhas = linhas; }
    }

    public static class Instalado {
        public final String tipo, slug, versao;
        Instalado(String tipo, String slug, String versao) { this.tipo = tipo; this.slug = slug; this.versao = versao; }
    }

    public static Resultado conferir(String dominio) {
        List<String> linhas = new ArrayList<String>();
        int avisos = 0;

        boolean https = acessivel("https://" + dominio + "/");
        linhas.add(https ? "HTTPS acessível." : "HTTPS não respondeu.");
        if (!https) avisos++;

        boolean redirecionaParaHttps = redirecionaParaHttps(dominio);
        linhas.add(redirecionaParaHttps ? "HTTP redireciona para HTTPS." : "HTTP não redireciona para HTTPS.");
        if (!redirecionaParaHttps) avisos++;

        for (String cabecalho : new String[]{"Strict-Transport-Security", "X-Content-Type-Options", "X-Frame-Options", "Content-Security-Policy"}) {
            boolean presente = temCabecalho(dominio, cabecalho);
            linhas.add("Cabeçalho " + cabecalho + ": " + (presente ? "presente." : "ausente."));
            if (!presente) avisos++;
        }

        for (String caminho : CAMINHOS_SENSIVEIS) {
            boolean exposto = respondeOk("https://" + dominio + "/" + caminho);
            if (exposto) {
                linhas.add("EXPOSTO: /" + caminho + " responde com sucesso.");
                avisos++;
            }
        }

        String resumo = avisos == 0 ? "Nenhum ponto sensível encontrado na conferência passiva."
                : avisos + " ponto(s) para olhar na conferência passiva.";
        return new Resultado(resumo, linhas);
    }

    public static String versaoWordpress(String dominio) {
        try {
            String corpo = baixar("https://" + dominio + "/readme.html");
            Matcher m = Pattern.compile("Version\\s+([0-9.]+)").matcher(corpo);
            if (m.find()) return m.group(1);
        } catch (Exception ignorado) {
            // sem readme.html público, segue sem versão
        }
        return null;
    }

    /** Detecta plugins comuns pelo arquivo público readme.txt, só lendo o que já é público. */
    public static List<Instalado> plugins(String dominio) {
        List<Instalado> achados = new ArrayList<Instalado>();
        for (String slug : PLUGINS_COMUNS) {
            String versao = versaoDeArquivo("https://" + dominio + "/wp-content/plugins/" + slug + "/readme.txt", "Stable tag:\\s*([0-9a-zA-Z.\\-]+)");
            if (versao != null) achados.add(new Instalado("plugin", slug, versao));
        }
        return achados;
    }

    /** Detecta temas comuns pelo arquivo público style.css, só lendo o que já é público. */
    public static List<Instalado> temas(String dominio) {
        List<Instalado> achados = new ArrayList<Instalado>();
        for (String slug : TEMAS_COMUNS) {
            String versao = versaoDeArquivo("https://" + dominio + "/wp-content/themes/" + slug + "/style.css", "Version:\\s*([0-9a-zA-Z.\\-]+)");
            if (versao != null) achados.add(new Instalado("tema", slug, versao));
        }
        return achados;
    }

    private static String versaoDeArquivo(String url, String regex) {
        try {
            String corpo = baixar(url);
            Matcher m = Pattern.compile(regex).matcher(corpo);
            if (m.find()) return m.group(1);
        } catch (Exception ignorado) {
            // arquivo não existe ou não respondeu; plugin/tema provavelmente não está instalado
        }
        return null;
    }

    private static boolean acessivel(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestMethod("HEAD");
            int codigo = c.getResponseCode();
            c.disconnect();
            return codigo > 0;
        } catch (Exception erro) {
            return false;
        }
    }

    private static boolean redirecionaParaHttps(String dominio) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("http://" + dominio + "/").openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            int codigo = c.getResponseCode();
            String local = c.getHeaderField("Location");
            c.disconnect();
            return (codigo == 301 || codigo == 302 || codigo == 307 || codigo == 308)
                    && local != null && local.startsWith("https://");
        } catch (Exception erro) {
            return false;
        }
    }

    private static boolean temCabecalho(String dominio, String nome) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://" + dominio + "/").openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestMethod("HEAD");
            boolean presente = c.getHeaderField(nome) != null;
            c.disconnect();
            return presente;
        } catch (Exception erro) {
            return false;
        }
    }

    private static boolean respondeOk(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestMethod("HEAD");
            int codigo = c.getResponseCode();
            c.disconnect();
            return codigo == 200;
        } catch (Exception erro) {
            return false;
        }
    }

    private static String baixar(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        java.io.InputStream in = c.getInputStream();
        java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) saida.write(buf, 0, n);
        in.close();
        c.disconnect();
        return saida.toString("UTF-8");
    }
}
